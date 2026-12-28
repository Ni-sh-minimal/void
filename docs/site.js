'use strict';{
const $=s=>document.querySelector(s),$$=s=>[...document.querySelectorAll(s)],calm=matchMedia('(prefers-reduced-motion:reduce)').matches,cl=(v,a=0,b=1)=>Math.max(a,Math.min(b,v)),ez=t=>t<.5?4*t*t*t:1-(-2*t+2)**3/2,TAU=Math.PI*2;
document.documentElement.classList.add('js');
const I={play:'<path class="f" d="M7 4.800c0-.9 1-1.500 1.800-1l11 6.900c.8.5.8 1.600 0 2.100l-11 6.900c-.8.5-1.800-.1-1.800-1z"/>',pause:'<rect class="f" x="5.500" y="4" width="5" height="16" rx="1.200"/><rect class="f" x="13.500" y="4" width="5" height="16" rx="1.200"/>',next:'<path class="f" d="M4 5v14l10-7zM16 5h3v14h-3z"/>',prev:'<path class="f" d="M20 5v14L10 12zM5 5h3v14H5z"/>',plus:'<path d="M12 5v14M5 12h14"/>',x:'<path d="M7 7l10 10M17 7L7 17"/>',grip:'<path d="M5 9h14M5 15h14"/>',up:'<path d="M6 14l6-6 6 6"/>',dn:'<path d="M6 10l6 6 6-6"/>'},ic=k=>`<svg class="ic" viewBox="0 0 24 24" aria-hidden="true">${I[k]}</svg>`;
let tt;const toast=m=>{const e=$('#toast');e.textContent=m;e.classList.add('up');clearTimeout(tt);tt=setTimeout(()=>e.classList.remove('up'),2200)};

/* ---------- the bars ----------
   One set of rounded bars makes every picture on the site. A shape is a list of [x, y, width, height, rotation, brightness, roundness]
   around a centre, where 1 is the size of the picture. u runs from 0 to 1 while a section is held on screen. */
const N=400,K=7;
const norm=(L,o)=>{const m=L.length;for(let i=0;i<N;i++){const b=L[Math.floor(i*m/N)],j=i*K;o[j]=b[0];o[j+1]=b[1];o[j+2]=b[2];o[j+3]=b[3];o[j+4]=b[4]||0;o[j+5]=b[5]==null?1:b[5];o[j+6]=b[6]==null?1:b[6]}return o};
/* Fills any outline with lines, like the covers in the app. */
const scan=(inside,rows=44,rot=0)=>{const L=[],p=1/rows,S=150,c=Math.cos(rot),s=Math.sin(rot);for(let r=0;r<rows;r++){const y=-.5+(r+.5)*p;let a=null;for(let k=0;k<=S;k++){const x=-.5+k/S,on=k<S&&inside(x,y);if(on&&a==null)a=x;if(!on&&a!=null){const w=x-a,m=(x+a)/2;L.push([m*c-y*s,m*s+y*c,w,p*.66,rot]);a=null}}}return L.length?L:[[0,0,0,0]]};
const moon=f=>(x,y)=>{const R=.47;if(x*x+y*y>R*R)return false;const e=Math.sqrt(R*R-y*y)*Math.cos(Math.PI*f);return x<-e};
const Q=[.62,.48,.7,.4,.56,.66,.5],WD=[[.2,.12,.24,.1],[.16,.3,.14],[.26,.1,.2,.16],[.12,.22,.28],[.3,.14,.18],[.18,.1,.16,.2]],MO=[.42,.5,.38,.62,.55,.7,.48,.82,.66,.58,.9,1];
const rr=(x,y,h,r)=>{const a=Math.max(Math.abs(x)-h+r,0),b=Math.max(Math.abs(y)-h+r,0);return Math.abs(x)<=h&&Math.abs(y)<=h&&a*a+b*b<=r*r},PIP={1:[[0,0]],2:[[-1,-1],[1,1]],3:[[-1,-1],[0,0],[1,1]],4:[[-1,-1],[1,-1],[-1,1],[1,1]],5:[[-1,-1],[1,-1],[0,0],[-1,1],[1,1]],6:[[-1,-1],[1,-1],[-1,0],[1,0],[-1,1],[1,1]]};
const crescent=(cx,cy,q)=>(x,y)=>x*x+y*y<.22&&(x-cx)**2+(y-cy)**2>q*q;
let intro=calm?1:0;
const SH={
crescent:{halo:1,f:(t,u)=>{const k=1-ez(cl(intro)),d=k*1.15;return scan(crescent(.052+d*.7,-.052-d*.7,.427),46)}},
queue:{halo:.35,f:(t,u)=>{const L=[],s=ez(cl(u*1.5-.15));for(let r=0;r<6;r++){const pick=r==4,to=1;let y=-.4+r*.16;if(r>=1&&r<4)y+=.16*s;if(pick)y=-.4+.64-(.48)*s;const x=pick?Math.sin(s*Math.PI)*.16:0,a=r==0?1:pick?1:.62;for(let k=0;k<7;k++)L.push([-.42+x,y-.048+k*.016,.108,.012,0,a,.6]);const w=Q[r],wv=r==0?.012*Math.sin(t*5):0;L.push([-.32+w/2+x,y-.024,w,.026,0,a]);L.push([-.32+w*.3+x,y+.028,w*.6,.016,0,a*.5]);if(r==0)for(let k=0;k<5;k++)L.push([.36+k*.026,y,.012,.03+.05*Math.abs(Math.sin(t*4+k*1.3))+wv,0,1])}return L}},
sing:{halo:.4,f:(t,u)=>{const L=[],pos=u*4.2+.6,h=.16;WD.forEach((l,r)=>{let x=-.48;const y=-.02+(r-pos+.5)*h*1.05,n=Math.floor(pos)==r,tot=l.reduce((a,b)=>a+b+.03,0),fx=-.48+tot*(pos%1);for(const w of l){const e=Math.max(0,1-Math.abs(y)*1.9);if(n){const c=cl((fx-x)/w);if(c>0)L.push([x+w*c/2,y,w*c,.092,0,1,.55]);if(c<1)L.push([x+w*c+w*(1-c)/2,y,w*(1-c),.092,0,.42,.55])}else L.push([x+w/2,y,w,.075,0,.34*e,.55]);x+=w+.03}});return L}},
party:{inv:1,still:1,f:()=>QR.map(b=>[(b[0]-QN/2)/QN*.92,(b[1]-QN/2)/QN*.92,b[2]/QN*.92,b[3]/QN*.92,0,1,b[4]])},
roll:{halo:.6,f:(t,u)=>{const n=[5,2,6,3,1,4][Math.min(5,Math.floor(u*5.99))],k=u*5.99%1,a=-.2+Math.floor(u*5.99)*.5*0+Math.sin(ez(k)*Math.PI)*.5,P=PIP[n],h=.36;return scan((x,y)=>rr(x,y,h,.1)&&!P.some(p=>(x-p[0]*.185)**2+(y-p[1]*.185)**2<.0034),42,a)}},
orbit:{halo:.5,f:(t,u)=>{const L=[],a=u*TAU*1.5+t*.7-1.6;for(let i=0;i<72;i++){const g=i/72*TAU,x=Math.cos(g)*.46,y=Math.sin(g)*.46;let d=(g-a)%TAU;if(d<0)d+=TAU;const e=1-d/TAU,near=Math.max(0,1-Math.min(d,TAU-d)*1.6);L.push([x,y,.012,.018+.085*near+.02*Math.abs(Math.sin(t*3+i)),g+Math.PI/2,.25+.75*Math.max(near,0)])}for(const b of scan((x,y)=>x*x+y*y<.0225||(Math.abs(Math.abs(x)-.185)<.022&&Math.abs(y)<.075),34))L.push(b);return L}},
sleep:{halo:.8,f:(t,u)=>scan(moon(.94-u*.84),44)},
look:{halo:.3,f:(t,u)=>{const L=[],n=19,ox=(-.45+u*.9),oy=.12*Math.sin(u*5);for(let i=0;i<n;i++)for(let j=0;j<n;j++){let x=-.48+i/(n-1)*.96,y=-.48+j/(n-1)*.96;const dx=x-ox,dy=y-oy,d=Math.hypot(dx/1.7,dy),e=Math.max(0,1-d/.17);const r=.008+.02*e+.006*Math.sin(t*1.4+(i+j)*.5);L.push([x+dx*e*1.1,y+dy*e*1.1,r,r,0,.45+.55*e])}return L}},
year:{halo:.35,f:(t,u)=>{const L=[];MO.forEach((v,i)=>{const g=ez(cl(u*2.4-i*.09+.25)),h=Math.max(.045,v*.86*g),b=12;for(let k=0;k<1;k++)L.push([-.46+i*.0836,.44-h/2,.045,h,0,i==11?1:.5])});return L}},
disc:{halo:1.2,f:(t,u)=>scan((x,y)=>x*x+y*y<.22,46).map(b=>(b[5]=.2,b))}};
for(const k in SH)SH[k].buf=new Float32Array(N*K);
const cv=$('#field'),cx=cv.getContext('2d'),halo=$('#halo'),cur=new Float32Array(N*K),des=new Float32Array(N*K);let W=0,H=0,dpr=1,px=-1e4,py=-1e4,inv=0,hl=0,hx=0,hy=0,born=performance.now(),first=true,soft=0;
const place=p=>{if(W>=900)return p=='h'?[.5*W,.38*H,Math.min(W*.5,H*.68)]:p=='c'?[.5*W,.47*H,Math.min(W*.6,H*.82)]:[(p=='l'?.28:.715)*W,.48*H,Math.min(W*.4,H*.7)];return p=='h'?[.5*W,.35*H,Math.min(W*.9,H*.5)]:p=='c'?[.5*W,.45*H,Math.min(W*.9,H*.55)]:[.5*W,.315*H,Math.min(W*.84,H*.45)]};
const size=()=>{W=innerWidth;H=innerHeight;dpr=Math.min(devicePixelRatio||1,2);cv.width=W*dpr;cv.height=H*dpr;meas();lenses()};
let secs=[];const meas=()=>{secs=$$('#home .sc').map(e=>({e,top:e.offsetTop,h:e.offsetHeight,s:e.dataset.s,p:e.dataset.p}))};
let view='home';
/* Where the scroll is: shape a, shape b, how far between them, and u inside each. */
const where=()=>{const y=scrollY;if(view!='home'){const f=SH[view]?view:'crescent',u=calm?.5:cl(y/(H*.8))*.6+.34;return{a:f,b:f,m:0,ua:u,ub:u,pa:W>=900?'l2':'r',pb:W>=900?'l2':'r',fade:cl(1-(y-H*.35)/(H*.5))}}
let k=0;for(let i=0;i<secs.length;i++)if(y>=secs[i].top-1)k=i;const s=secs[k],n=secs[Math.min(k+1,secs.length-1)],end=s.top+s.h-H,u=cl((y-s.top)/Math.max(1,s.h-H)),m=k==secs.length-1?0:cl((y-end)/Math.max(1,n.top-end));const lastFade=k==secs.length-1?cl(1-(y-end)/(H*.6)):1;return{a:s.s,b:n.s,m,ua:u,ub:0,pa:s.p,pb:n.p,k,fade:lastFade}};
const spot=p=>p=='l2'?[.755*W,.43*H,Math.min(W*.38,H*.66)]:place(p);
let lastT=0;
const frame=now=>{const t=now/1000,dt=Math.min(.05,t-lastT);lastT=t;if(!calm&&intro<1)intro=cl((now-born-250)/1700);const w=where(),A=SH[w.a],B=SH[w.b];const build=(S,u)=>{if(S.still&&S.done)return S.buf;S.done=1;return norm(S.f(calm?1:t,u),S.buf)};
const a=build(A,w.ua),b=w.a==w.b?a:build(B,w.ub),pa=spot(w.pa),pb=spot(w.pb),mm=calm?(w.m>.5?1:0):w.m;
for(let i=0;i<N;i++){const j=i*K,d=(i*61%N)/N,e=mm?ez(cl(mm*1.7-d*.7)):0,arc=mm?Math.sin(e*Math.PI):0,sg=i%2?1:-1;
const x0=pa[0]+a[j]*pa[2],y0=pa[1]+a[j+1]*pa[2],x1=pb[0]+b[j]*pb[2],y1=pb[1]+b[j+1]*pb[2];
des[j]=x0+(x1-x0)*e+arc*sg*(.03+d*.09)*W;des[j+1]=y0+(y1-y0)*e+arc*(d-.5)*H*.42;des[j+2]=((a[j+2]*pa[2])*(1-e)+b[j+2]*pb[2]*e)*(1-.62*arc);des[j+3]=((a[j+3]*pa[2])*(1-e)+b[j+3]*pb[2]*e)*(1-.45*arc);des[j+4]=a[j+4]*(1-e)+b[j+4]*e+arc*sg*.8;des[j+5]=(a[j+5]*(1-e)+b[j+5]*e)*w.fade;des[j+6]=a[j+6]*(1-e)+b[j+6]*e}
soft=Math.max(0,soft-dt*1.1);const k=first||calm?1:1-Math.pow(1-(soft>0?.085:.3),dt*60);if(first){first=false}
for(let i=0;i<N*K;i++)cur[i]+=(des[i]-cur[i])*k;
const wi=(mm>.5?B:A).inv?1:0;document.documentElement.classList.toggle('inv',!!wi&&view=='home');inv+=((view=='home'?wi:0)-inv)*(calm?1:.12);
cx.setTransform(dpr,0,0,dpr,0,0);cx.clearRect(0,0,W,H);const g=Math.round(255*(1-inv));
const steps=new Map();for(let i=0;i<N;i++){const j=i*K,al=Math.round(cur[j+5]*20)/20;if(al<=0||cur[j+2]<.3||cur[j+3]<.3)continue;let l=steps.get(al);if(!l)steps.set(al,l=[]);l.push(j)}
for(const[al,l]of[...steps].sort((p,q)=>p[0]-q[0])){cx.fillStyle=`rgba(${g},${g},${g},${al})`;cx.beginPath();for(const j of l){let x=cur[j],y=cur[j+1];const bw=cur[j+2],bh=cur[j+3],r=cur[j+4],dx=x-px,dy=y-py,ds=dx*dx+dy*dy;if(ds<19600&&!calm){const f=(1-Math.sqrt(ds)/140)**2*26,q=Math.sqrt(ds)||1;x+=dx/q*f;y+=dy/q*f}const rd=Math.min(bw,bh)/2*cur[j+6];
if(Math.abs(r)<.004)cx.roundRect(x-bw/2,y-bh/2,bw,bh,rd);else{const c=Math.cos(r),s=Math.sin(r);cx.moveTo(0,0);const P=new Path2D();P.roundRect(-bw/2,-bh/2,bw,bh,rd);tmp.a=c;tmp.b=s;tmp.c=-s;tmp.d=c;tmp.e=x;tmp.f=y;rot.addPath(P,tmp)}}cx.fill();cx.fill(rot);rot=new Path2D()}
const hv=((A.halo||0)*(1-mm)+(B.halo||0)*mm)*w.fade*(view=='home'?1:.7);hl+=(hv-hl)*.1;hx+=(pa[0]+(pb[0]-pa[0])*mm-hx)*(first?1:.12);hy+=(pa[1]+(pb[1]-pa[1])*mm-hy)*.12;halo.style.opacity=(hl*.8*(1-inv)).toFixed(3);halo.style.transform=`translate(${hx.toFixed(1)}px,${hy.toFixed(1)}px) scale(${(.82+.03*Math.sin(t*1.6)).toFixed(3)})`;
if(view=='home'){secs.forEach((s,i)=>s.e.classList.toggle('on',scrollY>s.top-H*.42&&scrollY<s.top+s.h-H*.62))}
for(const f of tick)f(dt,t);if(!document.hidden)raf=requestAnimationFrame(frame)};
let rot=new Path2D(),raf;const tmp=new DOMMatrix(),tick=new Set();
document.addEventListener('visibilitychange',()=>{cancelAnimationFrame(raf);if(!document.hidden)raf=requestAnimationFrame(frame)});
addEventListener('pointermove',e=>{if(e.pointerType=='mouse'){px=e.clientX;py=e.clientY}},{passive:true});document.addEventListener('pointerleave',()=>{px=py=-1e4});

/* ---------- glass edges, the same way the app bends light ---------- */
const chromium=/Chrome\//.test(navigator.userAgent);let lensN=0;
const bend=(el,bev=18,br=.62,sc=44)=>{if(!chromium)return;const w=el.offsetWidth,h=el.offsetHeight;if(!w)return;const id=el.dataset.z||(el.dataset.z='z'+lensN++),r=h/2,c=document.createElement('canvas');c.width=w;c.height=h;const x=c.getContext('2d'),im=x.createImageData(w,h);
for(let j=0;j<h;j++)for(let i=0;i<w;i++){const mx=Math.max(r,Math.min(w-r,i+.5)),dx=i+.5-mx,dy=j+.5-r,l=Math.hypot(dx,dy)||1,e=Math.max(0,1-(r-l)/bev),k=l>r?0:e*e,o=(j*w+i)*4;im.data[o]=128-dx/l*k*127;im.data[o+1]=128-dy/l*k*127;im.data[o+2]=128;im.data[o+3]=255}
x.putImageData(im,0,0);const old=document.getElementById(id);if(old)old.remove();$('#defs').insertAdjacentHTML('beforeend',`<filter id="${id}" x="0" y="0" width="${w}" height="${h}" filterUnits="userSpaceOnUse" color-interpolation-filters="sRGB"><feGaussianBlur in="SourceGraphic" stdDeviation="${br<1?4:1}" result="s"/><feImage href="${c.toDataURL()}" x="0" y="0" width="${w}" height="${h}" result="m"/><feDisplacementMap in="s" in2="m" scale="${sc}" xChannelSelector="R" yChannelSelector="G"/></filter>`);el.style.backdropFilter=`url(#${id}) brightness(${br})`};
const lenses=()=>$$('.lens').forEach(e=>bend(e));

/* ---------- pages ---------- */
const made={},leave={};let homeY=0;const NAMES=$$('article').map(a=>a.id.slice(2));
const route=()=>{const h=location.hash.slice(1),to=NAMES.includes(h)?h:'home';$('#menu').classList.remove('up');$('#tf').setAttribute('aria-expanded','false');const was=view;
if(to!=was){if(was=='home')homeY=scrollY;else if(leave[was])leave[was]();view=to;soft=1.1;$('#home').hidden=to!='home';NAMES.forEach(n=>$('#p-'+n).hidden=n!=to);document.title=to=='home'?'Void music player':$('#p-'+to).dataset.n+' in Void';if(to=='home'){meas();scrollTo({top:h=='get'?$('#get').offsetTop:h=='top'?0:homeY,behavior:'instant'})}else{scrollTo({top:0,behavior:'instant'});if(!made[to]){made[to]=1;demos[to]()}}}
else if(to=='home'&&(h=='top'||h=='get'))scrollTo({top:h=='get'?$('#get').offsetTop:0,behavior:calm?'instant':'smooth'});
$('#th').classList.toggle('on',to=='home');$('#tf').classList.toggle('on',to!='home')};
$('#tf').onclick=()=>{const u=$('#menu').classList.toggle('up');$('#tf').setAttribute('aria-expanded',u)};
document.addEventListener('click',e=>{const a=e.target.closest('a[href^="#"]');if(a&&a.getAttribute('href')==location.hash){e.preventDefault();route()}if(!e.target.closest('#menu,#tf')){$('#menu').classList.remove('up');$('#tf').setAttribute('aria-expanded','false')}});
document.addEventListener('keydown',e=>{if(e.key=='Escape')$('#menu').classList.remove('up')});
$('#dice').onclick=()=>{const d=$('#dice');d.classList.remove('roll');void d.offsetWidth;d.classList.add('roll');const o=NAMES.filter(n=>n!=view);setTimeout(()=>location.hash=o[Math.floor(Math.random()*o.length)],calm?0:420)};

/* ---------- covers, drawn as in the app ---------- */
const rng=s=>{let a=[...s].reduce((h,c)=>Math.imul(h^c.charCodeAt(0),16777619),2166136261);return()=>{a=(a+0x6D2B79F5)|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}};
const wave=(seed,col)=>{const r=rng(seed),iv=r()<.3,hu=Math.floor(r()*360),a=iv?'#fff':col?`hsl(${hu} 70% 30%)`:'#000',b=iv?(col?`hsl(${hu} 80% 42%)`:'#000'):col?`hsl(${(hu+50)%360} 90% 72%)`:'#fff',k=Math.floor(r()*6),x=30+r()*40,y=30+r()*40;let o='';
if(k==0){const q=22+r()*12,t=r()*6.28;o=`<circle cx="50" cy="50" r="${q}" fill="${b}"/><circle cx="${50+Math.cos(t)*5}" cy="${50+Math.sin(t)*5}" r="${q}" fill="${a}"/>`}
else if(k==1)for(let i=1;i<13;i++)o+=`<circle cx="${x}" cy="${y}" r="${i*7}" fill="none" stroke="${b}" stroke-width="${.4+i*.17}"/>`;
else if(k==2){const q=18+r()*14;for(let i=0;i<20;i++){const v=2.5+i*5,h=Math.abs(v-50)<q?Math.sqrt(q*q-(v-50)**2):0;o+=`<path d="M0 ${v}H${50-h}M${50+h} ${v}H100" stroke="${b}"/>`}}
else if(k==3)for(let i=0;i<13;i++)for(let j=0;j<13;j++){const u=4+i*7.7,v=4+j*7.7;o+=`<circle cx="${u}" cy="${v}" r="${cl(Math.hypot(u-x,v-y)/17,.25,2.9).toFixed(2)}" fill="${b}"/>`}
else if(k==4){const h=42+r()*22;o=`<circle cx="50" cy="${h}" r="26" fill="${b}"/><rect y="${h}" width="100" height="100" fill="${a}"/>`;for(let i=0;i<7;i++)o+=`<path d="M${24+i*3} ${h+3+i*4}H${76-i*3}" stroke="${b}" stroke-width="${1.8-i*.2}"/>`}
else for(let i=0;i<9;i++)o+=`<ellipse cx="50" cy="50" rx="38" ry="${11+r()*3}" fill="none" stroke="${b}" stroke-width=".7" transform="rotate(${i*20} 50 50)"/>`;
return'data:image/svg+xml,'+encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" width="300" height="300" viewBox="0 0 100 100"><rect width="100" height="100" fill="${a}"/>${o}</svg>`)};
const SONGS=[['Monsoon Letters','Meera Joshi'],['Slow Train Home','The Paper Boats'],['Saffron Sky','Kavi Rao'],['Paper Lanterns','Nightjar'],['Half Moon Tea','Blue Verandah'],['City Asleep','Kavi Rao'],['Tide Pools','Nightjar'],['Gulmohar','Meera Joshi'],['Last Bus to Surat','The Paper Boats'],['Neon Rain','Blue Verandah'],['Kites in January','Meera Joshi'],['Salt and Static','Nightjar']];
const row=(i,x='',c='')=>`<div class="s ${c}" data-i="${i}"><img class="art" src="${wave(SONGS[i][0])}" alt=""><div><b>${SONGS[i][0]}</b><span>${SONGS[i][1]}</span></div>${x}</div>`,mmss=s=>Math.floor(s/60)+':'+String(Math.floor(s%60)).padStart(2,'0');
/* one song that is always playing, for the queue and party pages */
let clock=72;tick.add(dt=>{clock=(clock+dt)%228;const v=clock/228*100+'%';if(view=='queue'){$('#qb').style.width=v;const t=mmss(clock);if($('#qt').textContent!=t)$('#qt').textContent=t}});

/* ---------- a small tune, made here ---------- */
let ac,out;const audio=()=>{if(!ac){ac=new(window.AudioContext||webkitAudioContext)();out=ac.createGain();out.gain.value=.5;out.connect(ac.destination)}ac.resume();return ac};
const pluck=(f,at,len,to,g=.16)=>{const o=ac.createOscillator(),p=ac.createOscillator(),v=ac.createGain();o.type='triangle';p.type='sine';o.frequency.value=f;p.frequency.value=f*2;v.gain.setValueAtTime(0,at);v.gain.linearRampToValueAtTime(g,at+.012);v.gain.exponentialRampToValueAtTime(.0008,at+len);const q=ac.createGain();q.gain.value=.25;o.connect(v);p.connect(q);q.connect(v);v.connect(to);o.start(at);p.start(at);o.stop(at+len);p.stop(at+len)};
const HZ=n=>440*2**((n-69)/12);

const demos={
queue(){let q=[1,2,3],pk=[4,6,8,9,10];$('#qn').innerHTML=row(0);const add=i=>{pk=pk.filter(x=>x!=i);const rest=SONGS.map((_,n)=>n).filter(n=>n&&!q.includes(n)&&!pk.includes(n)&&n!=i);if(rest.length)pk.push(rest[0]);q.push(i);draw(i);toast(SONGS[i][0]+' added')};
const draw=nw=>{$('#qq').innerHTML=q.map((i,n)=>row(i,`<button class="rd" data-x="${i}" aria-label="Remove ${SONGS[i][0]}">${ic('x')}</button><button class="rd grip" data-g="${n}" aria-label="Move ${SONGS[i][0]}. Use the up and down arrow keys.">${ic('grip')}</button>`,i===nw?'new':'')).join('')||'<p class="sm" style="padding:14px 0">Empty. Void would pick the next song.</p>';$('#qp').innerHTML=pk.map(i=>row(i,`<button class="rd" data-a="${i}" aria-label="Add ${SONGS[i][0]}">${ic('plus')}</button><i class="bk">Add</i>`)).join('')};draw();
$('#qq').onclick=e=>{const b=e.target.closest('[data-x]');if(b){q=q.filter(x=>x!=b.dataset.x);draw()}};$('#qp').onclick=e=>{const b=e.target.closest('[data-a]');if(b)add(+b.dataset.a)};
$('#qq').onkeydown=e=>{const g=e.target.closest('[data-g]'),d=e.key=='ArrowUp'?-1:e.key=='ArrowDown'?1:0;if(!g||!d)return;e.preventDefault();const n=+g.dataset.g,m=n+d;if(m<0||m>=q.length)return;[q[n],q[m]]=[q[m],q[n]];draw();$(`[data-g="${m}"]`).focus()};
$('#qq').onpointerdown=e=>{const g=e.target.closest('[data-g]');if(!g)return;e.preventDefault();const r=g.closest('.s'),n=+g.dataset.g,y0=e.clientY;let m=n;r.classList.add('drag');g.setPointerCapture(e.pointerId);const rows=[...$('#qq').children];g.onpointermove=v=>{const dy=v.clientY-y0;r.style.transform=`translateY(${dy}px)`;m=cl(n+Math.round(dy/64),0,q.length-1);rows.forEach((o,k)=>{if(k!=n)o.style.transform=k>n&&k<=m?'translateY(-64px)':k<n&&k>=m?'translateY(64px)':''})};g.onpointerup=g.onpointercancel=()=>{const[x]=q.splice(n,1);q.splice(m,0,x);draw()}};
$('#qp').onpointerdown=e=>{const r=e.target.closest('.s');if(!r||e.target.closest('button'))return;const x0=e.clientX;let dx=0;const mv=v=>{dx=Math.max(0,v.clientX-x0);if(dx>6){r.classList.add('go');r.style.transform=`translateX(${dx<130?dx:130+(dx-130)*.2}px)`}},up=()=>{removeEventListener('pointermove',mv);removeEventListener('pointerup',up);removeEventListener('pointercancel',no);r.classList.remove('go');r.style.transform='';if(dx>84)add(+r.dataset.i)},no=()=>{dx=0;up()};addEventListener('pointermove',mv);addEventListener('pointerup',up);addEventListener('pointercancel',no)}},

sing(){const T=['Paper boats across the floor','Seven lamps behind the door','Hum the kettle, hum the rain','Count the windows on the train','Fold the evening, start again','Slow and silver, soft and plain','Leave the light on by the lane','Leave the light on by the lane'],D=3.4,TN=[[67,69,72,69,67,64],[67,69,72,74,72,69],[72,74,76,74,72,69],[67,69,72,69,67,62],[64,67,69,72,69,67],[72,74,76,79,76,74],[72,69,67,64,62,64],[67,64,62,60,60,60]],box=$('#lyr div');box.innerHTML=T.map((l,i)=>`<button data-l="${i}">${l}</button>`).join('');const L=[...box.children];let ms=1.4,on=false,off=0,cur=-1,said=-1;
const show=()=>{const t=cl(ms-off,0,T.length*D-.01),n=Math.floor(t/D);if(n!=cur){L.forEach((e,i)=>e.classList.toggle('now',i==n));cur=n;const b=L[n];box.style.transform=`translateY(${$('#lyr').clientHeight*.36-b.offsetTop-b.offsetHeight/2}px)`}L[n].style.setProperty('--f',cl((t%D)/(D*.86))*100+'%')};
const btn=()=>{$('#lp').innerHTML=ic(on?'pause':'play');$('#lp').setAttribute('aria-label',on?'Pause':'Play')};btn();
$('#lp').onclick=()=>{on=!on;if(on)try{audio();said=Math.floor(ms/(D/8))}catch(e){}btn()};box.onclick=e=>{const b=e.target.closest('[data-l]');if(b){ms=b.dataset.l*D+off+.01;said=Math.floor(ms/(D/8))-1;cur=-1;show()}};
const nud=d=>{off=cl(off+d,-1.5,1.5);$('#lo').textContent=Math.abs(off)<.05?'In time':(off<0?'Words ':'Words ')+Math.abs(off).toFixed(1)+' s '+(off<0?'earlier':'later');show()};$('#le').onclick=()=>nud(-.3);$('#ll').onclick=()=>nud(.3);
const f=dt=>{if(view!='sing')return;if(on){ms+=dt;if(ms>=T.length*D){ms=0;said=-1}const s=Math.floor(ms/(D/8));if(s!=said&&ac){said=s;const l=Math.floor(s/8)%T.length,k=s%8,n=TN[l][k];if(n)pluck(HZ(n),ac.currentTime+.01,.9,out,.17);if(k%4==0)pluck(HZ([48,45,41,43][l%4]),ac.currentTime+.01,1.8,out,.15)}}show()};tick.add(f);leave.sing=()=>{on=false;btn()};addEventListener('resize',()=>{cur=-1})},

party(){const P=[['add','Add songs','Search and add to the queue'],['play','Play songs now','Start any song right away'],['pause','Play and pause','Stop and start the music'],['skip','Skip and go back','Next and previous song'],['order','Change the order','Move upcoming songs'],['remove','Remove songs','Take songs out of the queue']],can={add:1};let now=0,q=[2,5,7],sg=[3,9],p=true;
const side=()=>$('#ps').innerHTML=P.map(x=>`<button class="sw" role="switch" aria-checked="${!!can[x[0]]}" data-k="${x[0]}"><div>${x[1]}<span>${x[2]}</span></div><i></i></button>`).join('');
const b=(o,i,k,l,d='')=>`<button class="rd" data-o="${o}" data-i="${i}" aria-label="${l}"${d}>${ic(k)}</button>`;let nk='';
const ph=()=>{const w=k=>k==nk?'pop':'';$('#gn').innerHTML=row(now);$('#gc').innerHTML=(can.skip?`<span class="${w('skip')}">${b('prev',0,'prev','Previous')}</span>`:'')+(can.pause?`<button class="big ${w('pause')}" data-o="pause" aria-label="${p?'Pause':'Play'}">${ic(p?'pause':'play')}</button>`:'')+(can.skip?`<span class="${w('skip')}">${b('next',0,'next','Next')}</span>`:'');
$('#gl').innerHTML=(can.add||can.play?`<p class="lb">Search results</p>`+sg.map(i=>row(i,(can.play?`<span class="${w('play')}" style="flex:none">${b('play',i,'play','Play '+SONGS[i][0])}</span>`:'')+(can.add?`<span class="${w('add')}" style="flex:none">${b('add',i,'plus','Add '+SONGS[i][0])}</span>`:''))).join(''):'<p class="emp">Meera can only watch.</p>')+`<p class="lb">Up next</p>`+q.slice(0,3).map((i,n)=>row(i,(can.order?b('up',n,'up','Move up',n?'':' disabled'):'')+(can.remove?b('rm',n,'x','Remove'):''))).join('');nk=''};side();ph();
$('#ps').onclick=e=>{const s=e.target.closest('[data-k]');if(!s)return;const k=s.dataset.k;can[k]=can[k]?0:1;s.setAttribute('aria-checked',!!can[k]);nk=can[k]?k:'';ph()};
const fresh=()=>{const u=SONGS.map((_,i)=>i).filter(i=>i!=now&&!q.includes(i)&&!sg.includes(i));return u[Math.floor(Math.random()*u.length)]};
$('#gph').onclick=e=>{const s=e.target.closest('[data-o]');if(!s||s.disabled)return;const o=s.dataset.o,i=+s.dataset.i,nm=SONGS[i]?SONGS[i][0]:'';if(o=='pause'){p=!p;toast(p?'Meera pressed play':'Meera paused')}else if(o=='next'){q.push(fresh());now=q.shift();clock=0;toast('Meera skipped')}else if(o=='prev'){clock=0;toast('Meera went back')}else if(o=='play'){sg[sg.indexOf(i)]=fresh();now=i;clock=0;p=true;toast('Meera played '+nm)}else if(o=='add'){sg[sg.indexOf(i)]=fresh();q.unshift(i);toast('Meera added '+nm)}else if(o=='up'){[q[i],q[i-1]]=[q[i-1],q[i]];toast('Meera moved '+SONGS[q[i-1]][0])}else if(o=='rm'){const[x]=q.splice(i,1);q.push(fresh());toast('Meera removed '+SONGS[x][0])}ph()};
let at=clock;tick.add(dt=>{if(view!='party')return;if(!p)clock=at;at=clock;$('#gb').style.width=clock/228*100+'%'})},

roll(){const c=$('#cube'),h=80,F=[[1,''],[6,'rotateY(180deg)'],[2,'rotateY(90deg)'],[5,'rotateY(-90deg)'],[3,'rotateX(90deg)'],[4,'rotateX(-90deg)']],cell=p=>`<u style="grid-area:${p[1]+2}/${p[0]+2}"></u>`;c.innerHTML=F.map(([n,r])=>`<i style="transform:${r} translateZ(${h}px)">${PIP[n].map(cell).join('')}</i>`).join('');
const R={1:[0,0],6:[0,180],2:[0,-90],5:[0,90],3:[-90,0],4:[90,0]};let tn=0,last=-1;const show=i=>$('#pick').innerHTML=row(i,'','new');show(8);
const go=()=>{const n=1+Math.floor(Math.random()*6);tn+=2;c.style.transform=`rotateX(${R[n][0]+360*tn-14}deg) rotateY(${R[n][1]+360*tn+18}deg)`;let i;do i=Math.floor(Math.random()*SONGS.length);while(i==last);last=i;$('#pick').innerHTML='';setTimeout(()=>{show(i);toast(`You rolled ${n}. Playing ${SONGS[i][0]}`)},calm?0:1150)};$('#rb').onclick=c.onclick=go},

orbit(){let a=-Math.PI/2,on=false,held=false,pn,beat=0,nt=0,rp=0;const od=$('#od'),ov=$('#ov'),A=[57,64,69,72,76,72,69,64,53,60,65,69,72,69,65,60,55,62,67,71,74,71,67,62,52,59,64,67,71,67,64,59];const sv=()=>ov.style.setProperty('--v',ov.value+'%');ov.oninput=sv;sv();
const btn=()=>{$('#op').innerHTML=ic(on?'pause':'play');$('#op').setAttribute('aria-label',on?'Pause':'Play')};btn();
$('#op').onclick=()=>{on=!on;if(on){try{audio();if(!pn){pn=ac.createPanner();pn.panningModel='HRTF';pn.distanceModel='linear';pn.rolloffFactor=0;pn.connect(out)}nt=ac.currentTime+.05}catch(e){on=false;toast('This browser cannot play the tune')}}btn()};
const orb=$('#orb'),to=e=>{const r=orb.getBoundingClientRect();a=Math.atan2(e.clientY-r.top-r.height/2,e.clientX-r.left-r.width/2)};orb.onpointerdown=e=>{held=true;orb.setPointerCapture(e.pointerId);to(e)};orb.onpointermove=e=>{if(held)to(e)};orb.onpointerup=orb.onpointercancel=()=>held=false;
const W8=['To your right','Behind, to the right','Behind you','Behind, to the left','To your left','In front, to the left','In front of you','In front, to the right'];$('#ripple').innerHTML='<circle/><circle/><circle/>';const rc=[...$('#ripple').children];
tick.add(dt=>{if(view!='orbit')return;if(!held&&(on||!calm))a+=dt*(.15+ov.value/100*2.2)*(on?1:.35);const x=Math.cos(a),y=Math.sin(a);od.setAttribute('cx',x*92);od.setAttribute('cy',y*92);rp+=dt*(on?1:.25);rc.forEach((c,i)=>{const k=(rp*.7+i/3)%1;c.setAttribute('cx',x*92);c.setAttribute('cy',y*92);c.setAttribute('r',11+k*40);c.setAttribute('stroke-opacity',(on?.6:.2)*(1-k))});const s=W8[((Math.round(a/(Math.PI/4))%8)+8)%8];if($('#os').textContent!=s)$('#os').textContent=s;
if(pn){if(pn.positionX){pn.positionX.value=x*2;pn.positionZ.value=y*2}else pn.setPosition(x*2,0,y*2)}if(on&&ac)while(nt<ac.currentTime+.15){if(nt<ac.currentTime-.3)nt=ac.currentTime+.02;pluck(HZ(A[beat%32]),nt,1.1,pn,.3);if(beat%8==0)pluck(HZ(A[beat%32]-12),nt,2,pn,.3);beat++;nt+=.21}});leave.orbit=()=>{on=false;btn()}},

sleep(){const r=$('#mr'),D=$('#mn'),b=$('#mb');let left=45,run=false;const path=f=>{const R=50,e=R*Math.cos(Math.PI*f);return`M0 ${-R}A${R} ${R} 0 0 0 0 ${R}A${Math.abs(e)} ${R} 0 0 ${e>0?1:0} 0 ${-R}Z`},draw=()=>{const f=cl(left/120);$('#mp').setAttribute('d',left<=0?'':path(Math.max(.02,f)));D.textContent=left>0?mmss(Math.ceil(left*60)):'Good night'};
const sv=()=>r.style.setProperty('--v',(r.value-5)/115*100+'%');r.oninput=()=>{run=false;b.textContent='Start';left=+r.value;sv();draw()};sv();draw();b.onclick=()=>{if(left<=0)left=+r.value;run=!run;b.textContent=run?'Pause':'Start';draw()};
tick.add(dt=>{if(view!='sleep'||!run)return;left-=dt*+r.value/7;if(left<=0){left=0;run=false;b.textContent='Again'}draw()});leave.sleep=()=>{run=false;b.textContent='Start'}},

look(){const w=$('#wall');let g=true;const n=48;const fill=()=>{w.innerHTML=Array.from({length:n},(_,i)=>`<img alt="" draggable="false" src="${wave('cover'+i*7,!g)}">`).join('')+'<div id="lens" class="glass">Drag me</div>';move()};let x=.5,y=.5,idle=true;
const move=()=>{const l=$('#lens');l.style.transform=`translate(${cl(x*w.clientWidth-110,0,w.clientWidth-220)}px,${cl(y*w.clientHeight-46,0,w.clientHeight-92)}px)`};fill();const len=()=>{const l=$('#lens');l.style.backdropFilter='blur(3px) brightness(.9)';bend(l,34,1.05,90)};len();
const to=e=>{const r=w.getBoundingClientRect();x=(e.clientX-r.left)/r.width;y=(e.clientY-r.top)/r.height;move()};let h=false;w.onpointerdown=e=>{h=true;idle=false;w.setPointerCapture(e.pointerId);to(e)};w.onpointermove=e=>{if(h)to(e)};w.onpointerup=w.onpointercancel=()=>h=false;
tick.add((dt,t)=>{if(view=='look'&&idle&&!calm){x=.5+.3*Math.sin(t*.6);y=.5+.27*Math.sin(t*.97);move()}});$('#wg').onclick=()=>{g=!g;$('#wg').setAttribute('aria-checked',g);w.classList.toggle('g',g);fill();len()};$('#wl').onclick=()=>{const o=$('#wl').getAttribute('aria-checked')!='true';$('#wl').setAttribute('aria-checked',o);w.classList.toggle('flat',!o)}},

year(){const M=['January','February','March','April','May','June','July','August','September','October','November','December'],V=[1890,2250,1710,2790,2475,3150,2160,3690,2970,2610,4050,4500],mx=4500,sum=V.reduce((a,b)=>a+b);let s=-1,shown=0,goal=sum;const T=m=>[...SONGS.keys()].sort((a,b)=>rng(m+'x'+a)()-rng(m+'x'+b)()).slice(0,3);
$('#cols').innerHTML=M.map((m,i)=>`<button data-m="${i}" aria-label="${m}, ${V[i].toLocaleString()} minutes"><i style="height:${calm?V[i]/mx*86:4}%"></i>${m[0]}</button>`).join('');requestAnimationFrame(()=>setTimeout(()=>$$('#cols i').forEach((e,i)=>{e.style.transitionDelay=i*45+'ms';e.style.height=V[i]/mx*86+'%'}),60));
const show=()=>{$$('#cols button').forEach((b,i)=>b.classList.toggle('on',s<0||i==s));goal=s<0?sum:V[s];$('#yl').textContent='minutes in '+(s<0?'2026':M[s]);$('#yh').textContent=s<0?'Most played':'Most played in '+M[s];$('#yt').innerHTML=T(s).map(i=>row(i,'','new')).join('')};show();$('#cols').onclick=e=>{const b=e.target.closest('[data-m]');if(b){s=s==b.dataset.m?-1:+b.dataset.m;show()}};
tick.add(dt=>{if(view!='year'||Math.round(shown)==goal)return;shown=calm?goal:shown+(goal-shown)*Math.min(1,dt*9);if(Math.abs(goal-shown)<1)shown=goal;$('#yn').textContent=Math.round(shown).toLocaleString('en-IN')})}
};
size();addEventListener('resize',size);addEventListener('load',meas);if(document.fonts)document.fonts.ready.then(meas);addEventListener('hashchange',route);route();raf=requestAnimationFrame(frame);
}
