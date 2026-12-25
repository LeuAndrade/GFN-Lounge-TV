import app.kumori.tv.data.*
import kotlinx.coroutines.*
import org.json.JSONObject
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.File
import java.io.IOException

fun main(args:Array<String>)=runBlocking {
    val a=ServerDirectory.parse("https://prod.aby.geforcenow.nvidiagrid.net/",JSONObject(File(args[0]).readText()))
    val n=ServerDirectory.parse("https://prod.cloudmatchbeta.nvidiagrid.net/",JSONObject(File(args[1]).readText()))
    println("ABYA: "+a.regions.map{it.name}+" NVIDIA: "+n.regions.size)
    val south=a.regions.first()
    val r=LaunchRequest("12345",2560,1440,120,8,true,"pt_BR",title="Teste")
    val p=SessionStart.attempts(a,south.name,r)
    check(p.first().request.route==app.kumori.tv.data.Route.DESKTOP)
    check(p.all{it.server==south}&&p.last().request.height==720)
    check(runCatching{a.target("invalid")}.exceptionOrNull() is RegionUnavailable)
    val measured=n.copy(regions=n.regions.map{it.copy(pingMs=13)})
    check(SessionStart.attempts(measured,"",r).map{it.server.url}.distinct().size>1)
    val attempts=mutableListOf<JSONObject>()
    val client=OkHttpClient.Builder().addInterceptor{chain->
        val req=chain.request()
        if(req.url.encodedPath=="/v2/nettestsession")return@addInterceptor Response.Builder().request(req)
            .protocol(Protocol.HTTP_1_1).code(404).message("No preflight").body("{}".toResponseBody()).build()
        check(req.method=="POST"&&req.url.toString().startsWith(south.url+"v2/session?"))
        val buf=Buffer()
        req.body!!.writeTo(buf)
        val b=JSONObject(buf.readUtf8()).getJSONObject("sessionRequestData")
        check(!b.has("userAge") && b.isNull("networkTestSessionId"))
        attempts.add(b)
        check(b.getInt("remoteControllersBitmap")==1)
        val ok=attempts.size==2
        val text=if(ok)"""{"requestStatus":{"statusCode":1},"session":{"status":1,"sessionId":"unit-test","seatSetupInfo":{"queuePosition":27}}}"""
                 else """{"requestStatus":{"statusCode":4,"statusDescription":"INTERNAL_ERROR_STATUS 8A8C0000","unifiedErrorCode":0}}"""
        Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(if(ok)200 else 400)
            .message("test").body(text.toResponseBody()).build()
    }.build()
    val cm=Cloudmatch(client){"test"}
    val accepted=SessionStart.allocate(p,{_,_->},{cm.create(it.server.url,it.request)},{})
    check(attempts.size==2 && accepted.session.queuePosition==27 && accepted.attempt.request.height==1080)
    suspend fun failures(ex:Throwable,expected:Int){
        var count=0
        val err=runCatching{SessionStart.allocate(p,{_,_->},{count++;throw ex},{})}.exceptionOrNull()
        check(err===ex&&count==expected)
    }
    failures(SessionException("4",4,400),p.size)
    failures(SessionException("duplicate",4,400,sessionIssued=true),1)
    failures(SessionException("auth",4,403),1)
    failures(SessionException("rate",4,429),1)
    failures(IOException("timeout"),1)
    failures(CancellationException("back"),1)
    val florida=n.regions.firstOrNull{it.name=="Florida (USA)"} ?: n.regions.first()
    for(profile in listOf(true,false)){
        val fake=OkHttpClient.Builder().addInterceptor{chain->
            val req=chain.request()
            val session=req.url.encodedPath=="/v2/session"
            if(session){
                check(req.header("nv-device-make")==if(profile)"SAMSUNG" else "LG")
                val raw=Buffer()
                req.body!!.writeTo(raw)
                check(!JSONObject(raw.readUtf8()).getJSONObject("sessionRequestData").has("userAge"))
            }
            val answer=JSONObject("""{"session":{"status":1,"sessionId":"test-4k","sessionRequestData":{"clientRequestMonitorSettings":[{"widthInPixels":3840,"heightInPixels":2160,"framesPerSecond":120}]}}}""")
            if(profile)answer.getJSONObject("session").put("monitorSettings",org.json.JSONArray("""[{"widthInPixels":3840,"heightInPixels":2160,"framesPerSecond":60}]"""))
            Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(if(session)200 else 404)
                .message("test").body(answer.toString().toResponseBody()).build()
        }.build()
        val seat=Cloudmatch(fake){"test"}.create(florida.url,r.copy(route=app.kumori.tv.data.Route.TV,width=3840,height=2160,samsung4k=profile))
        if(profile)check(seat.height==2160 && seat.fps==60) else check(seat.height==null && seat.fps==null)
    }
    println("4K profiles OK, request excluded from grant, no userAge")
    fun login(payload:String):Nvidia.Tokens {
        val token="test."+java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray())+".test"
        return Nvidia.Tokens(token,null,null,Long.MAX_VALUE)
    }
    for(age in listOf(15,18,27)){
        check(Nvidia.ageForLaunch(login("""{"age":$age}"""))==age)
    }
    for(payload in listOf("{}","""{"age":"18+"}""","""{"age":0}""","""{"age":126}""","""{"age":25,"exp":1}"""))
        check(Nvidia.ageForLaunch(login(payload))==null)
    val account=Nvidia.ageForLaunch(login("""{"user_age":"27"}"""))
    val game=r.copy(width=1920,height=1080,fps=60,userAge=account)
    val plan=SessionStart.attempts(n,florida.name,game)
    val failed="""{"requestStatus":{"statusCode":4,"statusDescription":"INTERNAL_ERROR_STATUS 8A8C0000","unifiedErrorCode":0},"session":{"sessionId":"ref-error","errorCode":1,"status":0}}"""
    val queued="""{"requestStatus":{"statusCode":1},"session":{"sessionId":"ref-error","status":1,"sessionRequestData":{"appId":12345},"seatSetupInfo":{"queuePosition":42}}}"""
    val success="""{"requestStatus":{"statusCode":1},"session":{"sessionId":"fresh","status":1,"queuePosition":31}}"""
    val empty="""{"requestStatus":{"statusCode":1},"sessions":[]}"""
    val busy="""{"requestStatus":{"statusCode":1},"sessions":[{"sessionId":"unrelated","status":2}]}"""
    for(scenario in listOf("recovered","absent","busy","mismatch","network","auth","invalid","again","permanent","cancel","unknown","queued","listRecovery")){
        var starts=0;var lookups=0;var lists=0;var probes=0
        val mock=OkHttpClient.Builder().addInterceptor{chain->
            val req=chain.request()
            check(req.url.toString().startsWith(florida.url) && req.header("Authorization")=="GFNJWT test")
            val buf=Buffer();req.body?.writeTo(buf)
            val (code,body)=when(req.method+" "+req.url.encodedPath){
                "POST /v2/nettestsession"->{
                    val profile=JSONObject(buf.readUtf8()).getJSONObject("netTestRequestData").getJSONObject("netTestProfile")
                    check(profile.getInt("heightInPixels")==if(probes<2)1080 else 720)
                    probes++
                    200 to """{"requestStatus":{"statusCode":1},"netTestSession":{"sessionId":"probe-$probes"}}"""
                }
                "POST /v2/session"->{
                    starts++
                    val data=JSONObject(buf.readUtf8()).getJSONObject("sessionRequestData")
                    check(data.getInt("userAge")==27 && data.get("appId")==12345)
                    check(data.getString("networkTestSessionId")=="probe-$starts")
                    if(starts>1 && scenario!="permanent")200 to success
                    else 500 to if(scenario=="invalid")failed.replace("ref-error","../other") else failed
                }
                "GET /v2/session/ref-error"->{
                    lookups++
                    when(scenario){
                        "queued"->200 to JSONObject(queued).apply{getJSONObject("session").put("status","queued")}.toString()
                        "recovered"->200 to queued
                        "network"->throw IOException("timeout")
                        "auth"->403 to "{}"
                        "mismatch"->200 to queued.replace("12345","45678")
                        "again"->500 to failed
                        else->404 to "{}"
                    }
                }
                "GET /v2/session"->{
                    lists++
                    200 to when(scenario){"listRecovery"->"""{"requestStatus":{"statusCode":1},"sessions":[{"sessionId":"ref-error","status":0,"queuePosition":42,"sessionRequestData":{"appId":12345}}]}""";"busy"->busy;"unknown"->"{}";else->empty}
                }
                else->error("Unexpected HTTP operation")
            }
            Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(code).message("test").body(body.toResponseBody()).build()
        }.build()
        val service=Cloudmatch(mock){"test"}
        val result=runCatching{SessionStart.allocate(plan,{_,_->},{a->
            service.create(a.server.url,a.request,wait={if(scenario=="cancel")throw CancellationException()})
        },{})}
        val error=result.exceptionOrNull() as? SessionException
        when(scenario){
            "recovered","queued","listRecovery"->check(result.getOrThrow().session.queuePosition==42&&result.getOrThrow().session.status==1&&starts==1)
            "absent","again","invalid"->check(result.getOrThrow().session.queuePosition==31&&starts==2&&lists>0)
            "busy"->check(error?.verification=="busy"&&starts==1)
            "mismatch"->check(error?.verification=="mismatch"&&starts==1)
            "network","unknown"->check(error?.verification=="unknown"&&starts==1)
            "auth"->check(error?.http==403&&starts==1)
            "permanent"->check(error?.reference=="8A8C0000"&&error.sessionError==1&&error.http==500&&starts==plan.size)
            "cancel"->check(result.exceptionOrNull() is CancellationException && starts==1 && lookups==0)
        }
        if(scenario=="invalid")check(lookups==0)
        println("$scenario: $starts starts, $lookups lookups, $lists lists")
    }
    println("OK: manual, automatic, status 4 recovery and retry exclusions")
}
