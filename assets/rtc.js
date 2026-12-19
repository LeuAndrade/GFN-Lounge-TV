'use strict';
let peer,channel,pending=[],started=false,monitor,previous,webStats=false,partial;
function rtcPacket(b) {
 if(channel && channel.readyState==='open')channel.send(Uint8Array.from(atob(b),c=>c.charCodeAt(0)));
}
function closeWeb(){
 clearInterval(monitor);
 if(peer){peer.onconnectionstatechange=null;peer.close()}
 peer=channel=partial=previous=null;pending=[];started=false;
 const v=document.querySelector('video');if(v){v.pause();v.srcObject=null;v.remove()}
}
function webSample(r){
 let v,a,pair,transport
 r.forEach(x=>{
   if(x.type==='inbound-rtp'){
     if((x.kind||x.mediaType)==='video' && (!v||x.bytesReceived>v.bytesReceived))v=x
     if((x.kind||x.mediaType)==='audio')a=x
   }
   if(x.type==='transport'&&x.selectedCandidatePairId)transport=x
   if(x.type==='candidate-pair'&&x.state==='succeeded'&&x.nominated)pair=x
 })
 if(!v)return
 pair=r.get(transport?.selectedCandidatePairId)||pair
 const old=previous
 previous={v,a}
 if(!old || v.id!==old.v.id)return
 const dt=(v.timestamp-old.v.timestamp)/1000
 if(!(dt>0&&dt<5))return
 const diff=(key)=>{const n=v[key]-old.v[key];return n>=0?n:NaN}
 function loss(next,prev){
   if(!next||!prev||next.id!==prev.id)return null
   const lost=Math.max(0,next.packetsLost-prev.packetsLost),rx=next.packetsReceived-prev.packetsReceived
   return rx>=0&&rx+lost>0?lost*100/(rx+lost):null
 }
 function mean(total,count){return diff(count)>0?diff(total)*1000/diff(count):null}
 return {fps:diff('framesDecoded')/dt,rx:diff('framesReceived')/dt,mb:diff('bytesReceived')*8e-6/dt,
   ping:pair?.currentRoundTripTime*1000,loss:loss(v,old.v),audioLoss:loss(a,old.a),
   w:v.frameWidth,h:v.frameHeight,codec:r.get(v.codecId)?.mimeType?.split('/')[1],
   decode:mean('totalDecodeTime','framesDecoded'),buffer:mean('jitterBufferDelay','jitterBufferEmittedCount'),
   jitter:v.jitter*1000,decoded:v.framesDecoded,dropped:v.framesDropped,lost:v.packetsLost,
   freezes:v.freezeCount,decoder:v.decoderImplementation,bandwidth:pair?.availableIncomingBitrate/1e6,
   protocol:r.get(pair?.localCandidateId)?.protocol?.toUpperCase(),nacks:v.nackCount,pli:v.pliCount+(v.firCount||0)}
}
async function sample(){
 if(!peer||!webStats)return
 const p=peer,r=await p.getStats()
 if(peer!==p||!webStats)return
 const data=webSample(r)
 if(data)receive('stats',data)
}
function failWeb(e){if(peer)post('webError',{reason:String(e.message||e).slice(0,165)})}
async function webEvent(k,d){
 if(k==='webInit'){
   closeWeb();
   webStats=d.stats;
   const p=peer=new RTCPeerConnection({iceServers:d.ice,bundlePolicy:'max-bundle'});
   const v=document.createElement('video');
   v.autoplay=v.playsInline=true;document.body.prepend(v);
   const stream=new MediaStream();v.srcObject=stream;
   v.onplaying=()=>{if(peer===p && v.videoWidth && !started){started=true;post('frame')}};
   v.onresize=()=>{if(v.videoWidth&&!v.paused)v.onplaying()};
   p.ontrack=e=>{stream.addTrack(e.track);v.play().catch(()=>{})};
   p.onicecandidate=e=>{if(e.candidate)post('candidate',e.candidate.toJSON())};
   p.onconnectionstatechange=()=>{if(p.connectionState==='failed')failWeb('Falha na conexão WebRTC')};
   monitor=setInterval(()=>sample().catch(()=>{}),1000);
   return
 }
 const p=peer;if(!p)return;
 if(k==='ice'){if(p.remoteDescription)await p.addIceCandidate(d).catch(()=>{});else pending.push(d)}
 if(k==='offer'){
   const local=RTCRtpReceiver.getCapabilities('video').codecs.map(c=>c.mimeType.split('/')[1].toUpperCase());
   const codec=[d.wanted,'H264','AV1','H265'].find(c=>d.offered.includes(c)&&local.includes(c));
   if(!codec)throw Error('Nenhum codec em comum com o WebView');
   channel=p.createDataChannel('input_channel_v1',{ordered:true});channel.binaryType='arraybuffer';
   partial=p.createDataChannel('input_channel_partially_reliable',{ordered:false,maxPacketLifeTime:d.threshold});
   channel.onmessage=e=>{
     if(!(e.data instanceof ArrayBuffer)||e.data.byteLength<2)return;
     const b=new DataView(e.data),n=b.getUint16(0,true);
     if(n===526||b.getUint8(0)===14)post('handshake',{version:n===526?(b.byteLength>=4?b.getUint16(2,true):2):n});
   };
   post('select',{codec,sdp:d.sdp});
 }
 if(k==='selected'){
    await p.setRemoteDescription({type:'offer',sdp:d.offer});
    p.getTransceivers().forEach(t=>{if(!t.stopped)t.direction='recvonly'});
    for(const ice of pending)await p.addIceCandidate(ice).catch(()=>{});
    pending=[];
    if(d.ip&&d.port){
      let extra=d.ufrag?' generation 0 ufrag '+d.ufrag:'';
      await p.addIceCandidate({sdpMLineIndex:0,candidate:'candidate:1 1 udp 2130706431 '+d.ip+' '+d.port+' typ host'+extra}).catch(()=>{});
    }
    const ans=await p.createAnswer();post('munge',{sdp:ans.sdp})
 }
 if(k==='munged'){
    await p.setLocalDescription({type:'answer',sdp:d});
    if(p.iceGatheringState!=='complete')await new Promise(done=>{
       p.onicegatheringstatechange=()=>{if(p.iceGatheringState==='complete')done()};
       setTimeout(done,3500)
    });
    if(p===peer)post('answer',{sdp:p.localDescription.sdp});
 }
}
