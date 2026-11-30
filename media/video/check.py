import os
from playwright.sync_api import sync_playwright
url="file://"+os.path.abspath("stage.html")
shots=[("promo",0,1.4,"p0"),("promo",3,0.8,"p4prog"),("promo",3,2.4,"p4done"),
       ("tutorial",1,0.8,"t_step1"),("tutorial",4,1.2,"t_pair"),("promo",4,1.2,"p_cta")]
with sync_playwright() as p:
    b=p.chromium.launch(); pg=b.new_page(viewport={'width':1080,'height':1920},device_scale_factor=1)
    pg.goto(url); pg.wait_for_timeout(400)
    for v,i,t,name in shots:
        pg.evaluate(f"window.setFrame('{v}',{i},{t})")
        pg.wait_for_function("Array.from(document.images).every(i=>i.complete)")
        pg.wait_for_timeout(120)
        pg.screenshot(path=f"/tmp/chk_{name}.jpg", quality=92, type="jpeg")
    b.close()
print("checks done")
