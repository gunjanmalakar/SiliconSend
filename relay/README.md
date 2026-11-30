# Silicon Send relay

A tiny server that lets two phones reach each other **over the internet** when they are not on the
same Wi-Fi. It pairs them by the 6-digit code shown in the app, then forwards bytes between them.

**It never sees your files.** The phones encrypt everything end-to-end (ECDH + AES-256-GCM) before
anything is sent, so the relay only ever carries ciphertext. It stores nothing and needs no account.

You only need this for *internet* transfers. Same-Wi-Fi transfers are direct and need no server.

## Run it

**With Node:**
```
npm install
PORT=8099 node server.js
```

**With Docker:**
```
docker build -t silicon-send-relay .
docker run -p 8099:8099 silicon-send-relay
```

Put it behind HTTPS (e.g. Nginx or Caddy) so the app can reach it at `wss://relay.yourdomain.com`.
A $5/month VPS is plenty — it only forwards bytes. Then set that URL in the app:
Settings menu → **Relay server…**, or change `DEFAULT_RELAY_URL` in `app/build.gradle.kts`.

## Health check
`GET /health` returns `ok`.

## Easiest free hosting — Render (gives HTTPS/WSS automatically)

The app needs a **secure** `wss://` address (Android blocks plain `ws://`). Render provides that free:

1. Go to **render.com**, sign up, and click **New + → Blueprint**.
2. Connect your **SiliconSend** GitHub repo and click **Apply**. Render reads `render.yaml` and deploys the relay.
3. When it's live, copy the service URL, e.g. `https://silicon-send-relay.onrender.com`.
4. In the app: **menu → Relay server…**, paste `wss://silicon-send-relay.onrender.com` (note **wss**, and no trailing slash), **Save**.
5. Now "Over the internet" works: one phone shows a 6-digit code, the other enters it.

Free Render instances sleep when idle, so the **first** connection after a pause can take ~30–60 s to wake — try the code once, wait, try again. For always-on, use any paid tier or a small VPS with the Dockerfile.

Other hosts work too (Railway, Fly.io, or a VPS behind Caddy/Nginx for TLS) — anything that gives a public `wss://` URL.
