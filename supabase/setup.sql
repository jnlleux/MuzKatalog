-- Алдымен migrations ішіндегі user library схемасын іске қосыңыз.
-- Содан кейін Supabase Dashboard → SQL Editor ішінде осы файлды іске қосыңыз.
-- Кірген адам тек өз аккаунтын өшіре алады (auth.uid() – сұраныс жіберушінің id-і).
create or replace function public.delete_my_account()
returns void
language sql
security definer
set search_path = ''
as $$
    delete from auth.users where id = auth.uid();
$$;

revoke execute on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;
