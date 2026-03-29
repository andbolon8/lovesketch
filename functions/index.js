/**
 * Бэкенд LoveSketch: ЮКасса + RuStore Push.
 *
 * firebase functions:config:set yookassa.shop_id="XXX" yookassa.secret_key="XXX"
 * firebase functions:config:set rustore.project_id="XXX" rustore.key_id="XXX"
 * firebase deploy --only functions
 */
const functions = require("firebase-functions");
const admin = require("firebase-admin");
admin.initializeApp();
const db = admin.database();

const SHOP_ID = functions.config().yookassa?.shop_id || "";
const SECRET_KEY = functions.config().yookassa?.secret_key || "";
const API = "https://api.yookassa.ru/v3";

async function ykRequest(method, path, body) {
  const auth = Buffer.from(`${SHOP_ID}:${SECRET_KEY}`).toString("base64");
  const opts = { method, headers: { "Content-Type":"application/json", Authorization:`Basic ${auth}` }};
  if (method === "POST") opts.headers["Idempotence-Key"] = `${Date.now()}-${Math.random().toString(36).slice(2)}`;
  if (body) opts.body = JSON.stringify(body);
  const r = await fetch(`${API}${path}`, opts);
  const d = await r.json();
  if (!r.ok) throw new Error(`YK ${r.status}: ${JSON.stringify(d)}`);
  return d;
}

async function activateSub(uid, pid) {
  const now = Date.now();
  await db.ref(`/users/${uid}/subscription`).update({
    active: true, plan: "full", paymentId: pid,
    activatedAt: now, expiresAt: now + 30*24*3600000, provider: "yookassa"
  });
}

// POST /createPayment — создаёт платёж из payment_token
exports.createPayment = functions.https.onRequest(async (req, res) => {
  res.set("Access-Control-Allow-Origin","*");
  if (req.method==="OPTIONS") return res.status(204).send("");
  if (req.method!=="POST") return res.status(405).json({error:"POST only"});
  try {
    const { payment_token, user_id, amount, description } = req.body;
    if (!payment_token||!user_id) return res.status(400).json({error:"missing fields"});
    const p = await ykRequest("POST","/payments",{
      amount:{value:amount||"199.00",currency:"RUB"},
      payment_token, capture:true, save_payment_method:true,
      description: description||"LoveSketch — тариф ПОЛНЫЙ",
      metadata:{user_id, product:"lovesketch_full"},
      confirmation:{type:"redirect",return_url:"lovesketch://payment-result"}
    });
    if (p.status==="succeeded") await activateSub(user_id, p.id);
    res.json({ payment_id:p.id, status:p.status,
      confirmation_url: p.confirmation?.confirmation_url||"" });
  } catch(e) { console.error(e); res.status(500).json({error:e.message}); }
});

// GET /checkPayment — проверяет статус
exports.checkPayment = functions.https.onRequest(async (req, res) => {
  res.set("Access-Control-Allow-Origin","*");
  try {
    const { payment_id, user_id } = req.query;
    if (!payment_id) return res.status(400).json({error:"missing payment_id"});
    const p = await ykRequest("GET",`/payments/${payment_id}`);
    if (p.status==="succeeded" && user_id) await activateSub(user_id, p.id);
    res.json({ payment_id:p.id, status:p.status, paid:p.status==="succeeded" });
  } catch(e) { res.status(500).json({error:e.message}); }
});

// POST /yookassaWebhook — вебхук от ЮКассы
exports.yookassaWebhook = functions.https.onRequest(async (req, res) => {
  if (req.method!=="POST") return res.status(405).send("");
  try {
    const ev = req.body;
    const p = ev.object;
    if (ev.event==="payment.succeeded" && p.metadata?.user_id) {
      await activateSub(p.metadata.user_id, p.id);
    }
    res.status(200).send("OK");
  } catch(e) { console.error(e); res.status(500).send("Error"); }
});

// RuStore Push — отправка пушей о рисунках
const RS_PID = functions.config().rustore?.project_id||"";
const RS_KID = functions.config().rustore?.key_id||"";
async function rsToken() {
  const r = await fetch("https://vkpns.rustore.ru/v1/auth",{method:"POST",
    headers:{"Content-Type":"application/json"},
    body:JSON.stringify({keyId:RS_KID,projectId:RS_PID})});
  return (await r.json()).jwe;
}

exports.sendDrawingNotification = functions.database
  .ref("/notifications/{nid}")
  .onCreate(async (snap) => {
    const d = snap.val(); if (!d) return;
    try {
      const uSnap = await db.ref(`/rooms/${d.roomId}/users`).get();
      const users=[]; uSnap.forEach(c=>users.push(c.val()));
      const rid = users.find(u=>u!==d.senderId); if (!rid) return;
      const tSnap = await db.ref(`/users/${rid}/pushToken`).get();
      const tok = tSnap.val(); if (!tok) return;
      const jwt = await rsToken();
      await fetch(`https://vkpns.rustore.ru/v1/projects/${RS_PID}/messages:send`,{
        method:"POST", headers:{"Content-Type":"application/json",Authorization:`Bearer ${jwt}`},
        body:JSON.stringify({message:{token:tok,
          data:JSON.stringify({type:d.type||"new_drawing",senderName:d.senderName||"",imageUrl:d.imageUrl||""}),
          android:{priority:"HIGH"}}})
      });
      await snap.ref.remove();
    } catch(e) { console.error("Push err:",e); }
  });
