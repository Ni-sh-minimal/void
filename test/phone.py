# Phone 2.1: speed, queue, endless play, sleep timer, endless Home, bigger library
import textwrap,time,json
src=open('test/ui.py').read(); pre,post=src.split("    # Spotify, against a stand-in for its servers\n"); apis=post.split("    g=page('window.LOCAL=0;')")[0]
exec(pre.split("with sync_playwright")[0]); exec(textwrap.dedent(apis))
ck=lambda c,m: print("ok  " if c else "FAIL",m)
with sync_playwright() as p:
    b=p.chromium.launch(); errs=[]
    c=b.new_context(viewport=dict(width=390,height=844),device_scale_factor=1.5,has_touch=True,is_mobile=True); g=c.new_page(); g.on("pageerror",lambda e:errs.append(str(e))); g.route("https://api.spotify.com/**",api); g.route("https://accounts.spotify.com/**",api)
    g.add_init_script("window.LOCAL=0;"+mock); g.goto("http://127.0.0.1:8123/index.html"); g.wait_for_timeout(300)
    E=g.evaluate; W=g.wait_for_timeout; shot=lambda k:g.screenshot(path=f"out/{k}.png")
    E("sp={cid:'0123456789abcdef0123456789abcdef',rt:'R',at:'A',exp:Date.now()+1e7};saveSp();setSongs();draw();spSync(true)"); W(2500)
    # endless home
    hs=[]
    for i in range(14): E("document.querySelector('#view').scrollTop+=6000"); W(200); hs.append(E("document.querySelector('#view').scrollHeight"))
    ck(all(y>x for x,y in zip(hs,hs[1:])),f"Home keeps growing: {hs[0]} to {hs[-1]}"); print('     ',E("[...document.querySelectorAll('#feed h2')].map(x=>x.textContent)"))
    shot('p_feed'); E("document.querySelector('#view').scrollTop=0"); W(300); shot('p_home'); n=E("feedA.length"); E("open('settings')"); E("pop()"); ck(E("document.querySelector('#feed').children.length")>10,"comes back where it was")
    # play one song, never run out
    log.clear(); E("act.one({key:'sp:t2'})"); W(3200); ck(cur['q'][0]==2 and len(cur['q'])>=60,f"one song starts an endless queue: {len(cur['q'])} songs sent"); arts=E("st.q.slice(0,31).map(i=>S[i].an)"); ck(max(arts.count(a) for a in arts)<=10 and len(set(arts))>8,f"varied artists: {len(set(arts))} in the first 30"); ck(E("new Set(st.q).size==st.q.length"),"no repeats")
    # queue
    g.click('#mini .tx'); W(500); g.click('#tools [data-act=queue]'); W(500); shot('p_queue')
    ck(E("st.auto==st.i+1"),"picked songs are marked as picked")
    g.click('[data-act=clearq]'); W(300); ck(E("st.auto==st.i+1&&st.q.length>50"),"clear queue"); g.click('#sheet [data-key=auto]'); W(200); ck(E("st.q.length==st.i+1"),"keep playing off empties it"); g.click('#sheet [data-key=auto]'); W(200); ck(E("st.q.length>60"),"and on again")
    q1=E("st.q[1]"); E("App.back()"); W(400); g.click('.ctl [data-act=next]'); W(3000); ck(E("st.id")==q1 and 'sp:t'+str(cur['q'][cur['i']])==q1,"next follows your order"); g.click('.ctl [data-act=prev]'); W(3000); ck(E("st.id")=='sp:t2',"previous goes back")
    E("st.auto=st.i+6"); a=E("st.q.slice(st.i+1,st.i+6)"); E("ctl.shuffle()"); E("ctl.shuffle()"); ck(E("st.q.slice(st.i+1,st.i+6)")==a,"shuffle and back")
    # near the end it refills
    E("st.i=st.q.length-3;st.id=st.q[st.i];dirty=0"); cur.update(q=[int(x[4:]) for x in E("st.q.slice(-3)")],i=1,ms=0); E("busy=0;spPoll()"); W(3500); ck(E("st.q.length-st.i")>60,"refills before it runs out")
    cur.update(q=[int(x[4:]) for x in E("st.q")],i=E("st.i"),ms=0); E("dirty=0;busy=0;spPoll()"); W(500)
    # sleep
    g.click('#slb'); W(500); shot('p_sleep'); g.click('[data-n="4"]'); W(200); sl=E("[zz.left,SL[0]-Date.now(),SL[2]]"); ck(sl[0]==4 and 9e5<sl[1]<1.3e6,f"after 5 songs: about {sl[1]/6e4:.1f} min, '{sl[2]}'"); 
    for k in range(4): cur['i']+=1; E("busy=0;spPoll()"); W(500)
    ck(E("zz&&zz.left")==0 and E("SL[0]-Date.now()")<2.1e5,"counts songs down to the last one"); shot('p_now'); ck(E("document.querySelector('#now .tm').getBoundingClientRect().height")<34,"timer row in place"); cur['i']+=1; E("busy=0;spPoll()"); W(500); ck(E("window.SN")==1 and not cur['p'] and E("zz")is None,"stops there")
    E("st.p=true"); E("act.sleep({m:'30'})"); ck(abs(E("SL[0]-Date.now()")-18e5)<2000 and E("SL[1]"),"30 minutes, with a fade"); E("App.sleepoff()"); ck(E("zz") is None,"can be cancelled from the notification")
    # library and speed
    big[0]=1; E("cfg.x=0;addMore()"); t0=time.time()
    while E("!!imp") and time.time()-t0<90: W(500)
    big[0]=0; n=E("songs.length"); ck(E("spc.extra.length")==3000,f"added {E('spc.extra.length')} songs in {time.time()-t0:.0f} s, {n} in all")
    g.evaluate("closeNow();stack=[];tab='library';draw()"); W(400); shot('p_lib'); ck(E("document.querySelectorAll('.vl .s').length")<90,"only a screenful of rows exists: "+str(E("document.querySelectorAll('.vl .s').length")))
    ms=E("""async()=>{const v=document.querySelector('#view');let worst=0,sum=0,n=0;for(let y=0;y<v.scrollHeight-900&&n<150;y+=1300){v.scrollTop=y;const t=performance.now();vlist();const d=performance.now()-t;worst=Math.max(worst,d);sum+=d;n++;await new Promise(requestAnimationFrame)}return [sum/n,worst]}"""); ck(ms[0]<8,f"very fast scroll costs {ms[0]:.1f} ms a frame, worst {ms[1]:.0f}")
    vis=E("""()=>{const v=document.querySelector('#view');v.scrollTop=100000;vlist();return [100,300,500].map(y=>!!document.elementFromPoint(150,y).closest('.s'))}"""); ck(all(vis),"rows are there wherever you land")
    E("railTo(document.querySelector('#rail i:nth-child(3)').getBoundingClientRect().top+2)"); W(200); shot('p_rail'); ck(E("(r=>r.top>0&&r.bottom<innerHeight)(document.querySelector('#rail').getBoundingClientRect())"),"A to Z strip stays put"); E("document.querySelector('#big').classList.remove('up')")
    g.click('[data-g=albums]'); W(400); shot('p_alb'); E("document.querySelector('#view').scrollTop=60000;vlist()"); W(200); ck(E("document.querySelectorAll('.vg .alb').length")<60 and E("!!document.elementFromPoint(100,400).closest('.alb')"),"albums: "+str(E("albums().length"))+" in library, "+str(E("document.querySelectorAll('.vg .alb').length"))+" drawn"); g.click('[data-g=artists]'); W(300); ck(E("!!document.querySelector('#rail')"),"A to Z on artists too")
    # time machine
    E("tab='home';stack=[];draw()"); W(300); g.click('.tmc[data-p=time]'); W(200); E("(e=>{e.value=1998;e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}))})(document.querySelector('[data-cfg=year]'))"); shot('p_time'); log.clear(); g.click('[data-act=travel]'); W(3500); ck(any('year%3A1998' in a for _,a,_2 in log) and cur['p'],"time machine plays the year")
    E("act['open-now']()"); W(500); g.click('#tools [data-act=find8]'); W(900); shot('p_8d'); g.click('[data-act=fx]'); ck(E("FX")==1,"opens the phone's sound effects")
    # restart keeps the queue
    q=E("st.q.slice(0,5)"); E("keepQ();spInit()"); ck(E("spLast.q.slice(0,5)")==q,"queue survives a restart")
    print("page errors:",errs); b.close()
