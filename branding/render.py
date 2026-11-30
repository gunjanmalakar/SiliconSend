import sys
from playwright.sync_api import sync_playwright
svg = open(sys.argv[1]).read()
size = int(sys.argv[3]) if len(sys.argv)>3 else 512
html = f'<!doctype html><meta charset=utf-8><style>*{{margin:0}}body{{width:{size}px;height:{size}px}}svg{{width:{size}px;height:{size}px;display:block}}</style>{svg}'
with sync_playwright() as p:
    b=p.chromium.launch(); pg=b.new_page(viewport={'width':size,'height':size},device_scale_factor=1)
    pg.set_content(html); pg.wait_for_timeout(200)
    pg.screenshot(path=sys.argv[2], omit_background=True, clip={'x':0,'y':0,'width':size,'height':size})
    b.close()
print("rendered", sys.argv[2], size)
