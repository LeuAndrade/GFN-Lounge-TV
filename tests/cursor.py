"""Exercise the WebView cursor fallback with the Android bridge simulated."""
import os
from pathlib import Path

from playwright.sync_api import sync_playwright

assets = Path(__file__).resolve().parents[1] / "assets"
with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=os.environ.get("CHROMIUM"))
    page = browser.new_page(viewport={"width": 1280, "height": 720})
    errors = []
    page.on("pageerror", lambda e: errors.append(str(e)))

    def route(request):
        path = assets / request.request.url.split("/")[-1]
        if path.is_file():
            request.fulfill(path=path)
        else:
            request.abort()

    page.route("**/*", route)
    page.add_init_script("window.TV={post:()=>{}}")
    page.goto("https://prisma.invalid/index.html")
    ev = page.evaluate

    def cursor(selector):
        return page.locator(selector).first.evaluate("(node)=>getComputedStyle(node).cursor")

    assert cursor("button") == "pointer"
    for web in (True, False):
        for capture in (True, False):
            ev("""({web,capture})=>{
                cfg.capture=capture
                selected={title:'Test',id:'1',genres:[],variants:[]}
                if(web) document.body.append(document.createElement('video'))
                receive('gameCursorOnly',true)
                receive('playing',{web,stats:true})
            }""", dict(web=web, capture=capture))
            page.mouse.move(480, 360)
            assert cursor("html") == cursor("#metrics") == "none"
            if web:
                assert cursor("video") == "none"
            ev("receive('gameCursorOnly',false);receive('overlay',{menu:true,mouse:false})")
            assert cursor(".bar button") == "pointer"
            page.locator('[data-act="mouse"]').click()
            assert ev("mouse && !menu")
            ev("receive('gameCursorOnly',true)")
            assert cursor("html") == "none"
            ev("receive('overlay',{menu:false,mouse:false})")
            assert not ev("mouse")
            assert cursor("html") == "none"
            ev("receive('gameCursorOnly',false)")
            assert cursor("html") != "none"
            ev("receive('gameCursorOnly',true)")
            assert cursor("html") == "none"
            ev("receive('stopped','')")
            assert cursor("html") != "none" and cursor("button") == "pointer"
            print(f"OK web={web} capture={capture} menu, D-pad mouse, focus, exit")
    assert not errors, errors
    browser.close()
