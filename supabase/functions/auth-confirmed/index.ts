// A cross-device return page for Supabase's standard confirmation emails.
// It never reads, stores, or forwards session tokens, passwords, or query values.
Deno.serve(req => {
  if (req.method !== "GET" && req.method !== "HEAD") {
    return new Response("Method not allowed", {status:405,headers:{Allow:"GET, HEAD"}});
  }
  const message = [
    "PantryPulse",
    "",
    "Return to the app to sign in",
    "",
    "If you just tapped Confirm email address in your email, your address should now be verified.",
    "",
    "Open PantryPulse, choose Back to sign in, and enter the email and password you registered with.",
    "",
    "If the app still says your email is unconfirmed, use Resend confirmation email and open the newest link.",
    "",
    "For password recovery, return to the app's recovery screen. This page does not change your password.",
    "",
    "Keep the email link and this page's URL private.",
  ].join("\n");
  return new Response(req.method === "HEAD" ? null : message, {
    headers:{
      "Content-Type":"text/plain; charset=utf-8",
      "Cache-Control":"no-store",
      "Referrer-Policy":"no-referrer",
      "X-Content-Type-Options":"nosniff",
      "Content-Security-Policy":"default-src 'none'; frame-ancestors 'none'",
    },
  });
});
