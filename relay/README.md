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
