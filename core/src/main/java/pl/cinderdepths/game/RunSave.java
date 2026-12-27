package pl.cinderdepths.game;

import java.io.*;
import java.util.*;
import java.util.zip.CRC32;

/** Versioned, platform-independent safe-room checkpoint. No Java object deserialization. */
public final class RunSave {
    public static final int MAX_BYTES=64*1024;
    private static final int MAGIC=0x43445231,VERSION=5;
    public static boolean canSave(Game g){
        return g!=null&&g.current!=null&&g.current.cleared&&g.hp>0&&g.enemies.isEmpty()
                &&(g.current.type!=Game.RoomType.BOSS||g.current.taken)
                &&(g.mode==Game.Mode.PLAY||g.mode==Game.Mode.PAUSE||g.mode==Game.Mode.DEVELOP||g.mode==Game.Mode.SKILLS||g.mode==Game.Mode.STATS||g.mode==Game.Mode.STORY||g.mode==Game.Mode.ENDING);
    }
    public static byte[] encode(Game g) throws IOException {
        if(!canSave(g))throw new IOException("Checkpoint requires a cleared room");
        ByteArrayOutputStream body=new ByteArrayOutputStream(2048);
        try(DataOutputStream out=new DataOutputStream(body)){
            out.writeInt(MAGIC);out.writeInt(VERSION);
            out.writeLong(g.runSeed);out.writeLong(g.rng.state());
            out.writeByte(g.hero.ordinal());out.writeByte(g.difficulty.ordinal());out.writeByte(g.runMode.ordinal());
            out.writeUTF(g.name);out.writeInt(g.floor);out.writeInt(g.hp);out.writeInt(g.coins);out.writeInt(g.kills);out.writeInt(g.score);out.writeInt(g.roomsCleared);
            out.writeInt(g.level);out.writeInt(g.xp);out.writeInt(g.points);out.writeInt(g.attackCount);
            out.writeFloat(g.x);out.writeFloat(g.y);out.writeFloat(g.aimX);out.writeFloat(g.aimY);out.writeFloat(g.dashCd);out.writeFloat(g.shieldCd);out.writeFloat(g.bardTime);out.writeFloat(g.eclipseBuff);out.writeFloat(g.elapsed);out.writeBoolean(g.shield);out.writeByte(g.specialization.ordinal());out.writeFloat(g.abilityCd);
            out.writeLong(g.runId);out.writeLong(g.dailyEpochDay);out.writeByte(g.runUnlockMask);
            out.writeInt(g.eliteKills);out.writeInt(g.secretsVisited);out.writeByte(g.runChronicleMask);
            for(int count:g.killsByType)out.writeInt(count);
            out.writeByte(g.inventory.size());for(Game.Relic r:g.inventory)out.writeByte(r.ordinal());
            for(Game.Stat st:Game.Stat.values())out.writeInt(g.investments.getOrDefault(st,0));
            int skills=0;for(int i=0;i<Game.SKILL_COUNT;i++)if(g.skillUnlocked[i])skills|=1<<i;out.writeShort(skills);
            out.writeByte(g.rooms.size());out.writeByte(g.rooms.indexOf(g.current));
            for(Game.Room r:g.rooms){
                out.writeInt(r.x);out.writeInt(r.y);out.writeInt(r.seed);out.writeByte(r.type.ordinal());out.writeBoolean(r.seen);out.writeBoolean(r.cleared);out.writeBoolean(r.taken);out.writeByte(r.distance);out.writeByte((r.secretRevealed?1:0)|(r.shopHealed?2:0)|(r.shopRerolled?4:0));
                if(r.offers==null)out.writeByte(0);else{out.writeByte(r.offers.length);for(Game.Relic item:r.offers)out.writeByte(item.ordinal());}
                for(Game.Room exit:r.exits)out.writeByte(exit==null?-1:g.rooms.indexOf(exit));
                out.writeByte(r.obstacles.size());for(Game.Obstacle o:r.obstacles){out.writeByte(o.type.ordinal());out.writeFloat(o.x);out.writeFloat(o.y);out.writeFloat(o.w);out.writeFloat(o.h);}
            }
        }
        byte[] raw=body.toByteArray();CRC32 crc=new CRC32();crc.update(raw);ByteArrayOutputStream result=new ByteArrayOutputStream(raw.length+8);
        result.write(raw);try(DataOutputStream out=new DataOutputStream(result)){out.writeLong(crc.getValue());}
        if(result.size()>MAX_BYTES)throw new IOException("Checkpoint too large");
        return result.toByteArray();
    }
    public static Game decode(byte[] saved) throws IOException {
        if(saved==null||saved.length<64||saved.length>MAX_BYTES)throw new IOException("Invalid checkpoint size");
        int payload=saved.length-8;CRC32 crc=new CRC32();crc.update(saved,0,payload);
        try(DataInputStream check=new DataInputStream(new ByteArrayInputStream(saved,payload,8))){if(check.readLong()!=crc.getValue())throw new IOException("Checkpoint checksum mismatch");}
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(saved,0,payload))){
            if(in.readInt()!=MAGIC)throw new IOException("Unsupported checkpoint format");int version=in.readInt();if(version<1||version>VERSION)throw new IOException("Unsupported checkpoint format");
            Game g=new Game();g.runSeed=in.readLong();g.rng=new ReplayRandom(in.readLong());g.hero=readEnum(in,Game.Hero.values());g.difficulty=readEnum(in,Game.Difficulty.values());g.runMode=readEnum(in,Game.RunMode.values());require(version>=4||g.runMode!=Game.RunMode.DAILY,"legacy run mode");
            g.name=in.readUTF();require(g.name.length()<=18&&!g.name.trim().isEmpty(),"name");g.floor=in.readInt();require(g.floor>0&&(g.runMode==Game.RunMode.ENDLESS||g.floor<=Game.FLOORS),"floor");
            int hp=in.readInt();g.coins=nonneg(in.readInt());g.kills=nonneg(in.readInt());g.score=nonneg(in.readInt());g.roomsCleared=nonneg(in.readInt());g.level=in.readInt();require(g.level>0,"level");g.xp=nonneg(in.readInt());g.points=nonneg(in.readInt());g.attackCount=nonneg(in.readInt());require(g.xp<g.xpNeeded(),"xp");
            g.x=finite(in.readFloat(),Game.R,Game.W-Game.R);g.y=finite(in.readFloat(),Game.R,Game.H-Game.R);g.aimX=finite(in.readFloat(),-1.1f,1.1f);g.aimY=finite(in.readFloat(),-1.1f,1.1f);
            g.dashCd=finite(in.readFloat(),0,4);g.shieldCd=finite(in.readFloat(),0,12);g.bardTime=finite(in.readFloat(),0,8);float eclipse=finite(in.readFloat(),0,version>=2?4.5f:3);g.elapsed=finite(in.readFloat(),0,Float.MAX_VALUE);g.shield=in.readBoolean();require(!g.shield||g.hero==Game.Hero.PALADIN,"shield");
            if(version>=2){g.specialization=readEnum(in,Game.Specialization.values());require(g.specialization==Game.Specialization.NONE||g.level>=3,"specialization");g.abilityCd=finite(in.readFloat(),0,g.ability().cooldown);}
            if(version>=4){
                g.runId=in.readLong();g.dailyEpochDay=in.readLong();g.runUnlockMask=in.readUnsignedByte();require((g.runUnlockMask&~15)==0,"unlock mask");
                g.eliteKills=nonneg(in.readInt());g.secretsVisited=nonneg(in.readInt());g.runChronicleMask=in.readUnsignedByte();require(g.eliteKills<=g.kills&&(g.runChronicleMask&~31)==0&&g.secretsVisited<=g.floor,"run progress");
                long tracked=0;for(int i=0;i<g.killsByType.length;i++){g.killsByType[i]=nonneg(in.readInt());tracked+=g.killsByType[i];}require(tracked<=g.kills,"tracked kills");
                if(g.runMode==Game.RunMode.DAILY){DailyChallenge day=DailyChallenge.forDay(g.dailyEpochDay);require(g.runSeed==day.seed&&g.hero==day.hero&&g.difficulty==day.difficulty&&g.runUnlockMask==0,"daily rules");}
                else require(g.dailyEpochDay==-1,"non-daily date");
            }else{g.runId=g.runSeed;g.dailyEpochDay=-1;}
            int count=in.readUnsignedByte();require(count<=Game.CAPACITY,"inventory");boolean weapon=false;Set<Game.Relic> unique=EnumSet.noneOf(Game.Relic.class);
            for(int i=0;i<count;i++){Game.Relic r=readEnum(in,Game.Relic.values());require(r.ordinal()<Game.Relic.ASH_ECHO.ordinal()||version>=4&&g.relicAvailable(r),"locked relic");if(r.isWeapon()){require(!weapon,"multiple weapons");weapon=true;}if(r.isBossExclusive())require(unique.add(r),"duplicate unique");g.inventory.add(r);}
            long invested=0;for(Game.Stat st:Game.Stat.values()){int amount=nonneg(in.readInt());if(amount>0)g.investments.put(st,amount);invested+=amount;}
            int skills=in.readUnsignedShort();require((skills&~(version>=5?32767:511))==0,"skills");for(int i=0;i<Game.SKILL_COUNT;i++){g.skillUnlocked[i]=(skills&(1<<i))!=0;if(g.skillUnlocked[i]){require(g.level>=Game.requiredSkillLevel(i),"skill level");if(i%3!=0)require(g.skillUnlocked[i-1],"skill prerequisites");}}
            require(invested+Integer.bitCount(skills)+(long)g.points==(long)g.level-1,"progression budget");
            int n=in.readUnsignedByte(),at=in.readUnsignedByte();require(n==Game.roomCount(g.floor)&&at<n,"rooms/current");int[][] exits=new int[n][4];int starts=0,bosses=0,treasures=0,shops=0,secrets=0,events=0,elites=0,traps=0;
            for(int i=0;i<n;i++){
                int x=in.readInt(),y=in.readInt(),seed=in.readInt();require(Math.abs((long)x)<30&&Math.abs((long)y)<30,"room location");
                Game.Room r=new Game.Room(x,y,seed);r.type=readEnum(in,Game.RoomType.values());r.seen=in.readBoolean();r.cleared=in.readBoolean();r.taken=in.readBoolean();r.distance=in.readUnsignedByte();require(r.distance<n,"room distance");
                if(version>=3){int flags=in.readUnsignedByte();require((flags&~7)==0,"room flags");r.secretRevealed=(flags&1)!=0;r.shopHealed=(flags&2)!=0;r.shopRerolled=(flags&4)!=0;
                    require(!r.secretRevealed||r.type==Game.RoomType.SECRET,"secret flag");require((!r.shopHealed&&!r.shopRerolled)||r.type==Game.RoomType.SHOP,"shop flags");}
                else require(r.type.ordinal()<=Game.RoomType.BOSS.ordinal(),"legacy room type");
                require(r.type!=Game.RoomType.SECRET||(!r.seen&&!r.taken||r.secretRevealed),"undiscovered secret state");
                switch(r.type){case START:starts++;break;case BOSS:bosses++;break;case TREASURE:treasures++;break;case SHOP:shops++;break;case SECRET:secrets++;break;case EVENT:events++;break;case ELITE:elites++;break;case TRAP:traps++;break;default:break;}
                int offers=in.readUnsignedByte();require(offers==0||offers==3,"offers");if(offers>0){r.offers=new Game.Relic[offers];for(int j=0;j<offers;j++){r.offers[j]=readEnum(in,Game.Relic.values());require(r.offers[j].ordinal()<Game.Relic.ASH_ECHO.ordinal()||version>=4&&g.relicAvailable(r.offers[j]),"locked offer");}}
                for(int d=0;d<4;d++){int e=in.readByte();require(e>=-1&&e<n&&e!=i,"exit index");exits[i][d]=e;}
                int obs=in.readUnsignedByte();require(obs<=4,"obstacles");for(int j=0;j<obs;j++){Game.ObstacleType kind=readEnum(in,Game.ObstacleType.values());float ox=finite(in.readFloat(),0,Game.W),oy=finite(in.readFloat(),0,Game.H),w=finite(in.readFloat(),1,Game.W),h=finite(in.readFloat(),1,Game.H);require(ox+w<=Game.W&&oy+h<=Game.H,"obstacle bounds");r.obstacles.add(new Game.Obstacle(ox,oy,w,h,kind));}
                require(g.grid.put(Game.key(x,y),r)==null,"duplicate room");g.rooms.add(r);
            }
            require(starts==1&&bosses==1&&treasures==1&&shops==1&&g.rooms.get(0).type==Game.RoomType.START,"room types");
            boolean legacy=secrets==0&&events==0&&elites==0&&traps==0;
            require(legacy||(version>=3&&secrets==1&&events==1&&elites==1&&traps==1),"expanded room types");
            for(Game.Room r:g.rooms){
                if(r.type==Game.RoomType.SECRET||r.type==Game.RoomType.SHOP||r.type==Game.RoomType.TREASURE)require(r.cleared&&r.offers!=null,"reward room");
                if(r.type==Game.RoomType.EVENT)require(r.cleared&&r.offers==null,"event room");
            }
            for(int i=0;i<n;i++)for(int d=0;d<4;d++)if(exits[i][d]>=0){int j=exits[i][d];Game.Room r=g.rooms.get(i),e=g.rooms.get(j);require(exits[j][(d+2)%4]==i&&e.x==r.x+Game.DX[d]&&e.y==r.y+Game.DY[d],"nonreciprocal exit");r.exits[d]=e;}
            int edges=0;for(Game.Room r:g.rooms){int degree=0;for(Game.Room e:r.exits)if(e!=null)degree++;edges+=degree;if(r.type==Game.RoomType.SECRET)require(degree==1,"secret entrance");}
            require(legacy||edges/2>=n,"alternative route");
            Set<Game.Room> visited=Collections.newSetFromMap(new IdentityHashMap<>());ArrayDeque<Game.Room> q=new ArrayDeque<>();q.add(g.rooms.get(0));visited.add(g.rooms.get(0));while(!q.isEmpty())for(Game.Room e:q.remove().exits)if(e!=null&&visited.add(e))q.add(e);require(visited.size()==n,"disconnected map");
            g.current=g.rooms.get(at);require(g.current.cleared&&g.current.seen&&(g.current.type!=Game.RoomType.BOSS||g.current.taken),"unsafe room");require(!g.blocked(g.x,g.y,Game.R),"blocked position");
            g.hp=hp;g.rebuildStats(null);require(hp>=1&&hp<=g.maxHp,"hp");g.hp=hp;
            g.eclipseBuff=g.hasRelic(Game.Relic.ECLIPSE_EYE)?Math.min(eclipse,g.hasSynergy(Game.Synergy.STAR_CRIT)?4.5f:3):0;g.mode=Game.Mode.PLAY;g.roomLock=.5f;g.fireCd=.15f;
            require(in.available()==0,"trailing bytes");return g;
        }catch(IllegalArgumentException|IndexOutOfBoundsException e){throw new IOException("Invalid checkpoint",e);}
    }
    private static int nonneg(int n)throws IOException{require(n>=0,"negative number");return n;}
    private static float finite(float f,float lo,float hi)throws IOException{require(Float.isFinite(f)&&f>=lo&&f<=hi,"invalid number");return f;}
    private static <T> T readEnum(DataInputStream in,T[] list)throws IOException{int i=in.readUnsignedByte();require(i<list.length,"invalid enum");return list[i];}
    private static void require(boolean valid,String message)throws IOException{if(!valid)throw new IOException(message);}
}
