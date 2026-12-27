package pl.cinderdepths.game;
import java.util.*;

public final class CoreTest{
    static int checks;
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);checks++;}
    private static int[] toInts(short[] in){int[] out=new int[in.length];for(int i=0;i<in.length;i++)out[i]=in[i];return out;}
    public static void main(String[] args){
        for(int seed=0;seed<500;seed++){
            Game g=new Game();g.start(Game.Hero.values()[seed%6],"Test",seed,Game.Difficulty.values()[seed%3]);
            for(int f=1;f<=Game.FLOORS;f++){
                ok(g.rooms.size()==Game.roomCount(f),"room count");
                Set<Game.Room> visited=new HashSet<>();ArrayDeque<Game.Room> q=new ArrayDeque<>();q.add(g.rooms.get(0));visited.add(g.rooms.get(0));
                while(!q.isEmpty()){Game.Room r=q.remove();for(int d=0;d<4;d++)if(r.exits[d]!=null){ok(r.exits[d].exits[(d+2)%4]==r,"bidirectional");if(visited.add(r.exits[d]))q.add(r.exits[d]);}
                    if(r.type.combat()){
                        ok(r.obstacles.stream().anyMatch(o->o.type==Game.ObstacleType.WALL),"wall");
                        ok(r.obstacles.stream().anyMatch(o->o.type==Game.ObstacleType.PIT),"pit");
                        for(Game.Obstacle o:r.obstacles){ok(!o.overlaps(Game.W/2,Game.H/2,37),"boss center clear");
                            for(int d=0;d<4;d++){float x=d==1?Game.W-35:d==3?35:Game.W/2,y=d==0?35:d==2?Game.H-35:Game.H/2;ok(!o.overlaps(x,y,Game.R+8),"door clear");}
                        }
                    }
                }
                ok(visited.size()==g.rooms.size(),"connected");
                ok(g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).count()==1,"boss");
                ok(g.rooms.stream().filter(r->r.type==Game.RoomType.TREASURE).count()==1,"treasure");
                ok(g.rooms.stream().filter(r->r.type==Game.RoomType.SHOP).count()==1,"shop");
                for(Game.RoomType type:new Game.RoomType[]{Game.RoomType.SECRET,Game.RoomType.EVENT,Game.RoomType.ELITE,Game.RoomType.TRAP})
                    ok(g.rooms.stream().filter(r->r.type==type).count()==1,"new room "+type);
                int edges=g.rooms.stream().mapToInt(r->(int)Arrays.stream(r.exits).filter(Objects::nonNull).count()).sum()/2;
                ok(edges>=g.rooms.size(),"at least one loop");
                Game.Room hidden=g.rooms.stream().filter(r->r.type==Game.RoomType.SECRET).findFirst().orElseThrow();
                ok(!hidden.secretRevealed&&!hidden.seen&&Arrays.stream(hidden.exits).filter(Objects::nonNull).count()==1,"secret hidden and has one entrance");
                Game.Room boss=g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).findFirst().orElseThrow();
                g.enter(boss,2);ok(g.enemies.size()==1&&g.enemies.get(0).type==Game.FIRST_BOSS+f-1,"boss type");
                g.enemies.get(0).hp=0;g.step(.016f,0,0,0,0,false);ok(boss.cleared&&g.mode==Game.Mode.RELIC&&boss.offers.length==3&&boss.offers[2].isWeapon()&&boss.offers[0].isBossExclusive()&&boss.offers[0].ordinal()==Game.Relic.GOLEM_CORE.ordinal()+f-1,"boss drops artifact");
                g.chooseRelic(0);ok(boss.taken&&g.inventory.size()==f,"boss loot");
                if(g.mode==Game.Mode.DEVELOP){ok(g.points>0,"boss level point");g.mode=Game.Mode.PLAY;}
                g.interact();if(f==Game.FLOORS){ok(g.mode==Game.Mode.ENDING,"classic final choice");ok(g.chooseEnding(seed%2==0?Game.Ending.SEAL:Game.Ending.RELEASE),"classic ending selected");}ok(f==Game.FLOORS?g.mode==Game.Mode.VICTORY:g.floor==f+1,"next floor/victory");
            }
        }
        Game g=new Game();g.start(Game.Hero.MAGE,"Test",5);ok(g.pierce==2,"mage passive");
        float dmg=g.damage,rate=g.rate;int max=g.maxHp;g.apply(Game.Relic.EMBER);ok(g.damage==dmg+7,"damage");g.apply(Game.Relic.FROST);ok(g.slow&&g.rate>rate,"frost");g.apply(Game.Relic.SEED);ok(g.maxHp==max+2&&g.hp==g.maxHp,"HP");g.apply(Game.Relic.LANCE);ok(g.pierce==3,"pierce");g.apply(Game.Relic.SPLIT);ok(g.split==1,"split");g.apply(Game.Relic.BOOTS);ok(g.dashCooldown<3,"dash");
        ok(g.inventory.size()==6,"cap");g.apply(Game.Relic.EMBER);ok(g.inventory.size()==6&&g.damage==dmg+7,"cannot acquire seventh directly");
        Game.Room tr=g.rooms.stream().filter(r->r.type==Game.RoomType.TREASURE).findFirst().orElseThrow();g.enter(tr,1);ok(g.mode==Game.Mode.RELIC,"treasure modal");tr.offers[0]=Game.Relic.WING;g.chooseRelic(0);ok(g.mode==Game.Mode.REPLACE&&g.inventory.size()==6&&!tr.taken,"requires replacement");g.cancelOffer();ok(g.mode==Game.Mode.RELIC&&!tr.taken,"cancel");
        g.chooseRelic(0);g.replaceRelic(0);ok(tr.taken&&g.mode==Game.Mode.PLAY&&g.inventory.size()==6&&g.damage==dmg&&g.speed==Game.Hero.MAGE.speed+32,"replace removes old stats");int count=g.inventory.size();g.chooseRelic(0);ok(g.inventory.size()==count,"no duplicate");
        Game.Room shop=g.rooms.stream().filter(r->r.type==Game.RoomType.SHOP).findFirst().orElseThrow();g.enter(shop,1);g.interact();g.coins=5;g.chooseRelic(0);ok(!shop.taken&&g.coins==5,"cannot afford");g.coins=6;g.chooseRelic(1);ok(g.coins==6&&g.mode==Game.Mode.REPLACE,"no charge before confirmation");g.replaceRelic(2);ok(shop.taken&&g.coins==0&&g.inventory.size()==6,"purchase replacement");
        g.start(Game.Hero.PALADIN,"P",8);int hp=g.hp;g.hurt();ok(g.hp==hp&&!g.shield,"shield");for(int i=0;i<800;i++)g.step(.016f,0,0,0,0,false);ok(g.shield,"shield recharge");
        g.start(Game.Hero.BERSERKER,"B",9);g.hp=g.maxHp/2;ok(g.attackDamage()>g.damage&&g.attackRate()>g.rate,"rage");
        g.start(Game.Hero.BARD,"B",10);g.bardTime=5;ok(g.attackRate()>g.rate,"bard");
        g.start(Game.Hero.SCOUT,"S",11);ok(g.dashCooldown<3,"scout");g.step(.016f,1,0,0,0,true);ok(g.dashCd>0&&g.invuln>0,"dash");
        g.start(Game.Hero.WARRIOR,"W",12);ok(g.guard>.1&&g.maxHp>5,"warrior");
        Game.Room fight=g.rooms.stream().filter(r->r.type==Game.RoomType.FIGHT).findFirst().orElseThrow();g.enter(fight,1);int ec=g.enemies.size();for(int i=0;i<ec;i++)g.enemies.get(i).hp=0;g.step(.016f,0,0,0,0,false);ok(fight.cleared&&g.kills==ec,"combat clear");if(g.mode==Game.Mode.DEVELOP)g.mode=Game.Mode.PLAY;g.hp=0;g.step(.016f,0,0,0,0,false);ok(g.mode==Game.Mode.DEAD,"permadeath");
        g.start(Game.Hero.SCOUT,"S",99);Game.Room start=g.current;int d=0;while(start.exits[d]==null)d++;g.roomLock=0;g.x=d==1?Game.W-14:d==3?14:Game.W/2;g.y=d==0?14:d==2?Game.H-14:Game.H/2;g.step(.05f,Game.DX[d],Game.DY[d],0,0,false);ok(g.current==start.exits[d],"door transition");
        Game.Room room=g.current;g.enemies.clear();room.obstacles.clear();room.cleared=false;g.x=100;g.y=200;g.enemies.add(new Game.Enemy(2,220,200,12,16,99));g.fireCd=0;
        for(int i=0;i<45;i++)g.step(.016f,0,0,1,0,false);
        ok(g.enemies.isEmpty()&&room.cleared,"shot hits enemy");
        Game.Obstacle wall=new Game.Obstacle(200,100,70,100,Game.ObstacleType.WALL),pit=new Game.Obstacle(400,100,70,100,Game.ObstacleType.PIT);
        room.obstacles.add(wall);room.obstacles.add(pit);
        ok(g.move(150,150,180,0,Game.R)[0]<200,"wall blocks player/dash");
        ok(g.move(350,150,180,0,Game.R)[0]<400,"pit blocks player/dash");
        ok(g.wallHit(100,150,300,150,5),"wall blocks swept bullets");
        ok(!g.wallHit(350,150,490,150,5),"pit allows bullets");
        ok(!g.wallHit(100,50,300,50,5),"clear shot");
        float prev=0;for(Game.Difficulty diff:Game.Difficulty.values()){g.start(Game.Hero.SCOUT,"S",101,diff);Game.Room boss=g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).findFirst().orElseThrow();g.enter(boss,2);Game.Enemy e=g.enemies.get(0);ok(e.hp>prev,"difficulty boss HP");prev=e.hp;e.hp=e.maxHp*.25f;g.step(.016f,0,0,0,0,false);ok(e.stage==2,"phase 3");}
        // XP threshold, shared points and skill-prerequisite verification.
        g.start(Game.Hero.MAGE,"M",202,Game.Difficulty.NORMAL);
        int threshold=g.xpNeeded();g.gainXp(threshold-1);ok(g.level==1&&g.points==0,"no premature level");
        g.gainXp(1);ok(g.level==2&&g.points==1&&g.xp==0&&g.xpNeeded()>threshold,"level up, growing threshold");
        g.step(.016f,0,0,0,0,false);ok(g.mode==Game.Mode.DEVELOP,"level development overlay");
        float old=g.damage;ok(g.spendStat(Game.Stat.DAMAGE)&&g.damage==old+3&&g.points==0,"stat spends shared point");
        ok(!g.learn(6)&&!g.spendStat(Game.Stat.DAMAGE),"insufficient points");
        g.gainXp(600);int points=g.points;ok(points>=3,"multi level overflow");
        ok(!g.learn(7),"skill requires previous tier");
        ok(g.learn(6)&&g.pierce==3&&g.points==points-1,"mage tier1");
        ok(g.learn(7)&&g.slow,"mage tier2");
        ok(g.learn(8)&&g.damage==old+9,"mage tier3");
        ok(!g.learn(7),"cannot learn twice");
        g.apply(Game.Relic.EMBER);ok(g.damage==old+16&&g.pierce==3&&g.slow,"artifact recompute keeps level upgrades");
        int norm=g.xpFor(0);int high=0;for(Game.Difficulty diff:Game.Difficulty.values()){g.start(Game.Hero.SCOUT,"S",12,diff);ok(g.xpFor(0)>high,"XP difficulty scales");high=g.xpFor(0);}ok(norm<high,"nightmare XP bonus");ok(g.level==1&&g.points==0&&!g.skillUnlocked[6]&&g.investments.isEmpty(),"new run resets progression");
        for(Game.Hero h:Game.Hero.values()){g.start(h,"H",47);g.gainXp(1500);ok(g.learn(6)&&g.learn(7)&&g.learn(8),"unique branch "+h);ok(g.skillUnlocked[8],"tier 3 "+h);}
        // Assisted fire targets a visible opponent only on Normal and Hard.
        for(Game.Difficulty diff:Game.Difficulty.values()){
            g.start(Game.Hero.WARRIOR,"Auto",81,diff);g.autoAttack=true;g.x=100;g.y=200;g.fireCd=0;
            g.enemies.add(new Game.Enemy(0,200,200,200,16,99));
            g.step(.016f,0,0,0,0,false);
            ok((g.shots.size()>0)==(diff!=Game.Difficulty.NIGHTMARE),"difficulty auto attack restriction");
            g.shots.clear();g.fireCd=0;g.step(.016f,0,0,0,-1,false);
            ok(!g.shots.isEmpty()&&g.shots.get(0).vy<0,"manual aim takes precedence");
        }
        g.start(Game.Hero.WARRIOR,"Auto",82,Game.Difficulty.NORMAL);g.autoAttack=true;g.x=100;g.y=200;g.fireCd=0;
        Game.Enemy hidden=new Game.Enemy(0,260,200,500,16,99),visible=new Game.Enemy(0,100,30,500,16,99);
        g.current.obstacles.add(new Game.Obstacle(155,160,50,90,Game.ObstacleType.WALL));g.enemies.add(hidden);
        ok(g.autoTarget()==null,"wall blocks auto target");g.enemies.add(visible);ok(g.autoTarget()==visible,"visible enemy prioritized");
        g.current.obstacles.clear();g.current.obstacles.add(new Game.Obstacle(155,160,50,90,Game.ObstacleType.PIT));ok(g.autoTarget()==hidden,"pit permits target");
        g.autoAttack=false;ok(g.autoTarget()==null,"disabled preference");
        // Transformation artifacts: distinct combat and explicit single-weapon replacement.
        g.start(Game.Hero.WARRIOR,"Blade",20);g.apply(Game.Relic.BLADE);ok(g.weapon==Game.Weapon.BLADE&&g.attackDamage()>g.damage&&g.attackRate()<g.rate,"blade modifiers");
        g.x=200;g.y=200;g.enemies.add(new Game.Enemy(0,250,200,100,15,99));g.enemies.add(new Game.Enemy(0,150,200,100,15,99));g.swing(1,0);
        ok(g.enemies.get(0).hp<100&&g.enemies.get(1).hp==100&&g.shots.isEmpty(),"directional melee only");
        g.enemies.get(0).hp=100;g.current.obstacles.add(new Game.Obstacle(222,170,10,60,Game.ObstacleType.WALL));g.swing(1,0);ok(g.enemies.get(0).hp==100,"wall blocks sword");
        Game.Room weaponRoom=g.rooms.stream().filter(r->r.type==Game.RoomType.TREASURE).findFirst().orElseThrow();g.enter(weaponRoom,1);weaponRoom.offers[0]=Game.Relic.SPEAR;g.chooseRelic(0);
        ok(g.mode==Game.Mode.REPLACE&&g.forcedReplaceSlot==0&&g.inventory.size()==1,"existing weapon must be replaced even with slots free");
        g.replaceRelic(0);ok(g.weapon==Game.Weapon.SPEAR&&g.inventory.size()==1&&g.pierce==2,"replace blade with piercing spear");g.fire(1,0,0);ok(g.shots.get(0).spear&&g.shots.get(0).pierce==2,"spear projectile");
        g.start(Game.Hero.WARRIOR,"Blast",21);g.apply(Game.Relic.BLAST);ok(g.weapon==Game.Weapon.BLAST&&g.attackRate()<g.rate,"blast modifiers");
        g.x=100;g.y=100;g.enemies.add(new Game.Enemy(0,140,100,100,15,99));g.enemies.add(new Game.Enemy(0,140,135,100,15,99));g.enemies.add(new Game.Enemy(0,250,250,100,15,99));
        g.explode(130,100,14);ok(g.enemies.get(0).hp<100&&g.enemies.get(1).hp<100&&g.enemies.get(2).hp==100,"blast area damage");
        g.enemies.get(0).hp=100;g.current.obstacles.add(new Game.Obstacle(133,75,5,50,Game.ObstacleType.WALL));g.explode(120,100,14);ok(g.enemies.get(0).hp==100,"blast cannot go through wall");
        g.fire(1,0,0);ok(g.shots.get(0).explosive,"explosive projectile");g.apply(Game.Relic.BLADE);ok(g.weapon==Game.Weapon.BLAST&&g.inventory.size()==1,"no simultaneous weapon modes");
        boolean[] seen=new boolean[Game.FIRST_BOSS];for(int seed=0;seed<100;seed++){g.start(Game.Hero.WARRIOR,"Enemies",seed);g.floor=Game.FLOORS;g.generate();for(Game.Room rr:g.rooms)if(rr.type==Game.RoomType.FIGHT){g.mode=Game.Mode.PLAY;g.enter(rr,2);for(Game.Enemy e:g.enemies){ok(!Game.isBoss(e.type),"regular enemies not bosses");seen[e.type]=true;}}}for(boolean present:seen)ok(present,"all six enemy types generated");
        // A different signature attack for each boss, including telegraphed hazards.
        for(int b=0;b<Game.FLOORS;b++){
            g.start(Game.Hero.WARRIOR,"Boss",31,Game.Difficulty.NORMAL);g.floor=b+1;g.generate();
            Game.Room br=g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).findFirst().orElseThrow();g.enter(br,2);br.obstacles.clear();
            Game.Enemy boss=g.enemies.get(0);g.x=100;g.y=200;g.hp=g.maxHp=30;boss.cool=-1;boss.windup=0;g.bossUpdate(boss,-1,0,.01f,false);
            ok(boss.windup>0&&!g.bossAttackName(boss).isEmpty(),"boss warning "+b);
            if(b==0){ok(g.bossAttackName(boss).equals("FALA UDERZENIOWA"),"golem quake");g.finishBossAttack(boss);ok(g.shots.size()>=10,"quake radial");boss.windup=0;boss.cool=-1;g.bossUpdate(boss,-1,0,.01f,false);ok(boss.pattern==1,"golem alternates charge");g.finishBossAttack(boss);ok(boss.chargeTime>0,"golem charge");}
            if(b==1){g.finishBossAttack(boss);ok(g.shots.size()>=7&&g.shots.stream().allMatch(sh->sh.vx<0),"sentinel aimed fan");boss.windup=0;boss.cool=-1;g.bossUpdate(boss,-1,0,.01f,false);g.finishBossAttack(boss);ok(boss.volleyLeft>=3,"sentinel repeat volleys");}
            if(b==2){g.finishBossAttack(boss);ok(boss.volleyLeft>=4,"eclipse spiral wave queue");g.bossVolley(boss);ok(g.shots.size()>0&&g.shots.size()<12,"eclipse ring with a gap");}
            if(b==3){ok(g.hazards.stream().anyMatch(hz->hz.type==Game.HazardType.POISON&&hz.warning>0),"queen telegraphed poison");int hp0=g.hp;g.updateHazards(.1f);ok(g.hp==hp0,"poison not active during warning");g.updateHazards(1f);g.updateHazards(.05f);ok(g.hp<hp0||g.invuln>0,"poison becomes active");boss.windup=0;boss.cool=-1;g.bossUpdate(boss,-1,0,.01f,false);g.finishBossAttack(boss);ok(boss.summons>0&&g.enemies.size()>1,"queen brood");for(int k=0;k<12;k++){g.enemies.removeIf(e->!Game.isBoss(e.type));g.spawnBrood(boss,2);}ok(boss.summons<=6,"no endless XP summons");}
            if(b==4){ok(g.hazards.size()==4&&g.hazards.stream().allMatch(hz->hz.type==Game.HazardType.BEAM&&hz.warning>0),"oracle cross beams");g.hazards.clear();br.obstacles.add(new Game.Obstacle(boss.x+50,boss.y-30,65,60,Game.ObstacleType.WALL));g.addBeam(boss.x,boss.y,0,.7f,.3f);ok(g.hazards.size()==1&&g.hazards.get(0).x2<boss.x+50,"walls stop oracle beams");Game.Hazard hz=g.hazards.get(0);g.x=(hz.x+hz.x2)/2;g.y=hz.y;g.invuln=0;int hp0=g.hp;g.updateHazards(.2f);ok(g.hp==hp0,"beam warning safe");g.updateHazards(1);g.updateHazards(.02f);ok(g.hp<hp0||g.invuln>0,"beam active hit");}
            g.enter(g.rooms.get(0),-1);ok(g.hazards.isEmpty(),"no hazards across rooms");
        }
        // Exclusivity and distinct mechanical effects for five guaranteed boss relics.
        g.start(Game.Hero.WARRIOR,"Loot",777);
        for(int k=0;k<100;k++){for(Game.Relic r:g.offer())ok(!r.isBossExclusive(),"normal loot never boss exclusive");}
        g.x=200;g.y=200;g.current.obstacles.clear();g.apply(Game.Relic.GOLEM_CORE);Game.Enemy near=new Game.Enemy(2,240,200,100,15,99);g.enemies.add(near);g.step(.016f,0,0,0,0,true);ok(near.hp<100&&g.blastRadius==72,"golem dash wave");
        g.start(Game.Hero.WARRIOR,"Loot",777);g.apply(Game.Relic.SENTINEL_PRISM);g.attackCount=3;g.fireCd=0;g.step(.016f,0,0,1,0,false);ok(g.shots.size()==2&&g.shots.stream().anyMatch(sh->sh.spear&&sh.pierce==2),"sentinel every fourth attack");
        g.start(Game.Hero.WARRIOR,"Loot",777);g.apply(Game.Relic.ECLIPSE_EYE);g.apply(Game.Relic.BLADE);g.crit=1;g.x=200;g.y=200;g.enemies.add(new Game.Enemy(2,250,200,100,15,99));float before=g.attackRate();g.swing(1,0);ok(g.eclipseBuff==3&&g.attackRate()>before,"eclipse critical buff");
        g.start(Game.Hero.WARRIOR,"Loot",777);g.apply(Game.Relic.QUEEN_HEART);g.apply(Game.Relic.BLADE);g.x=200;g.y=200;Game.Enemy poisoned=new Game.Enemy(2,250,200,100,15,99);g.enemies.add(poisoned);g.swing(1,0);float poisonedHp=poisoned.hp;ok(poisoned.poisonTime>0,"queen poison on hit");g.enemyStep(poisoned,.05f);ok(poisoned.hp<poisonedHp,"queen damage over time");
        g.start(Game.Hero.WARRIOR,"Loot",777);g.apply(Game.Relic.ORACLE_STAR);g.attackCount=4;g.fireCd=0;g.x=100;g.y=200;Game.Enemy target=new Game.Enemy(2,230,200,100,15,99);g.enemies.add(target);g.step(.016f,0,0,1,0,false);ok(g.friendlyRays.size()==3&&target.hp<100,"oracle every fifth attack rays");
        target.hp=100;g.current.obstacles.add(new Game.Obstacle(150,160,50,80,Game.ObstacleType.WALL));g.oracleEcho(1,0);ok(target.hp==100,"oracle relic respects wall");
        // Endless does not end at floor five; biomes and bosses cycle with escalating HP.
        g.start(Game.Hero.WARRIOR,"Endless",543,Game.Difficulty.NORMAL,Game.RunMode.ENDLESS);
        float firstBossHp=0,sixthBossHp=0;for(int f=1;f<=35;f++){
            ok(g.floor==f&&g.biomeIndex()==(f-1)%5&&g.cycle()==1+(f-1)/5&&!g.isFinalFloor(),"endless progression and cycle");
            ok(g.rooms.size()<=15,"bounded room count");
            Game.Room br=g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).findFirst().orElseThrow();g.enter(br,2);
            Game.Enemy boss=g.enemies.get(0);ok(boss.type==Game.FIRST_BOSS+(f-1)%5,"endless boss cycle");
            if(f==1)firstBossHp=boss.hp;if(f==6)sixthBossHp=boss.hp;
            boss.hp=0;g.step(.016f,0,0,0,0,false);ok(g.mode==Game.Mode.RELIC&&br.offers[0].ordinal()==Game.Relic.GOLEM_CORE.ordinal()+(f-1)%5,"endless unique loot cycle");
            g.cancelOffer();if(g.mode==Game.Mode.DEVELOP)g.mode=Game.Mode.PLAY;g.interact();ok(g.mode!=Game.Mode.VICTORY&&g.floor==f+1,"no final floor");
        }
        ok(sixthBossHp>firstBossHp,"later cycle escalates");
        g.floor=1000;g.generate();ok(g.rooms.size()==15&&g.biomeIndex()==4,"floor 1000 safe");
        Game.Room late=g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).findFirst().orElseThrow();g.enter(late,2);ok(Float.isFinite(g.enemies.get(0).hp)&&g.enemies.get(0).type==10,"high floor boss finite");
        g.start(Game.Hero.WARRIOR,"Endless",543,Game.Difficulty.HARD,Game.RunMode.ENDLESS);g.level=100;g.xp=0;g.gainXp(g.xpNeeded());ok(g.level==101&&g.points==1,"progression beyond level 100");
        g.apply(Game.Relic.GOLEM_CORE);g.apply(Game.Relic.GOLEM_CORE);ok(g.inventory.size()==1,"unique bosses cannot duplicate in endless");
        g.start(Game.Hero.WARRIOR,"Classic",543,Game.Difficulty.NORMAL);g.floor=Game.FLOORS;ok(g.isFinalFloor()&&g.runMode==Game.RunMode.CLASSIC,"classic still ends");
        // Active abilities have distinct effects, wall collision, combat-only cooldown and permanent specialization.
        for(Game.Hero h:Game.Hero.values()){
            g.start(h,"Active",42);ok(!g.castAbility()&&g.abilityCd==0,"ability unavailable outside fight "+h);
            g.current.cleared=false;g.x=200;g.y=200;g.aimX=1;g.aimY=0;
            Game.Enemy foe=new Game.Enemy(2,260,200,1000,15,99);g.enemies.add(foe);
            float oldDamage=g.attackDamage(),oldRate=g.attackRate();
            ok(g.castAbility()&&g.abilityCd==g.abilityCooldown(),"ability cast "+h);
            ok(!g.castAbility(),"ability no repeat "+h);
            switch(h){
                case SCOUT:ok(Math.abs(g.x-300)<.01f&&g.invuln>=.69f,"shadow move and protection");break;
                case WARRIOR:ok(foe.hp<1000&&foe.slow>0,"shield bash and slow");break;
                case BERSERKER:ok(g.abilityTime==4&&g.attackDamage()>oldDamage&&g.attackRate()>oldRate,"fury buffs");break;
                case MAGE:ok(foe.hp<1000&&g.friendlyRays.size()==1,"arcane damage and visual");break;
                case PALADIN:ok(foe.hp<1000&&g.invuln>=1.5f,"sanctuary");break;
                case BARD:ok(g.abilityTime==4&&g.attackRate()>oldRate&&foe.slow>0,"hymn");break;
            }
            float cd=g.abilityCd;g.mode=Game.Mode.PAUSE;g.step(.05f,0,0,0,0,false,true);ok(g.abilityCd==cd,"pause freezes active CD");
            g.mode=Game.Mode.PLAY;g.step(.05f,0,0,0,0,false,false);ok(g.abilityCd<cd,"active cooldown ticking");
            float remaining=g.abilityCd;g.enter(g.rooms.get(0),-1);ok(g.abilityCd==remaining&&g.abilityTime==0,"active cooldown persists between rooms");
            g.mode=Game.Mode.SKILLS;ok(!g.chooseSpecialization(Game.Specialization.POWER),"level lock");
            g.level=3;g.points=2;ok(g.chooseSpecialization(Game.Specialization.TEMPO)&&g.abilityCooldown()==g.ability().cooldown*.75f,"tempo specialization");
            ok(!g.chooseSpecialization(Game.Specialization.POWER),"cannot respecialize");
        }
        g.start(Game.Hero.WARRIOR,"Power",42);g.level=3;g.points=2;g.mode=Game.Mode.SKILLS;ok(g.chooseSpecialization(Game.Specialization.POWER),"choose power");
        g.mode=Game.Mode.PLAY;g.current.cleared=false;g.x=200;g.y=200;Game.Enemy powerTarget=new Game.Enemy(2,240,200,1000,15,99);g.enemies.add(powerTarget);
        ok(g.castAbility()&&Math.abs((1000-powerTarget.hp)-g.damage*2.2f*1.25f)<.01f,"power increases damage by 25 percent");
        g.start(Game.Hero.SCOUT,"Shadow",42);g.current.cleared=false;g.x=200;g.y=200;g.aimX=1;g.aimY=0;
        g.enemies.add(new Game.Enemy(2,400,200,1000,15,99));g.current.obstacles.add(new Game.Obstacle(240,150,50,100,Game.ObstacleType.PIT));
        ok(g.castAbility()&&g.x<240-Game.R+1,"shadow cannot leap pit");
        g.start(Game.Hero.MAGE,"Beam",42);g.current.cleared=false;g.x=100;g.y=200;g.aimX=1;
        Game.Enemy beforeWall=new Game.Enemy(2,130,200,1000,15,99),behindWall=new Game.Enemy(2,245,200,1000,15,99);
        g.enemies.add(beforeWall);g.enemies.add(behindWall);g.current.obstacles.add(new Game.Obstacle(160,150,60,100,Game.ObstacleType.WALL));
        ok(g.castAbility()&&beforeWall.hp<1000&&behindWall.hp==1000,"arcane beam respects wall");
        g.start(Game.Hero.WARRIOR,"Synergies",42);g.apply(Game.Relic.FROST);g.apply(Game.Relic.BLAST);
        ok(g.hasSynergy(Game.Synergy.ICE_BLAST)&&g.synergies().size()==1,"ice blast pair");
        Game.Enemy iced=new Game.Enemy(2,260,200,100,15,99);g.enemies.add(iced);g.explode(200,200,10);
        ok(iced.hp<100&&iced.slow>0&&g.blastRadius==72,"expanded slowing explosion");
        g.inventory.remove(Game.Relic.FROST);g.rebuildStats(null);ok(!g.hasSynergy(Game.Synergy.ICE_BLAST),"removing ingredient disables synergy");
        g.start(Game.Hero.MAGE,"Spear",42);g.apply(Game.Relic.LANCE);g.apply(Game.Relic.SPEAR);ok(g.pierce==6,"extra spear pierce");
        g.start(Game.Hero.WARRIOR,"Dash",42);g.apply(Game.Relic.BOOTS);g.apply(Game.Relic.GOLEM_CORE);g.x=200;g.y=200;
        Game.Enemy shocked=new Game.Enemy(2,291,200,100,15,99);g.enemies.add(shocked);g.step(.016f,0,0,0,0,true);
        ok(g.blastRadius==95&&shocked.hp<100,"shock step expanded wave");
        g.start(Game.Hero.WARRIOR,"Crit",42);g.apply(Game.Relic.GEM);g.apply(Game.Relic.ECLIPSE_EYE);g.onPlayerHit(new Game.Enemy(2,220,200,100,15,99),true);
        ok(g.eclipseBuff==4.5f,"star crit timing");g.inventory.remove(Game.Relic.GEM);g.rebuildStats(null);ok(g.eclipseBuff==3,"synergy buff limited after removal");
        // A hidden entrance needs discovery; a secret chest, elite, trap, and events have unique behavior.
        g.start(Game.Hero.WARRIOR,"Dungeon",82);
        Game.Room secret=g.rooms.stream().filter(r->r.type==Game.RoomType.SECRET).findFirst().orElseThrow();
        Game.Room parent=Arrays.stream(secret.exits).filter(Objects::nonNull).findFirst().orElseThrow();g.enter(parent,-1);g.mode=Game.Mode.PLAY;g.enemies.clear();parent.cleared=true;
        int dir=0;while(parent.exits[dir]!=secret)dir++;
        ok(!g.visibleExit(parent,dir)&&!g.revealSecret(dir),"can't reveal from center");
        g.x=dir==1?Game.W-14:dir==3?14:Game.W/2;g.y=dir==0?14:dir==2?Game.H-14:Game.H/2;g.roomLock=0;
        g.step(.05f,Game.DX[dir],Game.DY[dir],0,0,false);ok(g.current==parent,"closed secret blocks movement");
        ok(g.nearbySecret()==dir&&g.revealSecret(dir)&&g.visibleExit(parent,dir),"discover secret");
        g.step(.05f,Game.DX[dir],Game.DY[dir],0,0,false);ok(g.current==secret&&g.mode==Game.Mode.RELIC,"enter discovered secret");
        g.chooseRelic(0);ok(secret.taken&&g.inventory.size()==1,"secret artifact once");
        g.start(Game.Hero.MAGE,"Traps",78);Game.Room trap=g.rooms.stream().filter(r->r.type==Game.RoomType.TRAP).findFirst().orElseThrow();g.enter(trap,1);g.trapClock=0;g.updateTraps(.01f);
        ok(g.hazards.size()==1&&g.hazards.get(0).type==Game.HazardType.SPIKE&&g.hazards.get(0).warning>0,"telegraphed spikes");
        Game.Hazard spike=g.hazards.get(0);g.x=spike.x;g.y=spike.y;g.guard=0;int trapHp=g.hp;g.updateHazards(.2f);ok(g.hp==trapHp,"warning harmless");g.updateHazards(1f);g.updateHazards(.01f);ok(g.hp==trapHp-1,"active spikes hurt");
        g.enemies.forEach(e->e.hp=0);g.invuln=10;g.step(.016f,0,0,0,0,false);ok(trap.cleared&&g.hazards.isEmpty(),"trap stops after clear");
        g.start(Game.Hero.WARRIOR,"Elite",72);Game.Room elite=g.rooms.stream().filter(r->r.type==Game.RoomType.ELITE).findFirst().orElseThrow();g.enter(elite,1);
        Game.Enemy strong=g.enemies.stream().filter(e->e.elite).findFirst().orElseThrow();ok(g.enemies.stream().filter(e->e.elite).count()==1,"exactly one elite");
        strong.eliteCd=0;g.enemyStep(strong,.01f);ok(strong.eliteWarning>0,"elite warning");int shots=g.shots.size();g.enemyStep(strong,1f);ok(g.shots.size()>=shots+8,"elite radial volley");
        int oldCoins=g.coins,oldScore=g.score;strong.hp=0;g.step(.01f,0,0,0,0,false);ok(g.coins>=oldCoins+2&&g.score>=oldScore+80,"elite bonus");
        g.start(Game.Hero.WARRIOR,"Shop",77);Game.Room shop2=g.rooms.stream().filter(r->r.type==Game.RoomType.SHOP).findFirst().orElseThrow();g.enter(shop2,1);g.interact();g.coins=12;g.hp=g.maxHp-3;
        ok(g.shopHeal()&&g.hp==g.maxHp-1&&g.coins==9&&!g.shopHeal(),"shop heal once");
        Set<Game.Relic> oldOffers=new HashSet<>(Arrays.asList(shop2.offers));ok(g.shopReroll()&&g.coins==5&&!g.shopReroll()&&!oldOffers.equals(new HashSet<>(Arrays.asList(shop2.offers))),"shop reroll once");
        g.cancelOffer();
        try{
            Game shopRestored=RunSave.decode(RunSave.encode(g));ok(shopRestored.current.shopHealed&&shopRestored.current.shopRerolled,"shop state persisted");
        }catch(java.io.IOException ex){throw new AssertionError(ex);}
        boolean[] seenEvent=new boolean[3];
        for(int seed=0;seed<100;seed++){
            g.start(Game.Hero.WARRIOR,"Event",seed);Game.Room er=g.rooms.stream().filter(r->r.type==Game.RoomType.EVENT).findFirst().orElseThrow();g.enter(er,-1);g.interact();g.coins=5;g.hp=g.maxHp-3;Game.DungeonEvent kind=g.dungeonEvent();seenEvent[kind.ordinal()]=true;
            int hpBefore=g.hp,coinBefore=g.coins;ok(g.canChooseEvent()&&g.chooseEvent(true)&&er.taken&&!g.chooseEvent(true),"one-time event "+kind);
            switch(kind){case ALTAR:ok(g.hp==hpBefore-1&&g.coins==coinBefore+5,"altar exchange");break;case WELL:ok(g.hp==hpBefore+2&&g.coins==coinBefore-3,"well exchange");break;case CARTOGRAPHER:ok(g.coins==coinBefore-2&&g.rooms.stream().anyMatch(r->r.secretRevealed),"cartographer reveals secret");break;}
        }
        ok(seenEvent[0]&&seenEvent[1]&&seenEvent[2],"all events generated");
        // Meta progression is persistent, additive, and cannot be farmed by reopening an old checkpoint.
        MetaProfile profile=new MetaProfile();g.start(Game.Hero.MAGE,"Meta",900,Game.Difficulty.NORMAL,Game.RunMode.CLASSIC,0,5001,-1);
        ok(profile.record(g,false)&&profile.totalRuns==1&&!profile.record(g,false),"profile initial run once");
        g.kills=50;g.killsByType[0]=45;g.killsByType[6]=5;g.eliteKills=4;g.secretsVisited=3;g.runChronicleMask=7;
        ok(profile.record(g,false)&&profile.totalKills==50&&profile.totalSecrets==3&&profile.enemyKills[6]==5,"profile aggregates counters");
        ok(profile.achieved(MetaProfile.Achievement.FIRST_BOSS)&&profile.achieved(MetaProfile.Achievement.KILLS_50)&&(profile.unlockMask()&5)==5,"new relic unlocks");
        g.kills=25;g.killsByType[0]=20;g.killsByType[6]=3;g.eliteKills=2;g.secretsVisited=1;ok(!profile.record(g,false)&&profile.totalKills==50,"replayed old checkpoint no credit");
        g.kills=51;g.killsByType[0]=46;g.killsByType[6]=5;g.eliteKills=4;g.secretsVisited=3;ok(profile.record(g,false)&&profile.totalKills==51,"only highwater delta credited");
        g.mode=Game.Mode.VICTORY;ok(profile.record(g,true)&&profile.classicWins==1&&!profile.record(g,true),"victory exactly once");
        try{
            MetaProfile recovered=MetaProfile.decode(profile.encode());ok(recovered.totalKills==51&&recovered.classicWins==1&&recovered.chronicleMask==7&&!recovered.record(g,true),"profile format and run marks survive");
            byte[] corruptProfile=profile.encode();corruptProfile[20]^=1;boolean invalid=false;try{MetaProfile.decode(corruptProfile);}catch(java.io.IOException e){invalid=true;}ok(invalid,"profile CRC");
        }catch(java.io.IOException ex){throw new AssertionError(ex);}
        g.start(Game.Hero.WARRIOR,"Loot",92);g.apply(Game.Relic.ASH_ECHO);ok(!g.inventory.contains(Game.Relic.ASH_ECHO),"locked relic unavailable");
        for(int i=0;i<100;i++)for(Game.Relic r:g.offer())ok(r.ordinal()<Game.Relic.ASH_ECHO.ordinal(),"locked artifact excluded");
        g.start(Game.Hero.WARRIOR,"Loot",92,Game.Difficulty.NORMAL,Game.RunMode.CLASSIC,15,5002,-1);g.apply(Game.Relic.ASH_ECHO);ok(g.inventory.contains(Game.Relic.ASH_ECHO)&&g.damage==Game.Hero.WARRIOR.damage+2,"new relic works");
        Set<Game.Relic> unlockDrops=EnumSet.noneOf(Game.Relic.class);for(int i=0;i<100;i++)unlockDrops.addAll(Arrays.asList(g.offer()));ok(unlockDrops.contains(Game.Relic.EMBER_CROWN)&&unlockDrops.contains(Game.Relic.MAP_SEAL),"unlocked artifacts drop");
        DailyChallenge daily=DailyChallenge.forDay(21000);Game d1=new Game(),d2=new Game();d1.startDaily(daily,123);d2.startDaily(DailyChallenge.forDay(21000),124);d1.autoAttack=true;
        ok(d1.runSeed==d2.runSeed&&d1.hero==d2.hero&&d1.runId!=d2.runId&&!d1.autoAttackAvailable()&&d1.difficulty==Game.Difficulty.HARD,"daily rules consistent");
        for(int f=1;f<=5;f++){
            d1.floor=d2.floor=f;for(int k=0;k<100;k++)d1.rng.nextInt();d1.generate();d2.generate();
            ok(d1.rooms.size()==d2.rooms.size(),"daily same room count");
            for(int i=0;i<d1.rooms.size();i++){Game.Room a=d1.rooms.get(i),b=d2.rooms.get(i);ok(a.x==b.x&&a.y==b.y&&a.seed==b.seed&&a.type==b.type&&Arrays.equals(a.offers,b.offers),"daily same dungeon and shop loot despite combat RNG");}
        }
        d1.enter(d1.rooms.get(0),-1);d1.mode=Game.Mode.PLAY;d1.score=456;
        try{Game restoredDaily=RunSave.decode(RunSave.encode(d1));ok(restoredDaily.runMode==Game.RunMode.DAILY&&restoredDaily.dailyEpochDay==daily.day&&restoredDaily.runId==123&&restoredDaily.isFinalFloor(),"daily checkpoint");}catch(java.io.IOException ex){throw new AssertionError(ex);}
        profile.record(d1,false);d1.mode=Game.Mode.DEAD;profile.record(d1,true);ok(profile.bestDaily(daily.day)==456&&profile.dailyFinished==1,"daily personal best and completion");
        d2.score=300;profile.record(d2,false);ok(profile.bestDaily(daily.day)==456,"daily lower score does not replace");
        // Original musical arrangements are finite, stereo, audible, distinct and seamless.
        Set<Integer> audioFingerprints=new HashSet<>();
        for(int track=0;track<ScoreSynth.TRACKS;track++){
            short[] pcm=ScoreSynth.render(track);ok(pcm.length%2==0&&pcm.length>ScoreSynth.RATE*2*10&&pcm.length<ScoreSynth.RATE*2*60,"music duration");
            int peak=0;double sum=0;for(short sample:pcm){peak=Math.max(peak,Math.abs((int)sample));sum+=(double)sample*sample;}
            ok(peak>4000&&peak<32000&&Math.sqrt(sum/pcm.length)>300,"music audible and unclipped");
            ok(Math.abs(pcm[0]-pcm[pcm.length-2])<4&&Math.abs(pcm[1]-pcm[pcm.length-1])<4,"loop boundary");
            ok(audioFingerprints.add(Arrays.hashCode(pcm)),"distinct score");
        }
        for(int event=1;event<=6;event++){short[] clip=ScoreSynth.effect(event);ok(clip.length>1000&&clip.length<ScoreSynth.RATE&&Arrays.stream(toInts(clip)).anyMatch(v->Math.abs(v)>1000),"audible sound effect");}
        g.start(Game.Hero.PALADIN,"Story",621,Game.Difficulty.NORMAL,Game.RunMode.CLASSIC,0,9876,-1);g.floor=Game.FLOORS;g.generate();
        Game.Room finale=g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).findFirst().orElseThrow();g.enter(finale,0);g.enemies.clear();finale.cleared=true;finale.taken=true;
        ok(!g.chooseEnding(Game.Ending.SEAL),"cannot choose ending before portal");g.interact();ok(g.mode==Game.Mode.ENDING&&RunSave.canSave(g),"finale reversible safe choice");
        ok(g.chooseEnding(Game.Ending.RELEASE)&&g.ending==Game.Ending.RELEASE&&g.mode==Game.Mode.VICTORY,"release ending");ok(!g.chooseEnding(Game.Ending.SEAL),"ending choice cannot be repeated");
        MetaProfile endings=new MetaProfile();endings.record(g,true);ok(endings.endingMask==2,"release epilogue tracked");
        g.start(Game.Hero.PALADIN,"Story",622,Game.Difficulty.NORMAL,Game.RunMode.CLASSIC,0,9877,-1);g.floor=Game.FLOORS;g.generate();finale=g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).findFirst().orElseThrow();g.enter(finale,0);g.enemies.clear();finale.cleared=true;finale.taken=true;g.interact();g.chooseEnding(Game.Ending.SEAL);endings.record(g,true);ok(endings.endingMask==3,"both epilogues unlocked");
        try{
            byte[] updated=endings.encode();ok(MetaProfile.decode(updated).endingMask==3,"profile v2 ending persistence");
            java.io.ByteArrayOutputStream priorProfile=new java.io.ByteArrayOutputStream();priorProfile.write(updated,0,68);priorProfile.write(updated,69,updated.length-69-8);byte[] plain=priorProfile.toByteArray();plain[7]=1;java.util.zip.CRC32 c0=new java.util.zip.CRC32();c0.update(plain);priorProfile.reset();priorProfile.write(plain);new java.io.DataOutputStream(priorProfile).writeLong(c0.getValue());
            ok(MetaProfile.decode(priorProfile.toByteArray()).endingMask==0&&MetaProfile.decode(priorProfile.toByteArray()).classicWins==2,"profile v1 migration");
        }catch(java.io.IOException e){throw new AssertionError(e);}
        // Each class now has 3 independent class branches and 2 general branches.
        for(Game.Hero h:Game.Hero.values()){
            g.start(h,"Talents",101);g.level=2;g.points=1;
            ok(!g.canLearn(9)&&Game.requiredSkillLevel(9)==3&&Game.requiredSkillLevel(10)==5&&Game.requiredSkillLevel(11)==7,"level gates "+h);
            g.level=3;g.points=2;ok(g.learn(9)&&!g.canLearn(10),"early first tier "+h);
            g.level=7;g.points=5;ok(!g.canLearn(11)&&!g.canLearn(13),"prerequisite gates "+h);
            for(int i=10;i<15;i++)ok(g.learn(i),"learn class path "+h+" "+i);
            ok(g.learnedSkills()==6&&g.points==0&&!g.learn(14),"one point each no duplicate "+h);
            ok(g.abilityCooldown()<g.ability().cooldown&&g.guard<=.6f&&g.crit<=.85f&&g.rate<=12,"balanced stats "+h);
            g.current.cleared=false;g.x=100;g.y=200;g.aimX=1;g.aimY=0;
            Game.Enemy enemy=new Game.Enemy(2,h==Game.Hero.MAGE?480:170,200,1000,15,99);g.enemies.add(enemy);
            float staticDamage=g.attackDamage();float staticRate=g.attackRate();
            switch(h){
                case SCOUT:
                    Game.Enemy distant=new Game.Enemy(2,370,200,100,15,99);
                    ok(Math.abs(g.targetDamage(distant,100,true)-118)<.01f&&g.targetDamage(enemy,100,true)==100&&g.targetDamage(distant,100,false)==100,"scout distance condition");
                    ok(g.castAbility()&&Math.abs(g.x-225)<.02f&&g.invuln>.87f,"shadow upgrade");
                    g.step(.016f,0,0,0,0,true);ok(g.classBuffTime==2&&g.attackDamage()>staticDamage,"scout counter after dodge");break;
                case WARRIOR:
                    ok(g.castAbility()&&g.blastRadius==115&&Math.abs((1000-enemy.hp)-g.damage*2.2f*1.25f)<.05f,"warrior bash upgrade");
                    g.invuln=0;g.guard=1;g.abilityCd=5;int warriorHp=g.hp;float targetHp=enemy.hp;g.hurt();ok(g.hp==warriorHp&&enemy.hp<targetHp&&g.abilityCd==3.5f,"warrior guard ripple and cooldown");break;
                case BERSERKER:
                    ok(g.castAbility()&&g.abilityTime==5.5f&&Math.abs(g.attackRate()/staticRate-1.30f)<.01f,"berserker fury");
                    g.invuln=0;g.guard=0;g.abilityCd=5;g.hurt();ok(g.abilityCd==3.5f,"berserker hurt cooldown");
                    g.hp=g.maxHp/2;int low=g.hp;g.enemies.clear();g.step(.016f,0,0,0,0,false);ok(g.hp>=low+1&&g.hp<=g.maxHp,"berserker low-health room reward");break;
                case MAGE:
                    ok(g.slow&&g.pierce==3&&g.slowDuration()==2.3f,"mage ice passive");
                    enemy.slow=1;ok(Math.abs(g.targetDamage(enemy,100,true)-115)<.01f,"mage damage against chilled");
                    ok(g.castAbility()&&enemy.hp<1000&&g.friendlyRays.size()==1,"extended mage beam");break;
                case PALADIN:
                    ok(Math.abs(g.attackDamage()-g.damage*1.18f)<.01f,"paladin shield damage");
                    ok(g.castAbility()&&g.blastRadius==135&&g.invuln>=1.875f,"paladin sanctuary upgrade");
                    g.invuln=0;int paladinHp=g.hp;float enemyHp=enemy.hp;g.hurt();ok(g.hp==paladinHp&&!g.shield&&enemy.hp<enemyHp&&g.blastRadius==80,"paladin shield burst");break;
                case BARD:
                    ok(g.castAbility()&&g.abilityTime==5.5f&&Math.abs(g.attackRate()/staticRate-1.55f)<.01f,"bard hymn upgrade");
                    g.abilityCd=5;enemy.hp=0;g.hp=g.maxHp-3;g.roomsCleared=2;int bardHp=g.hp;g.step(.016f,0,0,0,0,false);ok(g.abilityCd<4.6f&&g.hp>=bardHp+1,"bard encore and harmony");break;
            }
        }
        try{
            g.start(Game.Hero.WARRIOR,"AllTalents",505);g.level=16;g.points=15;
            for(int i=0;i<Game.SKILL_COUNT;i++)ok(g.learn(i),"learn all talents");
            byte[] newSave=RunSave.encode(g);Game loaded=RunSave.decode(newSave);
            ok(loaded.learnedSkills()==15&&loaded.points==0&&Arrays.equals(loaded.skillUnlocked,g.skillUnlocked)&&loaded.maxHp==g.maxHp,"15-bit talent save and stats");
        }catch(java.io.IOException e){throw new AssertionError(e);}
        try{
            g.start(Game.Hero.MAGE,"Save",12345,Game.Difficulty.HARD,Game.RunMode.ENDLESS);g.floor=12;g.generate();g.enter(g.rooms.get(0),-1);
            g.gainXp(600);g.spendStat(Game.Stat.DAMAGE);g.learn(6);g.apply(Game.Relic.SPEAR);g.apply(Game.Relic.GOLEM_CORE);g.x=150;g.y=200;g.coins=18;g.score=1515;g.kills=24;g.hp=3;g.attackCount=13;g.mode=Game.Mode.SKILLS;ok(g.chooseSpecialization(Game.Specialization.POWER),"power specialization at level three");g.abilityCd=5.5f;g.mode=Game.Mode.PLAY;
            byte[] save=RunSave.encode(g);Game restored=RunSave.decode(save);ok(restored.specialization==Game.Specialization.POWER&&restored.abilityCd==5.5f,"specialization persisted");ok(restored.floor==12&&restored.runMode==Game.RunMode.ENDLESS&&restored.difficulty==Game.Difficulty.HARD,"portable save mode/floor");
            ok(restored.inventory.equals(g.inventory)&&restored.weapon==g.weapon&&restored.pierce==g.pierce&&restored.damage==g.damage&&restored.hp==3,"portable inventory and stats");
            ok(restored.level==g.level&&restored.xp==g.xp&&restored.points==g.points&&restored.skillUnlocked[6]&&restored.score==1515&&restored.kills==24,"portable progression");
            ok(restored.x==150&&restored.y==200&&restored.rooms.size()==g.rooms.size()&&restored.current.seed==g.current.seed,"portable room position and graph");
            ok(restored.rng.nextInt()==g.rng.nextInt(),"future loot RNG preserved");
            // Byte-for-byte fixtures generated by the previous 0.7.0 core using the v2 and v1 layouts.
            Game legacy=RunSave.decode(Base64.getDecoder().decode("Q0RSMQAAAAEAAAAAAAABq5f47kiKTHdJAwEBAAZMZWdhY3kAAAAEAAAABAAAAAAAAAAAAAAAAAAAAAAAAAAGAAAAAAAAAAUAAAAAQ6oAAENSAAA/gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAENAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAOAAAAAAAAAAAA0k1KuwABAQAAAAEHBAIAAAAAAP//////s3weAQAAAAEABQgA/wQAQuxbgkKYLUFCpAAAQngAAAFC9XPUQ4fEO0KiAABCgAAAAEPns2hDizNQQq4AAEJQAAABQ+5WFEK0W0FCkAAAQngAAP////8AAAAAg+sCEgEAAAABAP8AA/8EAEPlSjZDjOlVQtIAAEJAAAABQwoAEkOHa4xCvAAAQkAAAABC7jmeQp23SEKoAABCfAAAAUPuN85CrjtmQpgAAEJcAAD/////AAAAAc/2FZwBAAAAAgAC/wn/AgBDBmBtQ4R6yEKYAABCZAAAAUPvJuhCjlSIQrgAAEKQAAAAAAAAAAAAAVlTcZEBAAAAAQAA/wz/AwBD8L8oQsRYeEKuAABCRAAAAUPt1bxDhdLwQowAAEJoAAABQu5XcEOHDctCoAAAQlgAAAAAAAD////+36TwAQEAAAACAP//AQYEAELRkdhDiDSWQtIAAEJYAAABQvaTsEK2iQdCkgAAQowAAAFD6MCmQpxcKELGAABCkAAAAUPhz4xDiRyYQqYAAEJoAAD//////////uziDT8BAAAAAwD/Bf//BABD7lNeQrr0yUKeAABCUAAAAULYiO5Clps4QrwAAEKIAAAAQ+IZSkOFdvVC0AAAQlAAAABC8x/YQ4QiP0KcAABCaAAAAAAAAQAAAACmd4oZAgABAAEDCgcG////AAAAAAAB/////70Mou0BAAAAAgAKC/8BAwBDC1HwQr3dRkKaAABCgAAAAUPrOIxCxRRXQrIAAEJEAAABQ+bsOEOLBw5CugAAQlQAAP////8AAAACK9RJmwEAAAADAAP///8DAEMRe/FDi9ddQqYAAEJkAAABQ+mQeULCFnRClAAAQlgAAAFC+RiGQrMgT0KyAABCVAAAAAAAAf////4dpH9pAQAAAAMA/w0I/wIAQ+b1gkKhYutCtAAAQoYAAAFD83rcQ4hV9EKEAABCeAAAAAAAAv/////0ABv5AQAAAAMA////CAIAQvZ0nkOMxNJCjAAAQmwAAAFD6yyyQps1ikLEAABCdAAAAAAAAAAAAALTki/lAwABAAIDAQoLBP///wAAAAAC/////kcI31wEAAAABAD///8KAgBD7RgQQrOiV0LAAABCWAAAAUL4vYJCt0lyQsYAAEKAAAAAAAAAdtonwQ=="));
            ok(legacy.floor==4&&legacy.name.equals("Legacy")&&legacy.specialization==Game.Specialization.NONE&&legacy.abilityCd==0,"v1 checkpoints migrate");
            Game previous=RunSave.decode(Base64.getDecoder().decode("Q0RSMQAAAAIAAAAAAAABq5f47kiKTHdJAwEBAAZMZWdhY3kAAAAEAAAABAAAAAAAAAAAAAAAAAAAAAAAAAAGAAAAAAAAAAUAAAAAQ6oAAENSAAA/gAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAFAgAAAAQ0AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA4AAAAAAAAAAADSTUq7AAEBAAAAAQcEAgAAAAAA//////+zfB4BAAAAAQAFCAD/BABC7FuCQpgtQUKkAABCeAAAAUL1c9RDh8Q7QqIAAEKAAAAAQ+ezaEOLM1BCrgAAQlAAAAFD7lYUQrRbQUKQAABCeAAA/////wAAAACD6wISAQAAAAEA/wAD/wQAQ+VKNkOM6VVC0gAAQkAAAAFDCgASQ4drjEK8AABCQAAAAELuOZ5CnbdIQqgAAEJ8AAABQ+43zkKuO2ZCmAAAQlwAAP////8AAAABz/YVnAEAAAACAAL/Cf8CAEMGYG1DhHrIQpgAAEJkAAABQ+8m6EKOVIhCuAAAQpAAAAAAAAAAAAABWVNxkQEAAAABAAD/DP8DAEPwvyhCxFh4Qq4AAEJEAAABQ+3VvEOF0vBCjAAAQmgAAAFC7ldwQ4cNy0KgAABCWAAAAAAAAP////7fpPABAQAAAAIA//8BBgQAQtGR2EOINJZC0gAAQlgAAAFC9pOwQraJB0KSAABCjAAAAUPowKZCnFwoQsYAAEKQAAABQ+HPjEOJHJhCpgAAQmgAAP/////////+7OINPwEAAAADAP8F//8EAEPuU15CuvTJQp4AAEJQAAABQtiI7kKWmzhCvAAAQogAAABD4hlKQ4V29ULQAABCUAAAAELzH9hDhCI/QpwAAEJoAAAAAAABAAAAAKZ3ihkCAAEAAQMKBwb///8AAAAAAAH/////vQyi7QEAAAACAAoL/wEDAEMLUfBCvd1GQpoAAEKAAAABQ+s4jELFFFdCsgAAQkQAAAFD5uw4Q4sHDkK6AABCVAAA/////wAAAAIr1EmbAQAAAAMAA////wMAQxF78UOL111CpgAAQmQAAAFD6ZB5QsIWdEKUAABCWAAAAUL5GIZCsyBPQrIAAEJUAAAAAAAB/////h2kf2kBAAAAAwD/DQj/AgBD5vWCQqFi60K0AABChgAAAUPzetxDiFX0QoQAAEJ4AAAAAAAC//////QAG/kBAAAAAwD///8IAgBC9nSeQ4zE0kKMAABCbAAAAUPrLLJCmzWKQsQAAEJ0AAAAAAAAAAAAAtOSL+UDAAEAAgMBCgsE////AAAAAAL////+RwjfXAQAAAAEAP///woCAEPtGBBCs6JXQsAAAEJYAAABQvi9gkK3SXJCxgAAQoAAAAAAAAA9LnxR"));
            ok(previous.floor==4&&previous.specialization==Game.Specialization.POWER&&previous.abilityCd==4&&previous.inventory.contains(Game.Relic.SPEAR),"v2 checkpoints migrate");
            ok(RunSave.decode(RunSave.encode(previous)).rooms.size()==previous.rooms.size(),"v2 floor re-saved as v3");
            previous.floor++;previous.generate();ok(previous.rooms.stream().anyMatch(r->r.type==Game.RoomType.SECRET),"legacy run gets new layout next floor");
            java.io.ByteArrayInputStream raw3=new java.io.ByteArrayInputStream(save);java.io.DataInputStream header3=new java.io.DataInputStream(raw3);
            header3.skipNBytes(27);header3.readUTF();header3.skipNBytes(82);int off3=save.length-raw3.available();
            java.io.ByteArrayOutputStream old3=new java.io.ByteArrayOutputStream();old3.write(save,0,off3);old3.write(save,off3+70,save.length-off3-70-8);
            byte[] bytes3=old3.toByteArray();bytes3[7]=3;java.util.zip.CRC32 crc3=new java.util.zip.CRC32();crc3.update(bytes3);old3.reset();old3.write(bytes3);new java.io.DataOutputStream(old3).writeLong(crc3.getValue());
            byte[] v4=save.clone();v4[7]=4;java.util.zip.CRC32 c4=new java.util.zip.CRC32();c4.update(v4,0,v4.length-8);java.nio.ByteBuffer.wrap(v4,v4.length-8,8).putLong(c4.getValue());
            Game legacy4=RunSave.decode(v4);ok(legacy4.skillUnlocked[6]&&legacy4.skillUnlocked.length==15&&legacy4.learnedSkills()==1,"old v4 talent migration");
            Game legacy3=RunSave.decode(old3.toByteArray());ok(legacy3.floor==g.floor&&legacy3.runId==g.runSeed&&legacy3.specialization==g.specialization&&legacy3.rooms.size()==g.rooms.size(),"v3 checkpoints migrate");
            CloudMerge.Snapshot local=new CloudMerge.Snapshot(0,2000,100,save),emptyRemote=new CloudMerge.Snapshot(0,0,0,null);
            ok(CloudMerge.plan(local,emptyRemote,null).choice==CloudMerge.Choice.UPLOAD_LOCAL,"first sync empty remote");
            CloudMerge.Snapshot remote=new CloudMerge.Snapshot(1,100,300,save);
            ok(CloudMerge.plan(local,remote,null).choice==CloudMerge.Choice.SAME&&CloudMerge.plan(local,remote,null).bestEndless==300,"merge best scores");
            g.x=160;byte[] different=RunSave.encode(g);
            CloudMerge.Snapshot other=new CloudMerge.Snapshot(2,250,450,different);
            ok(CloudMerge.plan(local,other,null).choice==CloudMerge.Choice.CHOOSE_RUN,"first sync different runs requires choice");
            ok(CloudMerge.plan(local,other,remote).choice==CloudMerge.Choice.DOWNLOAD_CLOUD,"remote-only edit");
            CloudMerge.Snapshot removed=new CloudMerge.Snapshot(0,100,100,null);
            ok(CloudMerge.plan(removed,other,remote).choice==CloudMerge.Choice.CHOOSE_RUN,"different delete/update conflict");
            ok(java.util.Arrays.equals(CloudMerge.Snapshot.decodeRun(local.encodedRun()),save),"cloud opaque base64 roundtrip");
            ok(CloudMerge.plan(local,new CloudMerge.Snapshot(4,2000,500,null),null).choice==CloudMerge.Choice.CHOOSE_RUN,"remote tombstone not resurrected");

            byte[] corrupt=save.clone();corrupt[17]^=1;boolean rejected=false;try{RunSave.decode(corrupt);}catch(java.io.IOException ex){rejected=true;}ok(rejected,"corrupted save rejected");
            rejected=false;try{RunSave.decode(java.util.Arrays.copyOf(save,save.length/2));}catch(java.io.IOException ex){rejected=true;}ok(rejected,"truncated save rejected");
            Game.Room fightSave=g.rooms.stream().filter(r->r.type==Game.RoomType.FIGHT).findFirst().orElseThrow();g.enter(fightSave,1);rejected=false;try{RunSave.encode(g);}catch(java.io.IOException ex){rejected=true;}ok(rejected,"no checkpoint during fight");
            g.mode=Game.Mode.DEAD;ok(!RunSave.canSave(g),"death cannot save");
        }catch(java.io.IOException ex){throw new AssertionError(ex);}
        System.out.println("PASS: "+checks+" assertions in 500 generated 5-floor runs, obstacles, difficulty, class, artifact capacity and combat checks");
    }
}
