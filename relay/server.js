// Silicon Send relay — a blind pipe between two phones that cannot reach each other directly.
// It pairs two peers by a short room code, then forwards EVERY message between them untouched.
// It never has the encryption key, so it only ever sees ciphertext. No account, no storage.
const http = require("http");
const { WebSocketServer } = require("ws");

const PORT = process.env.PORT || 8099;
const rooms = new Map(); // code -> { send?:ws, recv?:ws, created:ms }
const ROOM_TTL = 10 * 60 * 1000;

const server = http.createServer((req, res) => {
  if (req.url === "/health") { res.writeHead(200); return res.end("ok"); }
  res.writeHead(200, { "content-type": "text/plain" });
  res.end("Silicon Send relay is running.");
});

const wss = new WebSocketServer({ server, maxPayload: 16 * 1024 * 1024 });

function peerOf(room, ws) { return room.send === ws ? room.recv : room.send; }

wss.on("connection", (ws) => {
  ws.role = null; ws.code = null; ws.paired = false;
  const idle = setTimeout(() => ws.close(4000, "no join"), 15000);

  ws.on("message", (data, isBinary) => {
    // The very first message must be a JSON control {op:"join", code, role}. After pairing, forward raw.
    if (!ws.paired) {
      if (isBinary) return; // ignore stray binary before join
      let m; try { m = JSON.parse(data.toString()); } catch { return; }
      if (m.op !== "join" || !/^\d{6}$/.test(m.code || "") || !["send", "recv"].includes(m.role)) {
        return ws.send(JSON.stringify({ op: "error", reason: "bad-join" }));
      }
      clearTimeout(idle);
      let room = rooms.get(m.code);
      if (!room) { room = { created: Date.now() }; rooms.set(m.code, room); }
      if (room[m.role]) return ws.send(JSON.stringify({ op: "error", reason: "role-taken" }));
      room[m.role] = ws; ws.role = m.role; ws.code = m.code;
      if (room.send && room.recv) {
        room.send.paired = room.recv.paired = true;
        room.send.send(JSON.stringify({ op: "ready" }));
        room.recv.send(JSON.stringify({ op: "ready" }));
      } else {
        ws.send(JSON.stringify({ op: "waiting" }));
      }
      return;
    }
    // Paired: dumb pipe. Forward verbatim to the other peer.
    const room = rooms.get(ws.code);
    const peer = room && peerOf(room, ws);
    if (peer && peer.readyState === peer.OPEN) peer.send(data, { binary: isBinary });
  });

  ws.on("close", () => {
    clearTimeout(idle);
    const room = rooms.get(ws.code);
    if (!room) return;
    const peer = peerOf(room, ws);
    if (peer && peer.readyState === peer.OPEN) peer.close(4001, "peer left");
    rooms.delete(ws.code);
  });
  ws.on("error", () => {});
});

setInterval(() => {
  const now = Date.now();
  for (const [code, r] of rooms) if (now - r.created > ROOM_TTL) { rooms.delete(code); }
}, 60000).unref?.();

server.listen(PORT, "0.0.0.0", () => console.log(`Silicon Send relay on :${PORT}`));
module.exports = { server };
