'use strict';
let directory={list:[],selected:''}, pickingServer=false;
function autoLabel(){return t('Automático','Automatic')}
function serverName(){return directory.selected||autoLabel()}
function serverSetting(){return [t('Servidor','Server'),[null],[serverName()],t(
 'Escolha uma região do seu provedor. No modo automático, o app usa a indicação do serviço e pode tentar outra região próxima se houver erro. A escolha manual vale para as próximas partidas.',
 'Choose a provider region. Automatic follows the service recommendation and can try a nearby region on error. A manual selection stays in effect for future sessions.')]}
function serverButton(){return btn('regions',t('Servidor','Server')+' · '+serverName(),'network','region-btn')}
function serverPicker(){
 if(pickingServer)return
 pickingServer=true
 modalFocus=document.activeElement
 modal=()=>{}
 drawRegions()
 post('servers')
}
function drawRegions(){
 if(!pickingServer)return
 const d=directory,name=d.selected||'',old=document.activeElement?.dataset?.region
 const status=d.warning||(name&&d.list.length&&!d.list.some(r=>r.name===name)?t('Região salva indisponível. Escolha outra.','Saved region unavailable. Choose another.'):'')||(d.measuring?t('Medindo latência TCP…','Measuring TCP latency…'):d.list.length?t('Latência TCP até a região','TCP latency to the region'):t('Consultando o provedor…','Contacting the provider…'))
 const automatic=d.local||t('Padrão do provedor','Provider default')
 const rows=[{name:'',ping:null},...d.list]
 overlay.innerHTML=`<div class="modal"><div class="box region-box">
 <div class="region-hd"><div class="label">${esc(account.provider||'GeForce NOW')}</div><h2>${t('Servidores','Servers')}</h2>
 <p>${esc(status)}</p></div>
 <div class="region-list">${rows.map((r,i)=>`<button data-act="pick:${i}" data-region="${esc(r.name)}" class="item ${r.name===name?'picked':''}">
 <span>${r.name===name?icon('tick'):''} ${esc(i?r.name:autoLabel())}</span>
 <b>${i?(r.ping!=null?Math.max(1,r.ping)+' ms':d.measuring?'…':'—'):esc(automatic)}</b></button>`).join('')}</div>
 <div class="flex">${btn('reprobe',t('Atualizar','Refresh'),'refresh')+btn('back',t('Voltar','Back'),'left')}</div></div></div>`
 const buttons=[...overlay.querySelectorAll('[data-region]')]
 focusNode(buttons.find(b=>b.dataset.region===(old??name))||buttons[0])
}
function newRegions(d){
 const changed=directory.selected!==d.selected
 directory=d
 if(!d.list.length&&!d.measuring&&!d.warning)d.warning=t('O provedor oferece apenas o modo automático.','Only automatic selection is available.')
 if(pickingServer){drawRegions();return}
 if(changed)net={}
 if(!modal&&['detail','network','settings'].includes(page)&&changed)render(document.activeElement.dataset.act,el('scroll')?.scrollTop||0)
}
function launchProblem(d){
 const offerAge=d.status===4 && d.check==="absent" && d.missingAge && !d.issued && !d.inQueue && d.http===500 && d.ref==="8A8C0000"
 const title=d.expired?t('A fila foi encerrada','Queue ended'):d.missing?t('Servidor indisponível','Server unavailable'):t('Não foi possível iniciar','Could not start the game')
 const note=d.expired?t('O GeForce NOW encerrou a espera. Voltar à fila faz um novo pedido e pode mudar sua posição.','GeForce NOW ended this wait. Rejoining creates a new request and your place may change.'):d.missing?t('Escolha outro servidor ou use o modo automático.','Choose another server or use automatic mode.'):
 d.inQueue?t('A fila parou de responder. Tente novamente em alguns minutos.','The queue stopped responding. Try again in a few minutes.'):
 d.check==='busy'||d.check==='mismatch'?t('A conta tem outra sessão. Confira se há uma partida aberta em outro dispositivo.','Your account has another session. Check your other devices for an open game.'):
 d.issued?t('Não foi possível confirmar se a partida entrou na fila. Aguarde alguns instantes para evitar um pedido duplicado.','Could not confirm your place in the queue. Wait a moment to avoid a duplicate request.'):
 offerAge?t('O servidor recusou a partida sem indicar a causa. A conta não enviou a idade. Você pode informar sua idade real para tentar novamente.','The server declined this launch without specifying why. Your account did not supply an age. You can retry with your actual age.'):
 d.check==='absent'?t('O servidor recusou a abertura e não há partida ativa. Tente outra região disponível ou aguarde alguns minutos.','The server refused to start the game and no session is active. Try another region or wait a few minutes.'):
 t('O GeForce NOW não conseguiu abrir a sessão. Escolha outra região disponível ou tente novamente mais tarde.','GeForce NOW could not start your session. Choose another available region or try again later.')
 const info=[d.region,d.mode,d.tries>1?d.tries+t(' tentativas',' attempts'):'',d.status?'Status '+d.status:'',d.ref,d.http?'HTTP '+d.http:'',d.sessionError!=null?t('Sessão ','Session ')+d.sessionError:'',d.state!=null?t('Estado ','State ')+d.state:''].filter(Boolean).join('  ·  ')
 choose(title,[...(offerAge?[t('Tentar com minha idade','Retry with my age')]:[]),t('Escolher servidor','Choose server'),t('Tentar novamente','Retry'),t('Voltar','Back')],-1,i=>{
    if(offerAge && i===0){post('ageRetry');return}
    if(offerAge)i--
    if(i===0)serverPicker()
    if(i===1)activate('play')
 },`<p>${esc(note)}</p><p class="diagnosis">${esc(info)}</p>`)
}
