-- MONS Pharmacy: every account owns its own separate shop.
-- Run once in the MONS Supabase project SQL Editor.
-- This does NOT affect Wahed Pharmacy or any other Supabase project.

create or replace function public.mons_make_each_signup_owner()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.mons_profiles
     set role = 'owner',
         owner_id = new.id,
         email = new.email
   where id = new.id;

  if not found then
    insert into public.mons_profiles (id, role, owner_id, email)
    values (new.id, 'owner', new.id, new.email);
  end if;

  return new;
end;
$$;

drop trigger if exists zzz_mons_make_each_signup_owner on auth.users;
create trigger zzz_mons_make_each_signup_owner
after insert on auth.users
for each row
execute function public.mons_make_each_signup_owner();

-- Convert accounts that already exist: each account becomes owner of its own data.
update public.mons_profiles
   set role = 'owner',
       owner_id = id;
