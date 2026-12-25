import json, os
from playwright.sync_api import sync_playwright
from pathlib import Path
root=Path(__file__).resolve().parent
os.chdir(root)
data=json.load(open('catalog.json'))
# This process tests the TV interface with recorded public metadata. No NVIDIA credentials.
# For the optional local WebRTC transport test, the OS must expose a usable ICE candidate.
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.environ.get('CHROMIUM'))
 page=b.new_page(viewport={'width':1366,'height':768})
 errors=[]
 page.on('pageerror',lambda e: errors.append(str(e)))
 page.on('console',lambda e:print(e.text[:180]) if e.type=="error" and 'ERR_FAILED' not in e.text else None)
 def route(r):
  url=r.request.url
  if 'prisma.invalid' in url:f=Path('../assets')/url.split('/')[-1]
  else:f=Path('art')/(url.split('/')[-2]+url.split('/')[-1])
  if f.is_file():r.fulfill(path=str(f))
  else:r.abort()
 page.route('**/*',route)
 page.add_init_script('window.calls=[];window.TV={post:s=>calls.push(JSON.parse(s))}')
 page.goto('https://prisma.invalid/index.html')
 ev=page.evaluate
 def snap(n):
  page.wait_for_timeout(350)
  if os.getenv('CAPTURE'):page.screenshot(path=n+'.png')
 def keys(*ks):
  for k in ks:page.keyboard.press(k);page.wait_for_timeout(155)
  print(ev('document.activeElement.dataset.act'),ev('page'))
 ev('receive("providers",{names:["NVIDIA","ABYA"],index:0})')
 for lang in ['en_US','pt_BR']:
  ev('lang=>{cfg.lang=lang;render()}',lang)
  assert ev('!document.querySelector(".adultNotice") && !app.textContent.includes("18+")')
  assert ev('document.querySelector(".auth .brand").getBoundingClientRect().bottom < document.querySelector(".auth .copy").getBoundingClientRect().top')
  assert ev('document.querySelector(".auth .copy").getBoundingClientRect().bottom < document.querySelector(".auth small").getBoundingClientRect().top')
 snap('login')
 ev('receive("account",{guest:true})')
 ev('d=>receive("home",d)',data)
 assert 'GFN Lounge TV' in ev('document.querySelector(".brand").textContent')
 snap('home')
 keys('ArrowDown','ArrowRight','ArrowRight','ArrowRight','ArrowRight','ArrowRight')
 snap('row')
 keys('Enter')
 snap('detail')
 keys('Escape','ArrowLeft')
 ev('go("settings")')
 snap('settings')
 assert ev('!settings().age')
 ev('activate("set:bindings")')
 assert ev('calls.at(-1).a')=='bindings'
 ev('activate("set:samsung4k");activate("opt:1")')
 assert ev('cfg.samsung4k && cfg.capture')
 ev('activate("set:capture");activate("opt:0");render("set:engine")')
 assert not ev('cfg.capture')
 keys('ArrowDown','Enter','ArrowDown','Enter')
 assert ev('cfg.decoder')==1
 ev('account.provider="ABYA";account.guest=false;receive("servers",{list:[{name:"LATAM South",ping:28}],local:"LATAM South",selected:""})')
 keys('ArrowDown','Enter')
 assert ev('pickingServer')
 snap('servers')
 keys('ArrowDown','Enter')
 assert ev('calls.at(-1).a==="chooseServer" && calls.at(-1).name==="LATAM South"')
 ev('receive("servers",{list:[{name:"LATAM South",ping:28}],local:"LATAM South",selected:"LATAM South"})')
 assert 'LATAM South' in ev('document.activeElement.textContent')
 ev('activate("regions")')
 ev('receive("servers",{list:Array.from({length:24},(_,i)=>({name:"Região de teste "+i,ping:i+10})),local:"Região de teste 1",selected:""})')
 ev("for(let z=0;z<24;z++)nav('down')")
 assert ev("document.activeElement.dataset.act==='pick:24' && document.querySelector('.region-list').scrollTop>0")
 keys('Escape')
 ev('receive("servers",{list:[{name:"LATAM South",ping:28}],local:"LATAM South",selected:"LATAM South"})')
 ev('render("set:age")')
 assert 'Minha idade' in ev('document.activeElement.textContent')
 keys('Enter')
 assert ev('calls.at(-1).a==="editAge"')
 ev('receive("ageSaved",{saved:true})')
 assert 'Editar' in ev('document.activeElement.textContent')
 snap('ageSettings')
 ev('receive("ageSaved",{saved:false});el("toast").textContent=""')
 assert 'Informar' in ev('document.activeElement.textContent')
 ev('go("network")')
 assert ev('document.querySelector(".region-btn").textContent.includes("LATAM South")')
 ev('go("games")')
 ev('d=>receive("list",{games:d.rows[0].games,cursor:"abc",seq})',data)
 snap('games')
 assert ev('document.activeElement.className')=='search'
 ev('d=>receive("list",{games:d.rows.flatMap(r=>r.games).slice(0,32),cursor:"abc",seq})',data)
 ev('activate("load")')
 assert ev('document.activeElement.dataset.act')=='game:20'
 ev('activate("previous")')
 assert ev('document.activeElement.dataset.act')=='game:0'
 ev('focusAct("search")')
 keys('ArrowDown','Enter')
 assert ev('page')=='detail'
 assert ev('calls.at(-1).a==="checkGame"')
 ev('receive("sessions",{seq:sessionSeq-1,ok:true,ids:[selected.variants[0].id]})')
 assert ev('checking')
 ev('choose("Teste",["OK"],0,()=>{})')
 ev('receive("sessions",{seq:sessionSeq,ok:true,ids:[selected.variants[0].id]})')
 assert ev('document.activeElement.dataset.act')=='opt:0'
 ev('dismiss()')
 assert 'Retomar sessão' in ev('document.activeElement.textContent')
 snap('resume')
 keys('ArrowRight')
 assert 'Fechar sessão' in ev('document.activeElement.textContent')
 keys('Enter')
 snap('closeConfirm')
 keys('Enter')
 assert ev('!modal && !calls.some(c=>c.a==="closeListed")')
 keys('Enter','ArrowDown','Enter')
 assert ev('closing && calls.at(-1).a==="closeListed" && calls.at(-1).id===String(selected.variants[variant].id)')
 ev('receive("closedListed",{...calls.at(-1),ok:false})')
 assert ev('!closing && checking && calls.at(-1).a==="checkGame"')
 ev('receive("sessions",{seq:sessionSeq,ok:true,ids:[selected.variants[0].id]});activate("closeListed");activate("opt:1")')
 ev('receive("closedListed",{...calls.at(-1),ok:true});receive("sessions",{seq:sessionSeq,ok:true,ids:[]})')
 assert ev('!resumable() && !document.querySelector(".endSeat")')
 assert 'Jogar agora' in ev('document.activeElement.textContent')
 ev('checkSessions();receive("sessions",{seq:sessionSeq,ok:true,ids:[selected.variants[0].id]});el("toast").textContent=""')
 ev('activate("play")')
 assert ev('calls.at(-1).resume===true')
 ev('receive("launching");receive("resuming");receive("queue",{position:27})')
 ev('receive("attempt",{region:"LATAM South",mode:"1080p · 60 FPS",number:2})')
 assert ev('document.getElementById("queueHost").textContent.includes("LATAM South")')
 ev('receive("checkingSession")')
 assert 'Verificando' in ev('document.getElementById("status").textContent')
 ev('receive("queue",{position:27})')
 assert '#27' in ev('document.getElementById("place").textContent')
 assert 'Calculando' in ev('document.querySelector("#eta").textContent')
 ev('queueStart=performance.now()-125000;receive("queue",{position:22,remaining:175,providerEta:false})')
 assert ev('document.querySelector("#place").textContent')=='#22'
 assert ev('document.querySelector("#time").textContent')=='02:05'
 assert ev('document.querySelector("#eta").textContent')=='≈ 3 min'
 assert ev('document.querySelector("#eta").getBoundingClientRect().left>document.querySelector("#time").getBoundingClientRect().right')
 snap('queue')
 ev('receive("queue",{position:21,remaining:55,providerEta:true})')
 assert ev('document.querySelector("#eta").textContent')=='< 1 min'
 ev('receive("queue",{position:20,paused:true,ad:true})')
 assert ev('document.querySelector("#eta").textContent')=='—'
 ev('receive("queue",{position:19,retry:true})')
 assert 'Reconectando' in ev('document.querySelector("#status").textContent')
 ev('receive("stopped","");receive("launchFailure",{expired:true,status:69,region:"Florida (USA)"})')
 assert 'A fila foi encerrada' in ev('overlay.textContent')
 keys('Escape')
 ev('receive("sessions",{seq:sessionSeq,ok:true,ids:[]});activate("play")')
 assert ev('calls.at(-1).resume===false && page==="detail" && launchPending')
 ev('receive("ageDismissed")')
 assert ev('!launchPending && page==="detail"')
 ev('activate("play");receive("ageSaved",{saved:true});receive("launching");receive("ageDismissed")')
 assert ev('page==="queue" && account.ageSaved && !("userAge" in calls.at(-1))')
 ev('receive("stopped","");receive("launchFailure",{region:"Florida (USA)",status:4,http:500,ref:"8A8C0000",mode:"1080p · 60 FPS",issued:true,check:"unknown",sessionError:1})')
 for term in ['Status 4','HTTP 500','8A8C0000','Florida (USA)','pedido duplicado','Sessão 1']:
  assert term in ev('overlay.textContent')
 snap('error')
 keys('Escape')
 ev('receive("launchFailure",{region:"Florida (USA)",status:4,http:500,ref:"8A8C0000",mode:"720p · 60 FPS",tries:3,check:"absent",missingAge:true,sessionError:1,state:0})')
 assert 'Tentar com minha idade' not in ev('overlay.textContent')
 keys('Enter')
 assert ev('pickingServer')
 keys('ArrowUp','Enter')
 assert ev('calls.at(-1).name===""')
 ev('receive("servers",{list:[{name:"LATAM South",ping:28}],local:"LATAM South",selected:""});receive("sessions",{seq:sessionSeq,ok:true,ids:[]});activate("play")')
 ev('receive("playing",{stats:true,region:"LATAM South",requested:"2160p · 120 FPS",granted:"1080p · 60 FPS"});receive("overlay",{menu:true,mouse:false})')
 ev('receive("stats",{w:1920,h:1080,codec:"H264",fps:60,rx:60,decode:3.2,mb:25.5,ping:31,jitter:1.6,buffer:4.2,loss:0.2,audioLoss:0,lost:19,freezes:1,dropped:4,decoded:38433,nacks:5,pli:2,protocol:"UDP",decoder:"MediaCodec"})')
 assert '3,2 ms' in ev('document.querySelector("#metrics").textContent')
 snap('metrics')
 ev('''()=>{
   const data=(i)=>new Map([['v',{type:'inbound-rtp',kind:'video',id:'video',timestamp:1000*i,framesDecoded:60*i,framesReceived:60*i,totalDecodeTime:0.24*i,bytesReceived:1000000*i,jitterBufferDelay:0.18*i,jitterBufferEmittedCount:60*i}]])
   previous=null;webSample(data(1));window.calc=webSample(data(2));previous=null
 }''')
 assert abs(ev('calc.decode')-4)<0.001 and abs(ev('calc.buffer')-3)<0.001

 assert ev('document.getElementById("metrics").textContent.includes("2160p · 120 FPS") && document.getElementById("metrics").textContent.includes("1080p · 60 FPS")')
 keys('ArrowRight','ArrowRight','Enter')
 assert ev('calls.at(-2).a==="escape" && !menu')
 ev('receive("overlay",{menu:true,mouse:false})')
 keys('ArrowRight','ArrowRight','ArrowRight','Enter','Enter')
 assert ev('calls.at(-1).a')=='stats'
 assert ev('document.querySelector("#metrics").textContent')==''
 keys('ArrowRight','Enter')
 assert ev('document.querySelectorAll(".modal button").length')==3
 assert 'Desconectar e manter sessão' in ev('overlay.textContent')
 snap('exit')
 keys('Enter')
 assert ev('playing&&!menu&&calls.at(-1).a==="mode"')
 ev('receive("overlay",{menu:true,mouse:false});activate("more");activate("stop")')
 keys('ArrowDown','Enter')
 assert ev('calls.at(-1).a==="disconnect"')
 ev('receive("stopped","");receive("sessions",{seq:sessionSeq,ok:true,ids:[selected.variants[0].id]});activate("play");receive("playing",{stats:false});receive("overlay",{menu:true,mouse:false});activate("more");activate("stop")')
 keys('ArrowDown','ArrowDown','Enter')
 assert ev('calls.at(-1).a==="finish"')
 ev('receive("stopped","")')
 keys('Escape')
 ev("""async ()=>{
    const sleep=n=>new Promise(ok=>setTimeout(ok,n))
    const server=window.other=new RTCPeerConnection({bundlePolicy:'max-bundle'});
    const source=document.createElement('canvas');source.width=320;source.height=180;
    const ctx=source.getContext('2d');ctx.fillStyle='#ffd600';
    window.framer=setInterval(()=>ctx.fillRect(0,0,320,180),50)
    const feed=source.captureStream(20);
    server.addTrack(feed.getVideoTracks()[0],feed);
    server.createDataChannel('control');
    window.seen=0;
    server.ondatachannel=e=>{e.channel.onmessage=()=>seen++;e.channel.onopen=()=>e.channel.send(new Uint8Array([14,2,3,0]))};
    await server.setLocalDescription(await server.createOffer());
    for(let i=0;i<40&&server.iceGatheringState!=='complete';i++)await sleep(50);
    const sdp=server.localDescription.sdp;console.log('ICE candidates',sdp.includes('a=candidate'));
    await webEvent('webInit',{ice:[],stats:true});
    const codecs=RTCRtpReceiver.getCapabilities('video').codecs.map(c=>c.mimeType.split('/')[1].toUpperCase())
    await webEvent('offer',{sdp,wanted:'H264',offered:codecs,threshold:300});
    await webEvent('selected',{offer:sdp});
    await webEvent('munged',calls.find(o=>o.a==='munge').sdp);
    await server.setRemoteDescription({type:'answer',sdp:calls.find(o=>o.a==='answer').sdp});
    window.canTestMedia=sdp.includes('a=candidate')&&peer.localDescription.sdp.includes('a=candidate');
    if(!canTestMedia)return;
    for(let i=0;i<60&&!started;i++)await sleep(100);
    rtcPacket('AgAAAA==');await sleep(1200)
 }""")
 print('RTC',ev('[started,channel.readyState,seen,document.querySelector("video").videoWidth,calls.map(o=>o.a)]'))
 assert ev('calls.some(o=>o.a==="answer") && other.signalingState==="stable"')
 if ev('canTestMedia'):
  assert ev('started && seen>0 && calls.some(o=>o.a==="handshake")')
 else:
  print("SKIP: WebRTC media and input transport (no ICE candidates)")
 ev('clearInterval(framer);closeWeb();other.close()')
 print('errors:',errors)
 assert not errors
 b.close()
