import sys
from playwright.sync_api import sync_playwright
base="file://"+__import__("os").path.abspath("mock.html")
screens=["home","send","qr","code","progress","done"]
with sync_playwright() as p:
    b=p.chromium.launch(); pg=b.new_page(viewport={'width':1080,'height':2160},device_scale_factor=1)
    for s in screens:
        pg.goto(f"{base}?s={s}"); pg.wait_for_timeout(250)
        pg.screenshot(path=f"screens/{s}.png", clip={'x':0,'y':0,'width':1080,'height':2160})
        print("shot", s)
    b.close()
