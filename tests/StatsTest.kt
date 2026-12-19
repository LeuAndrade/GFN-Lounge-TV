import app.kumori.tv.stream.StatsReader
import org.webrtc.RTCStats
import org.webrtc.RTCStatsReport
import kotlin.math.abs

private fun report(i:Int, time:Double?):RTCStatsReport {
    val c=RTCStats::class.java.declaredConstructors.first{it.parameterCount==4}.apply{isAccessible=true}
    val fields=mutableMapOf<String,Any>("kind" to "video","framesDecoded" to i*60, "framesReceived" to i*60,
        "bytesReceived" to i*1000000,"jitterBufferDelay" to i*0.18,"jitterBufferEmittedCount" to 60*i,
        "jitter" to 0.002,"packetsReceived" to i*99,"packetsLost" to i)
    if (time!=null) fields["totalDecodeTime"]=time
    val stat=c.newInstance(i*1000000L,"inbound-rtp","video",fields) as RTCStats
    val rc=RTCStatsReport::class.java.declaredConstructors.first{it.parameterCount==2}.apply{isAccessible=true}
    return rc.newInstance(i*1000000L,mapOf("video" to stat)) as RTCStatsReport
}
fun main(){
    val reader=StatsReader()
    reader.read(report(1,0.10))
    val data=reader.read(report(2,0.34))
    check(abs(data.decodeMs!!-4.0)<0.00001)
    check(abs(data.jitterBufferMs!!-3.0)<0.00001)
    check(data.fps==60.0 && data.receivedFps==60.0 && data.bitrateMbps==8.0)
    check(data.jitterMs==2.0 && data.packetLossPct==1.0)
    check(reader.read(report(3,0.01)).decodeMs==null)
    check(reader.read(report(4,null)).decodeMs==null)
    println("Native stats OK: 4 ms decode, 3 ms buffer, 2 ms jitter, 1% loss, 60 FPS, 8 Mbps, missing values and reset")
}
