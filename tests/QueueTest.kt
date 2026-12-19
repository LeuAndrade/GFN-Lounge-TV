import app.kumori.tv.data.*
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject

fun main()=runBlocking {
    val clock=QueueClock()
    check(clock.estimate(0,27,null,false)==null)
    check(clock.estimate(5,27,null,false)==null)
    check(clock.estimate(10,26,null,false)==null)
    check(clock.estimate(20,24,null,false)==160)
    check(clock.estimate(30,24,91,false)==91)
    check(clock.estimate(85,24,null,false)==null)
    check(clock.estimate(90,24,21,true)==null)
    check(clock.estimate(99,22,null,false)==null)
    check(QueueData.estimate(JSONObject("""{"seatSetupInfo":{"estimatedWaitTimeInMs":12501}}"""))==13)
    val region="https://florida.cloudmatchbeta.nvidiagrid.net"
    for(ip in listOf("https://untrusted.test","http://a.nvidiagrid.net","127.0.0.1","169.254.169.254","10.0.0.1","[::1]","a.nvidiagrid.net:8080","x.invalid/a")){
        val o=JSONObject().put("sessionControlInfo",JSONObject().put("ip",ip))
        check(QueueData.control(o,region)==region)
    }
    val control="seat-a.nvidiagrid.net"
    val second="seat-b.nvidiagrid.net"
    val header="""{"requestStatus":{"statusCode":1},"session":{"sessionId":"s1","status":1,"queuePosition":96,"""
    val expired="""{"requestStatus":{"statusCode":69}}"""
    val start=header+""""sessionControlInfo":{"ip":["$control"],"port":443},"seatSetupInfo":{"queuePosition":96}}}"""
    val ad=header+""""opportunity":{"queuePaused":true},"seatSetupInfo":{"queuePosition":83},"sessionAds":[{"adId":"spot","adMediaFiles":[{"mediaFileUrl":"https://example.org/video.mp4"}]}]}}"""
    val ready="""{"requestStatus":{"statusCode":1},"session":{"sessionId":"s1","status":2,"connectionInfo":[{"usage":14,"resourcePath":"wss://media.nvidiagrid.net/nvst/"}]}}"""
    var count=0
    var posts=0
    val client=OkHttpClient.Builder().addInterceptor{chain->
        val req=chain.request()
        val path=req.url.encodedPath
        val host=req.url.host
        val body=when{
            path.endsWith("nettestsession")->"{}"
            req.method=="POST"->{posts++;start}
            req.method=="PUT"->{
                val buf=Buffer()
                req.body!!.writeTo(buf)
                val report=JSONObject(buf.readUtf8())
                check(report.getInt("action")==6 && host==control)
                val update=report.getJSONArray("adUpdates").getJSONObject(0)
                check(update.getString("adId")=="spot")
                if(update.getInt("adAction")==1)ad else header+""""seatSetupInfo":{"queuePosition":74,"estimatedWaitTimeInSeconds":123},"sessionControlInfo":{"ip":"$second"}}}"""
            }
            path=="/v2/session"->{
                check(host=="florida.cloudmatchbeta.nvidiagrid.net")
                if(count==3)"""{"requestStatus":{"statusCode":1},"sessions":[{"sessionId":"s1","status":1,"sessionControlInfo":{"ip":"$control"}}]}"""
                else """{"requestStatus":{"statusCode":1},"sessions":[]}"""
            }
            else->{
                check(req.method=="GET"&&path=="/v2/session/s1" && req.header("Cache-Control")!!.contains("no-cache"))
                when(++count){
                    1->{check(host==control);header+""""seatSetupInfo":{"queuePosition":87}}}"""}
                    2->{check(host==control);ad}
                    3->{check(host==second);expired}
                    4->{check(host==control);header+""""seatSetupInfo":{"queuePosition":13}}}"""}
                    5->{check(host==control);ready}
                    else->expired
                }
            }
        }
        Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(if(body==expired)400 else 200)
            .message("Local test").body(body.toResponseBody()).build()
    }.build()
    val cm=Cloudmatch(client){"test"}
    val first=cm.create(region,LaunchRequest("123",1920,1080,60,8,false))
    check(first.controlBase=="https://$control"&&first.queuePosition==96)
    val step=cm.poll(first)
    check(step.queuePosition==87)
    val paused=cm.poll(step)
    check(paused.queuePosition==83 && paused.paused && paused.adsRequired && paused.ads.single().sources.size==1)
    val playing=cm.reportAd(paused,AdEvent("spot",1,0))!!
    val resumed=cm.reportAd(playing,AdEvent("spot",4,15000))!!
    check(!resumed.paused && resumed.estimateSeconds==123 && resumed.queuePosition==74)
    val rerouted=cm.poll(resumed)
    check(rerouted.queuePosition==13)
    val game=cm.poll(rerouted)
    check(game.ready && game.signalingUrl=="wss://media.nvidiagrid.net/nvst/" && game.controlBase=="https://$control")
    check((runCatching{cm.poll(rerouted)}.exceptionOrNull() as SessionException).statusCode==69)
    check(posts==1)
    println("OK: live position over stale root; 96 -> 87 -> 83 (ad) -> 74 -> 13 -> ready. ETA, host change, 69 reroute, final expiry; one create.")
}
