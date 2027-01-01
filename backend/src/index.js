const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET,POST,PUT,OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type,Authorization",
  "Access-Control-Max-Age": "86400"
};

const json = (data, status = 200) => new Response(JSON.stringify(data), {
  status, headers: { ...corsHeaders, "Content-Type": "application/json; charset=utf-8" }
});
const fail = (message, status = 400) => json({ ok: false, error: message }, status);

function hex(bytes) {
  return [...new Uint8Array(bytes)].map(x => x.toString(16).padStart(2, "0")).join("");
}
function fromHex(value) {
  return new Uint8Array(value.match(/.{2}/g).map(x => parseInt(x, 16)));
}
async function derive(password, salt) {
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(password), "PBKDF2", false, ["deriveBits"]);
  const bits = await crypto.subtle.deriveBits({ name: "PBKDF2", hash: "SHA-256", salt, iterations: 310000 }, key, 256);
  return new Uint8Array(bits);
}
function equal(a, b) {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
  return diff === 0;
}
async function readBody(request) {
  try { return await request.json(); } catch { return null; }
}
async function adminSession(request, env) {
  const token = (request.headers.get("Authorization") || "").replace(/^Bearer\s+/i, "");
  if (!token) return null;
  return await env.DB.prepare("SELECT token FROM sessions WHERE token = ? AND expires_at > ?")
    .bind(token, Date.now()).first();
}
function publishedOnly(content) {
  const result = {};
  for (const key of ["terms", "lessons", "words", "questions", "materials"]) {
    result[key] = Array.isArray(content[key]) ? content[key].filter(item => item && item.published === true) : [];
  }
  return result;
}
export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: corsHeaders });
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    try {
      if (request.method === "GET" && path === "/api/health") {
        return json({ ok: true, service: "ostad-moradi-mobile-api", database: "connected" });
      }
      if (request.method === "GET" && path === "/api/content") {
        const row = await env.DB.prepare("SELECT content_json FROM academy_content WHERE id = 'main'").first();
        if (!row) return json({ terms: [], lessons: [], words: [], questions: [], materials: [] });
        let content;
        try { content = JSON.parse(row.content_json); } catch { return fail("محتوای ذخیره‌شده معتبر نیست", 500); }
        return json(publishedOnly(content));
      }
      if (request.method === "POST" && path === "/api/admin/bootstrap") {
        const body = await readBody(request);
        if (!body || !body.username || !body.password || !body.bootstrapToken) return fail("اطلاعات ناقص است");
        if (!env.BOOTSTRAP_TOKEN || body.bootstrapToken !== env.BOOTSTRAP_TOKEN) return fail("توکن راه‌اندازی نامعتبر است", 403);
        if (String(body.username).length > 80 || String(body.password).length < 12 || String(body.password).length > 200) return fail("نام کاربری نامعتبر یا رمز کمتر از ۱۲ نویسه است");
        const existing = await env.DB.prepare("SELECT id FROM admins LIMIT 1").first();
        if (existing) return fail("مدیر قبلاً ساخته شده است", 409);
        const salt = crypto.getRandomValues(new Uint8Array(16));
        const hash = await derive(body.password, salt);
        await env.DB.prepare("INSERT INTO admins (id, username, salt, password_hash, created_at) VALUES (?, ?, ?, ?, ?)")
          .bind(crypto.randomUUID(), String(body.username), hex(salt), hex(hash), Date.now()).run();
        return json({ ok: true, message: "مدیر ساخته شد؛ اکنون وارد شوید" }, 201);
      }
      if (request.method === "POST" && path === "/api/admin/login") {
        const body = await readBody(request);
        if (!body || typeof body.username !== "string" || typeof body.password !== "string") return fail("نام کاربری و رمز لازم است", 400);
        const admin = await env.DB.prepare("SELECT username, salt, password_hash FROM admins WHERE username = ?").bind(body.username).first();
        if (!admin) return fail("نام کاربری یا رمز اشتباه است", 401);
        const actual = await derive(body.password, fromHex(admin.salt));
        if (!equal(actual, fromHex(admin.password_hash))) return fail("نام کاربری یا رمز اشتباه است", 401);
        const token = hex(crypto.getRandomValues(new Uint8Array(32)));
        const expires = Date.now() + 7 * 24 * 60 * 60 * 1000;
        await env.DB.prepare("INSERT INTO sessions (token, expires_at) VALUES (?, ?)").bind(token, expires).run();
        return json({ ok: true, token, expiresAt: expires });
      }
      if (request.method === "PUT" && path === "/api/admin/content") {
        if (!await adminSession(request, env)) return fail("نشست مدیر معتبر نیست؛ دوباره وارد شوید", 401);
        const body = await readBody(request);
        const keys = ["terms", "lessons", "words", "questions", "materials"];
        if (!body || typeof body !== "object" || keys.some(k => !Array.isArray(body[k]))) return fail("ساختار محتوا معتبر نیست");
        if (JSON.stringify(body).length > 1_500_000) return fail("حجم محتوا بیش از حد مجاز است", 413);
        await env.DB.prepare("INSERT INTO academy_content (id, content_json, updated_at) VALUES ('main', ?, ?) ON CONFLICT(id) DO UPDATE SET content_json = excluded.content_json, updated_at = excluded.updated_at")
          .bind(JSON.stringify(Object.fromEntries(keys.map(k => [k, body[k]]))), Date.now()).run();
        return json({ ok: true, message: "محتوا روی سرور ذخیره شد" });
      }
      if (request.method === "POST" && path === "/api/admin/logout") {
        const token = (request.headers.get("Authorization") || "").replace(/^Bearer\s+/i, "");
        if (token) await env.DB.prepare("DELETE FROM sessions WHERE token = ?").bind(token).run();
        return json({ ok: true });
      }
      return fail("مسیر پیدا نشد", 404);
    } catch (error) {
      console.error("API error", error instanceof Error ? error.message : "unknown");
      return fail("خطای داخلی سرور", 500);
    }
  }
};
