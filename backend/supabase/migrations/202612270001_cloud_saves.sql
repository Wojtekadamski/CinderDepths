-- Apply only to the owner's Cinder Depths Supabase project.
-- No service-role key or Google client secret belongs in this repository.
create table if not exists public.cinder_saves (
    user_id uuid primary key references auth.users(id) on delete cascade,
    revision bigint not null check (revision > 0),
    best_classic integer not null check (best_classic >= 0),
    best_endless integer not null check (best_endless >= 0),
    checkpoint text null check (checkpoint is null or (
        pg_catalog.octet_length(checkpoint) between 4 and 87384
        and pg_catalog.length(checkpoint) % 4 = 0
        and checkpoint ~ '^[A-Za-z0-9+/]+={0,2}$'
    )),
    updated_at timestamptz not null default pg_catalog.now()
);

alter table public.cinder_saves enable row level security;
revoke all on table public.cinder_saves from anon, authenticated;
grant select on table public.cinder_saves to authenticated;

create policy cinder_read_own on public.cinder_saves
  for select to authenticated
  using ((select auth.uid()) = user_id);

-- Atomically compare-and-swap a save. Only the authenticated UID is used,
-- never an owner supplied by the device. Direct writes are revoked.
-- This is intentionally not an authoritative leaderboard: single-player files
-- are client authored. A conflict requires an explicit local/cloud choice.
create or replace function public.cinder_commit_save(
    p_expected_revision bigint,
    p_best_classic integer,
    p_best_endless integer,
    p_checkpoint text
) returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    caller uuid := auth.uid();
    current_row public.cinder_saves%rowtype;
begin
    if caller is null then raise exception 'authentication required' using errcode = '28000'; end if;
    if p_expected_revision is null or p_expected_revision < 0
       or p_best_classic is null or p_best_classic < 0
       or p_best_endless is null or p_best_endless < 0 then
        raise exception 'invalid save' using errcode = '22023';
    end if;
    if p_checkpoint is not null and (
        pg_catalog.octet_length(p_checkpoint) not between 4 and 87384
        or pg_catalog.length(p_checkpoint) % 4 <> 0
        or p_checkpoint !~ '^[A-Za-z0-9+/]+={0,2}$'
    ) then raise exception 'invalid checkpoint' using errcode = '22023'; end if;
    select * into current_row from public.cinder_saves where user_id = caller for update;
    if not found then
        if p_expected_revision <> 0 then
            return pg_catalog.jsonb_build_object('status','conflict','revision',0);
        end if;
        insert into public.cinder_saves(user_id, revision, best_classic, best_endless, checkpoint)
        values(caller,1,p_best_classic,p_best_endless,p_checkpoint)
        on conflict (user_id) do nothing returning * into current_row;
        if not found then
            select * into current_row from public.cinder_saves where user_id = caller;
            return pg_catalog.jsonb_build_object('status','conflict','revision',current_row.revision);
        end if;
    else
        if current_row.revision <> p_expected_revision then
            return pg_catalog.jsonb_build_object('status','conflict','revision',current_row.revision);
        end if;
        update public.cinder_saves
        set revision = revision + 1,
            best_classic = greatest(best_classic,p_best_classic),
            best_endless = greatest(best_endless,p_best_endless),
            checkpoint = p_checkpoint,
            updated_at = pg_catalog.now()
        where user_id = caller returning * into current_row;
    end if;
    return pg_catalog.jsonb_build_object(
        'status','ok','revision',current_row.revision,
        'best_classic',current_row.best_classic,'best_endless',current_row.best_endless,
        'checkpoint',current_row.checkpoint,'updated_at',current_row.updated_at
    );
end;
$$;
revoke all on function public.cinder_commit_save(bigint,integer,integer,text) from public, anon, authenticated;
grant execute on function public.cinder_commit_save(bigint,integer,integer,text) to authenticated;
