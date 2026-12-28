# Desktop app (same helper program, built for Linux) and TV layout with a remote.
import re,subprocess,os,json,time,shutil,urllib.request
src=open('test/ui.py').read()
pre,post=src.split("    # Spotify, against a stand-in for its servers\n"); api=post.split("    g=page('window.LOCAL=0;')")[0]
from playwright.sync_api import sync_playwright
exec(pre.split("import http.server")[0]); exec("import http.server"+pre.split("import http.server")[1].split("with sync_playwright")[0]) 
shutil.rmtree('/tmp/vh',ignore_errors=True); os.makedirs('/tmp/vh'); env={**os.environ,'XDG_CONFIG_HOME':'/tmp/vh','VOID_NOWINDOW':'1'}
srvp=subprocess.Popen(['out/void-test'],env=env,stdout=open('/tmp/vh/out','w')); time.sleep(.6); D='http://127.0.0.1:43117'
def code(u,h={},m='GET'):
    try: return urllib.request.urlopen(urllib.request.Request(D+u,headers=h,method=m,data=b'x' if m=='POST' else None)).status
    except urllib.error.HTTPError as e: return e.code
ck=lambda c,m: print("ok  " if c else "FAIL",m)
ck(code('/boot.js',{'Sec-Fetch-Site':'cross-site'})==403 and code('/boot.js')==403,"other sites can't read your data"); ck(code('/save/x',{},'POST')==403 and code('/save/..%2fx',{'X-Void':'1'},'POST')!=200,"other sites can't write"); ck(code('/',{'Host':'evil.test'})==403,"fake addresses refused"); ck(code('/open',{'X-Void':'1'},'POST')==400,"only Spotify links open")
import textwrap
exec(textwrap.dedent(api).replace("fail=[0]","fail=[0]"))
with sync_playwright() as p:
    b=p.chromium.launch(); errs=[]
    def mk(w,h,s,init=''):
        c=b.new_context(viewport=dict(width=w,height=h),device_scale_factor=s); g=c.new_page(); g.on("pageerror",lambda e:errs.append(str(e))); g.route("https://api.spotify.com/**",api); g.route("https://accounts.spotify.com/**",api)
        if init: g.add_init_script(init)
        return g
    g=mk(1240,800,1); shot=lambda k,q:q.screenshot(path=f'out/{k}.png')
    g.goto(D); g.wait_for_timeout(500); shot('d_new',g); g.click('[data-p=spotify]'); g.fill('#cid','0123456789abcdef0123456789abcdef'); g.click('[data-act=splogin]'); g.wait_for_timeout(400)
    o=open('/tmp/vh/out').read(); ck('open https://accounts.spotify.com/authorize' in o and '127.0.0.1%3A43117%2Fcallback' in o,"sign-in opens in the browser")
    state=re.search(r'[&?]state=([^&\s]+)',o).group(1); r=urllib.request.urlopen(D+'/callback?code=C&state='+state).read(); ck(b'Done' in r,"browser says done"); g.wait_for_timeout(1500); ck(g.evaluate("on()"),"desktop signed in")
    g.evaluate("stack=[];tab='home';draw()"); g.wait_for_timeout(2600); shot('d_home',g)
    g.keyboard.press('d'); g.wait_for_timeout(2800); ck(any('play?device_id=d2' in a for _,a,_2 in log),"plays on the computer"); g.keyboard.press('Space'); g.wait_for_timeout(500); ck(not cur['p'],"space pauses"); g.keyboard.press('Space'); g.wait_for_timeout(600)
    g.click('.mix >> nth=0'); g.wait_for_timeout(300); shot('d_mix',g); g.click('#mini .tx'); g.wait_for_timeout(600); shot('d_now',g); g.click('[data-act=find8]'); g.wait_for_timeout(700); shot('d_8d',g); g.keyboard.press('Escape'); g.keyboard.press('Escape'); g.wait_for_timeout(500)
    g.keyboard.press('Control+k'); g.wait_for_timeout(100); g.keyboard.type('raat d n'); ck(g.input_value('#q')=='raat d n',"shortcuts stay quiet while typing"); g.fill('#q','raat'); g.wait_for_timeout(900); shot('d_search',g); g.evaluate("act.story()"); g.wait_for_timeout(200); shot('d_year',g)
    n=g.evaluate("hist.length"); g.reload(); g.wait_for_timeout(700); ck(g.evaluate("on()") and g.evaluate("hist.length")==n and n>0,"everything is saved"); 
    # 8D mode
    g.evaluate("cfg.auto8=true;log8=0"); g.evaluate("seq(['sp:t2','sp:t5'],0)"); g.wait_for_timeout(2500); ck(cur['q'][0]==900 and cur['q'][1]==5,"8D mode swaps in the 8D version: "+str(cur['q']))
    # TV
    t=mk(960,540,1.5,"window.PL='tv';window.LOCAL=0;"+mock); t.goto("http://127.0.0.1:8123/index.html"); t.wait_for_timeout(700); shot('t_new',t); ph=mk(390,844,1,"window.LOCAL=0;"+mock); ph.goto("http://127.0.0.1:8123/index.html")
    t.keyboard.press('Enter'); t.wait_for_timeout(500); shot('t_code',t); cd=t.inner_text('#code'); ck(len(cd)==9,"TV shows a code "+cd)
    ph.evaluate("sp={cid:'0123456789abcdef0123456789abcdef',rt:'PH',at:'A',exp:Date.now()+1e7};saveSp();draw()"); ph.click('[data-p=settings]'); ph.click('[data-p=tv]')
    def pair(c):
        ph.fill('#tvc',c); ph.click('[data-act=tvgo]'); ph.wait_for_timeout(300); s=re.search(r'state=([^&]+)',ph.evaluate("OPENED")).group(1); ph.evaluate("SENT=null"); ph.evaluate(f"App.auth('lehar-login://callback?code=C&state={s}')"); ph.wait_for_timeout(900); m=ph.evaluate("SENT")[1]; t.evaluate(f"App.paired('{m}')"); t.wait_for_timeout(1200); return t.evaluate("REPLY"),m
    ph.wait_for_timeout(200); shot('ph_tv',ph); bad,_=pair('AAAABBBB'); ck(bad==False and not t.evaluate("on()"),"wrong code refused"); good,m=pair(cd.lower()); ck(good==True and t.evaluate("on()"),"TV signed in from the phone"); ck('"R"' not in m and ph.evaluate("sp.rt")=='PH',"sign-in travels locked, phone keeps its own")
    t.wait_for_timeout(2600); K=lambda *k:[(t.keyboard.press(x),t.wait_for_timeout(160)) for x in k]; F=lambda:t.evaluate("(e=>e.dataset.act+' '+(e.dataset.key||e.dataset.t||e.dataset.id||e.id))(document.activeElement)")
    print('     focus',F()); shot('t_home',t); K('ArrowRight','ArrowRight'); a=F(); K('ArrowLeft'); ck(a!=F() and 'page' in F(),"left and right move along a row: "+a+" / "+F()); K('ArrowDown'); ck('page' in F(),"down reaches the next row: "+F()); K('ArrowUp'); 
    K(*['ArrowLeft']*6); K('ArrowLeft'); ck(F().startswith(('tab','dice')),"left reaches the menu: "+F())
    t.evaluate("focusOn(document.querySelector('.mix'))"); K('Enter'); t.wait_for_timeout(300); shot('t_mix',t); ck(t.evaluate("stack.length")==1,"opens a mix"); t.evaluate("focusOn(document.querySelector('[data-act=playall]'))"); K('Enter'); t.wait_for_timeout(2400); ck(t.evaluate("st.p&&st.sp==1"),"remote starts music")
    t.evaluate("focusOn(document.querySelector('#mini'))") ; t.evaluate("act['open-now']()"); t.wait_for_timeout(700); shot('t_now',t); print('     focus',F()); seen=set()
    for k in ['ArrowUp','ArrowUp','ArrowUp','ArrowDown','ArrowDown','ArrowDown','ArrowDown','ArrowRight','ArrowRight','ArrowRight','ArrowLeft']: K(k); seen.add(F())
    ck(len(seen)>=6,"every player control reachable: "+', '.join(sorted(seen))); t.evaluate("App.back()"); t.wait_for_timeout(500); t.evaluate("App.back()"); t.wait_for_timeout(300); ck(t.evaluate("cands().includes(document.activeElement)"),"focus never gets lost")
    t.evaluate("act.tab({t:'search'})"); t.wait_for_timeout(300); shot('t_search',t)
    print("page errors:",errs); b.close()
r=subprocess.run(['out/void-test'],env=env,timeout=10); ck(srvp.poll() is None and r.returncode==0,"second launch hands over to the first"); srvp.kill()
