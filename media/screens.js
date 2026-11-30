// Shared renderers for the Silicon Send phone mockups (used by the web page and the videos).
(function (root) {
  function logoSvg() {
    return `<svg viewBox="0 0 108 108" xmlns="http://www.w3.org/2000/svg">
      <path stroke="#ffffff" stroke-opacity="0.45" stroke-width="4.5" stroke-linecap="round" d="M12,50 L26,47"/>
      <path stroke="#ffffff" stroke-opacity="0.72" stroke-width="4.5" stroke-linecap="round" d="M14,60 L28,57"/>
      <path fill="#ffffff" d="M29.87,74.7 L78.15,54 L29.87,33.3 L29.85,49.4 L64.35,54 L29.85,58.6 Z"/>
      <path fill="#9FC0FF" fill-opacity="0.55" d="M29.85,49.4 L64.35,54 L29.85,58.6 Z"/>
    </svg>`;
  }

  // A convincing QR-style graphic (decorative mock, not a scannable code).
  function qrSvg(seed) {
    const N = 25, cell = 26, pad = 0;
    let s = seed || 7;
    const rnd = () => (s = (s * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff;
    const finder = (x, y) => {
      let r = `<rect x="${x*cell}" y="${y*cell}" width="${7*cell}" height="${7*cell}" fill="#0F172A"/>`;
      r += `<rect x="${(x+1)*cell}" y="${(y+1)*cell}" width="${5*cell}" height="${5*cell}" fill="#fff"/>`;
      r += `<rect x="${(x+2)*cell}" y="${(y+2)*cell}" width="${3*cell}" height="${3*cell}" fill="#0F172A"/>`;
      return r;
    };
    const inFinder = (x, y) =>
      (x < 8 && y < 8) || (x > N - 9 && y < 8) || (x < 8 && y > N - 9);
    let mods = "";
    for (let y = 0; y < N; y++) for (let x = 0; x < N; x++) {
      if (inFinder(x, y)) continue;
      if (rnd() > 0.52) mods += `<rect x="${x*cell}" y="${y*cell}" width="${cell}" height="${cell}" fill="#0F172A"/>`;
    }
    const size = N * cell;
    return `<svg viewBox="0 0 ${size} ${size}" width="560" height="560" xmlns="http://www.w3.org/2000/svg">
      <rect width="${size}" height="${size}" fill="#fff"/>${mods}
      ${finder(0,0)}${finder(N-7,0)}${finder(0,N-7)}</svg>`;
  }

  function statusbar() {
    return `<div class="statusbar"><span>9:41</span>
      <span class="right"><span>5G</span><span>&#9926;</span><span>&#9211;</span></span></div>`;
  }
  const L = `<div class="logo">${logoSvg()}</div>`;

  const SCREENS = {
    home: () => `${statusbar()}
      <div class="appbar">${L}<div class="title">Silicon Send</div><div class="dots">&#8942;</div></div>
      <div class="pad">
        <div class="hero-logo">${logoSvg()}</div>
        <div class="h1">Send any file, phone to phone</div>
        <div class="sub">No account. No size limit.<br>Encrypted end-to-end.</div>
        <div style="height:70px"></div>
        <div class="btn primary"><span class="i">&#10148;</span> Send a file</div>
        <div style="height:30px"></div>
        <div class="btn tonal"><span class="i">&#11015;</span> Receive a file</div>
        <div style="height:56px"></div>
        <div class="card">
          <div class="row" style="margin-bottom:20px"><span class="lock">&#128274;</span>
            <b style="font-size:32px">How it works</b></div>
          <div class="bulletline"><span class="d">&bull;</span> Same Wi-Fi: scan a QR &mdash; no internet needed.</div>
          <div class="bulletline"><span class="d">&bull;</span> Far apart: share a 6-digit code.</div>
          <div class="bulletline"><span class="d">&bull;</span> Every file is encrypted before it leaves.</div>
        </div>
      </div>`,

    send: () => `${statusbar()}
      <div class="appbar"><div class="back">&#8592;</div><div class="title">Send a file</div></div>
      <div class="pad">
        <div class="card"><div class="row">
          <div class="filetile">&#128196;</div>
          <div><div style="font-size:34px;font-weight:700">holiday_video.mp4</div>
          <div class="muted" style="font-size:29px;margin-top:8px">312 MB</div></div></div></div>
        <div style="height:50px"></div>
        <div class="h2">How do you want to send it?</div>
        <div style="height:30px"></div>
        <div class="method"><div class="circle">&#128246;</div>
          <div><div style="font-size:34px;font-weight:700">Same Wi-Fi</div>
          <div class="muted" style="font-size:28px;margin-top:6px;line-height:1.3">Fastest. Shows a QR code. Works with no internet.</div></div>
          <div style="font-size:44px" class="muted">&#9783;</div></div>
        <div style="height:26px"></div>
        <div class="method"><div class="circle">&#127760;</div>
          <div><div style="font-size:34px;font-weight:700">Over the internet</div>
          <div class="muted" style="font-size:28px;margin-top:6px;line-height:1.3">For phones in different places. Share a 6-digit code.</div></div></div>
      </div>`,

    qr: () => `${statusbar()}
      <div class="pad center" style="padding-top:150px">
        <div class="qrcard">${qrSvg(11)}</div>
        <div style="height:56px"></div>
        <div class="h2">Scan this with the other phone</div>
        <div class="sub">On the other phone: Receive &rarr; Scan QR.</div>
        <div style="height:34px"></div>
        <div class="chip">&#128274; Encrypted end-to-end</div>
        <div style="height:120px"></div>
        <div class="btn ghost" style="width:360px">Cancel</div>
      </div>`,

    code: () => `${statusbar()}
      <div class="pad center" style="padding-top:170px">
        <div class="sub" style="font-size:33px">Your code</div>
        <div style="height:26px"></div>
        <div class="codebox">428571</div>
        <div style="height:50px"></div>
        <div class="h2">Enter this code on the other phone</div>
        <div class="sub">Works between phones anywhere.</div>
        <div style="height:34px"></div>
        <div class="chip">&#128274; Encrypted end-to-end</div>
      </div>`,

    progress: (pct) => {
      const p = pct == null ? 67 : pct;
      const r = 190, circ = 2 * Math.PI * r, dash = (p / 100) * circ;
      return `${statusbar()}
      <div class="pad center" style="padding-top:260px">
        <div class="ring"><svg width="420" height="420" viewBox="0 0 420 420">
          <circle cx="210" cy="210" r="${r}" fill="none" stroke="#E6ECF5" stroke-width="26"/>
          <circle cx="210" cy="210" r="${r}" fill="none" stroke="#2563EB" stroke-width="26"
            stroke-linecap="round" stroke-dasharray="${dash} ${circ}"/></svg>
          <div class="pct"><b>${p}%</b><span class="muted" style="font-size:30px">Sending</span></div></div>
        <div style="height:56px"></div>
        <div style="font-size:34px;font-weight:700">holiday_video.mp4</div>
        <div class="muted" style="font-size:30px;margin-top:12px">209 MB / 312 MB &bull; 48 MB/s</div>
        <div style="height:30px"></div>
        <div class="chip">&#128274; Encrypted end-to-end</div>
        <div style="height:120px"></div>
        <div class="btn ghost" style="width:360px">Cancel</div>
      </div>`;
    },

    done: () => `${statusbar()}
      <div class="pad center" style="padding-top:320px">
        <div class="check">&#10003;</div>
        <div style="height:40px"></div>
        <div class="h1" style="margin-top:0">File received</div>
        <div class="sub" style="font-size:33px">holiday_video.mp4<br>312 MB</div>
        <div style="height:70px"></div>
        <div style="display:flex;gap:28px">
          <div class="btn primary" style="width:300px;height:116px;font-size:36px">&#128194; Open</div>
          <div class="btn tonal" style="width:300px;height:116px;font-size:36px">&#8599; Share</div></div>
      </div>`,
  };

  root.SiliconScreens = { SCREENS, logoSvg, qrSvg };
})(window);
