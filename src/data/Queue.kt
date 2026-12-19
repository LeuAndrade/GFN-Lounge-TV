package app.kumori.tv.data

import org.json.JSONObject
import org.json.JSONArray
import java.net.URI
import java.net.InetAddress
import kotlin.math.ceil

data class QueueAd(val id:String,val sources:List<String>)
data class AdEvent(val id:String,val action:Int,val watched:Int,val paused:Long=0,
                   val timestamp:Long=System.currentTimeMillis()/1000) {
    fun body():JSONObject {
        require(action in 1..5 && id.isNotBlank())
        val update=JSONObject().put("adId",id).put("adAction",action).put("clientTimestamp",timestamp)
            .put("watchedTimeInMs",watched.coerceAtLeast(0)).put("pausedTimeInMs",paused.coerceAtLeast(0))
        if(action==5)update.put("cancelReason","error")
        return JSONObject().put("action",6).put("adUpdates",JSONArray().put(update))
    }
}

internal object QueueData {
    private fun sources(s:JSONObject)=listOfNotNull(s.optJSONObject("seatSetupInfo"),s,
        s.optJSONObject("sessionProgress"),s.optJSONObject("progressInfo"))
    fun position(s:JSONObject)=sources(s).firstNotNullOfOrNull{it.optInt("queuePosition",-1).takeIf{n->n>0}}
    fun estimate(s:JSONObject):Int? {
        for(source in sources(s)){
            for(key in listOf("estimatedWaitTimeInSeconds","estimatedWaitTimeSeconds","estimatedQueueTimeInSeconds","estimatedTimeRemainingInSeconds")){
                source.optInt(key,-1).takeIf{it in 1..86400}?.let{return it}
            }
            source.optLong("estimatedWaitTimeInMs",-1).takeIf{it in 1..86400000}?.let{return ((it+999)/1000).toInt()}
        }
        return null
    }
    fun paused(s:JSONObject):Boolean {
        val o=s.optJSONObject("opportunity")?:return false
        return o.optBoolean("queuePaused",o.str("state").equals("graceperiodstart",true))
    }
    fun needsAd(s:JSONObject):Boolean = sources(s).any{it.optBoolean("sessionAdsRequired")||it.optBoolean("isAdsRequired")} ||
        (s.optJSONArray("sessionAds")?.length()?:0)>0

    private fun publicHost(host:String):Boolean {
        if(host.contains(':') || host.all{it.isDigit()||it=='.'}){
            if(host.contains('%') || (':' !in host && host.count{it=='.'}!=3))return false
            val a=runCatching{InetAddress.getByName(host)}.getOrNull()?:return false
            val b=a.address
            val x=b[0].toInt() and 255
            val y=b[1].toInt() and 255
            if(b.size==4 && (x==0 || x>=224 || (x==100 && y in 64..127) || (x==198 && y in 18..19)))return false
            if(b.size==16 && (x and 224)!=32)return false
            return !(a.isAnyLocalAddress||a.isLoopbackAddress||a.isSiteLocalAddress||a.isLinkLocalAddress||a.isMulticastAddress)
        }
        return host.contains('.') && !host.endsWith(".local") && !host.endsWith(".localhost")
    }
    // Resolve control separately from WebRTC signaling. Never forward credentials to media URLs.
    fun control(s:JSONObject,fallback:String):String {
        val info=s.optJSONObject("sessionControlInfo")?:return fallback
        if(!info.isNull("port") && info.optInt("port")!=443)return fallback
        val field=info.opt("ip")
        val names=if(field is JSONArray)(0 until field.length()).map{field.optString(it)} else listOf(info.str("ip"))
        for(raw in names){
            val name=raw.trim()
            if(name.isBlank())continue
            val url=when{"://" in name->name; name.count{it==':'}>1 && !name.startsWith("[")->"https://[$name]";else->"https://$name"}
            val uri=runCatching{URI(url)}.getOrNull()?:continue
            val host=uri.host?.lowercase()?:continue
            if(uri.scheme!="https"||uri.port !in listOf(-1,443)||uri.rawUserInfo!=null||uri.path !in listOf("","/")||
               uri.query!=null || uri.fragment!=null || !publicHost(host))continue
            if(host.endsWith(".nvidiagrid.net")||host.endsWith(".geforcenow.com")||host.endsWith(".nvidia.com")||
                host.all{it.isDigit()||it=='.'}||':' in host)return "https://$host"
        }
        return fallback
    }
    fun ads(s:JSONObject):List<QueueAd>{
        val ads=s.optJSONArray("sessionAds")?:return emptyList()
        return (0 until ads.length()).mapNotNull{idx->
            val ad=ads.optJSONObject(idx)?:return@mapNotNull null
            val id=ad.str("adId").takeIf{it.isNotBlank()&&it.length<=512}?:return@mapNotNull null
            val files=ad.optJSONArray("adMediaFiles")?:JSONArray()
            val urls=mutableListOf<String>()
            for(i in 0..files.length()){
                val f=if(i==files.length())ad else files.optJSONObject(i)?:continue
                for(key in listOf("mediaFileUrl","url","adUrl","mediaUrl","fileUrl","videoUrl")){
                    val raw=f.str(key).trim()
                    val url=if(raw.startsWith("http://"))"https://"+raw.removePrefix("http://") else raw
                    if(!url.startsWith("https://")||url.length>8192)continue
                    val u=runCatching{URI(url)}.getOrNull()?:continue
                    if(u.rawUserInfo!=null || u.port !in listOf(-1,443) || !publicHost(u.host?.lowercase()?:continue))continue
                    if(u.path.lowercase().substringAfterLast('.') in listOf("js","xml","swf","jpg","png","html"))continue
                    urls.add(url)
                }
            }
            QueueAd(id,urls.distinct().sortedByDescending{it.substringBefore('?').endsWith(".mp4",true)}.take(5))
        }
    }
}

// Monotonic elapsed seconds. Estimate only from movement within this uninterrupted wait.
class QueueClock {
    private val readings=mutableListOf<Pair<Long,Int>>()
    private var lastMove=0L
    fun estimate(now:Long,position:Int?,providerSeconds:Int?,paused:Boolean):Int? {
        if(paused || position==null || position<1){
            readings.clear()
            return if(paused)null else providerSeconds
        }
        if(readings.isNotEmpty() && (now<readings.last().first || position>readings.last().second || now-lastMove>90))readings.clear()
        if(readings.lastOrNull()?.second!=position){
            lastMove=now
            readings.add(now to position)
        }
        while(readings.size>2 && now-readings[1].first>180)readings.removeAt(0)
        if(providerSeconds!=null)return providerSeconds
        val (start,first)=readings.first()
        if(readings.size<3 || now-start<10 || first<=position || now-lastMove>60)return null
        return ceil(position.toDouble()*(now-start)/(first-position)).toInt().takeIf{it in 1..86400}
    }
}
