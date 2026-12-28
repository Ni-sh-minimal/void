import random,json,time
import cv2,os,urllib.request,urllib.error,numpy as np
from playwright.sync_api import sync_playwright
ck=lambda c,m: print("ok  " if c else "FAIL",m); U="http://127.0.0.1:43119"
def post(p,k,b=b''):
    try: return urllib.request.urlopen(urllib.request.Request(U+p,data=b,headers={'X-Party':k})).status
    except urllib.error.HTTPError as e: return e.code
def get(p):
    try: return urllib.request.urlopen(U+p).status
    except urllib.error.HTTPError as e: return e.code
f=cv2.imread('out/cam.png'); v=cv2.VideoWriter('out/code.avi',cv2.VideoWriter_fourcc(*'MJPG'),10,(640,480)); [v.write(f[80:560]) for _ in range(20)]; v.release(); os.system('ffmpeg -y -loglevel error -i out/code.avi -pix_fmt yuv420p out/code.y4m')
with sync_playwright() as p:
    b=p.chromium.launch(); g=b.new_page(viewport=dict(width=390,height=844)); er=[]; g.on('pageerror',lambda e:er.append(str(e))); g.goto(U+'/#K7Q2MP'); g.wait_for_timeout(300); g.screenshot(path='out/g1.png'); g.fill('#nm','Aarav <x>'); g.click('#nf button'); g.wait_for_timeout(600); ck('Now Song' in g.inner_text('#now') and 'Added by Meera' in g.inner_text('#up'),"a friend's browser sees the party")
    g.fill('#q','raat'); g.click('#sf button'); g.wait_for_timeout(500); ck('Raat <b>Song</b>' in g.inner_text('#res'),"search, with odd titles shown safely"); g.click('#res button'); g.wait_for_timeout(500); ck(g.inner_text('#res button')=='Added',"adds a song"); g.screenshot(path='out/g2.png'); ck(get('/../AndroidManifest.xml')==404 and get('/app.js')==404,"only the guest page is served")
    ck(post('/state','AAAAAA')==403 and post('/add','','x'.encode())==403,"no code, no entry"); r=[post('/state','BBBBBB') for _ in range(20)]; ck(429 in r,"guessing codes gets blocked"); print('page errors',er); b.close()
    b=p.chromium.launch(args=["--use-fake-ui-for-media-stream","--use-fake-device-for-media-stream","--use-file-for-fake-video-capture="+os.path.abspath('out/code.y4m')]); c=b.new_context(viewport=dict(width=390,height=844),permissions=['camera']); g=c.new_page(); er=[]; g.on('pageerror',lambda e:er.append(str(e)))
    src=open('test/ui.py').read(); exec(src.split("import http.server")[0].split("from playwright.sync_api import sync_playwright")[1]); exec("import http.server"+src.split("import http.server")[1].split("with sync_playwright")[0])
    g.add_init_script("window.LOCAL=0;"+mock); g.goto("http://127.0.0.1:8123/index.html"); g.wait_for_timeout(300); g.evaluate("scan()"); g.wait_for_timeout(250); g.screenshot(path='out/g3.png'); g.wait_for_timeout(2500); ck(g.evaluate("gst&&gst.addr")=='192.168.1.23:43119' and g.evaluate("cam===null"),"camera scanner inside Void joins by itself, then switches the camera off"); print('page errors',er); b.close()
