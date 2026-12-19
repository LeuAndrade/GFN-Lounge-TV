package br.tv.prisma.cloud

import android.app.*
import android.os.*
import android.graphics.*
import android.view.*
import android.view.inputmethod.InputMethodManager
import android.widget.*
import android.webkit.*
import android.util.Base64
import android.animation.ValueAnimator
import app.kumori.tv.data.*
import app.kumori.tv.stream.*
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.BarcodeFormat
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*
import okhttp3.Request
import org.json.*
import java.io.*
import java.net.*
import java.util.UUID
import kotlin.math.*

fun obj(vararg fields:Pair<String,Any?>)=JSONObject().apply{fields.forEach{put(it.first,it.second)}}
fun arr(values:Collection<*>)=JSONArray(values)
fun qr(url:String):String {
    require(url.startsWith("https://"))
    val bits=QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,560,560)
    val bmp=Bitmap.createBitmap(bits.width,bits.height,Bitmap.Config.RGB_565)
    val row=IntArray(bits.width)
    for(y in 0 until bits.height){
        for(x in row.indices) row[x]=if(bits[x,y]) Color.BLACK else Color.WHITE
        bmp.setPixels(row,0,row.size,0,y,row.size,1)
    }
    val out=ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG,100,out)
    bmp.recycle()
    return "data:image/png;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
}

class Main: Activity(){
    val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    lateinit var root:FrameLayout
    lateinit var ui:WebView
    lateinit var vault:Vault
    var auth:Nvidia.Tokens?=null
    var providers=listOf<Nvidia.Provider>()
    var provider:Nvidia.Provider?=null
    var vpc=""
    var servers:ServerDirectory?=null
    var serverTask:Job?=null
    var ending:Job?=null
    private var serversAt=0L
    private val selectionKey get()="region."+provider?.idpId.orEmpty()
    val selection get()=vault.prefs.getString(selectionKey,"").orEmpty()
    fun publishServers(dir:ServerDirectory,measuring:Boolean=false,warning:String=""){
        if(provider?.streamingUrl!=dir.base)return
        emit("servers",obj("selected" to selection,"local" to dir.local,"measuring" to measuring,"warning" to warning,
            "list" to arr(dir.regions.map{obj("name" to it.name,"ping" to it.pingMs)})))
    }
    private fun remember(dir:ServerDirectory):ServerDirectory{
        if(dir.base!=provider?.streamingUrl)return dir
        val old=servers?.takeIf{it.base==dir.base}
        val merged=dir.copy(regions=dir.regions.map{r->r.copy(pingMs=r.pingMs?:old?.regions?.find{it.url==r.url}?.pingMs)})
        servers=merged
        serversAt=SystemClock.elapsedRealtime()
        vpc=dir.vpc
        return merged
    }
    suspend fun getDirectory(force:Boolean=false):ServerDirectory{
        val p=provider?:error(tr("Escolha um provedor na tela de login.","Select a provider on the sign-in screen."))
        val cached=servers?.takeIf{it.base==p.streamingUrl}
        if(!force && cached!=null && SystemClock.elapsedRealtime()-serversAt<900000)return cached
        return remember(Nvidia.directory(p.streamingUrl,if(auth!=null)token() else null))
    }
    fun probeServers(force:Boolean){
        serverTask?.cancel()
        serverTask=job {
            try{
                val dir=getDirectory(force)
                publishServers(dir,true)
                val result=Nvidia.measured(dir)
                ensureActive()
                if(servers?.base==result.base){
                    servers=result
                    publishServers(result)
                }
            }catch(c:CancellationException){throw c}
            catch(e:Exception){
                val cached=servers
                val reason=tr("Não foi possível atualizar os servidores.","Could not refresh servers.")
                if(cached!=null)publishServers(cached,false,reason)
                else emit("servers",obj("selected" to selection,"list" to JSONArray(),"warning" to reason))
            }
        }
    }
    fun chooseServer(name:String){
        if(name.isNotEmpty() && servers?.regions?.any{it.name==name}!=true){
            message(tr("Região indisponível. Atualize a lista.","Region unavailable. Refresh the list."));return
        }
        testJob?.cancel()
        vault.prefs.edit().putString(selectionKey,name).apply()
        val d=servers
        if(d!=null)publishServers(d) else emit("servers",obj("selected" to name,"list" to JSONArray()))
    }
    var conf=JSONObject()
    val media=MediaClient()
    var login:Job?=null
    var catalog:Job?=null
    var browse:Job?=null
    var storeJob:Job?=null
    var testJob:Job?=null
    var publicGames=listOf<Game>()
    var homeGames=listOf<Game>()
    var player:Player?=null
    private var lookup:Job?=null
    private var owner=""
    private var recent=JSONArray()
    private var lastZone=""
    private var pendingGame:JSONObject?=null
    private fun loadRecent(profile:Nvidia.Profile?){
        owner=profile?.userId?.takeIf{it.isNotBlank()}?.let{provider?.idpId+"|"+it}.orEmpty()
        recent=JSONArray()
        lastZone=""
        if(owner.isNotBlank() && owner==vault.prefs.getString("historyOwner",null)){
            recent=runCatching{JSONArray(vault.prefs.getString("recent","[]"))}.getOrDefault(JSONArray())
            lastZone=vault.prefs.getString("lastZone","").orEmpty()
        }
    }
    fun recordGame(id:String,region:String){
        val item=pendingGame?:return
        if(auth==null)return
        recent=Recent.add(recent,item,id,System.currentTimeMillis())
        lastZone=region.trimEnd('/')
        if(owner.isNotBlank())vault.prefs.edit().putString("historyOwner",owner)
            .putString("recent",recent.toString()).putString("lastZone",lastZone).apply()
    }
    fun sessionBases(d:ServerDirectory):List<String>{
        val zones=d.regions.map{it.url.trimEnd('/')}
        return listOfNotNull(d.base.trimEnd('/'),lastZone.takeIf{it in zones},
            runCatching{d.target(selection).url.trimEnd('/')}.getOrNull()).distinct()
    }
    private fun checkGame(o:JSONObject){
        lookup?.cancel()
        if(auth==null)return
        val ids=o.optJSONArray("ids")?:return
        val candidates=(0 until minOf(ids.length(),60)).map{ids.optString(it)}.toSet()
        val seq=o.optInt("seq")
        lookup=scope.launch{
            val result=try{
                ending?.join()
                Cloudmatch{token()}.discover(sessionBases(getDirectory()),candidates)
            }catch(c:CancellationException){throw c}catch(_:Exception){null}
            ensureActive()
            if(player==null && auth!=null)emit("sessions",obj("seq" to seq,"ok" to (result!=null),
                "ids" to arr(result.orEmpty().map{it.appId}.distinct())))
        }
    }
    val mutex=Mutex()
    var enabled=false
    var lastLoad=0L
    val english get()=Nvidia.locale=="en_US"
    fun tr(pt:String,en:String)=if(english)en else pt
    fun js(s:String){ if(!isDestroyed)ui.evaluateJavascript(s,null) }
    fun emit(event:String,data:Any=JSONObject())=js("window.receive && receive("+JSONObject.quote(event)+","+encodeJson(data)+")")
    fun message(t:String)=emit("message",t)
    fun job(block:suspend CoroutineScope.()->Unit):Job=scope.launch {
        try{block()} catch(c:CancellationException){throw c}catch(e:Exception){
            val text=when(e){
                is RegionUnavailable->tr("O servidor escolhido não está disponível. Escolha outro.","Choose another server.")
                is ApiException-> if(e.code==401) tr("Sessão expirada. Entre novamente.","Session expired. Sign in again.") else e.message
                is IOException ->tr("Falha de conexão. Verifique a rede e tente novamente.","Connection failed. Check your network and retry.")
                else->e.message
            }?:tr("Falha no serviço.","Service error.")
            emit("error",text.take(180))
        }
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        Cloudmatch.init(this)
        vault=Vault(this)
        conf=JSONObject(vault.prefs.getString("config","{}")!!)
        Nvidia.locale=conf.optString("lang","pt_BR")
        root=FrameLayout(this)
        setContentView(root)
        ui=WebView(this)
        ui.setBackgroundColor(Color.TRANSPARENT)
        ui.settings.apply{
            javaScriptEnabled=true
            allowFileAccess=false
            allowContentAccess=false
            mediaPlaybackRequiresUserGesture=false
            mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        ui.webViewClient=media
        ui.addJavascriptInterface(Bridge(),"TV")
        root.addView(ui)
        ui.requestFocus()
        ui.loadUrl("https://prisma.invalid/index.html")
        scope.launch{while(isActive){delay(60000);if(enabled && player==null && hasWindowFocus() && System.currentTimeMillis()-lastLoad>900000) refresh()}}
    }
    override fun onWindowFocusChanged(f:Boolean){
        super.onWindowFocusChanged(f)
        if(f)window.decorView.systemUiVisibility=5894
    }
    override fun onPause(){player?.queueVideo?.visibility(false);super.onPause()}
    override fun onResume(){super.onResume();player?.queueVideo?.visibility(true);if(enabled && player==null && System.currentTimeMillis()-lastLoad>180000)refresh()}
    override fun onLowMemory(){super.onLowMemory();media.clear()}
    override fun onDestroy(){
        ageDialog?.dismiss();suppliedAge=null
        player?.close()
        scope.cancel()
        ui.removeJavascriptInterface("TV")
        root.removeAllViews()
        ui.destroy()
        super.onDestroy()
    }
    override fun onBackPressed(){ if(player?.back()!=true)js("back()") }
    override fun dispatchKeyEvent(e:KeyEvent):Boolean {
        if(e.keyCode==KeyEvent.KEYCODE_BACK){
            if(e.action==0 && e.repeatCount==0)onBackPressed()
            return true
        }
        if(player?.key(e)==true)return true
        val k=when(e.keyCode){19->"up";20->"down";21->"left";22->"right";23,66,96->"ok";97,111->"back";102->"prev";103->"next";else->null}
        if(k!=null){
            if(e.action==0 && (e.repeatCount==0 || k in listOf("left","right","up","down")))js("nav('$k')")
            return true
        }
        return super.dispatchKeyEvent(e)
    }
    var lastDir=""
    var dirTime=0L
    override fun dispatchGenericMotionEvent(e:MotionEvent):Boolean{
        if(player?.motion(e)==true)return true
        if(e.isFromSource(InputDevice.SOURCE_JOYSTICK)){
            fun axis(hat:Int,stick:Int)=e.getAxisValue(hat).takeIf{abs(it)>.45f}?:e.getAxisValue(stick)
            val x=axis(15,0);val y=axis(16,1)
            val dir=when{y<-.55f->"up";y>.55f->"down";x<-.55f->"left";x>.55f->"right";else->""}
            if(dir.isNotEmpty()&&(dir!=lastDir||e.eventTime-dirTime>230)){js("nav('$dir')");dirTime=e.eventTime}
            lastDir=dir
            return true
        }
        return super.dispatchGenericMotionEvent(e)
    }
    fun dialog(game:Boolean,initial:String=""){
        val field=EditText(this).apply{
            setSingleLine()
            inputType=if(game)0x80081 else 0x80001
            setText(initial)
            setSelection(initial.length)
            imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_DONE
        }
        val d=AlertDialog.Builder(this).setTitle(if(game)tr("Digitar no jogo • teclado US","Type in game • US keyboard") else tr("Buscar jogos","Search games")).setView(field)
            .setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(if(game)tr("Digitar","Type") else tr("Buscar","Search")){_,_->
                val s=field.text.toString().take(200)
                if(game)player?.type(s) else emit("search",s)
            }.create()
        field.setOnEditorActionListener{_,_,_->d.getButton(-1).performClick();true}
        d.show()
        field.requestFocus()
        field.postDelayed({(getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(field,InputMethodManager.SHOW_IMPLICIT)},180)
    }
    inner class Bridge{
        @JavascriptInterface fun post(raw:String){
            if(raw.length>250000)return
            scope.launch {
                val o=runCatching{JSONObject(raw)}.getOrNull()?:return@launch
                val a=o.optString("a")
                if(player!=null){player?.command(a,o);return@launch}
                when(a){
                    "boot"->{
                        emit("config",obj("settings" to conf,"motion" to ValueAnimator.areAnimatorsEnabled()))
                        login=job{
                            auth=withContext(Dispatchers.IO){vault.load()}
                            loadProviders()
                            if(auth!=null && provider!=null && provider?.idpId==vault.prefs.getString("provider","")) startCatalog() else {auth=null;signIn()}
                        }
                    }
                    "login"->{login?.cancel();enabled=false;stopCatalog();login=job{
                        if(providers.isEmpty())loadProviders()
                        provider=providers.getOrNull(o.optInt("idx",-1))?:provider
                        signIn()
                    }}
                    "guest"->{login?.cancel();auth=null;startCatalog()}
                    "logout"->{login?.cancel();stopCatalog();vault.clear();loadRecent(null);pendingGame=null;suppliedAge=null;auth=null;enabled=false;publicGames=emptyList();homeGames=emptyList();vpc="";media.clear();emit("reset");login=job{loadProviders();signIn()}}
                    "refresh"->refresh()
                    "list"->list(o)
                    "search"->dialog(false,o.optString("q"))
                    "save"->{
                        val prev=Nvidia.locale
                        conf=o.getJSONObject("settings")
                        Nvidia.locale=if(conf.optString("lang")=="en_US")"en_US" else "pt_BR"
                        vault.prefs.edit().putString("config",conf.toString()).apply()
                        if(prev!=Nvidia.locale && enabled)refresh()
                    }
                    "own"->job{
                        Nvidia.owned(token(),o.getString("id"),o.getBoolean("add"))
                        emit("owned",o)
                        refresh()
                    }
                    "stores"->stores("")
                    "link"->stores(o.optString("store"))
                    "cancelLink"->storeJob?.cancel()
                    "servers"->probeServers(o.optBoolean("force"))
                    "chooseServer"->chooseServer(o.optString("name"))
                    "test"->{testJob?.cancel();testJob=job{network()}}
                    "checkGame"->checkGame(o)
                    "play"->if(auth!=null)startGame(o)
                    "exit"->finish()
                }
            }
        }
    }
    private var suppliedAge:Int?=null
    private var ageAsked=false
    private var ageDialog:AlertDialog?=null
    private fun startGame(o:JSONObject) {
        if(player!=null || ageDialog!=null)return
        val account=auth?:return
        val fromAccount=Nvidia.ageForLaunch(account)
        fun begin(age:Int?) {
            if(isFinishing || isDestroyed || player!=null || auth==null)return
            stopCatalog()
            publicGames=emptyList();homeGames=emptyList()
            pendingGame=o.optJSONObject("game")
            val p=Player(this)
            player=p
            p.begin(o.getString("id"),o.getString("title"),o.optBoolean("owned"),age,o.optBoolean("resume"))
        }
        if(o.optBoolean("resume") || fromAccount!=null || ageAsked){begin(fromAccount?:suppliedAge);return}
        val field=EditText(this).apply {
            inputType=android.text.InputType.TYPE_CLASS_NUMBER
            filters=arrayOf(android.text.InputFilter.LengthFilter(3))
            imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_DONE or android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            isSaveEnabled=false
            importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            hint=tr("Idade em anos","Age in years")
            setSingleLine()
        }
        val box=AlertDialog.Builder(this)
            .setTitle(tr("Idade para a partida","Age for this session"))
            .setMessage(tr("A conta não informou sua idade. O GeForce NOW pode precisar dela para abrir jogos. Se quiser, informe sua idade real. Ela será enviada ao provedor e ficará só na memória até sair da conta ou fechar o app.",
                "Your account did not supply an age. GeForce NOW may need it to start games. You may enter your actual age. It is sent to your provider and kept in memory until you sign out or close the app."))
            .setView(field)
            .setPositiveButton(tr("Continuar","Continue"),null)
            .setNeutralButton(tr("Pular","Skip")){_,_->ageAsked=true;begin(null)}
            .setNegativeButton(tr("Cancelar","Cancel")){_,_->emit("stopped","")}
            .setOnCancelListener{emit("stopped","")}
            .setOnDismissListener{ageDialog=null}.create()
        ageDialog=box
        box.show()
        box.getButton(-1).setOnClickListener{
            val age=field.text.toString().trim().toIntOrNull()
            if(age==null || age !in 1..125){
                field.error=tr("Confira sua idade ou escolha Pular.","Check your age or select Skip.")
            }else{
                ageAsked=true
                suppliedAge=age
                box.dismiss()
                begin(age)
            }
        }
        field.setOnEditorActionListener{_,action,_->
            if(action==android.view.inputmethod.EditorInfo.IME_ACTION_DONE){box.getButton(-1).performClick();true}else false
        }
        field.requestFocus()
    }
    private suspend fun loadProviders(){
        providers=Nvidia.providers()
        provider=providers.firstOrNull{it.idpId==vault.prefs.getString("provider","")}?:providers.firstOrNull()
    }
    suspend fun signIn(){
        val p=provider?:error("Provedor indisponível")
        emit("providers",obj("names" to arr(providers.map{it.name}),"index" to providers.indexOf(p)))
        val device=vault.prefs.getString("device",null)?:UUID.randomUUID().toString().also{vault.prefs.edit().putString("device",it).apply()}
        val c=Nvidia.startDeviceLogin(p,device)
        val img=withContext(Dispatchers.Default){qr(c.verificationUriComplete)}
        emit("qr",obj("img" to img,"url" to c.verificationUri,"code" to c.userCode,"expiry" to c.expiresAtMs))
        var seconds=c.intervalSeconds
        while(System.currentTimeMillis()<c.expiresAtMs){
            delay(seconds*1000L)
            when(val r=Nvidia.pollDeviceLogin(c)){
                Nvidia.Poll.Pending->Unit
                Nvidia.Poll.SlowDown->seconds+=5
                Nvidia.Poll.Expired,Nvidia.Poll.Denied->break
                is Nvidia.Poll.Done->{
                    val t=runCatching{Nvidia.withClientToken(r.tokens)}.getOrDefault(r.tokens)
                    currentCoroutineContext().ensureActive()
                    auth=t
                    runCatching{vault.save(t,p.idpId)}
                    startCatalog()
                    return
                }
            }
        }
        emit("expired")
    }
    suspend fun token():String=mutex.withLock{
        var t=auth?:error(tr("Entre na conta.","Sign in."))
        if(t.staleAtMs<System.currentTimeMillis()+90000){
            t=Nvidia.renew(t,Nvidia.profileFromJwt(t.service())?.userId)
            auth=t
            runCatching{vault.save(t,provider!!.idpId)}
        }
        t.service()
    }
    fun startCatalog(){
        ageAsked=false;suppliedAge=null
        vpc=""
        servers=null
        enabled=true
        val profile=auth?.let{Nvidia.profileFromJwt(it.service())}
        loadRecent(profile)
        emit("account",obj("selected" to selection,"guest" to (auth==null),"name" to profile?.name,"plan" to profile?.tier,"provider" to provider?.name))
        refresh()
    }
    fun stopCatalog(){lookup?.cancel();serverTask?.cancel();catalog?.cancel();browse?.cancel();storeJob?.cancel();testJob?.cancel()}
    fun game(g:Game)=obj("id" to g.id,"played" to g.lastPlayedMs,
        "lastStore" to g.variants.maxByOrNull{it.lastPlayedMs}?.takeIf{it.lastPlayedMs>0}?.id,"title" to g.title,"hero" to (g.hero?:g.banner?:g.boxArt),"cover" to (g.banner?:g.hero?:g.boxArt),
        "logo" to g.logo,"desc" to g.description,"genres" to arr(g.genres),"pub" to g.publisher,
        "variants" to arr(g.variants.map{obj("id" to it.id,"label" to Stores.label(it,g.publisher),"owned" to it.owned,"selected" to it.selected)}))
    fun refresh(){
        if(!enabled || player!=null)return
        catalog?.cancel()
        lastLoad=System.currentTimeMillis()
        catalog=job{
            val lib:List<Game>
            var rows=listOf<Nvidia.Shelf>()
            var hero=listOf<Game>()
            var played=listOf<Game>()
            if(auth==null){
                publicGames=Nvidia.publicList()
                lib=emptyList()
                hero=publicGames.filter{it.hero!=null}.sortedByDescending{it.variants.size}.take(6)
                rows=publicGames.flatMap{it.genres}.groupingBy{it}.eachCount().entries.sortedByDescending{it.value}.map{e->
                    Nvidia.Shelf(e.key,e.key,publicGames.filter{e.key in it.genres}.sortedBy{it.coverMissing()}.take(18))
                }
            }else{
                val t=try{token()}catch(e:ApiException){
                    if(e.code==401||e.code==400){
                        enabled=false;auth=null;suppliedAge=null;vault.clear();emit("reset")
                        login=job{signIn()};return@job
                    }
                    throw e
                }
                val directory=remember(Nvidia.directory(provider!!.streamingUrl,t))
                publishServers(directory)
                if(selection.isBlank() && directory.regions.size>1 && directory.regions.none{it.pingMs!=null} && serverTask?.isActive!=true)probeServers(false)
                val panels=async{runCatching{Nvidia.panels(t,vpc,"MARQUEE","MAIN")}.getOrNull()}
                val labels=async{runCatching{Stores.update(Nvidia.storeLabels(t))}}
                val history=async{runCatching{Nvidia.recent(t,vpc)}.getOrDefault(emptyList())}
                val library=async{runCatching{Nvidia.library(t,vpc)}}
                val p=panels.await()
                labels.await()
                played=history.await()
                val libResult=library.await()
                if(libResult.isFailure)message(tr("Biblioteca indisponível. Atualize para tentar novamente.","Library unavailable. Refresh to retry."))
                lib=libResult.getOrDefault(emptyList())
                rows=p?.get("MAIN").orEmpty().filter{it.title.isNotBlank() && it.games.isNotEmpty()}
                hero=p?.get("MARQUEE").orEmpty().flatMap{it.games}.distinctBy{it.id}.take(8)
                if(rows.isEmpty())rows=listOf(Nvidia.Shelf("catalog",tr("Catálogo","Catalog"),Nvidia.browse(t,vpc,"","",false).first))
                if(hero.isEmpty())hero=rows.flatMap{it.games}.filter{it.hero!=null}.take(6)
            }
            homeGames=(hero+lib+rows.flatMap{it.games}).distinctBy{it.id}
            val saved=recent
            val signedIn=auth!=null
            val j=withContext(Dispatchers.Default){
                val shelves=arr(rows.map{obj("title" to it.title,"games" to arr(it.games.take(40).map{g->game(g)}))})
                val ordered=if(signedIn)Recent.insert(shelves,(played+homeGames+lib).map{game(it)},saved,
                    tr("Volte a jogar","Jump back in")) else shelves
                obj("hero" to arr(hero.map{game(it)}),"lib" to arr(lib.map{game(it)}),"rows" to ordered,
                    "genres" to arr((if(auth==null)publicGames else homeGames).flatMap{it.genres}.distinct().sorted()))
            }
            emit("home",j)
        }
    }
    fun Game.coverMissing()=if(banner==null)1 else 0
    fun list(o:JSONObject){
        browse?.cancel()
        browse=job{
            val q=o.optString("q").trim()
            val genre=o.optString("genre")
            val desc=o.optBoolean("desc")
            var cursor=o.optString("cursor")
            val found=mutableListOf<Game>()
            if(auth==null){
                val all=publicGames.filter{it.title.contains(q,true)&&(genre.isBlank()||genre in it.genres)}.sortedBy{it.title.lowercase()}
                val start=cursor.toIntOrNull()?:0
                found.addAll((if(desc)all.reversed() else all).drop(start).take(50))
                cursor=if(start+50<all.size)(start+50).toString() else ""
            }else{
                val t=token()
                if(vpc.isBlank())vpc=Nvidia.vpcId(provider!!.streamingUrl,t)
                var n=0
                do{
                    val (items,next)=Nvidia.browse(t,vpc,q,cursor,desc)
                    found.addAll(items.filter{genre.isEmpty()||genre in it.genres})
                    cursor=if(next==cursor)"" else next
                }while(cursor.isNotEmpty() && found.size<18 && ++n<8)
            }
            emit("list",obj("seq" to o.optInt("seq"),"games" to arr(found.map{game(it)}),"cursor" to cursor))
        }
    }
    fun stores(code:String){
        storeJob?.cancel()
        storeJob=job{
            val t=token()
            if(code.isEmpty()){emit("stores",Nvidia.connectors(t));return@job}
            val link=Nvidia.storeLogin(t,code)
            emit("link",withContext(Dispatchers.Default){qr(link)})
            repeat(50){
                delay(6000)
                val a=Nvidia.connectors(t)
                if((0 until a.length()).any{a.getJSONObject(it).run{getString("store")==code&&getBoolean("linked")}}){
                    emit("stores",a);refresh();return@job
                }
            }
            emit("stores",Nvidia.connectors(t))
        }
    }
    suspend fun network(){
        val url=if(provider==null)"https://pcs.geforcenow.com" else getDirectory().target(selection).url
        measureNetwork(URI(url).host)
    }
    suspend fun measureNetwork(host:String)=withContext(Dispatchers.IO){
        val addr=InetAddress.getByName(host)
        val times=mutableListOf<Double>()
        repeat(6){
            ensureActive()
            Socket().use{
                val start=System.nanoTime()
                it.connect(InetSocketAddress(addr,443),3500)
                times.add((System.nanoTime()-start)/1e6)
            }
            delay(80)
        }
        val speed=runCatching{
            Nvidia.http.newCall(Request.Builder().url("https://speed.cloudflare.com/__down?bytes=10000000").build()).execute().use{
                check(it.isSuccessful)
                val start=System.nanoTime()
                val stream=it.body!!.byteStream()
                val buf=ByteArray(65536)
                var count=0
                while(count<10000000){ensureActive();val n=stream.read(buf);if(n<0)break;count+=n}
                check(count>1000000)
                count*8000.0/(System.nanoTime()-start)
            }
        }.getOrNull()
        withContext(Dispatchers.Main){emit("network",obj("host" to host,"ping" to times.average(),"jitter" to times.zipWithNext{a,b->abs(a-b)}.average(),"speed" to speed))}
    }
}
fun encodeJson(v:Any)=if(v is String)JSONObject.quote(v) else v.toString()

