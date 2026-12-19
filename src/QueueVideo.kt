package br.tv.prisma.cloud

import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.VideoView
import app.kumori.tv.data.*
import kotlinx.coroutines.channels.Channel

/** A visible, in-app player for the provider's queue videos. No artificial completion events. */
class QueueVideo(private val a:Main) {
    val events=Channel<AdEvent>(Channel.UNLIMITED)
    private val finished=mutableSetOf<String>()
    private var view:VideoView?=null
    private var current:QueueAd?=null
    private var started=false
    private var foreground=true
    private var pausedAt=0L
    private var pausedMs=0L
    private var loadingSince=0L
    private var lastPosition=0
    var failed=false
        private set
    val showing get()=view!=null
    fun sync(s:CloudSession) {
        if(current!=null){
            val v=view?:return
            if(foreground){
                val pos=v.currentPosition
                if(v.isPlaying && pos>lastPosition){
                    // Some Android TV implementations omit VIDEO_RENDERING_START.
                    if(!started){started=true;events.trySend(AdEvent(current!!.id,1,pos))}
                    lastPosition=pos
                    loadingSince=SystemClock.elapsedRealtime()
                }else if(SystemClock.elapsedRealtime()-loadingSince>20000L)fail()
            }
            return
        }
        val next=s.ads.firstOrNull{it.id !in finished}?:return
        current=next
        pausedMs=0;pausedAt=0;started=false
        play(next,0)
    }
    private fun play(ad:QueueAd,index:Int){
        remove()
        val url=ad.sources.getOrNull(index)?:return fail()
        loadingSince=SystemClock.elapsedRealtime()
        lastPosition=0
        val width=a.root.width*42/100
        val params=FrameLayout.LayoutParams(width,width*9/16,Gravity.END or Gravity.CENTER_VERTICAL)
        params.rightMargin=a.root.width/25
        val v=VideoView(a)
        view=v
        v.isFocusable=false
        v.isFocusableInTouchMode=false
        v.setZOrderMediaOverlay(true)
        a.root.addView(v,params)
        v.setOnPreparedListener{if(v===view && foreground)v.start()}
        v.setOnInfoListener{_,what,_->
            if(what==MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && v===view && !started && foreground){
                started=true
                events.trySend(AdEvent(ad.id,1,0))
            }
            false
        }
        v.setOnCompletionListener{mp->
            if(v===view){
                val watched=maxOf(lastPosition,runCatching{mp.currentPosition}.getOrDefault(0))
                if(started && watched>0 && foreground){
                    events.trySend(AdEvent(ad.id,4,watched,pausedMs))
                    finished.add(ad.id)
                    current=null
                    remove()
                }else fail()
            }
        }
        v.setOnErrorListener{_,_,_->
            a.root.post{if(v===view){if(started)fail() else play(ad,index+1)}}
            true
        }
        v.setVideoURI(Uri.parse(url))
    }
    private fun fail(){
        current?.let{events.trySend(AdEvent(it.id,5,view?.currentPosition?:0,pausedMs))}
        failed=true
        current=null
        remove()
    }
    fun visibility(visible:Boolean){
        if(visible==foreground)return
        foreground=visible
        val v=view?:return
        val ad=current?:return
        val now=SystemClock.elapsedRealtime()
        if(!visible){
            v.pause()
            pausedAt=now
            if(started)events.trySend(AdEvent(ad.id,2,v.currentPosition,pausedMs))
        }else{
            loadingSince=now
            if(pausedAt>0)pausedMs+=now-pausedAt
            pausedAt=0
            v.start()
            if(started)events.trySend(AdEvent(ad.id,3,v.currentPosition,pausedMs))
        }
    }
    private fun remove(){
        val v=view?:return
        view=null
        v.stopPlayback()
        a.root.removeView(v)
    }
    fun release(){current=null;remove();events.close()}
}
