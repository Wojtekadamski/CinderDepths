const {PGlite}=require('@electric-sql/pglite');
const fs=require('node:fs');const assert=require('node:assert/strict');
(async()=>{
const db=new PGlite();
const A='11111111-1111-4111-8111-111111111111',B='22222222-2222-4222-8222-222222222222';
await db.exec(`create role authenticated; create role anon; create schema auth;
create table auth.users(id uuid primary key);
insert into auth.users values ('${A}'),('${B}');
create function auth.uid() returns uuid language sql stable as $f$ select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid $f$;
grant usage on schema auth to authenticated,anon;
grant execute on function auth.uid() to authenticated,anon;`);
await db.exec(fs.readFileSync(process.argv[2]||'supabase/migrations/202612270001_cloud_saves.sql','utf8'));
async function asRole(role,uid=''){await db.exec('reset role; set role '+role+';');await db.query("select set_config('request.jwt.claim.sub',$1,false)",[uid]);}
async function rpc(rev,bestClassic=10,bestEndless=20,checkpoint='YWJj'){return (await db.query('select public.cinder_commit_save($1::bigint,$2::integer,$3::integer,$4::text) as r',[rev,bestClassic,bestEndless,checkpoint])).rows[0].r;}
const rows=async()=> (await db.query('select user_id,revision,best_classic,best_endless,checkpoint from public.cinder_saves order by user_id')).rows;
const denied=async(fn)=>{let blocked=false;try{await fn();}catch(e){blocked=true;}assert.ok(blocked,'expected permission/validation rejection');};
await asRole('anon');await denied(()=>rows());await denied(()=>rpc(0));
await asRole('authenticated',A);let r=await rpc(0);assert.equal(r.status,'ok');assert.equal(Number(r.revision),1);assert.equal((await rows()).length,1);assert.equal((await rows())[0].user_id,A);
await denied(()=>db.exec("update public.cinder_saves set best_classic=999"));
await asRole('authenticated',B);assert.equal((await rows()).length,0);r=await rpc(0,30,40,null);assert.equal(r.status,'ok');assert.equal((await rows())[0].user_id,B);
await asRole('authenticated',A);assert.equal((await rows()).length,1);r=await rpc(0);assert.equal(r.status,'conflict');assert.equal(Number(r.revision),1);
r=await rpc(1,8,90,null);assert.equal(r.status,'ok');assert.equal(Number(r.revision),2);assert.equal(r.best_classic,10);assert.equal(r.best_endless,90);assert.equal(r.checkpoint,null);
r=await rpc(1,300,300,'YWJj');assert.equal(r.status,'conflict');assert.equal((await rows())[0].best_classic,10);
await denied(()=>rpc(-1));await denied(()=>rpc(2,-1,0));await denied(()=>rpc(2,1,1,'bad!'));await denied(()=>rpc(2,1,1,'A'.repeat(88000)));
await db.exec('reset role;');await db.query('delete from auth.users where id=$1::uuid',[A]);assert.equal((await rows()).length,1);assert.equal((await rows())[0].user_id,B);
await db.close();console.log('PASS: isolated accounts, anonymous/direct write rejection, validated CAS and stale-conflict rejection, max-score merge, tombstone, and account deletion cascade');
})().catch(err=>{console.error(err);process.exit(1)});
