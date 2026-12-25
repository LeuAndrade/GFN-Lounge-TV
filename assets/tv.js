'use strict';
const el=id=>document.getElementById(id), app=el('app'),overlay=el('overlay'),t=(pt,en)=>cfg.lang==='en_US'?en:pt;
let cfg={height:1080,fps:60,rate:35,codec:'AUTO',engine:'native',decoder:0,samsung4k:false,capture:true,bindings:0,stats:false,lang:'pt_BR'};
let page='login',account={},catalog=null,providers=[],idx=0,challenge=null,loginState='',homeIndex=0,selected,variant=0,
    query='',genre='',desc=false,seq=0,cursor='',items=[],limit=20,waiting=false,stores=[],link='',net={},stats=false,sub=false,playing=false,
    queueStart=0,queueTimer,toastTimer,goBack,modal=null,modalFocus=null,menu=false,mouse=false,errorText='',libraryBusy=false;
const post=(a,params={})=>TV.post(JSON.stringify({a,...params}));
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const art=(s,cl='art')=>s && s.startsWith('https://')?`<img class="${cl}" alt="" src="${esc(s)}">`:'';
const paths={
 home:'M3 10 12 2l9 8v11h-6v-7H9v7H3Z',
 games:'M8 6h8q4 0 5 5l1 6q0 5-4 2l-3-3H9l-3 3q-4 3-4-2l1-6q1-5 5-5ZM6 11h4M8 9v4M16 10h.1M18 12h.1',
 library:'M2 7l10-5 10 5-10 5ZM2 12l10 5 10-5M2 17l10 5 10-5',
 settings:'M10 2h4l.5 2.6 2.3 1.3 2.5-.8 2 3.5-2 1.9v3l2 1.9-2 3.5-2.5-.8-2.3 1.3L14 22h-4l-.5-2.6-2.3-1.3-2.5.8-2-3.5 2-1.9v-3l-2-1.9 2-3.5 2.5.8 2.3-1.3ZM15.5 12a3.5 3.5 0 1 0-7 0 3.5 3.5 0 1 0 7 0',
 network:'M2 8q10-9 20 0M5 12q7-6 14 0M8 16q4-3.5 8 0M12 20h.1',
 search:'M17 10A7 7 0 1 1 3 10a7 7 0 1 1 14 0Zm-2 5 6 6',
 logout:'M11 3H4v18h7M8 12h14l-5-5m5 5-5 5',left:'M15 5l-7 7 7 7',right:'M9 5l7 7-7 7',
 store:'M3 9l2-6h14l2 6q-2 5-6 1-3 4-6 0-4 4-6-1Zm2 3v9h14v-9M10 21v-6h4v6',
 more:'M5 12h.2m6.8 0h.2m6.8 0h.2',mouse:'M5 10a7 7 0 0 1 14 0v4a7 7 0 0 1-14 0ZM12 6v4',
 keyboard:'M2 5h20v14H2ZM5 9h.1m3.4 0h.1m3.4 0h.1m3.4 0h.1m3.4 0h.1M5 12h.1m3.4 0h.1m3.4 0h.1m3.4 0h.1m3.4 0h.1M8 15h8',
 play:'M6 4v16l14-8Z',plus:'M12 4v16M4 12h16',tick:'m4 12 5 5L20 6',filter:'M3 6h5m4 0h9M3 12h12m4 0h2M3 18h4m4 0h10M9 4v4m8 2v4m-8 2v4',
 info:'M22 12a10 10 0 1 0-20 0 10 10 0 1 0 20 0ZM12 11v6M12 7v.1',refresh:'M21 10a9 9 0 1 0-2 8M21 4v6h-6',
 stats:'M4 20V9m6 11V4m6 16V7m5 13H2'
};
function icon(k){return `<svg viewBox="0 0 24 24" fill="${k==='play'?'currentColor':'none'}" stroke="currentColor" stroke-width="${k==='more'?3.5:1.9}" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[k]}"/></svg>`}
const symbol=`<svg class="symbol" viewBox="0 0 96 96"><path fill="currentColor" d="M17 74 41 15H53L28 74ZM34 74 56 22 81 74H65L55 51 46 74Z"/></svg>`;
const brand=`<div class="brand">${symbol}<b>GFN <em>Lounge</em> TV</b></div>`;
function btn(act,txt='',ic='',cls='',aria=''){return `<button data-act="${act}" class="${cls}" aria-label="${esc(aria||txt)}">${ic?icon(ic):''}${esc(txt)}</button>`}
function item(k,label,value){return `<button class="item" data-act="${k}"><span>${esc(label)}</span><b>${esc(value)} ${icon('right')}</b></button>`}
function loading(){return `<div class="loading"><div class="spinner"></div>${t('Carregando…','Loading…')}</div>`}
function msg(s,long=false){el('toast').textContent=s;clearTimeout(toastTimer);toastTimer=setTimeout(()=>el('toast').textContent='',long?8500:3400)}
function authHtml(){
 const c=challenge;
 return `<div class="auth">${symbol}${brand}<div class="copy"><div class="label">GeForce NOW</div>
 <h1>${t('Entre para<br><em>começar a jogar.</em>','Sign in to<br><em>start playing.</em>')}</h1>
 <p>${t('Escolha seu provedor e escaneie o QR Code com o celular.','Select your provider and scan the QR code with your phone.')}</p>
 <div class="flex">${btn('provider',providers[idx]||t('Provedor','Provider'),'settings')+btn('retry',t('Novo código','New code'),'refresh')}</div>
 ${btn('guest',t('Explorar sem entrar','Explore as a guest'),'games','gold')}</div>
 <div class="box">${c?`<div class="qr"><img alt="QR" src="${c.img}"></div><p>${esc(c.url)}</p><b class="code">${esc(c.code)}</b>`:`<div class="qr">${loginState?icon('refresh'):'<div class="spinner"></div>'}</div><p>${esc(loginState||t('Solicitando código…','Requesting code…'))}</p>`}</div>
 <small>${t('Cliente independente para Android TV  •  Sem vínculo com a NVIDIA','Independent Android TV client  •  Unaffiliated with NVIDIA')}</small></div>`
}
function shell(content){
 const names={home:t('Início','Home'),games:t('Catálogo','Catalog'),library:t('Biblioteca','Library'),store:t('Lojas','Stores'),settings:t('Configurações','Settings'),network:t('Teste de rede','Network test'),logout:account.guest?t('Entrar','Sign in'):t('Sair da conta','Sign out')};
 let name=account.guest?t('Entrar','Sign in'):(account.name||account.provider||'GFN');
 return `<aside class="rail">${Object.keys(names).map(k=>btn(k,'',k,page===k?'active':'',names[k])).join('')}</aside>
 <main><header>${brand}<div class="tabs">${['home','games','library'].map(k=>btn(k,names[k],k,'tab '+(page===k?'active':''))).join('')}</div>
 <div class="tools">${btn('search','','search','round',t('Buscar','Search'))}${btn('settings','','settings','round',names.settings)}
 <button data-act="profile" class="account"><span class="avatar">${esc(name[0].toUpperCase())}</span><span>${esc(name)}</span></button></div></header>
 <div id="scroll">${content}</div></main>`
}
function heroHtml(){
 const games=catalog.hero,g=games[homeIndex%games.length];if(!g)return '';
 const meta=[g.pub,...g.genres.slice(0,2)].filter(Boolean).join('   •   ');
 return `${art(g.hero)}${btn('prev','','left','arrow left',t('Anterior','Previous'))}
 <div class="copy"><div class="label">${account.guest?t('Catálogo público','Public catalog'):'GeForce NOW'}</div>
 ${art(g.logo,'logo')}<h1 ${g.logo?'hidden':''}>${esc(g.title)}</h1>
 <p>${esc(g.desc||meta||g.title)}</p><div class="flex">${btn('hero',t('Ver detalhes','View details'),'play','gold')+btn('games',t('Catálogo','Catalog'),'games')}</div></div>
 ${btn('next','','right','arrow right',t('Próximo','Next'))}<div class="dots">${games.map((_,i)=>`<i class="${i===homeIndex?'on':''}"></i>`).join('')}</div>`
}
function tile(g,key){return `<button class="tile" aria-label="${esc(g.title)}" data-act="${key}">${g.cover?`<img alt="" data-src="${esc(g.cover)}">`:''}<span>${esc(g.title)}</span></button>`}
const observer=new IntersectionObserver(entries=>entries.forEach(({target:x,isIntersecting})=>{
 if(isIntersecting){if(!x.hasAttribute('src') && /^https:/.test(x.dataset.src))x.src=x.dataset.src}
 else if(x.hasAttribute('src')){x.removeAttribute('src');x.parentNode?.classList.remove('has')}
}),{rootMargin:'100px 200px'});
function observe(){observer.disconnect();app.querySelectorAll('[data-src]').forEach(x=>observer.observe(x))}
document.addEventListener('load',e=>{if(e.target.dataset?.src)e.target.parentElement?.classList.add('has')},true);
document.addEventListener('error',e=>{const x=e.target;if(x.tagName!=='IMG'||!x.hasAttribute('src'))return;if(x.classList.contains('logo'))x.nextElementSibling.hidden=false;if(x.dataset.src){x.parentElement?.classList.remove('has');x.removeAttribute('src');observer.unobserve(x)}
 else if(x.classList.contains('art')){
 const g=page==='home'?catalog?.hero[homeIndex]:selected;
 if(g?.cover && g.cover!==x.src && !x.dataset.tried){x.dataset.tried=1;x.src=g.cover}else x.remove()
 }else x.remove()},true);
function home(){
 if(!catalog)return shell(errorText?`<div class="empty">${esc(errorText)}</div>${btn('refresh',t('Tentar novamente','Retry'),'refresh')}`:loading())
 return shell((catalog.hero.length?`<div id="hero" class="hero">${heroHtml()}</div>`:'')+catalog.rows.map((r,i)=>`
 <div class="section"><h2>${esc(r.title)}</h2>${btn('all:'+i,t('Ver todos','See all'),'right')}</div>
 <div class="row">${r.games.map((g,n)=>tile(g,'tile:'+i+':'+n)).join('')}</div>`).join(''))
}
function rotate(dir){
 if(!el('hero')||catalog.hero.length<2)return;
 const old=document.activeElement;
 homeIndex=(homeIndex+dir+catalog.hero.length)%catalog.hero.length;
 el('hero').innerHTML=heroHtml();
 if(!old.isConnected)focusAct(old.dataset.act,'#hero');
}
setInterval(()=>{if(page==='home'&&!modal&&!document.hidden&&!document.body.classList.contains('reduce')&&el('scroll')?.scrollTop<5)rotate(1)},8500)
let rowTitle='',starts=[];
function listing(){
 let title=page==='library'?t('Minha biblioteca','My library'):page==='row'?rowTitle:t('Catálogo','Catalog');
 const controls=page==='games'?`<div class="filters">${btn('search',query||t('Buscar pelo nome','Search by title'),'search','search')}
 ${btn('genre',genre||t('Todos os gêneros','All genres'),'filter')+btn('sort',desc?'Z – A':'A – Z')+btn('clear',t('Limpar','Reset'))}</div>`:'';
 return shell(`<div class="heading"><h2>${esc(title)}</h2>${btn('refresh',t('Atualizar','Refresh'),'refresh')}</div>${controls}
 <div class="grid">${items.slice(Math.max(0,limit-20),limit).map((g,i)=>tile(g,'game:'+(i+Math.max(0,limit-20)))).join('')}</div>
 ${waiting?loading():!items.length?`<div class="empty">${esc(errorText||t('Nenhum jogo encontrado.','No games found.'))}</div>`:''}
 <div class="pager">${limit>20?btn('previous',t('Anterior','Previous'),'left'):''}<em>${t('Página','Page')}  ${starts.length+1}</em>${!waiting&&(cursor||items.length>limit)?btn('load',t('Próxima','Next'),'right'):''}</div>`)
}
function requestList(more=false){
 if(!more){items=[];cursor='';limit=20;starts=[]}
 waiting=true;errorText='';
 post('list',{q:query,genre,desc,cursor,seq:++seq})
}
let closing=false,launchPending=false;
let sessionSeq=0, openStores=[], checking=false, storePicked=false, playQueued=false, lastCheckFailed=false;
let requested='',granted='',sessionRegion='',streamWeb=false,streamStart=0;
function resumable(){return openStores.includes(String(selected?.variants[variant]?.id||selected?.id))}
function checkSessions(fresh=false){
 if(fresh){closing=launchPending=false;openStores=[];checking=playQueued=lastCheckFailed=false;storePicked=false}
 if(account.guest || page!=='detail'||!selected || checking || closing || launchPending)return
 checking=true
 post('checkGame',{seq:++sessionSeq,ids:selected.variants.length?selected.variants.map(v=>String(v.id)):[String(selected.id)]})
}
function sessionReply(d){
 if(d.seq!==sessionSeq||page!=='detail'||account.guest)return
 checking=false;lastCheckFailed=!d.ok
 if(d.ok)openStores=(d.ids||[]).map(String)
 if(!storePicked && !resumable()){
   const n=selected.variants.findIndex(v=>openStores.includes(String(v.id)))
   if(n>=0)variant=n
 }
 const queued=playQueued;playQueued=false
 if(modal){
   const key=modalFocus?.dataset.act
   render()
   modalFocus=Array.from(app.querySelectorAll('button')).find(b=>b.dataset.act===key)||app.querySelector('[data-act="play"]')
 }else render(document.activeElement?.dataset.act||'play')
 if(queued&&!modal&&!resumable())activate('play')
}
setInterval(()=>{if(page==='detail'&&!modal&&!document.hidden)checkSessions()},30000)
function playLabel(){
 if(account.guest)return t('Entrar para jogar','Sign in to play')
 if(closing)return t('Fechando sessão…','Ending session…')
 if(resumable())return t('Retomar sessão','Resume session')
 return checking?t('Verificando sessão…','Checking session…'):t('Jogar agora','Play now')
}
function detail(){
 const g=selected,v=g.variants[variant];
 return `<div class="detail">${art(g.hero)}${btn('back',t('Voltar','Back'),'left','back')}
 <div class="copy">
 <div class="label">${esc(g.pub||'GeForce NOW')}</div>
 <h1>${esc(g.title)}</h1>
 <div class="meta">${esc(g.genres.join('   •   '))}</div>
 <p>${esc(g.desc||(account.guest?t('Entre para consultar a disponibilidade na sua região e jogar.','Sign in to check regional availability and play.'):''))}</p>
 <div class="flex">${v?btn('variant',v.label+(g.variants.length>1?'   ▾':''),'store'):''}${account.guest?'':resumable()?'<span class="sessionLive">'+t('Sessão aberta','Active session')+'</span>':serverButton()}</div>
 <div class="flex">${btn('play',playLabel(),'play','gold')}
 ${resumable()&&!closing?btn('closeListed',t('Fechar sessão','End session'),'logout','endSeat'):''}
 ${!account.guest&&v?btn('own',v.owned?t('Na biblioteca','In library'):t('Adicionar à biblioteca','Add to library'),v.owned?'tick':'plus'):''}</div>
 ${lastCheckFailed?'<small class="lookup-error">'+t('Sem resposta ao consultar sessões. A TV verificará de novo ao jogar.','Session check unavailable. The TV will check again before launch.')+'</small>':''}</div></div>`
}
let lastQueueReply=0;
function queue(){
 return `<div class="queue">${art(selected.hero)}<div class="copy">
 <div class="label">GeForce NOW   /   ${esc(selected.variants[variant]?.label||account.provider)}</div>
 <h1>${esc(selected.title)}</h1>
 <div id="queueHost" class="meta"></div>
 <div class="counters">
 <div><p>${t('Posição na fila','Queue position')}</p><strong id="place">—</strong></div>
 <div><p>${t('Tempo na fila','Time in queue')}</p><strong id="time">00:00</strong></div>
 <div><p>${t('Espera estimada','Estimated wait')}</p><strong id="eta" class="pending">${t('Calculando…','Calculating…')}</strong></div></div>
 <div class="queue-state"><div class="flex"><i class="spinner"></i><span id="status">${t('Solicitando sessão…','Requesting session…')}</span></div>
 <div class="queue-info"><span id="fresh"></span><span id="method"></span></div></div>
 ${btn('stop',t('Cancelar','Cancel'),'left')}</div><div class="video-label">${t('Anúncio','Advertisement')}</div></div>`
}
function clock(){
 if(!el('time'))return
 let n=queueStart?Math.max(0,Math.floor((performance.now()-queueStart)/1000)):0
 el('time').textContent=(n>=3600?[Math.floor(n/3600),Math.floor(n/60)%60,n%60]:[Math.floor(n/60),n%60]).map(x=>String(x).padStart(2,'0')).join(':')
 if(lastQueueReply){
   const age=Math.max(0,Math.floor((performance.now()-lastQueueReply)/1000))
   el('fresh').textContent=age<2?t('Atualizado agora','Updated just now'):t('Última resposta há ','Last response ')+age+t(' s','s ago')
   if(age>12){
     el('status').textContent=t('Reconectando à fila…','Reconnecting to the queue…')
     el('eta').textContent='—'
     el('method').textContent=''
   }
 }
}
function queueUpdate(d){
 if(!el('place'))return
 if(!queueStart)queueStart=performance.now()-(d.elapsed||0)*1000
 if(!d.retry)lastQueueReply=performance.now()-(d.age||0)*1000
 document.querySelector('.queue').classList.toggle('with-ad',!!d.ad)
 el('place').textContent=d.position>0?'#'+d.position:'—'
 const sec=d.paused||d.retry?0:d.remaining
 el('eta').classList.toggle('pending',!(sec>0))
 el('eta').textContent=sec>0?(sec<60?'< 1 min':'≈ '+Math.ceil(sec/60)+' min'):
    d.paused||d.retry||!d.position?'—':t('Calculando…','Calculating…')
 el('method').textContent=sec>0?(d.providerEta?t('Previsão do provedor','Provider estimate'):t('Pelo ritmo da fila','Based on queue speed')):''
 el('status').textContent=d.retry?t('Reconectando à fila…','Reconnecting to the queue…'):
   d.ad?t('Anúncio do provedor em reprodução','Provider ad playing'):
   d.paused?t('Aguardando a liberação da fila','Waiting for the queue to resume'):
   d.step===5?t('Encerrando a sessão anterior','Closing your previous session'):
   d.step===6?t('Aguardando o armazenamento na nuvem','Waiting for cloud storage'):
   d.position>0?t('Aguardando uma vaga','Waiting for a rig'):t('Preparando sua sessão…','Preparing your session…')
 clock()
}
const yes=()=>t('Ativado','On'),no=()=>t('Desativado','Off');
function settings(){
 let dec=[t('Compatível','Compatible'),t('Baixa latência própria','Low latency'),t('Saída direta MediaCodec','Direct MediaCodec')];
 return {
 engine:[t('Motor de reprodução','Playback engine'),['native','web'],['Native / Hardware','WebView'],t('Native usa WebRTC no Android. WebView usa um player WebRTC local e negocia os formatos aceitos pelo sistema.','Native uses WebRTC on Android. WebView uses a local WebRTC player and system codecs.')],
 decoder:[t('Decodificador','Decoder'),[0,1,2],dec,t('Compatível usa o decodificador do WebRTC. FastDecoder envia a imagem para uma textura. SurfaceDecoder envia o vídeo direto à SurfaceView. Disponível no motor Native.','Compatible uses the WebRTC decoder. FastDecoder renders to a texture. SurfaceDecoder sends video directly to a SurfaceView. Native only.')],
 region:serverSetting(),
 height:[t('Resolução','Resolution'),[720,1080,1440,2160],['1280 × 720','1920 × 1080','2560 × 1440','3840 × 2160  ·  4K'],t('A resolução disponível depende da TV, da assinatura e do provedor.','Available resolution depends on your TV, plan and provider.')],
 fps:[t('Quadros por segundo','Frame rate'),[30,60,120],['30 FPS','60 FPS','120 FPS'],t('Selecione uma frequência compatível com a tela e o plano.','Choose a frame rate supported by your plan and TV.')],
 rate:['Bitrate',[5,10,15,20,25,30,35,40,45,50,60,65,75,85,100],null,t('Limite solicitado em megabits por segundo. Reduza se houver travamentos.','Requested limit in megabits per second. Reduce it if playback stutters.')],
 codec:['Codec',['AUTO','H264','H265','AV1'],[t('Automático','Automatic'),'H.264','HEVC / H.265','AV1'],t('O app prioriza o formato escolhido entre os que a TV e o servidor aceitarem.','The player prefers your choice among formats supported by both ends.')],
 stats:[t('Estatísticas','Statistics'),[false,true],[no(),yes()],t('Mostra FPS, tempo de decodificação, bitrate, latência, jitter e perdas na partida.','Show FPS, bitrate, latency and packet loss during gameplay.')],
 samsung4k:[t('Perfil 4K','4K profile'),[false,true],[t('Padrão','Default'),'Samsung Tizen'],t('Experimental. Em 4K o app se identifica como uma TV Samsung de 2023. O provedor pode recusar a sessão. O plano precisa permitir 4K.','Experimental. For 4K the app identifies as a 2023 Samsung TV. The provider may reject the session. Your plan must support 4K.')],
 capture:[t('Capturar mouse','Capture mouse'),[false,true],[no(),yes()],t('Envia movimentos relativos para não travar nas bordas. A seta da TV fica oculta durante a partida mesmo com esta opção desativada.','Send relative movement to avoid hitting screen edges. The TV pointer stays hidden during gameplay even when this setting is off.')],
 bindings:[t('Mapear teclas','Key mapping'),[0],[t('Editar','Edit')],t('Escolha uma tecla ou botão e a tecla enviada ao jogo, como Esc. Voltar continua abrindo o menu.','Assign a key or button to a remote keyboard key such as Esc. Back still opens the menu.')],
 ...(!account.guest?{age:[t('Minha idade','My age'),[],[],t('Informe, altere ou remova a idade salva nesta TV para sua conta. O app usa esse valor ao iniciar jogos quando o provedor não informa sua idade.','Set, change or remove the age saved on this TV for your account. It is used to start games when your provider does not supply an age.')]}:{}),
 lang:[t('Idioma','Language'),['pt_BR','en_US'],['Português (Brasil)','English (US)'],t('Altera a interface e o idioma solicitado ao serviço.','Change the interface and the language requested from the service.')]
 }}
function settingLabels(s){return s[2]||s[1].map(v=>v+' Mbps')}
function settingsHtml(){
 const options=Object.entries(settings()).map(([k,s])=>item('set:'+k,s[0],k==='age'?(account.ageSaved?t('Editar','Edit'):t('Informar','Set')):k==='decoder'&&cfg.engine==='web'?'WebView':k==='region'?serverName():settingLabels(s)[s[1].indexOf(cfg[k])])).join('');
 return shell(`<div class="heading"><h2>${t('Configurações','Settings')}</h2></div><div class="settings"><div>${options}</div><div class="note">${icon('settings')}<h2 id="helpTitle"></h2><p id="help"></p></div></div>`)
}
function networkHtml(){
 const card=(k,v,u)=>`<div class="measure"><p>${k}</p><strong>${v!=null?Number(v).toFixed(1):'—'} <em>${u}</em></strong></div>`;
 return shell(`<div class="heading"><h2>${t('Teste de rede','Network test')}</h2>${serverButton()}</div>
 <div class="flex">${card(t('Latência TCP','TCP latency'),net.ping,'ms')+card(t('Variação','Jitter'),net.jitter,'ms')+card('Download',net.speed,'Mbps')}</div>
 <br><div class="note"><p>${t('A latência mede a conexão com o provedor. O download usa até 10 MB da Cloudflare. O desempenho da partida pode variar.','Latency measures your connection to the provider. The download uses up to 10 MB from Cloudflare. In-game results may differ.')}</p><br>
 <div class="flex">${btn('test',net.working?t('Medindo…','Measuring…'):t('Iniciar teste','Run test'),'network','gold')} ${esc(net.host||'')}</div></div>`)
}
function storeHtml(){
 return shell(`<div class="heading"><h2>${t('Lojas conectadas','Connected stores')}</h2>${btn('store',t('Atualizar','Refresh'),'refresh')}</div>
 <div class="settings"><div>${stores===null?loading():stores.length?stores.map((s,i)=>item('link:'+i,s.label,s.linked?t('Conectada','Linked'):t('Conectar','Connect'))).join(''):`<p>${t('Nenhuma loja disponível.','No stores available.')}</p>`}</div>
 <div class="note">${icon('store')}<h2>${esc(account.provider)}</h2><p>${t('Escolha uma loja e leia o QR Code com o celular. A vinculação é confirmada pelo serviço.','Choose a store and scan the QR code on your phone. The service confirms the link.')}</p></div></div>`)
}
function drawStats(d){
 const text=(n,unit='',f=0)=>Number.isFinite(n)&&n>=0?n.toFixed(f).replace('.',t(',','.'))+unit:'—'
 const ms=n=>text(n,' ms',1),mb=n=>text(n,' Mbps',1),pct=n=>text(n,'%',2)
 const row=(label,value)=>`<div class="statline"><span>${label}</span><b>${esc(value)}</b></div>`
 const uptime=Math.floor((performance.now()-streamStart)/1000)
 const duration=[Math.floor(uptime/60),uptime%60].map(v=>String(v).padStart(2,'0')).join(':')
 const mode=streamWeb?'WebView':'Native'
 const path=streamWeb?'WebView':['WebRTC','FastDecoder','SurfaceDecoder'][cfg.decoder]
 const decoder=[path,d.decoder].filter(Boolean).join(' · ')
 const physical=d.mouseCaptured==null?'':d.mouseCaptured?t('Mouse capturado','Mouse captured'):t('Mouse sem captura','Mouse not captured')
 const heading=[d.w&&d.h?d.w+' × '+d.h:null,d.codec,mode].filter(Boolean).join('  ·  ')
 const output=el('metrics')
 output.innerHTML=`<div class="stathead"><b>${esc(heading)}</b><em>${duration}</em></div>
 <div class="statmain"><div>FPS<b>${text(d.fps)}</b></div><div>Decode<b>${ms(d.decode)}</b></div><div>Ping<b>${text(d.ping,' ms')}</b></div></div>`+
 (requested?row(t('Solicitado','Requested'),esc(requested))+row(t('Servidor','Granted'),esc(granted||'—')):'')+
 row(t('FPS recebidos','Received FPS'),text(d.rx,'',1))+
 row(t('Bitrate de vídeo','Video bitrate'),mb(d.mb))+
 (Number.isFinite(d.bandwidth)?row(t('Banda disponível','Available bandwidth'),mb(d.bandwidth)):'')+
 row('Jitter / buffer',ms(d.jitter)+' / '+ms(d.buffer))+
 row(t('Perda de vídeo / áudio','Video / audio loss'),pct(d.loss)+' / '+pct(d.audioLoss))+
 row(t('Pacotes perdidos','Lost packets'),text(d.lost))+
 row(t('Quadros decodificados','Frames decoded'),text(d.decoded))+
 row(t('Quadros descartados','Dropped frames'),text(d.dropped))+
 row(t('Travamentos','Freezes'),text(d.freezes))+
 row('NACK / PLI + FIR',text(d.nacks)+' / '+text(d.pli))+
 `<div class="statfoot">${esc([sessionRegion,d.protocol,physical].filter(Boolean).join(' · '))}<br>${esc(decoder)}</div>`
}
function overlayHtml(){
 if(!menu){overlay.innerHTML='';return}
 overlay.innerHTML=`<div class="bar">${sub?
 btn('toggle',t('Estatísticas','Stats')+' · '+(stats?yes():no()),'stats')+btn('stop',t('Sair da partida','End session'),'logout'):
 btn('keyboard',t('Teclado','Keyboard'),'keyboard')+btn('mouse','Mouse','mouse')+btn('escape','Esc')+btn('more','','more','',t('Mais','More'))}</div>`;
 overlay.querySelector('button').focus()
}
function render(act='',scroll=0){
 observer.disconnect();
 if(page==='playing'){app.innerHTML='';return}
 app.innerHTML=({login:authHtml,home,games:listing,library:listing,row:listing,detail,queue,settings:settingsHtml,network:networkHtml,store:storeHtml}[page])()
 if(el('scroll'))el('scroll').scrollTop=scroll
 observe()
 if(modal)return
 if(act&&focusAct(act))return
 const first=({login:'provider',home:'hero',games:'search',detail:'play',queue:'stop',network:'test',settings:'set:engine',store:'link:0',row:'game:0',library:'game:0'})[page];
 if(!focusAct(first))focusNode(app.querySelector('#scroll button')||app.querySelector('.tabs button'))
}
function focusNode(b){
 if(!b)return false;
 b.focus({preventScroll:true});
 const r=b.getBoundingClientRect(),row=b.closest('.row'),sc=b.closest('#scroll,.modal .box,.region-list');
 const gap=innerWidth*.008;
 if(row){
   const box=row.getBoundingClientRect();
   if(r.right>box.right-gap)row.scrollLeft+=r.right-box.right+gap;
   if(r.left<box.left+gap)row.scrollLeft-=box.left-r.left+gap
 }
 if(sc){
   const box=sc.getBoundingClientRect();
   if(b.closest('#hero'))sc.scrollTop=0;
   else if(r.bottom>box.bottom-gap)sc.scrollTop+=r.bottom-box.bottom+gap;
   else if(r.top<box.top+gap)sc.scrollTop-=box.top-r.top+gap+(row?innerWidth*.037:0)
 }
 if(b.dataset.act.startsWith('set:')){
   const s=settings()[b.dataset.act.slice(4)];el('helpTitle').textContent=s[0];el('help').textContent=s[3]
 }
 return true
}
function focusAct(key,within=''){if(!within && key==='search' && page==='games')within='.filters';return focusNode(document.querySelector(within+' [data-act="'+key+'"]'))}
function choose(title,options,index,cb,extra=''){
 modalFocus=document.activeElement;modal=cb;
 overlay.innerHTML=`<div class="modal"><div class="box"><h2>${esc(title)}</h2>${extra}${options.map((s,i)=>item('opt:'+i,s,i===index?'✓':'')).join('')}</div></div>`;
 focusAct('opt:'+Math.max(index,0))
}
function dismiss(){pickingServer=false;if(link){post('cancelLink');link=''}modal=null;overlay.innerHTML='';if(modalFocus?.isConnected)focusNode(modalFocus)}
function loginAgain(){
 if(account.guest||page==='login'){
 page='login';challenge=null;loginState='';catalog=null;render();post('login',{idx:providers.length?idx:-1})
 }else choose(t('Sair da conta?','Sign out?'),[t('Cancelar','Cancel'),t('Sair desta TV','Sign out on TV')],-1,i=>{if(i===1)post('logout')})
}
function go(k){
 if(['library','store'].includes(k)&&account.guest){loginAgain();return}
 if(page==='store')post('cancelLink');
 page=k;errorText='';
 if(k==='games')requestList();
 if(k==='library'){items=catalog?.lib||[];limit=20;starts=[];cursor='';waiting=false}
 if(k==='store'){stores=null;post('stores')}
 render()
}
function showDetail(g){
 if(!g)return
 goBack={page,focus:document.activeElement.dataset.act,y:el('scroll')?.scrollTop||0}
 selected=g;variant=g.variants.findIndex(x=>x.id===g.lastStore)
 if(variant<0)variant=Math.max(0,g.variants.findIndex(x=>x.selected||x.owned))
 libraryBusy=false;page='detail';checkSessions(true);render()
}
function back(){
 if(launchPending)return
 if(modal){dismiss();if(playing)setMode(false,false);return}
 if(playing){if(sub){sub=false;overlayHtml()}else setMode(!mouse&&!menu,false);return}
 if(page==='queue'){post('stop');return}
 if(page==='detail'){page=goBack.page;if(page==='library')items=catalog?.lib||[];render(goBack.focus,goBack.y);return}
 if(page==='login'||page==='home'){choose(t('Fechar o GFN Lounge TV?','Close GFN Lounge TV?'),[t('Continuar','Stay'),t('Fechar','Close')],-1,i=>{if(i)post('exit')});return}
 go('home')
}
function setMode(m,x){
 menu=m;mouse=x;sub=false;overlayHtml();post('mode',{menu,mouse})
 if(mouse)msg(t('Mouse ativo  •  Direcional para mover, OK para clicar e Voltar para sair','Mouse on  •  D-pad to move, OK to click, Back to exit'))
}
function activate(act){
 if(launchPending || (closing && page==='detail' && act!=='back'))return
 const [k,arg,val]=act.split(':'),i=Number(arg);
 if(modal && k!=='opt' && !pickingServer)return
 if(pickingServer){
    if(k==='back')dismiss()
    if(k==='pick'){
        const name=i===0?'':directory.list[i-1]?.name
        if(name!=null){dismiss();post('chooseServer',{name})}
    }
    if(k==='reprobe'){directory.measuring=true;directory.warning='';drawRegions();post('servers',{force:true})}
    return
 }
 switch(k){
 case 'opt':{const cb=modal;dismiss();cb?.(i);break}
 case 'back':back();break
 case 'home':case 'games':case 'library':case 'settings':case 'network':case 'store':go(k);break
 case 'profile':if(account.guest)loginAgain();else choose([account.name,account.provider,account.plan].filter(Boolean).join(' · '),[t('Minha biblioteca','Library'),t('Conectar lojas','Link stores'),t('Sair da conta','Sign out')],-1,n=>activate(['library','store','logout'][n]));break
 case 'provider':if(providers.length)choose(t('Escolha o provedor','Choose provider'),providers,idx,n=>{idx=n;loginAgain()});else loginAgain();break
 case 'guest':post('guest');break
 case 'logout':case 'retry':loginAgain();break
 case 'prev':case 'next':rotate(k==='prev'?-1:1);break
 case 'hero':showDetail(catalog.hero[homeIndex]);break
 case 'tile':showDetail(catalog.rows[i].games[Number(val)]);break
 case 'game':showDetail(items[i]);break
 case 'all':items=catalog.rows[i].games;rowTitle=catalog.rows[i].title;limit=20;starts=[];cursor='';waiting=false;go('row');break
 case 'search':post('search',{q:query});break
 case 'clear':query=genre='';desc=false;go('games');break
 case 'sort':desc=!desc;go('games');focusAct('sort');break
 case 'genre':{
 const names=['',...new Set([...(catalog?.genres||[]),...items.flatMap(g=>g.genres)])];
 choose(t('Gêneros','Genres'),names.map(x=>x||t('Todos','All')),names.indexOf(genre),n=>{genre=names[n];go('games');focusAct('genre')});break}
 case 'previous':limit=starts.pop()||20;render('game:'+(limit-20));break
 case 'load':{
 if(limit<items.length){const start=limit;starts.push(limit);limit+=20;render('game:'+start)}
 else if(cursor){requestList(true);render('game:'+(items.length-1),el('scroll').scrollTop)}
 break}
 case 'refresh':if(page==='games')go('games');else{post('refresh');msg(t('Atualizando…','Refreshing…'))}break
 case 'variant':choose(t('Loja do jogo','Game store'),selected.variants.map(x=>x.label),variant,n=>{variant=n;storePicked=true;playQueued=false;render('variant')});break
 case 'own':{
 if(libraryBusy)return;
 const v=selected.variants[variant],send=()=>{libraryBusy=true;post('own',{id:v.id,add:!v.owned})}
 if(v.owned)choose(t('Remover da biblioteca?','Remove from library?'),[t('Cancelar','Cancel'),t('Remover','Remove')],-1,n=>{if(n)send()});else send()
 break}
 case 'closeListed':{
 if(!resumable()||account.guest||page!=='detail')break
 if(checking){msg(t('Verificando sessão…','Checking session…'));break}
 const seq=sessionSeq,id=String(selected.variants[variant]?.id||selected.id)
 choose(t('Fechar sessão?','End session?'),[t('Cancelar','Cancel'),t('Fechar sessão','End session')],-1,n=>{
    if(n!==1||seq!==sessionSeq||!resumable())return
    closing=true;render('play');post('closeListed',{seq,id})
 },'<p>'+esc(selected.title)+' · '+esc(selected.variants[variant]?.label||'GeForce NOW')+'</p><p>'+t('O jogo será encerrado. Você pode perder o progresso não salvo.','The game will close. You may lose unsaved progress.')+'</p>')
 break}
 case 'play':{
 if(account.guest){loginAgain();break}
 if(checking&&!resumable()){playQueued=true;return}
 const v=selected.variants[variant],resume=resumable()
 launchPending=true
 post('play',{id:v?.id||selected.id,title:selected.title,owned:!!v?.owned,resume,game:selected});break}
 case 'link':{
 const s=stores[i];if(s.linked){msg(t('Esta loja já está conectada.','Already connected.'));return}
 link=s.label;post('link',{store:s.store});msg(t('Solicitando acesso…','Requesting access…'));break}
 case 'regions':serverPicker();break
 case 'set':{
 if(arg==='age'){if(!account.guest)post('editAge');break}
 if(arg==='bindings'){post('bindings');break}
 if(arg==='region'){serverPicker();break}
 if(arg==='decoder'&&cfg.engine==='web'){msg(t('Selecione o motor Native para alterar.','Select Native to change this.'));break}
 const s=settings()[arg];choose(s[0],settingLabels(s),s[1].indexOf(cfg[arg]),n=>{cfg[arg]=s[1][n];post('save',{settings:cfg});render('set:'+arg)});break}
 case 'test':if(!net.working){net={working:true};render();post('test')}break
 case 'stop':
 if(!playing){post('stop');break}
 choose(t('Sair da partida','Leave game'),[t('Voltar','Back'),t('Desconectar e manter sessão','Disconnect and keep session'),t('Fechar sessão','End session')],-1,i=>{
   if(i===0){setMode(false,false);return}
   post(i===1?'disconnect':'finish')
 },'<p>'+t('Ao desconectar, você pode voltar enquanto o provedor mantiver a partida aberta. Fechar a sessão encerra o jogo.','Disconnect to return while the provider keeps the session open. Ending the session closes the game.')+'</p>')
 break
 case 'more':sub=true;overlayHtml();break
 case 'toggle':previous=null;cfg.stats=stats=webStats=!stats;el('metrics').innerHTML='';post('stats',{value:stats});overlayHtml();break
 case 'mouse':setMode(false,true);break
 case 'escape':post('escape');setMode(false,false);break
 case 'keyboard':setMode(false,false);post('keyboard');break
 }
}
function nav(k){
 if(k==='back'){back();return}
 const b=document.activeElement
 if(playing&&!menu)return
 if(k==='ok'){b?.click();return}
 if(k==='prev'||k==='next'){if(!modal&&page==='home')rotate(k==='prev'?-1:1);return}
 const area=modal||playing?overlay:app
 const all=[...area.querySelectorAll('button')];
 if(!all.includes(b)){focusNode(all[0]);return}
 if(pickingServer){
    const ix=all.indexOf(b),last=all.length-2
    if(k==='up')focusNode(all[ix>=last?last-1:ix-1])
    if(k==='down')focusNode(all[ix<last?ix+1:ix])
    if(k==='right')focusNode(all[ix<last?last:last+1])
    if(k==='left'&&ix>=last)focusNode(all[ix-1])
    return
 }
 let hor=k==='left'||k==='right',fwd=k==='right'||k==='down';
 const row=b.closest('.row'),rail=b.closest('.rail');
 if(!modal && !playing && b.closest('.grid') && !hor){
  const ix=Number(b.dataset.act.split(':')[1]);
  if(focusAct('game:'+(ix+(fwd?5:-5))))return;
  if(fwd && (focusAct('load')||focusAct('previous')))return
 }
 if(!modal&&!playing&&b.closest('.filters')&&k==='down'&&focusNode(app.querySelector('.grid button')))return;
 if(!modal&&!playing&&b.closest('.pager')&&k==='up'&&focusNode(app.querySelector('.grid button:last-child')))return;
 if(rail){
    if(hor){if(fwd)focusNode(el('hero')?.querySelector('.gold')||app.querySelector('#scroll button')||app.querySelector('.tabs button'));return}
    focusNode(fwd?b.nextElementSibling:b.previousElementSibling);return
 }
 if(row&&hor){
    focusNode(fwd?b.nextElementSibling:b.previousElementSibling||app.querySelector('.rail button.active')||app.querySelector('.rail button'));return
 }
 if(b.closest('#hero') && hor && b.classList.contains(fwd?'right':'left')){rotate(fwd?1:-1);return}
 function mid(v){let r=v.getBoundingClientRect();return [(r.left+r.right)/2,(r.top+r.bottom)/2]}
 let [x,y]=mid(b),best,score=Infinity;
 for(let node of all){
    if(node===b || node.closest('.rail'))continue
    let [nx,ny]=mid(node);
    if(nx>innerWidth||nx<0)continue;
    if(node.closest('.row')&& (nx<innerWidth*.082 || nx>innerWidth*.98))continue
    const d=(hor?nx-x:ny-y)*(fwd?1:-1),off=Math.abs(hor?ny-y:nx-x);
    if(d<=2||hor&&off>innerWidth*.023)continue;
    const n=d+off*(hor?2.5:1.32);
    if(n<score){score=n;best=node}
 }
 if(!best && k==='left'&&!modal&&!playing)best=app.querySelector('.rail button.active')||app.querySelector('.rail button')
 focusNode(best)
}
document.addEventListener('click',e=>{const b=e.target.closest('button');if(b)activate(b.dataset.act)});
document.addEventListener('keydown',e=>{const k={ArrowUp:'up',ArrowDown:'down',ArrowLeft:'left',ArrowRight:'right',Enter:'ok',Escape:'back'}[e.key];if(k){e.preventDefault();nav(k)}});
function receive(k,d){
 const focus=document.activeElement.dataset?.act,y=el('scroll')?.scrollTop||0;
 if(['webInit','ice','offer','selected','munged'].includes(k)){webEvent(k,d).catch(failWeb);return}
 switch(k){
 case 'config':Object.assign(cfg,d.settings);document.body.classList.toggle('reduce',!d.motion);render();break
 case 'providers':providers=d.names;idx=d.index;if(page==='login')render(focus);break
 case 'qr':if(page==='login'){challenge=d;render(focus)}break
 case 'expired':challenge=null;loginState=t('Código expirado ou recusado. Solicite outro.','Expired or denied. Request another code.');render('retry');break
 case 'reset':launchPending=closing=false;account={};challenge=catalog=selected=null;items=[];stores=[];query=genre='';loginState='';page='login';render();break
 case 'sessions':sessionReply(d);break
 case 'resuming':if(el('status'))el('status').textContent=t('Retomando sessão…','Resuming session…');break
 case 'servers':newRegions(d);break
 case 'finishing':if(el('status'))el('status').textContent=t('Encerrando a partida anterior…','Closing previous session…');break
 case 'attempt':
 if(el('queueHost')){
   el('queueHost').textContent=d.region+'  •  '+d.mode
   el('status').textContent=d.resume?t('Retomando sessão…','Resuming session…'):d.number>1?t('Tentando outra configuração','Trying another configuration')+'  ·  '+d.number:t('Solicitando sessão…','Requesting session…')
 }
 break
 case 'waitingVideo':if(el('status'))el('status').textContent=t('Aguardando o endereço do vídeo…','Waiting for the video address…');break
 case 'checkingSession':if(el('status'))el('status').textContent=t('Verificando se a partida entrou na fila…','Checking whether your session is queued…');break
 case 'pollRetry':if(el('status'))el('status').textContent=t('Reconectando à fila…','Reconnecting to the queue…');break
 case 'ageSaved':
 account.ageSaved=d.saved
 if(page==='settings'){render('set:age',y);msg(d.saved?t('Idade salva nesta TV.','Age saved on this TV.'):t('Idade removida.','Age removed.'))}
 break
 case 'ageDismissed':launchPending=false;break
 case 'launching':
 launchPending=false;page='queue';queueStart=lastQueueReply=0;clearInterval(queueTimer);queueTimer=setInterval(clock,1000);render();break
 case 'closedListed':
 if(page!=='detail'||d.seq!==sessionSeq||!closing)break
 closing=false
 if(d.ok)openStores=openStores.filter(id=>id!==d.id)
 checkSessions();render('play')
 msg(d.ok?t('Sessão fechada.','Session closed.'):t('Não foi possível confirmar o encerramento. Verificando a sessão…','Could not confirm closure. Checking the session…'))
 break
 case 'launchFailure':launchProblem(d);break
 case 'account':directory={list:[],selected:d.selected||''};net={};account=d;challenge=null;catalog=null;homeIndex=0;go('home');break
 case 'home':{
 const initial=!catalog;catalog=d;errorText='';homeIndex=homeIndex%Math.max(1,d.hero.length)
 if(page==='home'&&!modal)render(initial?'':focus,y)
 if(page==='library'){items=catalog.lib;if(limit-20>=items.length)limit=20;render(focus,y)}
 break}
 case 'list':if(d.seq===seq&&page==='games'){
 const n=items.length;items=items.concat(d.games);waiting=false;cursor=d.cursor
 if(n&&items.length>n){if(n>=limit){starts.push(limit);limit+=20;render('game:'+(limit-20))}else render('game:'+n,y)}else render(focus,y)
 }break
 case 'search':query=d;go('games');break
 case 'owned':libraryBusy=false;if(selected)selected.variants.forEach(v=>{if(v.id===d.id)v.owned=d.add})
 if(page==='detail')render('own')
 msg(d.add?t('Adicionado à biblioteca','Added to library'):t('Removido da biblioteca','Removed from library'));break
 case 'network':net=d;if(page==='network')render();break
 case 'stores':if(page==='store'){if(link&&modal)dismiss();link='';stores=d;render()}break
 case 'link':if(page==='store'&&link)choose(link,[t('Voltar','Back')],-1,()=>{},`<div class="qr"><img alt="QR" src="${d}"></div>`);break
 case 'queue':queueUpdate(d);break
 case 'connecting':clearInterval(queueTimer);document.querySelector('.queue')?.classList.remove('with-ad');if(el('eta')){el('eta').textContent='—';el('method').textContent='';el('fresh').textContent='';el('place').textContent='—'}if(el('status'))el('status').textContent=t('Conectando ao servidor…','Connecting to the server…');break
 case 'gameCursorOnly':document.documentElement.classList.toggle('gameCursorOnly',!!d);break
 case 'playing':launchPending=false;requested=d.requested||'';granted=d.granted||'';streamWeb=!!d.web;streamStart=performance.now();sessionRegion=d.region||'';clearInterval(queueTimer);playing=true;page='playing';stats=d.stats;menu=mouse=sub=false;document.body.classList.add('play');render();break
 case 'overlay':modal=null;menu=d.menu;mouse=d.mouse;sub=false;overlayHtml();break
 case 'stats':if(stats&&playing)drawStats(d);break
 case 'stopped':
 document.documentElement.classList.remove('gameCursorOnly')
 clearInterval(queueTimer);modal=null;playing=menu=mouse=sub=false;closeWeb();document.body.classList.remove('play');overlay.innerHTML=el('metrics').innerHTML='';page='detail';checkSessions(true);render();if(d)msg(d,true);break
 case 'message':msg(d);break
 case 'error':errorText=d;waiting=libraryBusy=false;net.working=false
 if(page==='login'){loginState=d;challenge=null;render('retry')}
 else if(page==='home'&&!catalog||page==='games'||page==='network'||page==='store'){if(!stores)stores=[];render(focus,y)}
 msg(d,true);break
 }
}
render()
post('boot')
