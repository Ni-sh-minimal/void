# Party controls: a real host page and two real guest pages, joined by a stand-in for the phone's little server.
import textwrap,json,io,urllib.parse
src=open('test/ui.py').read(); pre,post=src.split("    # Spotify, against a stand-in for its servers\n"); apis=post.split("    g=page('window.LOCAL=0;')")[0]
exec(pre.split("with sync_playwright")[0]); exec(textwrap.dedent(apis)); nf=[0]
mock=mock.replace("sleepAt(e,f,l)","hold(){},holdOff(){},widget(){},partyStart(c){window.PC=c;f('partyon','192.168.1.23:43119')},partyStop(){f('partyoff')},partyState(j){window.PS=j},partyReply(i,j){(window.PR=window.PR||{})[i]=j},partyCan(u,j){(window.CANS=window.CANS||{})[u]=j},partyKick(u){window.KICK=u},sleepAt(e,f,l)")
def ck(c,m): print("ok  " if c else "FAIL",m); nf[0]+=not c
with sync_playwright() as p:
    b=p.chromium.launch(); errs=[]; c=b.new_context(viewport=dict(width=390,height=844),device_scale_factor=1.5,has_touch=True,is_mobile=True); g=c.new_page(); g.on("pageerror",lambda e:errs.append('host '+str(e)))
    for u in ("https://api.spotify.com/**","https://accounts.spotify.com/**"): g.route(u,api)
    import PIL.Image as I
    def pic(route): b_=io.BytesIO(); I.new('RGB',(60,60),(140,140,140)).save(b_,'PNG'); route.fulfill(body=b_.getvalue(),content_type='image/png')
    g.route("**/cover/**",pic); g.add_init_script("window.LOCAL=0;"+mock); g.goto("http://127.0.0.1:8123/index.html"); E=g.evaluate; W=g.wait_for_timeout; W(1500)
    E("sp={cid:'0123456789abcdef0123456789abcdef',rt:'R',at:'A',exp:Date.now()+1e7};saveSp();setSongs();draw();spSync(true)"); W(2300); E("void seq(['sp:t2'],0)"); W(3000)
    E("open('party')"); W(300); g.click('[data-act=partygo]'); W(600); ck(E("CANS['*']")=='{"add":1}',"new friends start with adding songs only")
    n=[0]
    def srv(route):
        r=route.request; u=r.headers.get('x-id'); op=urllib.parse.urlparse(r.url).path[1:]
        if r.method=='GET': return route.fulfill(body=open('assets/guest.html').read(),content_type='text/html') if op=='' else route.fulfill(status=404,body='')
        if op=='state':
            E("snap()"); s=json.loads(E("PS")); s['can']=json.loads(E(f"CANS['{u}']||CANS['*']")); return route.fulfill(json=s)
        n[0]+=1; E(f"void App.partyask({n[0]},{json.dumps(op)},{json.dumps(r.post_data or '')},{json.dumps(urllib.parse.unquote(r.headers['x-name']))},'{u}')"); g.wait_for_function(f"window.PR&&PR[{n[0]}]"); route.fulfill(body=E(f"PR[{n[0]}]"),content_type='application/json')
    def guest(name):
        x=b.new_context(viewport=dict(width=390,height=844),device_scale_factor=1.5,has_touch=True,is_mobile=True).new_page(); x.on("pageerror",lambda e:errs.append(name+' '+str(e))); x.route("http://party.test/**",srv); x.route("https://i.scdn.co/**",pic); x.goto(f"http://party.test/#{E('pty.code')}"); x.fill('#nm',name); x.click('#nf button'); x.wait_for_timeout(700); return x,x.evaluate("uid")
    a,ua=guest('Asha'); m,um=guest('Meera'); E(f"App.partypeople('{ua}\\tAsha\\n{um}\\tMeera')"); W(300); g.screenshot(path='out/pg_host.png')
    see=lambda x:x.evaluate("[...document.querySelectorAll('[data-op],[data-id],#sk,#mx')].filter(e=>e.offsetParent&&!e.hidden).map(e=>e.dataset.op||(e.dataset.id?'add':e.id))")
    ck(set(see(a))==set(),"a new friend sees no host buttons"); a.fill('#q','raat'); a.click('#sf button'); a.wait_for_timeout(900); ck(set(see(a))=={'add'},"only Add on search results"); a.screenshot(path='out/pg_a1.png')
    plays=lambda:[x for x in log if x[0]=='PUT' and '/me/player/play' in x[1]]
    raw=lambda x,op,d:x.evaluate("([o,d])=>req(o,d)",[op,d]); log.clear(); bad=[raw(a,o,d).get('no') for o,d in (('play','sp:t5'),('pause','0'),('skip','1'),('seek','5'),('order','mix'),('remove','0:sp:t1'))]; ck(bad==[1]*6 and not log,"sneaking past the page does nothing: the host's phone refuses")
    g.locator('#ppl .opt').first.click(); W(400); ck('Asha' in g.inner_text('#sheet h3'),"tap a friend to choose"); g.click('#sheet [data-k=play]'); W(300); g.screenshot(path='out/pg_sheet.png'); ck('Adds and plays songs' in g.inner_text('#ppl').replace('\xa0',' '),"their row says what they can do: "+g.inner_text('#ppl').replace('\n',' | ')); a.wait_for_timeout(3300); ck(set(see(a))=={'add','play'},"Asha gets Play within seconds, nothing else"); ck(set(see(m))==set(),"Meera is unchanged"); a.screenshot(path='out/pg_a2.png')
    # play now, with two added songs still waiting
    E("ctl.insert('sp:t7');ctl.insert('sp:t8')"); W(1500); q0=E("st.q.slice(st.i+1,st.i+3)"); log.clear(); t=a.evaluate("last[5].id"); a.locator('#res [data-op=play]').nth(5).click(); W(1500); ck(E("st.id")==t and E("st.q.slice(st.i+1,st.i+3)")==q0,"Play starts it and keeps the waiting songs next"); us=json.loads(plays()[-1][2])['uris']; ck(len(plays())==1 and us[0].endswith(t[3:]) and not any(x.endswith(y[3:]) for x in us[1:] for y in q0),"waiting songs are not sent twice"); ck(E("st.by[st.id]")=='Asha',"shows who played it")
    # Meera gets everything except order
    cur.update(p=True); E("shut()"); W(300); g.locator('#ppl .opt').nth(1).click(); W(300); g.click('#sheet [data-k="*"]'); W(200); g.click('#sheet [data-k=order]'); W(200); E("shut()"); m.wait_for_timeout(3400); s=set(see(m)); ck(s=={'play','pause','skip','seek','sk','remove'}-{'seek'},f"all but changing the order: {sorted(s)}"); ck(raw(m,'order','mix').get('no')==1,"order stays refused"); m.screenshot(path='out/pg_m.png')
    m.click('[data-op=pause]'); m.wait_for_timeout(500); ck(E("st.p")==False,"pause"); m.click('[data-op=pause]'); m.wait_for_timeout(500); ck(E("st.p")==True,"play"); raw(m,'pause','1'); ck(E("st.p")==True,"pressing play twice does not pause")
    raw(m,'seek','90000'); ck(abs(E("pos()")-90000)<1500,"move within the song"); ck(raw(m,'seek','1e12')['ok']==False and raw(m,'seek','x')['ok']==False,"silly positions refused")
    w=E("st.q[st.i+3]"); L_=E("st.q.length"); m.wait_for_timeout(3200); m.locator('#up [data-op=remove]').nth(2).click(); m.wait_for_timeout(500); ck(E("st.q[st.i+3]")!=w,"remove a song"); x1=E("st.q[st.i+1]"); m.click('[data-op=skip][data-d="1"]'); m.wait_for_timeout(500); ck(E("st.id")==x1,"skip")
    # order
    g.locator('#ppl .opt').nth(1).click(); W(300); g.click('#sheet [data-k=order]'); E("shut()"); ck('All host controls' in g.inner_text('#ppl'),"row says All host controls"); m.wait_for_timeout(3400); h=E("head()-st.i-1"); u=E("st.q.slice(st.i+1,st.i+9)"); m.screenshot(path='out/pg_m2.png'); r=m.evaluate(f"req('order','+{h}:{u[h]}')"); v=E("st.q.slice(st.i+1,st.i+9)"); ck(r['ok'] and v[h]==u[h+1] and v[h+1]==u[h],"move a song down"); m.wait_for_timeout(400); r=m.evaluate(f"req('order','-{h+1}:{u[h]}')"); ck(E("st.q.slice(st.i+1,st.i+9)")==u,"and back up"); ck(m.evaluate(f"req('order','-{h}:{u[h]}')")['ok']==False,"cannot jump ahead of songs already sent to Spotify")
    ck(m.evaluate("req('remove','3:sp:made')")['ok']==False and m.evaluate("req('play','sp:made')")['ok']==False,"made-up songs refused")
    # defaults, twins, removal
    g.locator('#ppl .opt').last.click(); W(300); g.click('#sheet [data-k=add]'); W(200); E("shut()"); ck(json.loads(E("CANS['*']"))['add']==0 and json.loads(E(f"CANS['{ua}']"))['add']==1,"changing new friends leaves the others alone"); z,uz=guest('Asha'); E(f"App.partypeople('{ua}\\tAsha\\n{um}\\tMeera\\n{uz}\\tAsha')"); W(200); ck('Asha 2' in g.inner_text('#ppl') and not z.is_visible('#sf'),"same name, separate person; watching only")
    g.locator('#ppl .opt').nth(2).click(); W(300); g.click('#sheet [data-act=pkick]'); W(300); ck(E("KICK")==uz and 'Asha 2' not in g.inner_text('#ppl') and not raw(z,'add','sp:t5')['ok'],"remove from party")
    a.reload(); ck(a.evaluate("uid")==ua and a.input_value('#nm')=='Asha',"a refresh keeps their name and permissions")
    print("page errors:",errs,"| failures:",nf[0]); b.close()
