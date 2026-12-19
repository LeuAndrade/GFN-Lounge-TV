package app.kumori.tv.data
import java.net.URI
import org.json.JSONObject
import kotlinx.coroutines.*

class RegionUnavailable:Exception()
data class ServerDirectory(val base:String,val vpc:String,val local:String,val regions:List<Nvidia.Region>){
    fun target(name:String):Nvidia.Region {
        if(name.isNotEmpty())return regions.find{it.name==name}?:throw RegionUnavailable()
        return regions.find{it.name==local}?:regions.singleOrNull()?:Nvidia.Region("",base)
    }
    companion object {
        fun parse(base:String,j:JSONObject):ServerDirectory {
            val status=j.getJSONObject("requestStatus")
            val id=status.str("serverId").trim()
            if(status.optInt("statusCode")!=1||id.isBlank()||id=="GFN-PC")throw ApiException("GeForce NOW • serverInfo")
            val meta=j.optJSONArray("metaData")
            val rows=(0 until (meta?.length()?:0)).mapNotNull{meta?.optJSONObject(it)}
            fun field(k:String)=rows.find{it.str("key")==k}?.str("value")?.trim().orEmpty()
            val names=field("gfn-regions").split(',').map{it.trim()}.filter{it.isNotEmpty()}
            val suffix=URI(base).host.lowercase().substringAfter('.')
            val regions=rows.mapNotNull{row->
                val name=row.str("key").trim()
                if(name.isBlank()||name.startsWith("gfn-")||name=="local-region"||(names.isNotEmpty()&&name !in names))return@mapNotNull null
                val u=runCatching{URI(row.str("value").trim())}.getOrNull()?:return@mapNotNull null
                val host=u.host?.lowercase()?:return@mapNotNull null
                if(u.scheme!="https"||!host.endsWith(".$suffix")||u.userInfo!=null||u.port !in listOf(-1,443)||u.path !in listOf("","/")||u.query!=null||u.fragment!=null)return@mapNotNull null
                Nvidia.Region(name,"https://$host/")
            }.distinctBy{it.name}.distinctBy{it.url}
            return ServerDirectory(base,id,field("local-region"),regions)
        }
    }
}

data class Attempt(val server:Nvidia.Region,val request:LaunchRequest)
data class Allocation(val attempt:Attempt,val session:CloudSession)
object SessionStart {
    fun attempts(directory:ServerDirectory,selection:String,r:LaunchRequest):List<Attempt> {
        val primary=directory.target(selection)
        val partner=URI(primary.url).host.endsWith(".geforcenow.nvidiagrid.net")
        val plan=mutableListOf(Attempt(primary,if(partner)r.copy(route=Route.DESKTOP) else r))
        val h=minOf(1080,r.height)
        val standard=r.copy(width=h*16/9,height=h,fps=minOf(60,r.fps),bitDepth=8,lowLatencyMode=false,route=Route.WEB,compact=true)
        plan+=Attempt(primary,standard)
        if(selection.isBlank()){
            val near=directory.regions.filter{it.url!=primary.url && (it.pingMs?:999)<=100}.minByOrNull{it.pingMs!!}
            if(near!=null)plan+=Attempt(near,standard)
        }
        if(h>720)plan+=Attempt(primary,standard.copy(width=1280,height=720))
        return plan.distinct()
    }
    suspend fun allocate(plan:List<Attempt>,progress:(Int,Attempt)->Unit,create:suspend (Attempt)->CloudSession,
                         wait:suspend (Long)->Unit={delay(it)}):Allocation {
        for((i,attempt) in plan.withIndex()){
            currentCoroutineContext().ensureActive()
            progress(i,attempt)
            try{return Allocation(attempt,create(attempt))}
            catch(e:SessionException){
                if(e.statusCode!=4||e.account||e.http==429||e.sessionIssued||i==plan.lastIndex)throw e
                wait(1200L shl i)
            }
        }
        error("GeForce NOW")
    }
}
