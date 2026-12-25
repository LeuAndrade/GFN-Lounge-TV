import app.kumori.tv.data.*
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.json.JSONArray

fun main()=runBlocking {
    fun card(id:String,date:Long)=JSONObject().put("id",id).put("played",date).put("title","Game $id")
        .put("variants",JSONArray().put(JSONObject().put("id","$id-1")))
    val first=card("1",200)
    val second=card("2",35)
    val local=Recent.add(JSONArray(),second,"2-1",500)
    check(Recent.add(local,first,"wrong",700).length()==1)
    val rows=JSONArray("""[{"title":"Novidades"},{"title":"Quinta GFN"},{"title":"Continue jogando"}]""")
    val placed=Recent.insert(rows,listOf(first,second,first,card("3",0)),local,"Volte a jogar")
    check(placed.length()==3 && placed.getJSONObject(1).getString("title")=="Volte a jogar")
    check(placed.getJSONObject(2).getString("title")=="Quinta GFN")
    val games=placed.getJSONObject(1).getJSONArray("games")
    check(games.length()==2 && games.getJSONObject(0).getString("id")=="2")
    check(games.getJSONObject(0).getString("lastStore")=="2-1")
    check(Recent.insert(JSONArray(),emptyList(),JSONArray(),"Volte a jogar").length()==0)
    val recent=Game.parse(JSONObject("""{"id":"1","title":"A","variants":[{"id":"2","gfn":{"library":{"lastPlayedDate":"2025-10-09T00:00:00Z"}}}]}"""))!!
    check(recent.lastPlayedMs>0)
    println("Recent history OK: placement, sort, date, deduplication, store, guest")
    val base="https://prod.cloudmatchbeta.nvidiagrid.net"
    for(mode in listOf("queue","live","paused","resuming","expired","wrong","changed","notpaused","ended")){
        val state=when(mode){"queue"->1;"live"->3;"resuming"->6;"ended"->7;else->4}
        var polls=0;var claims=0
        val client=OkHttpClient.Builder().addInterceptor{chain->
            val request=chain.request()
            check(request.method!="DELETE"&&request.method!="POST")
            val session="""{"sessionId":"s1","status":$state,"sessionControlInfo":{"ip":["seat.nvidiagrid.net"]},"sessionRequestData":{"appId":4321,"appLaunchMode":2,"enablePersistingInGameSettings":true}}"""
            val answer=when{
                request.url.encodedPath=="/v2/session"->"""{"requestStatus":{"statusCode":1},"sessions":[$session,{"sessionId":"old","status":7,"appId":4321},{"sessionId":"other","status":3,"appId":9876}]}"""
                request.method=="PUT"->{
                    claims++
                    check(request.url.host=="seat.nvidiagrid.net" && request.url.encodedPath=="/v2/session/s1")
                    val buf=Buffer();request.body!!.writeTo(buf)
                    val data=JSONObject(buf.readUtf8())
                    check(data.getInt("action")==2 && data.getString("data")=="RESUME")
                    val r=data.getJSONObject("sessionRequestData")
                    check(!r.has("userAge")&&!r.has("clientRequestMonitorSettings")&&!r.has("requestedStreamingFeatures"))
                    check(r.getInt("appId")==4321 && r.getBoolean("enablePersistingInGameSettings"))
                    check(r.getString("deviceHashId")==request.header("x-device-id"))
                    if(mode=="notpaused")"""{"requestStatus":{"statusCode":34}}""" else """{"requestStatus":{"statusCode":1}}"""
                }
                else->{
                    check(request.url.host=="seat.nvidiagrid.net")
                    polls++
                    val s=when{
                        mode=="wrong"->session.replace("4321","3333")
                        mode=="changed"->session.replace("s1","s2")
                        mode=="expired"->session.replace("\"status\":4","\"status\":7")
                        polls==1->session
                        else->"""{"sessionId":"s1","status":2,"connectionInfo":[{"usage":14,"resourcePath":"wss://rig.nvidiagrid.net/nvst/"}]}"""
                    }
                    """{"requestStatus":{"statusCode":1},"session":$s}"""
                }
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("test").body(answer.toResponseBody()).build()
        }.build()
        val cm=Cloudmatch(client){"local"}
        val matches=cm.discover(listOf(base),setOf("4321"))
        if(mode=="ended"){check(matches.isEmpty());continue}
        val result=runCatching{cm.claim(matches.single(),LaunchRequest("4321",1920,1080,60,8,false,userAge=27))}
        when(mode){
            "expired","wrong","changed"->check(result.isFailure&&claims==0)
            "queue"->check(result.getOrThrow().status==1&&claims==0)
            else->check(result.getOrThrow().ready&&polls==2 && claims==if(mode=="resuming")0 else 1)
        }
        if(mode=="live"){
            var deletes=0
            val closing=OkHttpClient.Builder().addInterceptor{chain->
                val req=chain.request()
                check(req.method=="DELETE" && req.url.host=="seat.nvidiagrid.net" && req.url.encodedPath=="/v2/session/s1")
                deletes++
                Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(204).message("No Content").body("".toResponseBody()).build()
            }.build()
            check(Cloudmatch(closing){"local"}.stop(result.getOrThrow()))
            check(deletes==1)
            check(Cloudmatch(closing){"local"}.stop(matches.single()))
            check(deletes==2)
            println("Player and details close OK: one DELETE each to the selected seat, 204")
        }
        println("$mode: polls $polls, resume requests $claims")
    }
}
