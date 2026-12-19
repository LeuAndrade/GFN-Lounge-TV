package br.tv.prisma.cloud

import android.webkit.*
import android.util.LruCache
import app.kumori.tv.data.Nvidia
import okhttp3.Request
import java.io.*
import java.util.concurrent.Semaphore

class MediaClient:WebViewClient(){
    private val cache=object:LruCache<String,ByteArray>((Runtime.getRuntime().maxMemory()/14).toInt().coerceIn(2000000,12000000)){
        override fun sizeOf(key:String,value:ByteArray)=value.size
    }
    private val slots=Semaphore(4)
    @Volatile var paused=false
    fun clear(){cache.evictAll()}
    override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest)=true
    override fun shouldInterceptRequest(view:WebView,r:WebResourceRequest):WebResourceResponse{
        val u=r.url
        val host=u.host.orEmpty()
        val path=u.path.orEmpty().removePrefix("/")
        val empty=WebResourceResponse("text/plain","utf-8",ByteArrayInputStream(byteArrayOf()))
        if(u.scheme!="https")return empty
        return try{
            if(host=="prisma.invalid" && path in setOf("index.html","tv.css","tv.js","rtc.js","servers.js","inter_medium.ttf","interdisplay_bold.ttf")){
                val mime=when(path.substringAfterLast('.')){"html"->"text/html";"js"->"application/javascript";"css"->"text/css";else->"font/ttf"}
                WebResourceResponse(mime,if(mime.startsWith("font"))null else "utf-8",view.context.assets.open(path))
            }else if(!paused && listOf(".nvidiagrid.net",".nvidia.com",".geforcenow.com",".steamstatic.com",".geforce.com",".gfn.nvidia.com").any{host.endsWith(it)}){
                val url=u.toString()
                slots.acquire()
                try{
                    if(paused)return empty
                    val bytes=cache.get(url)?:Nvidia.http.newCall(Request.Builder().url(url).build()).execute().use{res->
                        if(!res.isSuccessful)return empty
                        val s=res.body!!.byteStream()
                        val out=ByteArrayOutputStream()
                        val b=ByteArray(16384)
                        while(!paused && out.size()<5500000){
                            val n=s.read(b);if(n<0)break
                            out.write(b,0,n)
                        }
                        if(paused||out.size()>=5500000)return empty
                        out.toByteArray().also{if(it.size<1600000)cache.put(url,it)}
                    }
                    val type=when(bytes.firstOrNull()?.toInt()){ -119->"image/png";82->"image/webp";else->"image/jpeg" }
                    WebResourceResponse(type,null,ByteArrayInputStream(bytes))
                }finally{slots.release()}
            }else empty
        }catch(e:Exception){empty}
    }
}
