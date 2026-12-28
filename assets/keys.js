'use strict';
/* Remote control and keyboard. */
const vis=e=>{const r=e.getBoundingClientRect();return r.width>0&&r.height>0&&getComputedStyle(e).visibility!='hidden'};
const layer=()=>up('#story')?[$('#story')]:up('#sheet')?[$('#sheet')]:up('#now')?[$('#now')]:[$('#view'),$('#dock')];
const PICK='button,.s[data-act],input[type=range],label.fld',cands=()=>layer().flatMap(l=>[...l.querySelectorAll(PICK)]).filter(vis);
const sig=e=>e.id||[e.dataset.act,e.dataset.k,e.dataset.i,e.dataset.id,e.dataset.key,e.dataset.t,e.dataset.g,e.dataset.p,e.dataset.cfg].join('|');let lastSig='';
function focusOn(e){if(!e)return;e.focus({preventScroll:true});lastSig=sig(e);e.scrollIntoView({block:e.closest('#view')?'center':'nearest',inline:'center',behavior:'smooth'})}
const here=()=>{const a=document.activeElement,c=cands();return c.includes(a)?a:null};
function settle(){if(PLAT!='tv'||here()||(document.activeElement||{}).tagName=='INPUT')return;const c=cands();focusOn(c.find(e=>sig(e)==lastSig)||c.find(e=>e.id=='np')||c.find(e=>e.closest('#view')&&!e.closest('.head'))||c[0])}
function move(k){const a=here();if(!a)return settle();const r=a.getBoundingClientRect(),cx=(r.left+r.right)/2,cy=(r.top+r.bottom)/2,h=k=='ArrowLeft'||k=='ArrowRight',s=k=='ArrowRight'||k=='ArrowDown'?1:-1;let best=null,bs=1e9;
for(const e of cands()){if(e==a)continue;const q=e.getBoundingClientRect(),x=(q.left+q.right)/2,y=(q.top+q.bottom)/2;let m,o;if(h){m=(x-cx)*s;o=Math.max(0,q.top-r.bottom+2,r.top-q.bottom+2);if(m<4||o>8)continue;o=Math.abs(y-cy)}else{m=(s>0?q.top-r.bottom:r.top-q.bottom);if(m<-6)continue;m=Math.max(0,m);o=Math.max(0,q.left-r.right,r.left-q.right)+Math.abs(x-cx)*.15}
const v=m+o*(h?2:1.600);if(v<bs){bs=v;best=e}}
if(best)focusOn(best)}
const hop=d=>{if(st.id){const t=Math.max(0,Math.min((st.d||1)-1000,pos()+d));ctl.seek(t)}};
addEventListener('keydown',e=>{const a=document.activeElement,typing=a&&a.tagName=='INPUT'&&a.type!='range',k=e.key;
if(typing){if(k=='ArrowDown'&&PLAT=='tv'||k=='Escape'||(k=='Enter'&&a.id=='q')){e.preventDefault();a.blur();setTimeout(settle,50)}return}
if(PLAT=='tv'){if(k.startsWith('Arrow')){e.preventDefault();if(a&&a.type=='range'&&(k=='ArrowLeft'||k=='ArrowRight')){const s=k=='ArrowRight'?1:-1;if(a.id=='sk')return hop(s*10000);s>0?a.stepUp():a.stepDown();a.dispatchEvent(new Event('input',{bubbles:true}));a.dispatchEvent(new Event('change',{bubbles:true}));return}if(up('#story')){if(k=='ArrowRight')act.snext();if(k=='ArrowLeft')act.sback();return}return move(k)}
if(k=='Enter'){e.preventDefault();if(up('#story'))return act.snext();if(!a)return settle();a.matches('label.fld')?a.querySelector('input').focus():a.click();return}
if(k=='MediaPlayPause')return ctl.toggle();if(k=='MediaTrackNext')return ctl.next();if(k=='MediaTrackPrevious')return ctl.prev();return}
if(k=='Enter'&&a&&a.matches('.s'))return a.click();if(k=='Escape'){App.back();return}if(e.ctrlKey||e.metaKey){if(k=='k'){e.preventDefault();act.tab({t:'search'})}return}
if(PLAT!='desktop'||e.altKey)return;if(k==' '){if(a&&a.matches('button,.s'))a.blur();e.preventDefault();if(st.id)act.toggle();return}
if(a&&a.type=='range')return;if(up('#story')){if(k=='ArrowRight')act.snext();if(k=='ArrowLeft')act.sback();return}
const f={ArrowRight:()=>hop(10000),ArrowLeft:()=>hop(-10000),n:()=>st.id&&ctl.next(),p:()=>st.id&&ctl.prev(),d:()=>dice(),'/':()=>act.tab({t:'search'}),l:()=>st.id&&act.like({id:st.id})}[k];if(f){e.preventDefault();f()}});
if(PLAT=='tv'){let t;new MutationObserver(()=>{clearTimeout(t);t=setTimeout(settle,120)}).observe(document.body,{childList:true,subtree:true,attributes:true,attributeFilter:['class','hidden']});setTimeout(settle,400)}
