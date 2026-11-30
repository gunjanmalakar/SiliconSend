import os, subprocess, time
from playwright.sync_api import sync_playwright

FPS = 30
OUT = os.path.abspath("out"); os.makedirs(OUT, exist_ok=True)
FR = "/tmp/vf"; os.makedirs(FR, exist_ok=True)
url = "file://" + os.path.abspath("stage.html")

def encode_scene(frames_dir, n, dst):
    tmp = dst + ".part.mp4"
    subprocess.run(["ffmpeg","-y","-framerate",str(FPS),"-i",os.path.join(frames_dir,"f%04d.jpg"),
        "-frames:v",str(n),"-c:v","libx264","-crf","20","-preset","veryfast",
        "-pix_fmt","yuv420p","-vf","format=yuv420p",tmp],
        check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    os.replace(tmp, dst)

def concat(scene_files, dst):
    lst = dst + ".list.txt"
    with open(lst,"w") as f:
        for s in scene_files: f.write(f"file '{s}'\n")
    tmp = dst + ".part.mp4"
    subprocess.run(["ffmpeg","-y","-f","concat","-safe","0","-i",lst,"-c","copy",tmp],
        check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    os.replace(tmp, dst); os.remove(lst)

with sync_playwright() as p:
    b = p.chromium.launch()
    pg = b.new_page(viewport={"width":1080,"height":1920}, device_scale_factor=1)
    pg.goto(url); pg.wait_for_timeout(400)
    pg.evaluate("document.fonts.ready")
    for video in ["promo","tutorial"]:
        durs = pg.evaluate(f"window.sceneDurs('{video}')")
        scene_files = []
        t0 = time.time()
        for i, dur in enumerate(durs):
            n = max(1, round(dur*FPS))
            d = os.path.join(FR, f"{video}_{i}"); os.makedirs(d, exist_ok=True)
            for f in range(n):
                t = f/FPS
                pg.evaluate(f"window.setFrame('{video}',{i},{t})")
                if f == 0:
                    pg.wait_for_function("Array.from(document.images).every(i=>i.complete && i.naturalWidth>0)")
                    pg.wait_for_timeout(120)
                pg.screenshot(path=os.path.join(d, f"f{f:04d}.jpg"), quality=92, type="jpeg")
            dst = os.path.join(OUT, f"{video}_scene{i:02d}.mp4")
            encode_scene(d, n, dst); scene_files.append(dst)
            print(f"  {video} scene {i}: {n} frames")
        concat(scene_files, os.path.join(OUT, f"{video}.mp4"))
        for s in scene_files: os.remove(s)
        print(f"{video}.mp4 done in {time.time()-t0:.0f}s")
    b.close()
print("ALL DONE")
