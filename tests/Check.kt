import app.kumori.tv.data.*
import app.kumori.tv.stream.*
import java.io.File
import org.json.*

fun main(args:Array<String>) {
    val raw=JSONArray(File(args[0]).readText())
    val games=Nvidia.publicGames(raw)
    val available=(0 until raw.length()).map{raw.getJSONObject(it)}.filter{it.optString("status")=="AVAILABLE"}
    check(games.size==available.map{it.getString("title")}.distinct().size)
    check(games.all{it.title.isNotBlank()&&it.variants.isNotEmpty()})
    check(games.sumOf{it.variants.size}==available.size)
    check(games.all{it.hero==null || it.variants.any{v->v.storeUrl?.contains("/app/"+it.hero!!.substringBeforeLast('/').substringAfterLast('/'))==true}})
    println("Public catalog: ${games.size} games, ${available.size} variants")
    val g=games.first{it.hero!=null}
    val sample=JSONObject().put("id",g.id).put("title",g.title).put("shortDescription","<b>Teste</b> &amp; TV")
        .put("images",JSONObject().put("TV_BANNER",g.banner)).put("genres",JSONArray(g.genres))
    val parsed=Game.parse(sample)!!
    check(parsed.description=="Teste & TV" && parsed.banner==g.banner)
    val enc=InputEncoder()
    check(enc.gamepad(0,1,0,0,0,0,0,0,0,false).size==38)
    enc.version=3
    check(enc.gamepad(0,1,0,0,0,0,0,0,0,true).size==54)
    check(enc.key(true,65,4,0).isNotEmpty() && enc.mouseMove(42,3).isNotEmpty())
    val offer="v=0\r\nm=video 9 UDP/TLS/RTP/SAVPF 96 97 98\r\na=rtpmap:96 H264/90000\r\na=rtpmap:97 rtx/90000\r\na=fmtp:97 apt=96\r\na=rtpmap:98 AV1/90000\r\n"
    check(Sdp.offeredCodecs(offer).containsAll(setOf("H264","AV1")))
    val video=Sdp.keepCodec(offer,"H264")
    check("AV1" !in video && "apt=96" in video)
    check(Sdp.negotiatedCodec(video)=="H264")
    val params=Sdp.StreamParams(1920,1080,1920,1080,60,35000,"H264",8,300,Sdp.IceCredentials("u","p","f"))
    check("35000" in Sdp.nvst(params))
    println("Game parsing, input packets, SDP: OK")
}
