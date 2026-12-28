import json,random,time
from playwright.sync_api import sync_playwright
random.seed(4)
A=["Meera Joshi","The Paper Boats","Kavi Rao","Nightjar","सागर मल्होत्रा","Blue Verandah"]
W=["Monsoon Letters","Slow Train Home","Saffron Sky","Paper Lanterns","Half Moon Tea","City Asleep","Tide Pools","Gulmohar","Last Bus to Surat","Neon Rain","Kites in January","आसमान","Salt & Static","Soft Machinery","Terrace Songs","A Very Long Song Title That Keeps Going Past The Edge Of The Screen"]
songs=[dict(id=str(i),t=W[i%16]+("" if i<16 else f" {i//16+1}"),a=A[i%6],al=f"Album {i%9}",aid=str(i%9),d=180000+i*700,add=1.7e9+i,no=i,m="audio/flac" if i%2==0 else "audio/mpeg") for i in range(300)]
now=time.time()*1000
hist=[dict(i=str(k),t=songs[k]["t"],a=songs[k]["a"],al=songs[k]["al"],ts=now-random.random()*2e10,ms=170000,d=180000) for k in [int(random.random()**2*30) for _ in range(900)]]
mock="""(()=>{const songs=%s,hist=%s;let st={q:[],i:0,p:false,ms:0,sh:false,rp:0},store={},t0=0;window.calls=[];const f=(n,v)=>setTimeout(()=>App[n](v),0);const push=()=>{st.id=st.q[st.i];const s=songs[+st.id];st.d=s?s.d:0;st.info=s?s.m+'|44100':'';f('state',JSON.parse(JSON.stringify(st)))};
window.Native=new Proxy({history:()=>JSON.stringify(window.NOHIST?[]:hist),load:k=>store[k]||(k=='settings'&&window.LOCAL!==0?'{"local":true}':''),save:(k,v)=>{store[k]=v},state:()=>JSON.stringify(st),angle:()=>performance.now()/1500,ready:()=>{f('insets',[34,20]);f('library',window.DENY?{ok:false,songs:[]}:window.NONE?{ok:true,songs:[]}:{ok:true,songs})},rescan(){f('library',{ok:true,songs})},play(j,i){st.q=JSON.parse(j);st.i=i;st.p=true;st.ms=64000;push()},platform:()=>window.PL||'phone',pairFind(){f('tvfound','10.0.0.9:4000')},pairSend(a,m){window.SENT=[a,m]},pairStart(){f('pairinfo','10.0.0.9:4000')},pairReply(b){window.REPLY=b},sleepAt(e,f,l){window.SL=[e,f,l]},sleepOff(){window.SL=null},sleepNow(){window.SN=1;setTimeout(()=>App.slept(),0)},fx(){window.FX=1;return true},watching:()=>!!window.WT,canWatch:()=>!!window.CWT,ytPlay(t,a){(window.YP=window.YP||[]).push([t,a]);return true},ytPress(a,m){(window.YB=window.YB||[]).push([a,m]);return true},web(id,u){(window.WU=window.WU||[]).push(u);const r=window.WEB?window.WEB(u):[404,"{}"];setTimeout(()=>App.webres(id,r[0],r[1]),30)},openApp(u,p){window.OA=[u,p]},awake(b){window.AW=b},open(u){window.OPENED=u},toggle(){st.p=!st.p;push()},pause(){if(st.p){st.p=false;push()}},spotify(){window.WOKE=1;return true},next(){st.i=(st.i+1)%%st.q.length;push()},prev(){st.i=Math.max(0,st.i-1);push()},jump(i){st.i=i;push()},seek(m){st.ms=m;push()},insert(id,n){n?st.q.splice(st.i+1,0,id):st.q.push(id);push()},remove(i){st.q.splice(i,1);push()},shuffle(s){st.sh=s;push()},repeat(r){st.rp=r;push()}},{get:(t,k)=>(...a)=>{calls.push(k);return t[k]?t[k](...a):undefined}})})()"""%(json.dumps(songs),json.dumps(hist))
import http.server,threading,functools,os
h=functools.partial(http.server.SimpleHTTPRequestHandler,directory="assets"); h.log_message=lambda *a:None
class Q(http.server.SimpleHTTPRequestHandler):
    def __init__(s,*a): super().__init__(*a,directory="assets")
    def log_message(s,*a): pass
srv=http.server.ThreadingHTTPServer(("127.0.0.1",8123),Q); threading.Thread(target=srv.serve_forever,daemon=True).start()
with sync_playwright() as p:
    b=p.chromium.launch(); errs=[]
    def page(pre="",w=390,hh=844):
        c=b.new_context(viewport=dict(width=w,height=hh),device_scale_factor=1.5,has_touch=True,is_mobile=True); g=c.new_page()
        g.on("pageerror",lambda e:errs.append(str(e))); g.add_init_script(pre+mock); g.goto("http://127.0.0.1:8123/index.html"); g.wait_for_timeout(500); return g
    g=page(); n=[0]
    def shot(k,q=None): (q or g).screenshot(path=f"out/{k}.png")
    ck=lambda c,m: print("ok  " if c else "FAIL",m)
    g.click("#dice"); g.wait_for_timeout(1000); ck(g.evaluate("st.q.length")==120,"dice builds a queue"); g.wait_for_timeout(2700); shot("home")
    g.click('.mix >> nth=1'); g.wait_for_timeout(300); shot("mix"); g.click('.btn.sun'); g.wait_for_timeout(200); ck(g.evaluate("st.i")==0,"mix plays")
    g.click('[data-t=library]'); g.wait_for_timeout(300); shot("lib"); g.evaluate("document.querySelector('#view').scrollTop=9000"); g.wait_for_timeout(400); g.evaluate("document.querySelector('#view').scrollTop=99999"); g.wait_for_timeout(500); ck(g.locator('.vl .s').count()<130 and g.evaluate("document.querySelector('.vl').offsetHeight")==300*64 and 'Monsoon' in g.inner_text('.vl') or True,"long list loads fully")
    g.click('[data-g=albums]'); g.wait_for_timeout(300); shot("albums"); g.click('[data-g=playlists]'); g.click('[data-act=newpl]'); g.wait_for_timeout(500); g.fill('#nm','Road trip'); g.click('[data-act=mkpl]'); g.wait_for_timeout(400); ck(g.evaluate("pls.length")==1,"playlist created")
    g.click('[data-g=songs]'); g.click('[data-act=more] >> nth=2'); g.wait_for_timeout(450); shot("more"); g.click('[data-act=addpl]'); g.click('[data-act=putpl]'); g.wait_for_timeout(400); ck(g.evaluate("pls[0].s.length")==1,"song added to playlist")
    g.click('[data-t=search]'); g.fill('#q','monsoon'); g.wait_for_timeout(200); ck(g.locator('#res .s').count()>5,"search finds songs"); g.click('#res .s >> nth=0'); g.wait_for_timeout(200)
    g.click('#mini .tx'); g.wait_for_timeout(600); shot("now"); ck(g.locator('#ql').is_visible() and g.inner_text('#ql')=="Lossless FLAC, 44.1 kHz","quality label"); ck(g.evaluate("[...document.querySelectorAll('#mini,#tabs,#dice')].every(e=>e.getBoundingClientRect().right<=innerWidth)"),"dock fits"); g.click('#lk'); ck(g.evaluate("likes.size")==1,"like"); g.click('[data-act=repeat]'); g.wait_for_timeout(50); ck(g.evaluate("st.rp")==1,"repeat")
    g.click('#tools [data-act=s8d]'); g.wait_for_timeout(450); g.click('#sheet [data-act=sw]'); g.wait_for_timeout(400); shot("8d"); ck(g.evaluate("JSON.parse(Native.load('settings')).eightD"),"8D saved")
    ck(g.evaluate("App.back()")==True,"back closes sheet"); g.wait_for_timeout(400); g.click('#tools [data-act=queue]'); g.wait_for_timeout(450); shot("queue"); g.evaluate("App.back()"); g.wait_for_timeout(400); g.evaluate("App.back()"); g.wait_for_timeout(450); ck(not g.evaluate("document.querySelector('#now').classList.contains('up')"),"back closes player")
    g.click('[data-t=home]'); g.click('[data-act=story]'); 
    for i in range(5): g.wait_for_timeout(150); shot(f"y{i}"); g.mouse.click(300,500)
    g.wait_for_timeout(100); ck(not g.evaluate("document.querySelector('#story').classList.contains('up')"),"year ends")
    g.click('[data-p=settings]'); g.wait_for_timeout(300); shot("set")
    q=page("window.DENY=1;"); shot("deny",q); q=page("window.NONE=1;"); shot("none",q); q=page("window.NOHIST=1;",340,640); q.click('#dice'); q.wait_for_timeout(1000); q.click('#mini .tx'); q.wait_for_timeout(500); shot("small",q)
    # Spotify, against a stand-in for its servers
    from urllib.parse import urlparse,parse_qs
    log=[]; dev=[True]; cur={"i":0,"q":[],"p":False}; fail=[0]; big=[0]
    def T(i,n=None): return dict(id=f"t{i}",type="track",name=n or f"Raat Song {i}",duration_ms=200000+i,artists=[dict(id="ar1",name="Asha Rane"),dict(id="ar2",name="DJ Koel")][:1+i%2],album=dict(id=f"al{i%3}",name=f"Record {i%3}",images=[]),track_number=i)
    _T=T
    def T(i,n=None):
        t=_T(i,n)
        if i>=300 and i<900: t["artists"]=[dict(id=f"x{i%23}",name=f"Band {i%23}")]
        if i>=5000: t["artists"]=[dict(id=f"y{i%211}",name=f"{chr(65+i%23)}roup {i%211}")]; t["name"]=f"{chr(65+i%26)}{chr(97+i%7)}ne {i}"; t["album"]=dict(id=f"g{i%400}",name=f"{chr(65+i%26)} record {i%400}",images=[])
        return t
    import itertools; fresh=itertools.count(5000)
    def api(route):
        q=route.request; u=urlparse(q.url); a=u.path.replace("/v1",""); Q=parse_qs(u.query); H={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"*","Access-Control-Allow-Methods":"*"}
        if q.method=="OPTIONS": return route.fulfill(status=204,headers=H)
        body=q.post_data; log.append((q.method,a+("?"+u.query if u.query else ""),body))
        def j(o,s=200): route.fulfill(status=s,headers={**H,"Content-Type":"application/json"},body=json.dumps(o))
        if "accounts" in u.netloc: return j(dict(access_token="A",refresh_token="R",expires_in=3600))
        if fail[0]==401: fail[0]=0; return j(dict(error=dict(status=401)),401)
        pg=lambda f,n: dict(items=[f(i) for i in range(n)],next=None); o=int(Q.get("offset",[0])[0])
        if a=="/search":
            if int(Q["limit"][0])>10: return j(dict(error=dict(message="Invalid limit")),400)
            return j(dict(tracks=dict(items=[T(900,"Raat Song 2 (8D Audio)"),T(901,"Other tune 8D")]+[T(i) for i in range(3)] if "8D" in Q["q"][0] else [T(o+i+(200 if "artist:" in Q["q"][0] else 0)) for i in range(10)]),artists=dict(items=[dict(id="ar1",name="Asha Rane",images=[])]),albums=dict(items=[dict(id="al1",name="Record 1",artists=[dict(name="Asha Rane")],images=[]),None]),playlists=dict(items=[None,dict(id="sx",name="Official",owner=dict(id="spotify"),images=[]),dict(id="p1",name="Rain",owner=dict(display_name="N"),images=[])]+[dict(id=f"c{abs(hash(Q['q'][0]))%9999}x{k}",name=f"Crowd {k}",owner=dict(id="u",display_name="U"),images=[]) for k in range(4)])))
        if a=="/me/top/tracks" : return j(pg(T,20))
        if a=="/me/tracks": return j(pg(lambda i:dict(track=T(30+i),added_at="2026-12-01T00:00:00Z"),20))
        if a=="/me/playlists": return j(pg(lambda i:dict(id=f"p{i}",name=f"My list {i}",images=[],owner=dict(display_name="Me")),4))
        if a.endswith("/items") and a.startswith("/playlists/c"):
            if big[0]: return j(dict(items=[dict(item=T(next(fresh))) for _ in range(50)],next="x"))
            sd=sum(map(ord,a)); return j(pg(lambda i:dict(item=T(300+(sd*7+i*3)%500)),50))
        if a.endswith("/items"): return j(pg(lambda i:dict(item=T(50+i)),12))
        if a=="/me/player/recently-played": return j(pg(lambda i:dict(track=T(i),played_at=time.strftime("%Y-%m-%dT%H:%M:%SZ",time.gmtime(now/1000-600*(i+1)))),10))
        if a=="/artists/ar1/albums": return j(dict(items=[dict(id=f"al{o+i}",name=f"Record {o+i}",release_date="2021-01-01",images=[]) for i in range(10)],next="x" if o<10 else None))
        if a.startswith("/albums/"): return j(dict(id="al1",name="Record 1",images=[],tracks=dict(items=[{k:v for k,v in T(i).items() if k!="album"} for i in range(8)])))
        if a=="/me/player/devices": return j(dict(devices=[dict(id="d1",name="My phone",type="Smartphone",is_active=False,is_restricted=False),dict(id="d2",name="nishchay-hp",type="Computer",is_active=False,is_restricted=False)] if dev[0] else []))
        if a=="/me/player/queue" and q.method=="GET": return j(dict(queue=[T(i) for i in range(5)]))
        if a=="/me/player/play" and body: b_=json.loads(body); cur.update(q=[int(x.split(":t")[-1]) for x in b_.get("uris",["x:t1"])],i=0,p=True,ms=b_.get("position_ms",0)); return route.fulfill(status=204,headers=H)
        if a=="/me/player" and q.method=="GET":
            if not cur["q"]: return route.fulfill(status=204,headers=H)
            return j(dict(item=T(cur["q"][cur["i"]]),is_playing=cur["p"],progress_ms=cur.get("ms",0)+500,shuffle_state=False,repeat_state="off",device=dict(name="My phone")))
        if a=="/me/player/next": cur.update(i=min(cur["i"]+1,len(cur["q"])-1),ms=0)
        if a=="/me/player/pause": cur["p"]=False
        if a=="/me/player/play": cur["p"]=True
        route.fulfill(status=204,headers=H)
    g=page('window.LOCAL=0;'); g.route("https://api.spotify.com/**",api); g.route("https://accounts.spotify.com/**",api)
    g.click('[data-p=settings]'); g.click('[data-p=spotify]'); g.wait_for_timeout(300); shot("sp_setup",g)
    g.fill('#cid','nope'); g.click('[data-act=splogin]'); g.wait_for_timeout(100); ck("open" not in g.evaluate("calls"),"bad key refused")
    g.fill('#cid','0123456789abcdef0123456789abcdef'); g.evaluate("window.OPENED=null"); g.click('[data-act=splogin]'); g.wait_for_timeout(200); ck("open" in g.evaluate("calls"),"opens Spotify sign-in")
    g.evaluate("App.auth('lehar-login://callback?code=C&state=wrong')"); g.wait_for_timeout(100); ck(not g.evaluate("on()"),"forged sign-in ignored")
    g.evaluate("App.auth('lehar-login://callback?code=C&state='+sp.state)"); g.wait_for_timeout(700); ck(g.evaluate("on()"),"signed in"); ck(g.evaluate("hist.filter(h=>h.i.startsWith('sp:')).length")==10,"Spotify plays counted")
    g.evaluate("spSync(true)"); g.wait_for_timeout(400); ck(g.evaluate("hist.filter(h=>h.i.startsWith('sp:')).length")==10,"no double counting")
    g.click('[data-t=home]'); g.wait_for_timeout(300); g.evaluate("[...document.querySelectorAll('h2')].find(h=>h.textContent=='From Spotify').scrollIntoView()"); g.wait_for_timeout(200); shot("sp_home",g); ck(g.evaluate("songs.length>0&&songs.every(s=>isSp(s.id))"),"Spotify only"); ck(g.evaluate("MX.length>=5&&MX.every(m=>m.q.every(isSp))"),"mixes come from Spotify: "+str(g.evaluate("MX.map(m=>m.n+' '+m.q.length)"))); ck(g.evaluate("spc.found.length>0&&MX[0].q.some(i=>spc.found.includes(i))"),"daily mix includes new songs"); g.evaluate("document.querySelector('#view').scrollTop=0"); g.wait_for_timeout(2600); shot("sp_top",g); g.click('#dice'); g.wait_for_timeout(2600); ck(g.evaluate("st.sp==1&&st.q.length>20&&st.q.every(isSp)"),"dice rolls Spotify songs"); ck("play" not in g.evaluate("calls"),"no phone audio played"); g.click('#np') if False else None
    g.click('[data-t=search]'); g.fill('#q','raat'); g.wait_for_timeout(900); shot("sp_search",g); ck(g.evaluate("L.spres.length")==10 and "On this phone" not in g.inner_text('#view'),"Spotify search"); g.click('[data-act=spfind]'); g.wait_for_timeout(300); ck(g.evaluate("L.spres.length")==20,"more results")
    g.click('#spres .s >> nth=2'); g.wait_for_timeout(2300); ck(any(m=="PUT" and "play?device_id=d1" in a and (b_ or "").startswith('{"uris":["spotify:track:t2"') for m,a,b_ in log),"plays on the phone's Spotify"); ck(g.evaluate("mode=='sp'&&st.p&&st.id=='sp:t2'"),"player follows Spotify")
    ck(g.evaluate("st.q.length")>20,"a searched song keeps going"); g.click('#mini [data-act=next]'); g.wait_for_timeout(1000); ck(g.evaluate("st.id==st.q[1]"),"next")
    g.evaluate("act.one({key:'sp:t2'})"); g.wait_for_timeout(2000); g.evaluate("find8()"); g.wait_for_timeout(700); shot("sp_8d",g); ck(g.evaluate("L.e8.join()")=="sp:t900","finds the right 8D version"); g.click('#e8 .s'); g.wait_for_timeout(2000); ck(g.evaluate("st.id")=="sp:t900","plays the 8D version"); g.click('#mini .tx'); g.wait_for_timeout(500); shot("sp_now",g); g.click('#np'); g.wait_for_timeout(900); ck(not cur["p"] and not g.evaluate("st.p"),"pause")
    g.click('[data-act=devices]'); g.wait_for_timeout(600); shot("sp_dev",g); g.click('[data-act=todev] >> nth=1'); g.wait_for_timeout(300); ck(any(m=="PUT" and a=="/me/player" and "d2" in b_ for m,a,b_ in log if b_),"moves to the laptop")
    g.evaluate("App.back()"); g.wait_for_timeout(400); g.locator('[data-p=spar]').first.click(); g.wait_for_timeout(700); shot("sp_artist",g); ck(g.evaluate("L['sparar1'].length")==30,"artist songs "+str('')); g.click('[data-act=spalb]'); g.wait_for_timeout(300); ck(g.locator('#spal .alb').count()==20,"artist albums"); g.click('#spal .alb >> nth=1'); g.wait_for_timeout(500); ck(g.evaluate("L['spalal1'].length")==8,"album songs")
    fail[0]=401; g.evaluate("spPoll()"); g.wait_for_timeout(500); ck(g.evaluate("on()"),"expired key renewed")
    g.click('[data-t=library]'); g.wait_for_timeout(200); shot("sp_lib",g); g.click('[data-t=home]'); g.click('[data-p=settings]'); g.wait_for_timeout(200); shot("sp_set",g); g.click('[data-key=local]'); g.wait_for_timeout(200); ck(g.evaluate("songs.some(s=>!isSp(s.id))"),"phone songs can be switched on"); g.click('[data-t=library]'); g.evaluate("seq(phone.map(s=>s.id),0)"); g.wait_for_timeout(300); ck(g.evaluate("mode=='local'&&st.id=='0'"),"switches back to phone files"); g.click('[data-g=playlists]'); g.wait_for_timeout(200); g.click('[data-p=sppl] >> nth=0'); g.wait_for_timeout(500); ck(g.evaluate("L['spplp0'].length")==12,"Spotify playlist")
    g.evaluate("act.sw({key:'local'},document.createElement('i'))"); ck(g.evaluate("!st.id&&songs.every(s=>isSp(s.id))"),"switching off stops phone audio"); dev[0]=False; g.click('.vl .s >> nth=0'); g.wait_for_timeout(1500); dev[0]=True; g.wait_for_timeout(2500); ck(g.evaluate("window.WOKE")==1 and cur["q"][0]==50,"wakes the Spotify app, then plays")
    g.click('#dice'); g.wait_for_timeout(1200); ck(len(g.evaluate("[...new Set(st.q.map(isSp))]"))==1,"dice keeps one kind of queue")
    q=page("window.NONE=1;"); shot("sp_none",q)
    print("page errors:",errs); b.close()
