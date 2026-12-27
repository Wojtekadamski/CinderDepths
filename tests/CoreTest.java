package pl.cinderdepths.game;
import java.util.*;

public final class CoreTest{
    static int checks;
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);checks++;}
    public static void main(String[] args){
        for(int seed=0;seed<500;seed++){
            Game g=new Game();g.start(Game.Hero.values()[seed%6],"Test",seed,Game.Difficulty.values()[seed%3]);
            for(int f=1;f<=Game.FLOORS;f++){
                ok(g.rooms.size()==Game.roomCount(f),"room count");
                Set<Game.Room> visited=new HashSet<>();ArrayDeque<Game.Room> q=new ArrayDeque<>();q.add(g.rooms.get(0));visited.add(g.rooms.get(0));
                while(!q.isEmpty()){Game.Room r=q.remove();for(int d=0;d<4;d++)if(r.exits[d]!=null){ok(r.exits[d].exits[(d+2)%4]==r,"bidirectional");if(visited.add(r.exits[d]))q.add(r.exits[d]);}
                    if(r.type==Game.RoomType.FIGHT||r.type==Game.RoomType.BOSS){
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
                Game.Room boss=g.rooms.stream().filter(r->r.type==Game.RoomType.BOSS).findFirst().orElseThrow();
                g.enter(boss,2);ok(g.enemies.size()==1&&g.enemies.get(0).type==Game.FIRST_BOSS+f-1,"boss type");
                g.enemies.get(0).hp=0;g.step(.016f,0,0,0,0,false);ok(boss.cleared&&g.mode==Game.Mode.RELIC&&boss.offers.length==3&&boss.offers[2].isWeapon()&&boss.offers[0].isBossExclusive()&&boss.offers[0].ordinal()==Game.Relic.GOLEM_CORE.ordinal()+f-1,"boss drops artifact");
                g.chooseRelic(0);ok(boss.taken&&g.inventory.size()==f,"boss loot");
                if(g.mode==Game.Mode.DEVELOP){ok(g.points>0,"boss level point");g.mode=Game.Mode.PLAY;}
                g.interact();ok(f==Game.FLOORS?g.mode==Game.Mode.VICTORY:g.floor==f+1,"next floor/victory");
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
        try{
            g.start(Game.Hero.MAGE,"Save",12345,Game.Difficulty.HARD,Game.RunMode.ENDLESS);g.floor=12;g.generate();g.enter(g.rooms.get(0),-1);
            g.gainXp(600);g.spendStat(Game.Stat.DAMAGE);g.learn(6);g.apply(Game.Relic.SPEAR);g.apply(Game.Relic.GOLEM_CORE);g.x=150;g.y=200;g.coins=18;g.score=1515;g.kills=24;g.hp=3;g.attackCount=13;g.mode=Game.Mode.SKILLS;ok(g.chooseSpecialization(Game.Specialization.POWER),"power specialization at level three");g.abilityCd=5.5f;g.mode=Game.Mode.PLAY;
            byte[] save=RunSave.encode(g);Game restored=RunSave.decode(save);ok(restored.specialization==Game.Specialization.POWER&&restored.abilityCd==5.5f,"specialization persisted");ok(restored.floor==12&&restored.runMode==Game.RunMode.ENDLESS&&restored.difficulty==Game.Difficulty.HARD,"portable save mode/floor");
            ok(restored.inventory.equals(g.inventory)&&restored.weapon==g.weapon&&restored.pierce==g.pierce&&restored.damage==g.damage&&restored.hp==3,"portable inventory and stats");
            ok(restored.level==g.level&&restored.xp==g.xp&&restored.points==g.points&&restored.skillUnlocked[6]&&restored.score==1515&&restored.kills==24,"portable progression");
            ok(restored.x==150&&restored.y==200&&restored.rooms.size()==g.rooms.size()&&restored.current.seed==g.current.seed,"portable room position and graph");
            ok(restored.rng.nextInt()==g.rng.nextInt(),"future loot RNG preserved");
            java.io.ByteArrayInputStream raw=new java.io.ByteArrayInputStream(save);java.io.DataInputStream data=new java.io.DataInputStream(raw);
            data.skipNBytes(27);data.readUTF();data.skipNBytes(77);
            int off=save.length-raw.available();
            java.io.ByteArrayOutputStream oldSave=new java.io.ByteArrayOutputStream();oldSave.write(save,0,off);oldSave.write(save,off+5,save.length-off-5-8);
            byte[] payload=oldSave.toByteArray();payload[7]=1;java.util.zip.CRC32 crc=new java.util.zip.CRC32();crc.update(payload);oldSave.reset();oldSave.write(payload);new java.io.DataOutputStream(oldSave).writeLong(crc.getValue());
            Game legacy=RunSave.decode(oldSave.toByteArray());ok(legacy.level==g.level&&legacy.specialization==Game.Specialization.NONE&&legacy.abilityCd==0,"v1 checkpoints migrate");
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
