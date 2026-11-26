// Verifies standard signup email links without sending any email.
// Requires Supabase CLI login. Server keys and generated links stay in memory.
import {spawnSync} from "node:child_process";
import {randomUUID,randomBytes} from "node:crypto";
const project="mzdaluqmsjqeybzkuodq";
const base="https://" + project + ".supabase.co";
const landing=base + "/functions/v1/auth-confirmed";
const publicKey="sb_publishable_CAx4ePx0qWu_bbSZ1YcJIQ_oGG_gPAV";
let service, userId, count=0;
function assert(ok,label) {
  if(!ok) throw new Error(label + " failed");
  count++;console.log("PASS: " + label);
}
async function api(path,body,admin=false) {
  const res=await fetch(base+path,{
    method:"POST",headers:{apikey:admin?service:publicKey,
      ...(admin?{Authorization:"Bearer "+service}:{}),"Content-Type":"application/json"},
    body:JSON.stringify(body),signal:AbortSignal.timeout(20000),
  });
  return {ok:res.ok,status:res.status,data:await res.json().catch(()=>null)};
}
try {
  const cli=spawnSync("cmd.exe",["/d","/s","/c",
    "npx.cmd --yes supabase projects api-keys --remote="+project+" --reveal --output json"],
    {encoding:"utf8",windowsHide:true,maxBuffer:1024*1024});
  if(cli.status!==0) throw new Error("CLI authentication unavailable");
  let keys;
  try { keys=JSON.parse(cli.stdout.slice(cli.stdout.indexOf("["))); }
  catch { throw new Error("Unable to read CLI credentials"); }
  const key=keys.find(k=>k.name==="service_role"||k.role==="service_role");
  service=key?.api_key||key?.key;
  if(!service||service.includes("...")) throw new Error("Server test credential unavailable");
  const email="pantry-link-test-"+randomUUID()+"@example.com";
  const password=randomBytes(32).toString("base64url")+"!aA1";
  const created=await api("/auth/v1/admin/users",{email,password,email_confirm:false},true);
  if(!created.ok||!created.data?.id) throw new Error("Temporary account creation failed");
  userId=created.data.id;
  const before=await api("/auth/v1/token?grant_type=password",{email,password});
  assert(!before.ok,"Unconfirmed account cannot sign in");
  const link=await api("/auth/v1/admin/generate_link",{type:"signup",email,password},true);
  const action=link.data?.action_link||link.data?.properties?.action_link;
  if(!link.ok||typeof action!=="string") throw new Error("Confirmation link generation failed (HTTP "+link.status+")");
  const actionUrl=new URL(action);
  assert(actionUrl.origin===base&&actionUrl.pathname==="/auth/v1/verify","Confirmation link belongs to the configured project");
  assert(actionUrl.searchParams.get("redirect_to")===landing,"Email confirmation redirects to the hosted page");
  // Never follow a redirect carrying session tokens to an unvalidated host.
  const verified=await fetch(actionUrl,{redirect:"manual",signal:AbortSignal.timeout(20000)});
  const location=verified.headers.get("location");
  const destination=location?new URL(location):null;
  assert(verified.status>=300&&verified.status<400&&destination?.origin===base&&
    destination?.pathname==="/functions/v1/auth-confirmed","Verified link leaves localhost behind");
  const after=await api("/auth/v1/token?grant_type=password",{email,password});
  assert(after.ok&&!!after.data?.access_token,"Confirmed account can sign in with its password");
  const page=await fetch(landing,{signal:AbortSignal.timeout(20000)});
  const content=await page.text();
  assert(page.ok&&page.headers.get("content-type")?.startsWith("text/plain")&&content.includes("Return to the app to sign in"),
    "Hosted return instructions load without an app or session");
  const recovery=await api("/auth/v1/admin/generate_link",{type:"recovery",email},true);
  const resetAction=recovery.data?.action_link||recovery.data?.properties?.action_link;
  if(!recovery.ok||typeof resetAction!=="string") throw new Error("Recovery link generation failed");
  const resetUrl=new URL(resetAction);
  assert(resetUrl.origin===base&&resetUrl.pathname==="/auth/v1/verify"&&
    resetUrl.searchParams.get("type")==="recovery","Default recovery email contains a project-scoped link");
  const proof=await api("/auth/v1/verify",{
    type:"recovery",token_hash:resetUrl.searchParams.get("token")||resetUrl.searchParams.get("token_hash"),
  });
  assert(proof.ok&&proof.data?.user?.email===email&&!!proof.data?.access_token,
    "Copied recovery link can be verified directly by the app");
  const newPassword=randomBytes(32).toString("base64url")+"!aA1";
  const reset=await fetch(base+"/auth/v1/user",{method:"PUT",
    headers:{apikey:publicKey,Authorization:"Bearer "+proof.data.access_token,"Content-Type":"application/json"},
    body:JSON.stringify({password:newPassword}),signal:AbortSignal.timeout(20000)});
  assert(reset.ok,"Recovery session permits changing the password");
  const newLogin=await api("/auth/v1/token?grant_type=password",{email,password:newPassword});
  assert(newLogin.ok&&!!newLogin.data?.access_token,"New password signs into the confirmed account");
} catch(error) {
  console.error(error.message);
  process.exitCode=1;
} finally {
  if(userId&&service) {
    const res=await fetch(base+"/auth/v1/admin/users/"+userId,{method:"DELETE",
      headers:{apikey:service,Authorization:"Bearer "+service},signal:AbortSignal.timeout(20000)});
    if(!res.ok) { console.error("Temporary account cleanup failed");process.exitCode=1; }
    else console.log("PASS: Disposable account removed");
  }
  console.log("Completed "+count+" email-link checks. No email was sent.");
}
