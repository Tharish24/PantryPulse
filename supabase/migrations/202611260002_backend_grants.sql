-- The server role bypasses RLS but still needs explicit table privileges.
-- Grant only the operations used by the authenticated AI Edge Function.
grant select, update on public.scan_logs to service_role;
grant select, insert, update on public.meal_triggers to service_role;
