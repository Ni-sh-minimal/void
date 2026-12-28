'use strict';
/* Loaded only by the Windows app: connects the screens to the small helper program. */
(()=>{const B=window.BOOT,post=(p,b)=>fetch(p,{method:'POST',headers:{'X-Void':'1'},body:b||''}).catch(()=>{});
window.Native={platform:()=>'desktop',load:k=>B.store[k]||'',save(k,v){B.store[k]=v;post('/save/'+k,v)},history:()=>'['+B.plays.trim().split('\n').join(',')+']',log:l=>post('/log',l),open:u=>post('/open',u),spotify(){post('/open','spotify:');return true},copy(t){navigator.clipboard.writeText(t).catch(()=>{})},
state:()=>'{}',angle:()=>0,ready(){setTimeout(()=>{App.insets([22,0]);App.library({ok:true,songs:[]})},0);const e=new EventSource('/events');e.addEventListener('auth',m=>App.auth(JSON.parse(m.data)))}};
for(const k of['pause','tap','play','toggle','next','prev','jump','seek','insert','remove','shuffle','repeat','rescan','allow','pairStart','pairFind','pairSend','pairReply','hold','holdOff','widget','partyState','ytPlay','ytPress','ytAsk','watching','awake','openApp','watchAsk'])Native[k]=()=>{}})();
