# Phone 2.2: queue without restarts, truly endless Home, swipe, every switch, party, backup, widget
import textwrap,time,json,io,base64,subprocess,re,os
src=open('test/ui.py').read(); pre,post=src.split("    # Spotify, against a stand-in for its servers\n"); apis=post.split("    g=page('window.LOCAL=0;')")[0]
exec(pre.split("with sync_playwright")[0]); exec(textwrap.dedent(apis)); mock=mock.replace("sleepAt(e,f,l)","hold(t){window.HD=t},holdOff(){window.HD=0},partyStart(c){window.PC=c;f('partyon','192.168.1.23:43119')},partyStop(){f('partyoff')},partyState(j){window.PS=j},widget(...a){window.WG=a},backup(j){window.BK=j},setHistory(j){window.HS=j},partyReply(i,j){window.PR=[i,j]},partyFind(c){window.PF=c},sleepAt(e,f,l)")
nf=[0]
def ck(c,m):
    print("ok  " if c else "FAIL",m); nf[0]+=not c
def cover(route):
    import PIL.Image as I; u=route.request.url; g='/cover/g/' in u; im=I.new('RGB',(40,40),(120,120,120) if g else (220,30,60)); b=io.BytesIO(); im.save(b,'PNG'); route.fulfill(body=b.getvalue(),content_type='image/png',headers={"Access-Control-Allow-Origin":"*"})
IMG=True; T0=T
def T(i,n=None):
    t=T0(i,n); t["album"]["images"]=[dict(url=f"https://i.scdn.co/image/a{i}",width=640),dict(url=f"https://i.scdn.co/image/b{i}",width=300)]; return t
slow=[0]
def api2(route):
    if slow[0]=='off': return route.abort()
    api(route)
with sync_playwright() as p:
    b=p.chromium.launch(args=["--use-fake-ui-for-media-stream","--use-fake-device-for-media-stream"]+([f"--use-file-for-fake-video-capture={os.path.abspath('out/code.mjpeg')}"] if os.path.exists('out/code.mjpeg') else [])); errs=[]
    c=b.new_context(viewport=dict(width=390,height=844),device_scale_factor=1.5,has_touch=True,is_mobile=True,permissions=['camera']); g=c.new_page(); g.on("pageerror",lambda e:errs.append(str(e))); g.route("https://api.spotify.com/**",api2); g.route("https://accounts.spotify.com/**",api2); g.route("**/cover/**",cover)
    g.add_init_script("window.LOCAL=0;"+mock); g.goto("http://127.0.0.1:8123/index.html"); g.wait_for_timeout(300)
    E=g.evaluate; W=g.wait_for_timeout; shot=lambda k:g.screenshot(path=f"out/{k}.png")
    E("sp={cid:'0123456789abcdef0123456789abcdef',rt:'R',at:'A',exp:Date.now()+1e7};saveSp();setSongs();draw();spSync(true)"); W(2500)
    # queue
    plays_=lambda:[x for x in log if x[0]=='PUT' and '/me/player/play' in x[1]]; posts=lambda:[x[1] for x in log if x[0]=='POST' and '/me/player/queue' in x[1]]
    E("act.one({key:'sp:t2'})"); W(3000); log.clear(); E("st.ms=60000;stAt=Date.now()")
    E("ctl.insert('sp:t7')"); E("ctl.insert('sp:t8')"); W(1800); ck(not plays_() and len(posts())==2 and 't7' in posts()[0],"adding songs never restarts the track"); ck(E("st.q.slice(st.i+1,st.i+3)")==['sp:t7','sp:t8'] and E("st.pq")==2 and E("st.ms")>=500,"they are next, in order")
    g.click('#mini .tx'); W(500); g.click('#tools [data-act=queue]'); W(500)
    # swipe a picked song
    sw=lambda sel,dx: E("""async([s,dx])=>{const e=document.querySelector(s),r=e.getBoundingClientRect(),y=r.top+30;const t=(n,x)=>{const o=new Touch({identifier:1,target:e,clientX:x,clientY:y});e.dispatchEvent(new TouchEvent(n,{bubbles:true,cancelable:true,touches:n=='touchend'?[]:[o],changedTouches:[o]}))};t('touchstart',60);for(let k=1;k<=8;k++){t('touchmove',60+dx*k/8);await new Promise(r=>setTimeout(r,16))}window.MID=getComputedStyle(e,'::before').width;if(window.HOLDSW)return;t('touchend',60+dx)}""",[sel,dx])
    pick=E("st.q[st.auto]"); sel=".qs:last-child .s:first-child"; g.evaluate("window.HOLDSW=1"); sw(sel,130); shot('q_swipe'); E("window.HOLDSW=0;document.dispatchEvent(new Event('touchcancel'))"); W(300); log.clear(); sw(sel,130); W(900)
    ck(len(posts())==1 and pick[4:] in posts()[0] and E("st.q[st.i+3]")==pick and not plays_(),"swiping a picked song moves it into your queue"); ck(E("st.q.filter(x=>x=='"+pick+"').length")==1,"and out of the picks"); log.clear(); sw(sel,40); W(400); ck(not posts(),"a small swipe does nothing"); shot('q_after')
    log.clear(); g.locator('.qs:last-child [data-act=rmq]').first.click(); E("act.moveq(st.auto+2,st.auto+5)"); W(1500); ck(not plays_() and E("dirty")==2,"removing and moving wait for the song to end")
    # reach the end of the song: first the songs Spotify already has, then the new order
    order=E("st.q.slice(st.i,st.i+8)"); cur.update(q=[2,7,8,int(pick[4:])],i=0,ms=199000); E("busy=0;look()"); W(300)
    for k in (1,2,3): cur.update(i=k,ms=100); E("busy=0;look()"); W(300)
    ck(E("st.pq")==0 and not plays_(),"your songs play first"); cur['ms']=197500; E("busy=0;look()"); W(4200); pp=plays_(); ck(len(pp)==1 and json.loads(pp[0][2])['uris'][0].endswith(order[4][3:]) and 'position_ms' not in pp[0][2],"the new order starts with the next song, no cut in the middle"); ck(E("dirty")==0,"done once")
    # screen off
    E("ctl.shuffle();ctl.shuffle();edited(2);Object.defineProperty(document,'hidden',{get:()=>window.HID,configurable:true});HID=true;document.dispatchEvent(new Event('visibilitychange'))"); W(200); ck(E("HD-Date.now()")>1e5,"with the screen off, Void wakes near the end of the song"); log.clear(); cur['ms']=199200; E("App.edge()"); W(1500); ck(len(plays_())==1,"and applies it then"); E("HID=false;document.dispatchEvent(new Event('visibilitychange'))"); W(2500)
    E("shut();closeNow()"); W(400)
    # endless home: throw the page down as hard as possible, normally and with no internet
    def fling(n):
        return E("""async n=>{const v=document.querySelector('#view');let hit=0;for(let i=0;i<n;i++){v.scrollTop+=900;await new Promise(requestAnimationFrame);if(v.scrollTop+v.clientHeight>=v.scrollHeight-5)hit++}return [hit,v.scrollTop,document.querySelectorAll('#feed img').length,feedA.length]}""",n)
    E("tab='home';stack=[];draw()"); W(1500); r1=fling(250); ck(r1[0]==0 and r1[1]>150000,f"flung {r1[1]:,} px down Home, touched the bottom {r1[0]} times"); shot('h_deep'); slow[0]='off'; r2=fling(250); ck(r2[0]==0,f"same with no internet: {r2[0]} times, {r2[3]} sections, only {r2[2]} covers in memory"); slow[0]=0
    E("document.querySelector('#view').scrollTop-=60000"); W(500); ck(E("[200,400,600].some(y=>document.elementFromPoint(150,y).closest('.fs'))") and E("document.querySelector('#feed').children.length==feedA.length"),"scrolling back up is still there"); shot('h_back'); y=E("document.querySelector('#view').scrollTop"); E("open('settings')"); W(100); E("pop()"); W(300); ck(abs(E("document.querySelector('#view').scrollTop")-y)<60,"and Home keeps your place")
    # every switch
    E("cfg.local=true;save.cfg();setSongs();stack=[];open('settings')"); W(300); shot('set1'); keys=E("[...document.querySelectorAll('#view [data-act=sw]')].map(e=>e.dataset.key)"); print('      switches:',keys)
    t=lambda k:(g.click(f'#view [data-key={k}]'),W(350))
    px=lambda:E("""()=>{const i=[...document.querySelectorAll('#mini img')][0],c=document.createElement('canvas');c.width=c.height=1;const x=c.getContext('2d');x.drawImage(i,0,0,1,1);return [...x.getImageData(0,0,1,1).data].slice(0,3)}""")
    a=px(); t('grey'); W(300); d=px(); ck(a[0]==a[1] and d[0]!=d[1],f"covers: black and white {a}, colour {d}"); E("pop()"); W(500); ck(E("document.querySelector('.mix .c4,.mix img[src*=\"cover/c\"]')!=null"),"mix covers on Home turn to real album art too"); shot('h_col'); ck(E("WG[4]")==False,"the widget follows"); E("open('settings')"); W(200); t('grey'); a=px(); ck(a[0]==a[1],"and back")
    bf=lambda:E("getComputedStyle(document.querySelector('#tabs')).backdropFilter"); a=bf(); t('lens'); d=bf(); E("pop()"); W(300); shot('h_flat'); E("open('settings')"); W(200); t('lens'); ck('url' in a and d=='none' and 'url' in bf(),"glass: on, off, on")
    t('auto'); ck(not E("cfg.auto") and E("st.q.length==Math.max(st.i+1,st.auto)"),"keep playing off"); t('auto'); ck(E("st.q.length-st.i")>50,"keep playing on")
    log.clear(); t('auto8'); E("seq(['sp:t2'],0)"); W(3500); ck(cur['q'][0]==900,"8D mode on"); t('auto8'); E("seq(['sp:t2'],0)"); W(3000); ck(cur['q'][0]==2,"8D mode off")
    for k in ('smart','eightD'): v0=E(f"cfg.{k}"); t(k); ck(E(f"cfg.{k}")!=v0 and E(f"JSON.parse(Native.load('settings')).{k}")!=v0,k+" reaches the player"); t(k)
    for k,v in (('mix',3),('orbit',20),('depth',.4)): E(f"(e=>{{e.value={v};e.dispatchEvent(new Event('input',{{bubbles:true}}));e.dispatchEvent(new Event('change',{{bubbles:true}}))}})(document.querySelector('#view [data-cfg={k}]'))"); ck(E(f"JSON.parse(Native.load('settings')).{k}")==v,k+" slider")
    t('local'); ck(E("songs.every(s=>isSp(s.id))") and not E("!!document.querySelector('#view [data-key=smart]')"),"phone files off")
    # party, host side
    E("stack=[];tab='home';draw()"); W(300); g.click('[data-act=page][data-p=party]'); W(200); shot('pt_start'); g.click('[data-act=partygo]'); W(600); shot('pt_host'); g.locator('#pqr').screenshot(path='out/qr.png'); code=E("pty.code"); ck(len(code)==6 and E("PC")==code,"party code "+code); stt=json.loads(E("PS")); ck(stt['now']['t']=='Raat Song 2' and len(stt['up'])>5,"guests see the song and the queue")
    E("App.partypeople('aa\\tAarav\\nbb\\tMeera')"); W(100); ck(all(x in g.inner_text('#ppl') for x in ('Aarav','Meera')),"names show up"); E("App.partyask(5,'search','raat','Aarav')"); W(700); r=json.loads(E("PR[1]")); ck(len(r)==10 and E("PR[0]")==5,"guest search"); log.clear(); E(f"App.partyask(6,'add','{r[4]['id']}','Aarav')"); W(900); ck(json.loads(E("PR[1]"))['ok'] and len(posts())==1 and not plays_(),"guest song joins the queue, nothing restarts"); E("App.partyask(7,'add','sp:nope','X')"); W(300); ck(not json.loads(E("PR[1]"))['ok'],"made-up songs refused"); E("queue()"); W(500); ck('Added by Aarav' in g.inner_text('#sheet'),"queue says who added it"); shot('pt_queue'); E("shut()"); W(400)
    # read the code with the scanner's own reader and a second, independent one
    import cv2,numpy as np
    im=cv2.imread('out/qr.png'); url=f"http://192.168.1.23:43119/#{code}"; E("lib1('jsqr.js')"); W(500); rnd=np.random.default_rng(3); okj=okc=n=0; H=640
    ws=im.shape[0]; im=cv2.copyMakeBorder(im,30,30,30,30,cv2.BORDER_CONSTANT,value=(255,255,255)); s0=im.shape[0]
    for size in (220,300,420,520):
        for ang in (0,12,-25,40):
            for tilt in (0,.08,.16):
                n+=1; s=size/2; th=np.radians(ang); R=np.array([[np.cos(th),-np.sin(th)],[np.sin(th),np.cos(th)]]); q=np.float32([[-s,-s],[s,-s],[s,s],[-s,s]]); q[0]*=1-tilt; q[1]*=1-tilt; dst=np.float32(q@R.T+H/2)
                f=cv2.resize(cv2.warpPerspective(im,cv2.getPerspectiveTransform(np.float32([[0,0],[s0,0],[s0,s0],[0,s0]]),dst*3),(H*3,H*3),borderValue=(70,64,60)),(H,H),interpolation=cv2.INTER_AREA); f=cv2.GaussianBlur(f,(3,3),.8); f=np.clip(f*.8+20+cv2.GaussianBlur(rnd.normal(0,9,f.shape),(3,3),.8),0,255).astype('uint8')
                if n==26: cv2.imwrite('out/cam.png',f)
                okc+=cv2.QRCodeDetector().detectAndDecode(f)[0]==url; d_=base64.b64encode(cv2.imencode('.jpg',f,[1,85])[1]).decode(); okj+=E("""async d=>{const i=new Image();i.src='data:image/jpeg;base64,'+d;await i.decode();const c=document.createElement('canvas');c.width=i.width;c.height=i.height;const x=c.getContext('2d');x.drawImage(i,0,0);const r=readCode(x.getImageData(0,0,c.width,c.height));return r?'http://'+r[0]+'/#'+r[1]:''}""",d_)==url
    ck(okj>=n*.95 and okc>=n*.9,f"sound-bar code read by Void in {okj} of {n} rough camera shots, by a second reader in {okc}")
    E("App.partyoff()"); W(300); ck(E("pty") is None,"party ends"); 
    # typed code and guest screen
    E("partyDraw()"); g.fill('#pc','abc 23d'); g.click('[data-act=partyjoin]'); ck(E("PF")=='ABC23D',"typed code"); E("App.partyfound(null)"); W(100); E("gst={code:'ABC23D'};App.partyfound('192.168.1.9:43119')"); W(600); ck(E("document.querySelector('#guest').classList.contains('up')"),"guest screen opens inside Void"); shot('pt_guest'); E("App.back()"); ck(not E("document.querySelector('#guest').classList.contains('up')"),"back leaves")
    # backup
    E("likes.add('sp:t5');pls.unshift({id:'p1x',n:'Road',s:['sp:t6']});save.pls()"); E("act.backup()"); bk=E("BK"); ck('"rt"' not in bk and '"at"' not in bk,"backup leaves out your Spotify sign-in"); nh=E("hist.length"); E("likes.clear();pls=[];hist=[];App.restored(BK)"); W(400); ck(E("likes.has('sp:t5')") and E("pls[0].n")=='Road' and E("hist.length")==nh,"restore brings everything back"); E("App.restored(BK)"); W(200); ck(E("hist.length")==nh and E("pls.length")==1,"restoring twice doubles nothing"); E("App.restored('{\"x\":1}')")
    ck(E("WG[0]")==E("S[st.id].t"),"widget shows the song"); log.clear(); E("App.widget('next')"); W(500); ck(any('next' in a for _,a,_2 in log),"widget buttons work")
    print("page errors:",errs,"| failures:",nf[0]); b.close()
