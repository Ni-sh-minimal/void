'use strict';
/* ---------- covers: small, already black and white, and drawn once ---------- */
const WV=new Map();
function waveUri(seed){let u=WV.get(seed);if(!u){u='data:image/svg+xml,'+encodeURIComponent(waveSvg(seed));if(WV.size>1500)WV.clear();WV.set(seed,u)}return u}
const wave=seed=>`<img src="${waveUri(String(seed))}" alt="">`;
function fb(e){e.onerror=null;e.src=waveUri(e.dataset.w)}
const net=(u,px)=>PLAT=='desktop'?u:`cover/${cfg.grey?'g':'c'}/${px}/${encodeURIComponent(u)}`;
const pic=(u,px,seed,eager)=>u?`<img src="${esc(u.startsWith('https:')?net(u,px):u)}" data-w="${esc(seed)}" onerror="fb(this)" onload="this.classList.add('ok')" class="f" alt="" decoding="async"${eager?'':' loading="lazy"'}>`:wave(seed);
/* ---------- long lists: only the rows near the screen exist ---------- */
const RH=64,BL=10;
function list(k,ids){L[k]=ids;delete VR[k];return`<div class="vl" data-k="${esc(k)}" style="height:${ids.length*RH}px"></div>`}
const VR={};/* key: how many, what each looks like, and whether it is a grid */
const vmake=(k,n,html,grid)=>{VR[k]={n,html};return`<div class="vl${grid?' vg':''}" data-k="${esc(k)}"></div>`};
function vlist(){const v=$('#view'),vr=v.getBoundingClientRect(),pad=vr.height*1.5;for(const el of v.querySelectorAll('.vl')){const k=el.dataset.k,R=VR[k],ids=L[k]||[],n0=R?R.n:ids.length;if(!el._b){el.innerHTML='';el._b=new Map();const g=el.classList.contains('vg');if(g){const w=el.clientWidth-parseFloat(getComputedStyle(el).paddingLeft)-parseFloat(getComputedStyle(el).paddingRight),c=w>700?Math.floor(w/180):2;el._m={c,h:(w-14*(c-1))/c+72,g}}else el._m={c:1,h:RH};el.style.height=Math.ceil(n0/el._m.c)*el._m.h+'px'}
const M=el._m,per=M.g?M.c*2:BL,bh=per/M.c*M.h,top=el.getBoundingClientRect().top-vr.top,a=Math.max(0,Math.floor((-top-pad)/bh)),z=Math.min(Math.ceil(n0/per)-1,Math.floor((-top+vr.height+pad)/bh));
for(const[n,b]of el._b)if(n<a||n>z){b.remove();el._b.delete(n)}
for(let n=a;n<=z;n++)if(!el._b.has(n)){const b=document.createElement('div');b.className='vb';b.style.top=n*bh+'px';if(M.g)b.style.cssText+=`;grid-template-columns:repeat(${M.c},minmax(0,1fr));grid-auto-rows:${M.h}px`;let h='';for(let i=n*per;i<Math.min(n0,n*per+per);i++)h+=R?R.html(i):row(ids[i],k,i);b.innerHTML=h;el.append(b);el._b.set(n,b)}}}
let vf=0,still=0;function onScroll(){if(!vf)vf=requestAnimationFrame(()=>{vf=0;vlist()});if(!still)document.body.classList.add('mv');clearTimeout(still);still=setTimeout(()=>{still=0;document.body.classList.remove('mv')},180)}
/* A to Z strip for getting through a big library quickly */
const letter=t=>{const c=(t||'').trim()[0]||'#',u=c.normalize('NFD')[0].toUpperCase();return/[A-Z]/.test(u)?u:'#'};
function rail(names){const at={};names.forEach((n,i)=>{const l=letter(n);if(!(l in at))at[l]=i});rail.at=at;const ls=Object.keys(at).sort((a,b)=>at[a]-at[b]);return names.length<40||ls.length<4?'':`<div id="rail">${ls.map(l=>`<i data-l="${l}">${l}</i>`).join('')}</div>`}
function railTo(y){const es=[...document.querySelectorAll('#rail i')];if(!es.length)return;const e=es.find(x=>y<x.getBoundingClientRect().bottom)||es[es.length-1],l=e.dataset.l;if(rail.l==l)return;rail.l=l;const i=rail.at[l],v=$('#view'),vl=v.querySelector('.vl');
const base=v.scrollTop-v.getBoundingClientRect().top,off=vl.getBoundingClientRect().top+Math.floor(i/vl._m.c)*vl._m.h;v.scrollTop=base+off-90;vlist();N.tap();$('#big').textContent=l;$('#big').classList.add('up')}
/* ---------- recommendations: what other people put next to the songs you play ---------- */
const CR={},tkey=id=>{const s=S[id]||SP[id];return bare(s.t).toLowerCase()+'|'+(s.an||s.a)};
function crowd(name){if(!name)return Promise.resolve([]);if(!CR[name])CR[name]=(async()=>{const j=await api('/search?type=playlist&limit=10&q='+encodeURIComponent(name)),ps=j.playlists.items.filter(p=>p&&(p.owner||{}).id!='spotify').slice(0,4),sc={};
const rs=await Promise.all(ps.map(p=>api(`/playlists/${p.id}/items?limit=50`).then(x=>ids(x.items)).catch(e=>{if(e.status==429)throw e;return[]})));
for(const q of rs){const own=q.filter(i=>SP[i].an==name).length;const w=own>q.length*.6?.4:own?1.4:1;for(const i of q)sc[i]=(sc[i]||0)+w}return Object.keys(sc).sort((a,b)=>sc[b]-sc[a])})().catch(e=>{delete CR[name];throw e});CR[name].then(v=>CR[name].v=v,()=>{});return CR[name]}
function recs(seed,skip,n){const s=S[seed]||SP[seed],now=Date.now(),W={},have=new Set(skip.map(tkey)),add=(i,w)=>{if(SP[i])W[i]=(W[i]||0)+w};if(!s)return[];
const cr=(CR[s.an]&&CR[s.an].v)||[];cr.forEach((i,k)=>add(i,3.5/(1+k/25)));const pals=new Set(cr.slice(0,80).map(i=>SP[i].an));
for(const i of spc.found)add(i,SP[i]&&SP[i].an==s.an?1.500:.25);for(const i of spPool()){const x=SP[i];add(i,(x.an==s.an?1.600:pals.has(x.an)?.9:.12)*(likes.has(i)?1.600:1))}
const top=new Set(spc.top);const pick=weighted(Object.keys(W),n*4,Math.random,i=>W[i]*(top.has(i)?1.300:1)*(now-last(i)<864e5?.2:1)),cap=Math.max(2,Math.ceil(n/12)),c={},out=[];
for(const i of pick){const a=SP[i].an,t=tkey(i);if(have.has(t)||(c[a]||0)>=cap*(a==s.an?1.500:1))continue;have.add(t);c[a]=(c[a]||0)+1;out.push(i);if(out.length>=n)break}
if(out.length<n)for(const i of pick){const t=tkey(i);if(!have.has(t)){have.add(t);out.push(i)}if(out.length>=n)break}
const res=[],rest=out.slice();while(rest.length){const near=res.slice(-3).map(i=>SP[i].an);let k=rest.findIndex(i=>!near.includes(SP[i].an));if(k<0)k=0;res.push(rest.splice(k,1)[0])}return res}
/* ---------- the queue ----------
   Songs you add go straight into Spotify's own queue, so nothing is interrupted (st.pq counts them).
   Every other change waits and is sent in the last moment of the song that is playing. */
let dirty=0,better=false,spSh=false,edgeT,gone=[];
/* Songs already waiting in Spotify's own queue stay there, so they are left out here or they would play twice. */
const fresh=i=>[st.q[i],...st.q.slice(i+1+(st.pq||0),i+100)].map(uri);
const keepQ=()=>N.save('spq',JSON.stringify({q:st.q,i:st.i,auto:st.auto,pq:st.pq||0,by:st.by||{}})),head=()=>st.i+1+(st.pq||0);
function fill(){if(!cfg.auto||!st.sp||st.ctx)return;const cut=Math.max(head(),Math.min(st.auto==null?st.q.length:st.auto,st.q.length)),q=st.q.slice(0,cut),need=100-(cut-st.i);st.auto=cut;st.q=need>0?[...q,...recs(st.q[st.i],q.slice(-150),need)]:q}
async function send(i){dirty=0;clearTimeout(edgeT);busy=Date.now()+2200;await api('/me/player/play','PUT',{uris:fresh(i)});stAt=Date.now();st.ms=0;keepQ();setTimeout(spPoll,2400)}
function edited(hard=2){keepQ();dirty=Math.max(dirty,hard);if($('#sheet').dataset.k=='queue')queue();arm()}
const left=()=>(st.d||0)-pos(),waiting=()=>dirty==2||gone.length>0;
async function look(){try{const j=await api('/me/player');if(j&&j.item){busy=0;spState(j)}}catch(e){}}
function arm(){clearTimeout(edgeT);if(mode!='sp'||st.ctx||!st.p||st.rp==2||!(dirty||gone.length))return document.hidden&&N.holdOff();
if(document.hidden){if(waiting())N.hold(Date.now()+Math.max(200,left()>14000?left()-11000:left()-700));return}
edgeT=left()>9000?setTimeout(async()=>{await look();arm()},left()-7000):setTimeout(edge,Math.max(0,left()-700))}
async function edge(){if(mode!='sp'||!st.p||st.ctx)return;if(gone.length)setTimeout(look,2200);if(!dirty||st.pq){setTimeout(look,2200);return}
if(st.i+1<st.q.length){st.i++;st.id=st.q[st.i];st.d=S[st.id].d;st.ms=0;stAt=Date.now();show({...st});await send(st.i).catch(why)}else{dirty=0;st.p=false;player();api('/me/player/pause','PUT').catch(()=>{})}if(document.hidden&&!waiting())N.holdOff()}
async function heldEdge(){await look();if(!waiting())return N.holdOff();if(left()>2500)arm();else await edge()}
function from(i){const n=st.pq||0,posted=st.q.slice(st.i+1,st.i+1+n),k=i-st.i-1,id=st.q[i];
if(n&&k>=0&&k<n){gone.push(...posted.slice(0,k+1));st.q=[...st.q.slice(0,st.i+1),id,...posted.slice(k+1),...st.q.slice(st.i+1+n)];st.pq=n-k-1;i=st.i+1}
else if(n&&i>st.i){st.q=[...st.q.slice(0,st.i+1),id,...posted,...st.q.slice(i+1)];i=st.i+1}else if(n)st.q=[...st.q.slice(0,i+1),...posted,...st.q.slice(i+1,st.i+1),...st.q.slice(st.i+1+n)];
if(st.auto!=null)st.auto=Math.max(st.auto,i+1+(st.pq||0));st.i=i;st.id=id;st.d=S[id].d;st.ms=0;st.p=true;stAt=Date.now();show({...st});return send(i).catch(e=>e.status==404?spPlay(st.q,i,null,true):why(e))}
function topUp(){if(!st.sp||st.ctx||!cfg.auto||!st.p)return;const n=st.q.length-st.i-1;if(n>25&&!better)return;better=false;fill();edited(n<=4?2:1)}
/* Adds a song without touching what is playing. */
async function addQ(id,who){if(!st.id||!st.q.length&&!st.ctx){seq([id],0);return true}if(st.ctx){try{await api('/me/player/queue?uri='+encodeURIComponent(uri(id)),'POST');return true}catch(e){why(e);return false}}
const dup=st.q.indexOf(id,head());if(dup>=0){st.q.splice(dup,1);if(st.auto!=null&&dup<st.auto)st.auto--;dirty=Math.max(dirty,1)}
const at=head();st.q.splice(at,0,id);if(st.auto!=null)st.auto=Math.max(st.auto,at)+1;if(who)(st.by=st.by||{})[id]=who;st.pq=(st.pq||0)+1;keepQ();if($('#sheet').dataset.k=='queue')queue();
try{await api('/me/player/queue?uri='+encodeURIComponent(uri(id)),'POST')}catch(e){st.pq=Math.max(0,st.pq-1);if(e.status!=404){why(e);const k=st.q.indexOf(id,st.i+1);if(k>0)st.q.splice(k,1);if(st.auto!=null)st.auto--;keepQ();if($('#sheet').dataset.k=='queue')queue();return false}dirty=2}arm();return true}
function qShuffle(){st.sh=!st.sh;const a=head(),z=st.auto==null?st.q.length:Math.max(a,st.auto);let up=st.q.slice(a,z);if(st.sh){st.ord=up.slice();up=weighted(up,1e5,Math.random,()=>1)}else if(st.ord){const s=new Set(up);up=[...st.ord.filter(x=>s.delete(x)),...s]}st.q.splice(a,z-a,...up);tools();edited()}
const qrow=(id,i)=>row(id,'queue',i,`<button class="rnd" data-act="rmq" data-i="${i}" aria-label="Remove">${ic('x')}</button>${mode=='sp'&&i<head()?'':`<span class="grip" data-i="${i}" aria-label="Drag to move">${ic('queue')}</span>`}`).replace('</b><span>',(st.by||{})[id]&&i<head()?`</b><span>Added by ${esc(st.by[id])}, `:'</b><span>');
function queue(){const old=$('#sheet').dataset.k=='queue'&&$('#sheet .scroll'),y=old?old.scrollTop:0,sp2=mode=='sp';if(sp2&&st.ctx)return ctxQueue();L.queue=st.q;const a=st.i+1,z=sp2&&st.auto!=null?Math.max(a,Math.min(st.auto,st.q.length)):st.q.length,mine=st.q.slice(a,Math.min(z,a+150)),auto=st.q.slice(z,z+60);
sheet(`<div class="qh"><h3>Queue</h3><button class="rnd" data-act="page" data-p="party" aria-label="Party" style="margin-left:auto;margin-right:6px">${ic('party')}</button><button class="btn glass press" data-act="clearq"${st.q.length>a?'':' disabled'}>Clear queue</button></div><div class="scroll">${st.id?`<p class="lbl">Playing now</p>${row(st.id,'now',0,' ')}`:''}${mine.length?`<p class="lbl">Next up</p><div class="qs">${mine.map((id,j)=>qrow(id,a+j)).join('')}</div>`:''}${sp2?`${sw('auto','Keep playing','Void picks similar songs when your queue runs out')}${auto.length?`<p class="lbl">Picked for you. Swipe a song right to add it to your queue.</p><div class="qs">${auto.map((id,j)=>qrow(id,z+j)).join('')}</div>`:''}`:''}${!mine.length&&!auto.length?'<p class="lbl">Nothing after this song.</p>':''}</div>`);$('#sheet').dataset.k='queue';$('#sheet .scroll').scrollTop=y}
function ctxQueue(){sheet('<h3>Queue</h3><div class="scroll" id="qs"></div>');$('#sheet').dataset.k='queue';spQueue()}
/* drag a song by its handle */
document.addEventListener('pointerdown',e=>{const g=e.target.closest&&e.target.closest('.grip');if(!g)return;e.preventDefault();const r=g.closest('.s'),i=+g.dataset.i,y0=e.clientY,sc=$('#sheet .scroll'),s0=sc.scrollTop;let dy=0,raf;r.classList.add('drag');g.setPointerCapture(e.pointerId);N.tap();
const mv=v=>{dy=v.clientY-y0+sc.scrollTop-s0;r.style.transform=`translateY(${dy}px)`;const b=sc.getBoundingClientRect();if(v.clientY<b.top+50)sc.scrollTop-=9;if(v.clientY>b.bottom-50)sc.scrollTop+=9},end=()=>{g.removeEventListener('pointermove',mv);r.classList.remove('drag');r.style.transform='';const n=Math.round(dy/RH);if(!n)return;const max=(mode=='sp'?st.q.length:st.q.length)-1,to=Math.max(mode=='sp'?head():st.i+1,Math.min(max,i+n));act.moveq(i,to)};
g.addEventListener('pointermove',mv);g.addEventListener('pointerup',end,{once:true});g.addEventListener('pointercancel',()=>{dy=0;end()},{once:true})});
/* ---------- sleep timer ---------- */
let zz=null;const slLabel=()=>!zz?'':zz.until?`Sleeping in ${Math.max(1,Math.ceil((zz.until-Date.now())/6e4))} min`:zz.left?`Stops after ${pl(zz.left+1,'song')}`:'Stops after this song';
function sleepLeft(){let t=(st.d||(S[st.id]||{}).d||0)-pos();for(let k=1;k<=zz.left;k++)t+=(S[st.q[st.i+k]]||{d:21e4}).d;return t}
function sleepAim(){if(!zz)return;if(zz.until)N.sleepAt(zz.until,true,'Music stops at '+new Date(zz.until).toLocaleTimeString([],{hour:'numeric',minute:'2-digit'}));else N.sleepAt(st.p?Date.now()+Math.max(500,sleepLeft()-900):Date.now()+216e5,false,slLabel())}
function sleepSet(o){zz=o;if(o){sleepAim();if(!$('#now').classList.contains('up'))toast(slLabel())}else{N.sleepOff();toast('Sleep timer off')}player()}
function sleepSee(){if(!zz||zz.until)return;if(st.id&&st.id!=zz.id){zz.id=st.id;if(--zz.left<0){N.sleepNow();return}}sleepAim()}
async function sleepBeat(){if(!zz||zz.until)return;zz.b=(zz.b||0)+1;if(mode=='sp'&&(zz.b%3==0||sleepLeft()<5e4)){try{const j=await api('/me/player');if(j&&j.item)spState(j)}catch(e){}}sleepSee()}
function slept(){zz=null;if(mode=='yt'&&st.p){st.p=false;N.ytPress('pause',0)}if(mode=='sp'&&st.p){st.ms=pos();st.p=false;api('/me/player/pause','PUT').catch(()=>{})}player()}
function sleepSheet(){const o=(a,t,on)=>`<button class="pill${on?' on':''}" data-act="sleep" ${a}>${t}</button>`;sheet(`<h3>Sleep timer</h3>${zz?`<p class="lbl">${slLabel()}</p>`:''}<p class="lbl">After songs</p><div class="pills">${o('data-n="0"','This song')}${o('data-n="4"','5 songs')}${o('data-n="9"','10 songs')}</div><p class="lbl">After time</p><div class="pills">${[15,30,45,60].map(m=>o(`data-m="${m}"`,m+' min')).join('')}</div><div class="sl"><label>Choose a time<em id="sm">${cfg.nap} min</em></label><input type="range" data-cfg="nap" aria-label="Minutes" min="5" max="180" step="5" value="${cfg.nap}" style="--v:${(cfg.nap-5)/175*100}%"></div><div class="btns">${zz?'<button class="btn glass press" data-act="sleepoff">Turn off</button>':''}<button class="btn sun press" data-act="sleep" data-own="1">Start timer</button></div>`)}
/* ---------- a bigger library, 3,000 songs at a time ---------- */
let imp=null;function impNote(){const e=$('#imp');if(e)e.textContent=imp?`Adding songs: ${imp.n.toLocaleString('en-IN')} of 3,000. Keep Void open.`:`${pl(spPool().length,'song')} in Void now. Your likes and playlists come first, then similar music.`}
async function addMore(){if(!on())return toast('Connect Spotify first');if(imp){imp.stop=true;return toast('Stopping')}imp={n:0};impNote();const have=new Set(spPool()),names=new Set([...have].map(tkey)),I=spc.imp=spc.imp||{liked:50,pl:{},done:{}};spc.extra=spc.extra||[];let since=0,why0='';
const take=q=>{for(const i of q){if(imp.n>=3000)break;const t=tkey(i);if(have.has(i)||names.has(t))continue;have.add(i);names.add(t);spc.extra.push(i);imp.n++;since++}impNote();if(since>=400){since=0;poolDirty();saveMeta()}};
const get=async p=>{for(let k=0;;k++)try{await wait(260);return await api(p)}catch(e){if(e.status==429&&k<3&&(e.after||5)<=60){await wait((e.after||5)*1000+500);continue}throw e}},go=()=>imp.n<3000&&!imp.stop;
try{while(go()&&I.liked>=0){const j=await get('/me/tracks?limit=50&offset='+I.liked);take(ids(j.items));I.liked=j.next?I.liked+50:-1}
for(const p of spc.pls){while(go()&&(I.pl[p.id]||0)>=0){let j;try{j=await get(`/playlists/${p.id}/items?limit=50&offset=${I.pl[p.id]||0}`)}catch(e){if(e.status==403||e.status==404){I.pl[p.id]=-1;break}throw e}take(ids(j.items));I.pl[p.id]=j.next?(I.pl[p.id]||0)+50:-1}}
let seeds=uniq([...topArtists(),...spPool().map(i=>SP[i].an)]);for(let k=0;go()&&k<seeds.length;k++){const a=seeds[k];if(!a||I.done[a])continue;const j=await get('/search?type=playlist&limit=10&q='+encodeURIComponent(a));
for(const p of j.playlists.items.filter(p=>p&&(p.owner||{}).id!='spotify')){if(!go())break;if(I.done[p.id])continue;I.done[p.id]=1;try{for(const o of[0,50]){const x=await get(`/playlists/${p.id}/items?limit=50&offset=${o}`);take(ids(x.items));if(!x.next||!go())break}}catch(e){if(e.status!=403&&e.status!=404)throw e}}
if(go()){I.done[a]=1;if(k>seeds.length-5)seeds=uniq([...seeds,...spc.extra.slice(-300).map(i=>SP[i].an)])}}}catch(e){why0=e.status==429?'Spotify needs a rest. Tap again later to carry on.':'Stopped early: '+(e.msg||'no connection')}
const n=imp.n;imp=null;poolDirty();setSongs();saveMeta();impNote();toast(why0&&!n?why0:`Added ${pl(n,'song')}${why0?'. '+why0:''}`)}
/* ---------- Home never ends ---------- */
let fn=0,fwait=0,farts=null;const BLN={};
const cards=q=>`<div class="row">${q.map(i=>albCard(i,S[i].t,S[i].a,'one',i)).join('')}</div>`,quick=(k,q)=>`<div class="rows">${q.map((id,i)=>row(id,k,i)).join('')}</div>`;
const MOODS=['Late night drive','Rainy day','Deep focus','Slow morning','Gym energy','Road trip','Indie evening','Lo-fi','Old favourites','Party','Acoustic','Heartbreak','Instrumental','Festival','Chill','Throwback'];
function nextArtist(){if(!farts){farts={q:topArtists(),seen:new Set()}}let a;while((a=farts.q.shift())&&farts.seen.has(a));if(!a){let all=uniq(Object.values(SP).map(x=>x.an)).filter(x=>x&&!farts.seen.has(x));if(!all.length){farts.seen.clear();all=uniq(Object.values(SP).map(x=>x.an)).filter(Boolean)}a=all[Math.floor(Math.random()*all.length)]}farts.seen.add(a);return a}
async function section(n){const kind=n%8,rn=()=>Math.random(),lib=spPool();
if(kind==0||kind==4){const a=nextArtist(),q=(await crowd(a)).filter(i=>S[i]&&SP[i].an!=a&&!lib.includes(i));for(const i of q.slice(0,30))if(farts.q.length<60)farts.q.push(SP[i].an);const p=weighted(q,14,rn,()=>1);return p.length>3?`<h2>${kind?'Fans of':'Because you play'} ${esc(a)}${kind?' also love':''}</h2>${cards(p)}`:''}
if(kind==1){const q=weighted(lib,5,rn,i=>(Date.now()-last(i)>14*864e5?3:.3));L['fq'+n]=q;return q.length?`<h2>Remember these?</h2>${quick('fq'+n,q)}`:''}
if(kind==2){const a=nextArtist(),s=lib.concat(spc.found).map(i=>SP[i]).find(x=>x&&x.an==a&&x.ar);if(!s)return'';const j=await api(`/artists/${s.ar}/albums?include_groups=album,single&limit=10`);return j.items.length?`<h2>More from ${esc(a)}</h2><div class="row">${j.items.map(x=>spCard('spal',x.id,x.name,(x.release_date||'').slice(0,4),im(x))).join('')}</div>`:''}
if(kind==3){const a=nextArtist(),b=nextArtist(),[x,y]=await Promise.all([crowd(a),crowd(b)]),q=[],p=weighted(x,20,rn,()=>1),r=weighted(y,20,rn,()=>1);for(let i=0;i<20;i++){p[i]&&q.push(p[i]);r[i]&&q.push(r[i])}const k='b'+n;BLN[k]={n:a+' × '+b,d:'Two artists you like, blended into one mix',q:uniq(q)};return q.length>6?`<h2>Blend</h2><button class="wide press" data-act="page" data-p="blend" data-key="${k}"><div class="art">${wave(a)}</div><div class="art">${wave(b)}</div><div class="tx"><b>${esc(a)}</b><b>× ${esc(b)}</b></div></button>`:''}
if(kind==5){const m=MOODS[Math.floor((n/8+new Date().getDate())%MOODS.length)],j=await api('/search?type=playlist&limit=10&q='+encodeURIComponent(m));const p=j.playlists.items.filter(Boolean);return p.length?`<h2>${m}</h2><div class="row">${p.map(x=>spCard('sppl',x.id,x.name,(x.owner||{}).display_name||'',im(x))).join('')}</div>`:''}
if(kind==6){const y=new Date().getFullYear()-1-Math.floor(rn()*30),q=await yearSongs(y,1);return q.length?`<h2>Back in ${y}</h2>${cards(q.slice(0,14))}`:''}
const q=weighted(spc.found.filter(i=>S[i]),5,rn,()=>1);L['fq'+n]=q;return q.length?`<h2>Not in your library yet</h2>${quick('fq'+n,q)}`:''}
/* Local sections need no internet, so the bottom can never be reached. Spotify sections are made ahead and slipped in between. */
let feedA=[],readyS=[],making=false,ln=0;
function localSection(){const lib=poolIds(),r=Math.random,k=ln++,q=n=>weighted(lib,n,r,i=>Date.now()-last(i)>6048e5?2:.6);
switch(k%6){case 0:return`<h2>${['From your library','Give these a spin','Worth another listen','Out of the blue'][k/6%4]}</h2>${cards(q(12))}`;
case 1:{const m={};for(const i of lib)(m[S[i].an]=m[S[i].an]||[]).push(i);const a=Object.keys(m).filter(x=>m[x].length>3);if(a.length){const n=a[Math.floor(r()*a.length)];return`<h2>All about ${esc(n)}</h2>${cards(weighted(m[n],12,r,()=>1))}`}}
case 2:{const x=q(5);L['lq'+k]=x;return`<h2>${['Remember these?','Quick five','Right now, maybe'][Math.floor(k/6)%3]}</h2>${quick('lq'+k,x)}`}
case 3:{const m={};for(const i of q(60))if(S[i].ai)m[S[i].ai]=S[i];return`<h2>Albums on your shelf</h2><div class="row">${Object.values(m).slice(0,10).map(s=>spCard('spal',s.ai,s.al,s.an,s.big)).join('')}</div>`}
case 4:{const x=q(40),a=uniq(x.map(i=>S[i].an)).slice(0,3).join(', '),b='l'+k;BLN[b]={n:'Mix '+(Math.floor(k/6)+1),d:a+' and more',q:x};return`<h2>A mix from your songs</h2><button class="wide press" data-act="page" data-p="blend" data-key="${b}"><div class="art">${pic(cfg.grey?'':S[x[0]].img,160,'m'+k)}</div><div class="art">${pic(cfg.grey?'':(S[x[1]]||S[x[0]]).img,160,'n'+k)}</div><div class="tx"><b>Mix ${Math.floor(k/6)+1}</b><span>${esc(a)} and more</span></div></button>`}
default:{const m={};for(const i of q(80))if(S[i].ar)m[S[i].ar]=S[i];return`<h2>Artists to revisit</h2><div class="row">${Object.values(m).slice(0,10).map(s=>spCard('spar',s.ar,s.an,'Artist',s.big)).join('')}</div>`}}}
async function makeAhead(){if(making||readyS.length>=5||!on()||document.hidden||Date.now()<fwait)return;making=true;try{const h=await Promise.race([section(fn++),wait(12000).then(()=>'')]);if(h)readyS.push(h)}catch(e){if(e&&e.status==429)fwait=Date.now()+(e.after||30)*1000;else fwait=Date.now()+4000}making=false;if($('#feed'))setTimeout(makeAhead,500)}
const secHtml=s=>`<section class="fs"${s.ht?` style="height:${s.ht}px"`:''}>${s.ht?'':s.h}</section>`,feedHtml=()=>feedA.map(secHtml).join('');
function feedFill(){const f=$('#feed'),e=$('#fend');if(!f||!(on()||cfg.yt)||poolIds().length<(cfg.yt?6:1))return;const vh=innerHeight;let guard=0;
while(e.getBoundingClientRect().top<vh*5&&guard++<24){const h=(guard<3||feedA.length%3!=2)&&readyS.length?readyS.shift():localSection();if(/<div class="row"><\/div>/.test(h))continue;const s={h};feedA.push(s);f.insertAdjacentHTML('beforeend',secHtml(s))}
/* sections far away are emptied, and refilled when you come back */
if(feedA.length>14){const els=f.children,y=[...els].map(x=>x.getBoundingClientRect());for(let i=0;i<els.length;i++){const s=feedA[i],far=y[i].bottom<-vh*6||y[i].top>vh*9;if(far&&!s.ht){s.ht=Math.round(y[i].height);els[i].style.height=s.ht+'px';els[i].innerHTML=''}else if(!far&&s.ht){s.ht=0;els[i].innerHTML=s.h;els[i].style.height=''}}}
makeAhead()}
function feedReset(){feedA=[];readyS=[]}
let fl=0;function feedLook(){if(!fl)fl=requestAnimationFrame(()=>{fl=0;feedFill()})}
/* ---------- time machine ---------- */
async function yearSongs(y,pages){const a=weighted(topArtists().slice(0,20),pages,Math.random,()=>1),r=await Promise.all([...Array(pages)].map((_,i)=>api(`/search?type=track&limit=10&offset=${i*10}&q=`+encodeURIComponent('year:'+y))).concat(a.map(n=>api('/search?type=track&limit=10&q='+encodeURIComponent(`artist:"${n}" year:${y}`)))));return weighted(uniq(r.flatMap(j=>ids(j.tracks.items))),60,Math.random,()=>1)}
const morePages={blend(k){const b=BLN[k]||{n:'Blend',d:'',q:[]};return cover(`<div class="art">${wave(b.n)}</div>`,b.n,b.d,k,b.q)},
time(){const y=new Date().getFullYear();return`<div class="head">${bk}<h1>Time machine</h1></div><div class="yr" id="yr">${cfg.year}</div><div class="sl"><input type="range" data-cfg="year" aria-label="Year" min="1960" max="${y}" step="1" value="${cfg.year}" style="--v:${(cfg.year-1960)/(y-1960)*100}%"></div><div class="btns"><button class="btn sun press" data-act="travel">${ic('play')}Play this year</button></div><p class="lbl">Hits from that year, mixed with artists you like.</p>`}};
const moreAct={clearq(){if(mode=='sp'){gone.push(...st.q.slice(st.i+1,head()));st.pq=0;st.q=st.q.slice(0,st.i+1);st.auto=st.i+1;st.ord=null;fill();edited()}else for(let i=st.q.length-1;i>st.i;i--)N.remove(i);toast('Queue cleared')},
rmq(d){const i=+d.i;if(mode!='sp')return N.remove(i);if(i<head()){gone.push(st.q[i]);st.pq--}st.q.splice(i,1);if(st.auto!=null&&i<st.auto)st.auto--;edited()},
moveq(i,to){if(mode!='sp')return queue();const[x]=st.q.splice(i,1);st.q.splice(to,0,x);if(st.auto!=null){if(i>=st.auto&&to<=st.auto)st.auto++;else if(i<st.auto&&to>=st.auto)st.auto--}edited()},
sleeps:sleepSheet,sleep(d){shut();if(!st.id)return toast('Play something first');sleepSet(d.n!=null?{left:+d.n,id:st.id}:{until:Date.now()+(d.own?cfg.nap:+d.m)*6e4})},sleepoff(){shut();sleepSet(null)},addmore:addMore,
async travel(d,b){b.disabled=true;try{const q=await yearSongs(cfg.year,3);q.length?seq(q,0):toast('Spotify found nothing for '+cfg.year)}catch(e){why(e)}b.disabled=false},fx(){if(!N.fx())toast('This phone has no sound effects page')}};
const moreApp={beat(){sleepBeat()},edge:heldEdge,slept,sleepoff(){zz=null;player()}};
/* Covers for mixes: patterns in black and white, real album art in colour. */
const mixArt=m=>{const q=uniq((m.q||[]).map(i=>S[i]).filter(s=>s&&s.img).map(s=>s.img)).slice(0,4);return cfg.grey||!q.length?wave(m.id||m.n):q.length<4?pic(q[0],360,m.n):`<div class="c4">${q.map(u=>pic(u,200,m.n)).join('')}</div>`};
/* ---------- swipe a song right to queue it ---------- */
(()=>{let r=null,x0,y0,dx=0,go=false;
document.addEventListener('touchstart',e=>{if(e.touches.length>1||e.target.closest('.grip,input,#rail'))return;const t=e.target.closest('.s[data-id]');if(!t||t.dataset.k=='now'||(t.dataset.k=='queue'&&(mode!='sp'||+t.dataset.i<(st.auto==null?1e9:st.auto))))return;r=t;x0=e.touches[0].clientX;y0=e.touches[0].clientY;dx=0;go=false},{passive:true});
document.addEventListener('touchmove',e=>{if(!r)return;const x=e.touches[0].clientX-x0,y=e.touches[0].clientY-y0;if(!go){if(Math.abs(y)>9||x<-9){r=null;return}if(x<12)return;go=true;r.classList.add('sw1')}
if(e.cancelable)e.preventDefault();const was=dx>84;dx=Math.max(0,x);const v=dx<110?dx:110+(dx-110)*.25;r.style.setProperty('--sx',v+'px');const on1=dx>84;if(on1!=was){r.classList.toggle('sw2',on1);if(on1)N.tap()}},{passive:false});
const end=()=>{if(!r)return;const t=r;r=null;if(!go)return;const yes=dx>84,id=t.dataset.id;t.style.setProperty('--sx','0px');setTimeout(()=>t.classList.remove('sw1','sw2'),180);addEventListener('click',eat,{capture:true,once:true});setTimeout(()=>removeEventListener('click',eat,true),60);if(yes)Promise.resolve(ctl.insert(id,false)).then(v=>{if(v)toast('Added to queue')})},eat=e=>{e.stopPropagation();e.preventDefault()};
document.addEventListener('touchend',end);document.addEventListener('touchcancel',()=>{dx=0;end()})})();
