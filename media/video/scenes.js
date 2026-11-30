// Deterministic scene definitions for the Silicon Send videos.
// Each scene: { dur: seconds, render(t) -> innerHTML of #stage }, with t in [0, dur].
(function (root) {
  const clamp = (x, a, b) => Math.max(a, Math.min(b, x));
  const easeOut = (x) => 1 - Math.pow(1 - clamp(x, 0, 1), 3);
  const easeInOut = (x) => (x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2);
  const seg = (t, s, l) => easeOut((t - s) / l);
  const fadeUp = (p, d = 46) => `opacity:${p.toFixed(3)};transform:translateY(${((1 - p) * d).toFixed(1)}px)`;
  const pop = (p) => `opacity:${p.toFixed(3)};transform:scale(${(0.86 + 0.14 * p).toFixed(3)})`;
  const logo = () => root.SiliconScreens.logoSvg();

  const blobs = `<div class="blob" style="width:420px;height:420px;left:-80px;top:-60px;background:#4F46E5"></div>
    <div class="blob" style="width:460px;height:460px;right:-120px;bottom:-80px;background:#06B6D4"></div>`;

  function badge(size, t, rot = 0) {
    const shineLeft = ((t / 2.2) % 1) * 190 - 60;
    return `<div class="badge" style="width:${size}px;height:${size}px;transform:rotate(${rot}deg)">
      <div class="shine" style="left:${shineLeft}%"></div>${logo()}</div>`;
  }
  function phone(img, overlay = "") {
    return `<div style="position:relative;display:inline-block"><div class="vphone"><img src="../screens/${img}.png"></div>${overlay}</div>`;
  }
  const chip = (icon, text) => `<div class="chip"><span class="i">${icon}</span> ${text}</div>`;

  // ---------------- PROMO (WhatsApp status, ~15s) ----------------
  const promo = [
    { dur: 2.7, render(t) {
      const rot = (1 - seg(t, 0.1, 0.85)) * -14;
      return `${blobs}<div class="center">
        <div style="${pop(seg(t, 0.1, 0.7))}">${badge(360, t, rot)}</div>
        <div style="height:60px"></div>
        <div class="title" style="${fadeUp(seg(t, 0.75, 0.6))}">Silicon Send</div>
        <div class="subt" style="${fadeUp(seg(t, 1.05, 0.6))}">Send any file, phone to phone</div>
      </div>`;
    }},
    { dur: 2.9, render(t) {
      return `${blobs}<div class="center">
        <div class="kicker" style="${fadeUp(seg(t,0.05,0.5))}">No account &bull; No limits</div>
        <div style="height:34px"></div>
        <div class="title" style="${fadeUp(seg(t,0.25,0.6))}">Any file.<br><span class="g">Any size.</span></div>
        <div class="subt" style="${fadeUp(seg(t,0.7,0.6))}">Photos, videos, zips, APKs &mdash;<br>straight from phone to phone.</div>
      </div>`;
    }},
    { dur: 3.3, render(t) {
      const rows = [
        ["&#9889;", "Full-speed transfers", 0.1],
        ["&#128274;", "Encrypted end-to-end", 0.5],
        ["&#128246;", "Works with no internet", 0.9],
        ["&#8734;", "No size limit, no ads", 1.3],
      ];
      const items = rows.map(([i, tx, s]) => `<div style="${fadeUp(seg(t, s, 0.5))};margin:18px 0">${chip(i, tx)}</div>`).join("");
      return `${blobs}<div class="center">
        <div class="title" style="font-size:66px;${fadeUp(seg(t,0,0.4))}">Why you'll love it</div>
        <div style="height:48px"></div>${items}</div>`;
    }},
    { dur: 3.6, render(t) {
      const img = t < 1.9 ? "progress" : "done";
      const up = seg(t, 0.1, 0.6);
      const cap = t < 1.9 ? ["Blazing fast", "Encrypted the whole way"] : ["Delivered.", "Byte-perfect, verified on arrival"];
      return `${blobs}
        <div class="stepchip"><div class="lockline" style="${fadeUp(seg(t,0.2,0.5))}">&#128274; End-to-end encrypted</div></div>
        <div class="center" style="justify-content:flex-start;padding-top:230px">
          <div style="${pop(up)}">${phone(img)}</div>
        </div>
        <div class="caption"><div class="big" style="${fadeUp(seg(t,0.3,0.5))}">${cap[0]}</div>
          <div class="small" style="${fadeUp(seg(t,0.5,0.5))}">${cap[1]}</div></div>`;
    }},
    { dur: 3.0, render(t) {
      return `${blobs}<div class="center">
        <div style="${pop(seg(t,0.05,0.6))}">${badge(220, t)}</div>
        <div style="height:46px"></div>
        <div class="title" style="font-size:72px;${fadeUp(seg(t,0.35,0.5))}">Silicon Send</div>
        <div style="height:30px"></div>
        <div class="pill" style="${fadeUp(seg(t,0.6,0.5))}">&#11015; Download now</div>
        <div class="subt" style="font-size:34px;${fadeUp(seg(t,0.85,0.5))}">A Silicon Dreams app</div>
      </div>`;
    }},
  ];

  // ---------------- TUTORIAL (~32s) ----------------
  function step(n, total, title, img, capBig, capSmall, extra = "") {
    return { dur: 4.2, render(t) {
      const up = seg(t, 0.08, 0.6);
      return `${blobs}
        <div class="stepchip" style="${fadeUp(seg(t,0,0.4))}"><div class="n">${n}</div><div class="t">${title}</div></div>
        <div class="center" style="justify-content:flex-start;padding-top:270px">
          <div style="${pop(up)}">${phone(img, extra(t))}</div>
        </div>
        <div class="caption"><div class="big" style="${fadeUp(seg(t,0.35,0.5))}">${capBig}</div>
          <div class="small" style="${fadeUp(seg(t,0.55,0.5))}">${capSmall}</div></div>`;
    }};
  }
  const noExtra = () => "";
  function ripple(t) {
    // a tap pulse over the "Send a file" button (~54% down the phone)
    const p = (t % 1.3) / 1.3; const r = 40 + p * 150; const op = 1 - p;
    return `<div class="ripple" style="left:50%;top:52%;width:${r*2}px;height:${r*2}px;margin-left:${-r}px;margin-top:${-r}px;opacity:${op.toFixed(2)}"></div>`;
  }

  const tutorial = [
    { dur: 3.0, render(t) {
      return `${blobs}<div class="center">
        <div style="${pop(seg(t,0.05,0.6))}">${badge(240, t)}</div>
        <div style="height:50px"></div>
        <div class="title" style="font-size:72px;${fadeUp(seg(t,0.4,0.5))}">How to send a file</div>
        <div class="subt" style="${fadeUp(seg(t,0.7,0.5))}">in 5 easy steps</div>
      </div>`;
    }},
    step(1, 5, "Open &amp; tap Send", "home", "Open Silicon Send", "Tap <b>Send a file</b>", ripple),
    step(2, 5, "Pick file &amp; method", "send", "Choose how to send", "Same Wi-Fi, or over the internet", noExtra),
    step(3, 5, "Show the code", "qr", "Show the QR code", "or share the 6-digit code", noExtra),
    step(4, 5, "Pair the phones", "code", "On the other phone", "Receive &rarr; scan the QR or enter the code", noExtra),
    step(5, 5, "Send!", "progress", "The file flies across", "Encrypted end-to-end, full speed", noExtra),
    { dur: 3.4, render(t) {
      return `${blobs}
        <div class="center" style="justify-content:flex-start;padding-top:270px">
          <div style="${pop(seg(t,0.08,0.6))}">${phone("done")}</div></div>
        <div class="caption"><div class="big" style="${fadeUp(seg(t,0.3,0.5))}">Done! &#10003;</div>
          <div class="small" style="${fadeUp(seg(t,0.5,0.5))}">Open or share the file on the other phone</div></div>`;
    }},
    { dur: 3.2, render(t) {
      return `${blobs}<div class="center">
        <div style="${pop(seg(t,0.05,0.6))}">${badge(210, t)}</div>
        <div style="height:40px"></div>
        <div class="title" style="font-size:68px;${fadeUp(seg(t,0.35,0.5))}">Silicon Send</div>
        <div class="subt" style="${fadeUp(seg(t,0.6,0.5))}">Free &bull; No account &bull; Encrypted</div>
        <div style="height:26px"></div>
        <div class="pill" style="${fadeUp(seg(t,0.8,0.5))}">&#11015; Download today</div>
      </div>`;
    }},
  ];

  root.VIDEOS = { promo, tutorial };
})(window);
