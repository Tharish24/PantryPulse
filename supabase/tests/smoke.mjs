/**
 * Run after deployment: node supabase/tests/smoke.mjs
 * Uses the signed-in Supabase CLI. Credentials remain in memory and are never logged.
 * Creates one disposable confirmed test account, exercises RLS and AI, and deletes it.
 * Uses a maximum of one free-model AI request per run.
 */
import { spawnSync } from "node:child_process";
import { randomUUID, randomBytes } from "node:crypto";

const language = process.argv[2] || "en";
if (!["en", "ta"].includes(language)) throw new Error("Supported smoke-test languages: en, ta");
const project = "mzdaluqmsjqeybzkuodq";
const base = "https://" + project + ".supabase.co";
const publishable = "sb_publishable_CAx4ePx0qWu_bbSZ1YcJIQ_oGG_gPAV";
let userId;
let service;
let passed = 0;
function check(condition, label) {
  if (!condition) throw new Error(label + " failed");
  passed++;
  console.log("PASS: " + label);
}
async function call(path, {method = "GET", body, token, admin = false} = {}) {
  const headers = {apikey: admin ? service : publishable, "Content-Type":"application/json"};
  if (admin || token) headers.Authorization = "Bearer " + (admin ? service : token);
  const res = await fetch(base + path, {
    method, headers,
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(95000),
  });
  const value = await res.text();
  let data;
  try { data = value ? JSON.parse(value) : null; } catch { data = null; }
  return {status: res.status, ok: res.ok, data};
}
try {
  // CLI output is captured privately. Never print it: --reveal contains server credentials.
  const cli = spawnSync("cmd.exe", ["/d","/s","/c",
    "npx.cmd --yes supabase projects api-keys --remote=" + project + " --reveal --output json"], {
    encoding:"utf8", windowsHide:true, maxBuffer:1024*1024,
  });
  if (cli.status !== 0) throw new Error("Supabase CLI credential lookup failed");
  let keys;
  try {
    const start = cli.stdout.indexOf("[");
    keys = JSON.parse(cli.stdout.slice(start));
  } catch { throw new Error("Unable to read CLI credential response"); }
  const entry = keys.find(k => k.name === "service_role" || k.role === "service_role");
  service = entry?.api_key || entry?.key;
  if (!service || service.includes("...")) throw new Error("Server test credential is unavailable");
  const anonymous = await call("/functions/v1/pantry-ai", {method:"POST",body:{mode:"meal"}});
  check(anonymous.status === 401,"AI rejects requests without a user session");
  const publicData = await call("/rest/v1/fridge_items?select=id");
  check(!publicData.ok,"Anonymous inventory access is denied");
  const email = "pantry-smoke-" + randomUUID() + "@example.com";
  const password = randomBytes(32).toString("base64url") + "!aA1";
  const created = await call("/auth/v1/admin/users", {
    method:"POST", admin:true, body:{email,password,email_confirm:true,
      user_metadata:{display_name:"Disposable deployment test"}},
  });
  if (!created.ok || !created.data?.id) throw new Error("Temporary test account creation failed (HTTP " + created.status + ")");
  userId = created.data.id;
  const signedIn = await call("/auth/v1/token?grant_type=password", {method:"POST",body:{email,password}});
  check(signedIn.ok && !!signedIn.data?.access_token,"Email/password sign-in");
  let token = signedIn.data.access_token;
  const own = await call("/rest/v1/users?select=id", {token});
  check(own.ok && own.data?.length === 1 && own.data[0].id === userId,"Profile trigger and account isolation");
  const id = randomUUID();
  const item = {id,user_id:userId,household_id:userId,name:"Baby spinach",
    quantity:"1 bag",confidence_score:.95,estimated_expiry_date:new Date(Date.now()+86400000).toISOString()};
  const inserted = await call("/rest/v1/fridge_items", {method:"POST",token,body:item});
  check(inserted.ok,"Signed-in user can save their own inventory");
  const foreign = await call("/rest/v1/fridge_items", {method:"POST",token,
    body:{...item,id:randomUUID(),user_id:randomUUID()}});
  check(!foreign.ok,"Foreign inventory writes are denied");
  const forged = await call("/rest/v1/scan_logs", {method:"POST",token,
    body:{user_id:userId,household_id:userId,mode:"meal"}});
  check(!forged.ok,"Clients cannot forge AI usage logs");
  const quota = await call("/rest/v1/rpc/reserve_ai_request", {method:"POST",token,
    body:{p_user:userId,p_mode:"meal"}});
  check(!quota.ok,"Clients cannot bypass the server quota");
  const meal = await call("/functions/v1/pantry-ai", {method:"POST",token,body:{
    mode:"meal", language, items:[{id,name:"Baby spinach",quantity:"1 bag",expiry:Date.now()+86400000}],
  }});
  if (!meal.ok) {
    // Print only allowlisted diagnostic fields from our function, never provider bodies or keys.
    const category = /^[a-z_]+$/.test(meal.data?.code || "") ? meal.data.code : "upstream";
    const providerStatus = Number.isInteger(meal.data?.provider_status) ? meal.data.provider_status : "unknown";
    const detail = ["meal_ingredients","meal_steps","meal_minutes","Invalid string","invalid_response"].includes(meal.data?.detail) ? meal.data.detail : "unknown";
    const diagnostics = await call("/rest/v1/scan_logs?select=model", {token});
    const selectedModel = diagnostics.data?.[0]?.model;
    if (typeof selectedModel === "string" && /^[a-zA-Z0-9/:._-]+$/.test(selectedModel))
      console.log("Selected model: " + selectedModel);
    throw new Error("Live free AI request failed (HTTP " + meal.status +
      ", category=" + category + ", detail=" + detail + ", provider HTTP=" + providerStatus + ")");
  }
  check(meal.data?.steps?.length === 4 && meal.data?.ids?.length === 1 &&
    meal.data.ids[0] === id && meal.data.minutes <= 15,"Live OpenRouter meal generation and JSON validation");
  if (language === "ta") check(/[\u0B80-\u0BFF]/u.test(meal.data.title) &&
    meal.data.steps.every(step => /[\u0B80-\u0BFF]/u.test(step)), "Live recipe title and all four steps use Tamil");
  const history = await call("/rest/v1/meal_triggers?select=id", {token});
  check(history.ok && history.data?.length === 1,"Generated meal is recorded");
  const usage = await call("/rest/v1/scan_logs?select=status,model", {token});
  check(usage.ok && usage.data?.length === 1 && usage.data[0].status === "complete" &&
    !!usage.data[0].model,"AI usage and model telemetry are recorded");
  const refreshed = await call("/auth/v1/token?grant_type=refresh_token", {method:"POST",
    body:{refresh_token:signedIn.data.refresh_token}});
  check(refreshed.ok && !!refreshed.data?.access_token,"Session refresh");
  token = refreshed.data.access_token;
  const logout = await call("/auth/v1/logout", {method:"POST",token,body:{}});
  check(logout.ok,"Sign out");
} catch (error) {
  // Errors above contain only fixed labels and HTTP status codes, never provider responses or keys.
  console.error(error.message);
  process.exitCode = 1;
} finally {
  if (userId && service) {
    const removed = await call("/auth/v1/admin/users/" + userId, {method:"DELETE",admin:true});
    if (!removed.ok) { console.error("Temporary test account cleanup failed"); process.exitCode=1; }
    else console.log("PASS: Temporary test account and its data removed");
  }
  console.log("Completed " + passed + " deployment checks.");
}
