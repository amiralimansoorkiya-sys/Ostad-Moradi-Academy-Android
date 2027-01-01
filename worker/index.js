const cors={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Methods":"GET,POST,PUT,OPTIONS","Access-Control-Allow-Headers":"Content-Type,Authorization"};
const json=(v,s=200)=>new Response(JSON.stringify(v),{status:s,headers:{...cors,"Content-Type":"application/json; charset=utf-8"}});
const enc=new TextEncoder();
const hex=b=>Array.from(new Uint8Array(b),x=>x.toString(16).padStart(2,"0")).join("");
const unhex=s=>new Uint8Array((s.match(/.{2}/g)||[]).map(x=>parseInt(x,16)));
async function passwordHash(password,salt){const k=await crypto.subtle.importKey("raw",enc.encode(password),"PBKDF2",false,["deriveBits"]);return hex(await crypto.subtle.deriveBits({name:"PBKDF2",salt:unhex(salt),iterations:150000,hash:"SHA-256"},k,256));}
async function isAdmin(req,env){const t=(req.headers.get("Authorization")||"").replace(/^Bearer\s+/i,"");if(!t)return false;return !!(await env.DB.prepare("SELECT token FROM sessions WHERE token=? AND expires_at>?").bind(t,Date.now()).first());}
const empty={terms:[],lessons:[],words:[],questions:[],materials:[]};
export default {async fetch(req,env){
 if(req.method==="OPTIONS")return new Response(null,{headers:cors});
 const p=new URL(req.url).pathname;
 try{
  if(p==="/api/health"&&req.method==="GET")return json({ok:true,service:"ostad-moradi-mobile-api"});
  if(p==="/api/content"&&req.method==="GET"){
   const row=await env.DB.prepare("SELECT content_json FROM academy_content WHERE id=1").first();
   const c=row?JSON.parse(row.content_json):empty, out={};
   for(const k of Object.keys(empty))out[k]=Array.isArray(c[k])?c[k].filter(x=>x&&x.published===true):[];
   return json(out);
  }
  if(p==="/api/admin/bootstrap"&&req.method==="POST"){
   if(!env.BOOTSTRAP_TOKEN||req.headers.get("X-Bootstrap-Token")!==env.BOOTSTRAP_TOKEN)return json({error:"کلید راه‌اندازی نامعتبر است"},403);
   if(await env.DB.prepare("SELECT id FROM admins LIMIT 1").first())return json({error:"مدیر قبلاً ساخته شده است"},409);
   const b=await req.json(),u=String(b.username||"").trim(),pw=String(b.password||"");
   if(u.length<3||pw.length<10)return json({error:"نام کاربری حداقل ۳ و رمز حداقل ۱۰ نویسه باشد"},400);
   const salt=hex(crypto.getRandomValues(new Uint8Array(16))),hash=await passwordHash(pw,salt);
   await env.DB.prepare("INSERT INTO admins(id,username,salt,password_hash) VALUES(1,?,?,?)").bind(u,salt,hash).run();
   return json({ok:true});
  }
  if(p==="/api/admin/login"&&req.method==="POST"){
   const b=await req.json(),a=await env.DB.prepare("SELECT username,salt,password_hash FROM admins WHERE username=?").bind(String(b.username||"")).first();
   if(!a||await passwordHash(String(b.password||""),a.salt)!==a.password_hash)return json({error:"نام کاربری یا رمز اشتباه است"},401);
   const token=hex(crypto.getRandomValues(new Uint8Array(32))),expires=Date.now()+604800000;
   await env.DB.prepare("INSERT INTO sessions(token,expires_at) VALUES(?,?)").bind(token,expires).run();
   return json({token,expires_at:expires});
  }
  if(p==="/api/admin/content"&&req.method==="PUT"){
   if(!await isAdmin(req,env))return json({error:"نشست مدیر معتبر نیست"},401);
   const b=await req.json(),c=b.content;
   if(!c||typeof c!=="object")return json({error:"محتوا نامعتبر است"},400);
   for(const k of Object.keys(empty))if(!Array.isArray(c[k]))c[k]=[];
   await env.DB.prepare("INSERT INTO academy_content(id,content_json,updated_at) VALUES(1,?,CURRENT_TIMESTAMP) ON CONFLICT(id) DO UPDATE SET content_json=excluded.content_json,updated_at=CURRENT_TIMESTAMP").bind(JSON.stringify(c)).run();
   return json({ok:true});
  }
  if(p==="/api/admin/logout"&&req.method==="POST"){
   const t=(req.headers.get("Authorization")||"").replace(/^Bearer\s+/i,"");if(t)await env.DB.prepare("DELETE FROM sessions WHERE token=?").bind(t).run();return json({ok:true});
  }
  return json({error:"مسیر پیدا نشد"},404);
 }catch(e){return json({error:"خطای داخلی سرور",detail:String(e&&e.message||e)},500);}
}};
