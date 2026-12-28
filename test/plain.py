# The normal 2.3.1 build: no notification access anywhere, one-song hand-over to YouTube Music.
src=open('test/v23.py').read(); a,b=src.split("    # karaoke on a Spotify song\n")
exec(a.replace("window.CWT=1","").split("\nwith sync_playwright")[0]); body="with sync_playwright"+a.replace("window.CWT=1","").split("\nwith sync_playwright",1)[1]+'''
    E("cfg.yt=true;Native.save('settings',JSON.stringify(cfg))"); g.reload(); W(1500); ck(E("cfg.yt")==False,"a leftover switch cannot strand you")
    E("open('settings')"); W(400); t=g.inner_text('#view'); ck('YouTube Music mode' not in t and 'Live widget' not in t,"nothing asks for notification access"); shot('p_set')
    E("sp={cid:'0123456789abcdef0123456789abcdef',rt:'R',at:'A',exp:Date.now()+1e7};saveSp();setSongs();spSync(true)"); W(2300); E("more('sp:t2')"); W(500); shot('p_more'); g.click('[data-act=ytone]'); W(200); ck(E("YP.at(-1)[0]")=='Raat Song 2',"Play in YouTube Music hands the song over")
    E("void seq(['sp:t2','sp:t5'],0)"); W(3000); ck(E("st.p&&mode=='sp'"),"Spotify plays as before"); g.click('#mini .tx'); W(700); g.click('[data-act=sing]'); W(500); g.click('[data-act=lyrok]'); W(800); ck(g.locator('.ks p').count()>5,"karaoke works")
    print("page errors:",errs,"| failures:",nf[0]); b.close()
'''
exec(body)
