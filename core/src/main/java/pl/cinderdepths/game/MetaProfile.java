package pl.cinderdepths.game;

import java.io.*;
import java.util.*;
import java.util.zip.CRC32;

/** Local lifetime profile. High-water marks prevent replaying a checkpoint from awarding progress twice. */
public final class MetaProfile {
    private static final int MAGIC=0x43445031,VERSION=2,MAX_RUNS=64,MAX_DAYS=32,MAX_BYTES=65536;
    public enum Achievement {
        FIRST_BOSS("Pierwsza pieczęć","Pokonaj pierwszego bossa"),
        KILLS_50("Zmiotka popiołu","Pokonaj 50 wrogów"),
        KILLS_250("Łowca cieni","Pokonaj 250 wrogów"),
        CLASSIC_WIN("Ostatnia Iskra","Ukończ klasyczną wyprawę"),
        ENDLESS_10("Bez dna","Dotrzyj do 10. piętra Bez końca"),
        ALL_BOSSES("Pięć pieczęci","Pokonaj pięciu różnych bossów"),
        ELITES_10("Pogromca elit","Pokonaj 10 elit"),
        SECRETS_5("Czytelnik kamieni","Odwiedź 5 sekretów"),
        DAILY_DONE("Dzień w popiele","Zakończ wyzwanie dzienne"),
        THREE_CLASSES("Mistrz wędrowców","Ukończ klasykę trzema klasami");
        public final String title,description;
        Achievement(String t,String d){title=t;description=d;}
    }
    public long totalKills,totalEliteKills,totalSecrets,totalRuns,classicWins,dailyFinished;
    public int deepestEndless,wonHeroes,chronicleMask,endingMask;
    public final long[] enemyKills=new long[11];
    private final LinkedHashMap<Long,Progress> runs=new LinkedHashMap<>();
    private final TreeMap<Long,Integer> dailyBest=new TreeMap<>();
    private static final class Progress {
        int kills,elite,secrets,finalFlag;
        final int[] enemies=new int[11];
    }
    public boolean achieved(Achievement a){
        return switch(a){
            case FIRST_BOSS -> enemyKills[6]+enemyKills[7]+enemyKills[8]+enemyKills[9]+enemyKills[10]>0;
            case KILLS_50 -> totalKills>=50;
            case KILLS_250 -> totalKills>=250;
            case CLASSIC_WIN -> classicWins>0;
            case ENDLESS_10 -> deepestEndless>=10;
            case ALL_BOSSES -> enemyKills[6]>0&&enemyKills[7]>0&&enemyKills[8]>0&&enemyKills[9]>0&&enemyKills[10]>0;
            case ELITES_10 -> totalEliteKills>=10;
            case SECRETS_5 -> totalSecrets>=5;
            case DAILY_DONE -> dailyFinished>0;
            case THREE_CLASSES -> Integer.bitCount(wonHeroes)>=3;
        };
    }
    public int unlockMask(){
        return (achieved(Achievement.FIRST_BOSS)?1:0)|(achieved(Achievement.SECRETS_5)?2:0)|(achieved(Achievement.KILLS_50)?4:0)|(achieved(Achievement.CLASSIC_WIN)?8:0);
    }
    public int bestDaily(long day){return dailyBest.getOrDefault(day,0);}
    public int achievementCount(){int count=0;for(Achievement a:Achievement.values())if(achieved(a))count++;return count;}
    /** Record cumulative in-run counters; an older checkpoint cannot lower high-water marks. */
    public boolean record(Game g,boolean finish){
        if(g==null||g.current==null)return false;
        Progress p=runs.get(g.runId);boolean changed=false;
        if(p==null){p=new Progress();runs.put(g.runId,p);totalRuns++;changed=true;while(runs.size()>MAX_RUNS)runs.remove(runs.keySet().iterator().next());}
        if(g.kills>p.kills){totalKills+=g.kills-p.kills;p.kills=g.kills;changed=true;}
        if(g.eliteKills>p.elite){totalEliteKills+=g.eliteKills-p.elite;p.elite=g.eliteKills;changed=true;}
        if(g.secretsVisited>p.secrets){totalSecrets+=g.secretsVisited-p.secrets;p.secrets=g.secretsVisited;changed=true;}
        for(int i=0;i<enemyKills.length;i++)if(g.killsByType[i]>p.enemies[i]){enemyKills[i]+=g.killsByType[i]-p.enemies[i];p.enemies[i]=g.killsByType[i];changed=true;}
        int lore=chronicleMask|g.runChronicleMask;if(lore!=chronicleMask){chronicleMask=lore;changed=true;}
        if(g.runMode==Game.RunMode.ENDLESS&&g.floor>deepestEndless){deepestEndless=g.floor;changed=true;}
        if(g.runMode==Game.RunMode.DAILY&&g.score>bestDaily(g.dailyEpochDay)){
            dailyBest.put(g.dailyEpochDay,g.score);while(dailyBest.size()>MAX_DAYS)dailyBest.pollFirstEntry();changed=true;
        }
        if(finish&&p.finalFlag==0&&(g.mode==Game.Mode.VICTORY||g.mode==Game.Mode.DEAD)){
            p.finalFlag=1;changed=true;
            if(g.runMode==Game.RunMode.CLASSIC&&g.mode==Game.Mode.VICTORY){classicWins++;wonHeroes|=1<<g.hero.ordinal();if(g.ending!=Game.Ending.NONE)endingMask|=1<<(g.ending.ordinal()-1);}
            if(g.runMode==Game.RunMode.DAILY)dailyFinished++;
        }
        return changed;
    }
    public byte[] encode() throws IOException{
        ByteArrayOutputStream body=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(body)){
            out.writeInt(MAGIC);out.writeInt(VERSION);out.writeLong(totalKills);out.writeLong(totalEliteKills);out.writeLong(totalSecrets);out.writeLong(totalRuns);out.writeLong(classicWins);out.writeLong(dailyFinished);
            out.writeInt(deepestEndless);out.writeInt(wonHeroes);out.writeInt(chronicleMask);out.writeByte(endingMask);for(long count:enemyKills)out.writeLong(count);
            out.writeInt(runs.size());for(var e:runs.entrySet()){Progress p=e.getValue();out.writeLong(e.getKey());out.writeInt(p.kills);out.writeInt(p.elite);out.writeInt(p.secrets);out.writeByte(p.finalFlag);for(int count:p.enemies)out.writeInt(count);}
            out.writeInt(dailyBest.size());for(var e:dailyBest.entrySet()){out.writeLong(e.getKey());out.writeInt(e.getValue());}
        }
        byte[] raw=body.toByteArray();CRC32 crc=new CRC32();crc.update(raw);body.reset();body.write(raw);new DataOutputStream(body).writeLong(crc.getValue());return body.toByteArray();
    }
    public static MetaProfile decode(byte[] saved)throws IOException{
        if(saved==null||saved.length<100||saved.length>MAX_BYTES)throw new IOException("Invalid profile size");
        int payload=saved.length-8;CRC32 crc=new CRC32();crc.update(saved,0,payload);
        if(new DataInputStream(new ByteArrayInputStream(saved,payload,8)).readLong()!=crc.getValue())throw new IOException("Profile checksum mismatch");
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(saved,0,payload))){
            if(in.readInt()!=MAGIC)throw new IOException("Profile version");int version=in.readInt();if(version<1||version>VERSION)throw new IOException("Profile version");
            MetaProfile m=new MetaProfile();m.totalKills=count(in.readLong());m.totalEliteKills=count(in.readLong());m.totalSecrets=count(in.readLong());m.totalRuns=count(in.readLong());m.classicWins=count(in.readLong());m.dailyFinished=count(in.readLong());
            m.deepestEndless=num(in.readInt());m.wonHeroes=num(in.readInt());m.chronicleMask=num(in.readInt());if(version>=2){m.endingMask=in.readUnsignedByte();if((m.endingMask&~3)!=0)throw new IOException("Ending flags");}
            if((m.wonHeroes&~63)!=0||(m.chronicleMask&~31)!=0||m.classicWins>m.totalRuns||m.dailyFinished>m.totalRuns||m.totalEliteKills>m.totalKills)throw new IOException("Profile flags");
            for(int i=0;i<m.enemyKills.length;i++)m.enemyKills[i]=count(in.readLong());
            int n=num(in.readInt());if(n>MAX_RUNS)throw new IOException("Too many run marks");
            for(int i=0;i<n;i++){long id=in.readLong();Progress p=new Progress();p.kills=num(in.readInt());p.elite=num(in.readInt());p.secrets=num(in.readInt());p.finalFlag=in.readUnsignedByte();if(p.finalFlag>1||p.elite>p.kills)throw new IOException("Bad run mark");for(int k=0;k<11;k++)p.enemies[k]=num(in.readInt());if(m.runs.put(id,p)!=null)throw new IOException("Duplicate run ID");}
            n=num(in.readInt());if(n>MAX_DAYS)throw new IOException("Too many daily records");
            for(int i=0;i<n;i++){long day=in.readLong();int best=num(in.readInt());if(day<0||day>365000||m.dailyBest.put(day,best)!=null)throw new IOException("Bad daily record");}
            if(in.available()!=0)throw new IOException("Trailing profile data");return m;
        }
    }
    private static long count(long x)throws IOException{if(x<0||x>Long.MAX_VALUE/2)throw new IOException("Bad profile counter");return x;}
    private static int num(int x)throws IOException{if(x<0)throw new IOException("Bad profile value");return x;}
}
