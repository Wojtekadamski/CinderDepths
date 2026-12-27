package pl.cinderdepths.game;

import java.util.*;

/** Deterministic room generation and fixed-step combat, independent of Android. */
public final class Game {
    public static final float W=680,H=420,R=13;
    public static final int FLOORS=5;
    public static final int FIRST_BOSS=6;
    public static boolean isBoss(int type){return type>=FIRST_BOSS;}
    public static int roomCount(int floor){return 7+2*Math.min(3,floor)+Math.min(2,Math.max(0,floor-3));}
    public static final int[] DX={0,1,0,-1},DY={-1,0,1,0};
    public enum Hero {
        SCOUT("Zwiadowca",5,15,230,4.0f,0,.18f,"Krok cienia","Szybszy ruch i unik; 18% krytyków."),
        WARRIOR("Wojownik",8,22,165,2.7f,.18f,.06f,"Żelazna skóra","18% szansy na zablokowanie trafienia."),
        BERSERKER("Berserker",6,27,178,2.8f,0,.09f,"Szał","Przy 50% HP: +50% obrażeń i +30% tempa ataku."),
        MAGE("Mag",4,19,177,3.8f,0,.1f,"Arkanum","Pociski przebijają dwóch przeciwników."),
        PALADIN("Paladyn",9,18,151,2.5f,.12f,.04f,"Święta osłona","Pierwszy cios pochłania tarcza; odnawia się co 12 s."),
        BARD("Bard",6,17,192,3.6f,.05f,.1f,"Echo zwycięstwa","Zabójstwo: +25% tempa ataku przez 5 sekund.");
        public final String name,passive,description;
        public final int hp;
        public final float damage,speed,rate,guard,crit;
        Hero(String n,int h,float d,float s,float r,float g,float c,String p,String t){name=n;hp=h;damage=d;speed=s;rate=r;guard=g;crit=c;passive=p;description=t;}
    }
    public enum Relic {
        EMBER("Serce żaru","+7 obrażeń pocisku",0),
        FROST("Kryształ lodu","+0,85 ataku/s; pociski spowalniają",1),
        SEED("Wieczne ziarno","+2 maks. HP i leczenie 2 HP",2),
        WING("Pióro nocy","+32 szybkości ruchu",1),
        GEM("Oko komety","+14 pkt proc. szansy krytyka",0),
        ARMOR("Obsydianowa pieczęć","+12 pkt proc. szansy bloku",2),
        SPLIT("Rozszczepienie","Dodatkowe pociski pod kątem",0),
        LANCE("Srebrny grot","+1 przebicie przeciwnika",1),
        BOOTS("Ślad błyskawicy","-25% czasu odnowienia uniku",1),
        LEECH("Korzeń popiołu","Co 9 zabójstw odzyskaj 1 HP",2),
        AURA("Runiczny krąg","+4 obrażeń i +0,45 ataku/s",2),
        HEART("Ciepły kamień","+1 maks. HP i pełne leczenie",0),
        BLADE("Miecz popiołu","Zwarcie: szerokie cięcie, +65% DMG, wolniejsze tempo",3),
        SPEAR("Włócznia widmowa","Szybkie pociski, +2 przebicia; nieco wolniejsze tempo",4),
        BLAST("Ładunek żaru","Wybuch obszarowy przy trafieniu; wolniejszy ostrzał",5),
        GOLEM_CORE("Rdzeń Golema","Unik wywołuje falę obrażeń w promieniu 72",6),
        SENTINEL_PRISM("Pryzmat Strażnika","Co 4. atak: dodatkowy kryształ z 2 przebiciami",7),
        ECLIPSE_EYE("Oko Zaćmienia","Trafienie krytyczne: +25% tempa na 3 s",8),
        QUEEN_HEART("Serce Roju","Trafienia zatruwają wrogów na 2,5 s",9),
        ORACLE_STAR("Gwiazda Wyroczni","Co 5. atak: trzy runiczne promienie",10),
        ASH_ECHO("Echo popiołu","+2 obrażenia i +5 pkt proc. krytyka",0),
        MAP_SEAL("Pieczęć kartografa","+20 szybkości; -15% czasu uniku",1),
        BLOOD_AMBER("Krwawy bursztyn","+1 maks. HP i +0,35 ataku/s",2),
        EMBER_CROWN("Korona iskry","+5 obrażeń i +6 pkt proc. bloku",0);
        public final String name,description;public final int art;
        Relic(String n,String d,int a){name=n;description=d;art=a;}
        public boolean isWeapon(){return this==BLADE||this==SPEAR||this==BLAST;}
        public boolean isBossExclusive(){return ordinal()>=GOLEM_CORE.ordinal()&&ordinal()<=ORACLE_STAR.ordinal();}
    }
    /** A class-specific active ability, unlocked from the start of every run. */
    public enum Ability {
        SHADOW("Przeskok cienia","Przeskok 100 jednostek; 0,7 s osłony.", "Cień",8f),
        BASH("Cios tarczą","Szeroka fala 2,2 × DMG; spowolnienie.", "Strażnik",10f),
        FURY("Krwawy szał","+35% obrażeń, +20% tempa na 4 s.", "Rębajło",12f),
        ARCANE("Promień many","Przeszywający promień 2,6 × DMG; mur zatrzymuje.", "Arkanista",9f),
        SANCTUARY("Sanktuarium","Fala 1,4 × DMG; osłona na 1,5 s.", "Templariusz",13f),
        HYMN("Hymn burzy","+45% tempa na 4 s; spowalnia pobliskich wrogów.", "Wirtuoz",11f);
        public final String title,description,specialization;
        public final float cooldown;
        Ability(String t,String d,String sp,float cd){title=t;description=d;specialization=sp;cooldown=cd;}
    }
    public enum Specialization { NONE, POWER, TEMPO }
    /** Pairs are inventory-derived, never separately persisted or stacked. */
    public enum Synergy {
        ICE_BLAST(Relic.FROST,Relic.BLAST,"Lodowa eksplozja","Promień 72; spowolnienie obszarowe"),
        PHASE_SPEAR(Relic.LANCE,Relic.SPEAR,"Widmowe ostrze","+1 przebicie włóczni"),
        SHOCK_STEP(Relic.BOOTS,Relic.GOLEM_CORE,"Piorunujący unik","Fala uniku: promień 95, +25% DMG"),
        STAR_CRIT(Relic.GEM,Relic.ECLIPSE_EYE,"Gwiezdne zaćmienie","Premia krytyka trwa 4,5 s");
        public final Relic first,second;public final String title,description;
        Synergy(Relic a,Relic b,String t,String d){first=a;second=b;title=t;description=d;}
    }
    public enum Ending { NONE, SEAL, RELEASE }
    public enum RunMode { CLASSIC("Klasyk"), ENDLESS("Bez końca"), DAILY("Wyzwanie dnia");public final String title;RunMode(String t){title=t;} }
    public enum Weapon { EMBER("POCISK"),BLADE("MIECZ"),SPEAR("WŁÓCZNIA"),BLAST("WYBUCH");public final String title;Weapon(String title){this.title=title;} }
    public enum Difficulty {
        NORMAL("Normalny",1f,1f,1f,1f,1f), HARD("Trudny",1.3f,1.42f,1.14f,.80f,1.18f), NIGHTMARE("Koszmar",1.65f,1.8f,1.26f,.64f,1.38f);
        public final String title;public final float hp,boss,speed,period,xp;
        Difficulty(String title,float hp,float boss,float speed,float period,float xp){this.title=title;this.hp=hp;this.boss=boss;this.speed=speed;this.period=period;this.xp=xp;}
    }
    public enum Stat {
        HEALTH("Żywotność","+1 maks. HP i leczenie 1 HP"),
        DAMAGE("Siła","+3 obrażenia"),
        SPEED("Zwinność","+12 szybkości ruchu"),
        RATE("Tempo","+0,25 ataku/s"),
        GUARD("Obrona","+4 pkt proc. bloku (maks. 60%)"),
        CRIT("Precyzja","+5 pkt proc. krytyka (maks. 85%)");
        public final String title,description;
        Stat(String t,String d){title=t;description=d;}
    }
    public static final class Skill {
        public final String title,description;
        Skill(String t,String d){title=t;description=d;}
    }
    static final Skill[] COMMON={
        new Skill("Żywa iskra","+1 maks. HP i leczenie 1 HP"),
        new Skill("Pancerz duszy","+8 pkt proc. szansy bloku"),
        new Skill("Odnowa","Co 4 oczyszczone pokoje +1 HP"),
        new Skill("Ostry żar","+4 obrażenia"),
        new Skill("Niezawodny cios","+8 pkt proc. szansy krytyka"),
        new Skill("Szybkie dłonie","+0,6 ataku/s")
    };
    public static final int SKILL_COUNT=15;
    private static final String[][] CLASS_BRANCHES={
        {"CIEŃ","ŁOWCA","ZASADZKA"},
        {"ŻELAZNA SKÓRA","AWANGARDA","TWIERDZA"},
        {"SZAŁ","FURIA","KRWAWY PAKT"},
        {"ARKANUM","RUNY","MROŹNY MISTRZ"},
        {"OSŁONA","SANKTUARIUM","PRZYSIĘGA"},
        {"ECHO","WIRTUOZ","HARMONIA"}
    };
    static final Skill[][] CLASS_SKILLS={
        {new Skill("Lekki krok","+24 szybkości ruchu"),new Skill("Cień bez zwłoki","Unik odnawia się o 25% szybciej"),new Skill("Sokole oko","+16 pkt proc. krytyka"),
         new Skill("Daleki strzał","+18% obrażeń pocisku z dystansu ponad 160"),new Skill("Czujne oko","+10 pkt proc. krytyka"),new Skill("Przebicie cienia","+1 przebicie pocisku"),
         new Skill("Bezgłośny krok","Przeskok cienia: -15% czasu odnowienia"),new Skill("Kontratak","Po uniku +20% obrażeń na 2 s"),new Skill("Mistrz cienia","Przeskok: +25% zasięgu i osłony")},
        {new Skill("Hart stali","+10 pkt proc. bloku"),new Skill("Niezłomność","+2 maks. HP i leczenie 2 HP"),new Skill("Mistrz broni","+7 obrażeń i +5 pkt proc. bloku"),
         new Skill("Szeroka tarcza","Cios tarczą: promień 115 zamiast 92"),new Skill("Uderzenie mistrza","Cios tarczą: +25% obrażeń"),new Skill("Gotowość","Cios tarczą: -15% czasu odnowienia"),
         new Skill("Warownia","+2 maks. HP i leczenie 2 HP"),new Skill("Riposta","Blok: fala 50% DMG, promień 72"),new Skill("Stalowy rytm","Blok skraca odnowienie mocy o 1,5 s")},
        {new Skill("Budzący się szał","Szał aktywny już przy 65% HP"),new Skill("Wściekłość","Szał: +85% DMG, +45% tempa"),new Skill("Żądza krwi","W szale co 5 zabójstw +1 HP"),
         new Skill("Rozpalony szał","Krwawy szał: +1,5 s czasu działania"),new Skill("Czerwony pośpiech","Krwawy szał: +30% tempa zamiast 20%"),new Skill("Głód bitwy","Krwawy szał: -15% czasu odnowienia"),
         new Skill("Blizny","+1 maks. HP i +6 pkt proc. bloku"),new Skill("Krew budzi ogień","Utrata HP skraca odnowienie mocy o 1,5 s"),new Skill("Nieugaszony","Oczyszczenie pokoju przy ≤50% HP: +1 HP")},
        {new Skill("Przenikanie","+1 przebicie pocisku"),new Skill("Zimne arkanum","Wszystkie pociski spowalniają"),new Skill("Burza many","+6 obrażeń i +0,6 ataku/s"),
         new Skill("Wielka wiązka","Promień many: zasięg 410 zamiast 330"),new Skill("Przeciążenie","Promień many: +25% obrażeń"),new Skill("Szybkie inkantacje","Promień many: -15% czasu odnowienia"),
         new Skill("Lodowy znak","Pociski spowalniają przez 2,3 s"),new Skill("Kruchy lód","+15% obrażeń vs spowolnieni wrogowie"),new Skill("Głęboki mróz","+1 przebicie pocisku")},
        {new Skill("Boska osłona","Tarcza odnawia się co 8,5 s"),new Skill("Zapał","Tarcza wraca po oczyszczeniu pokoju"),new Skill("Łaska","Pochłonięcie ciosu leczy 1 HP"),
         new Skill("Krąg światła","Sanktuarium: promień 135 zamiast 110"),new Skill("Promienny mur","Sanktuarium: +25% czasu osłony"),new Skill("Modlitwa","Sanktuarium: -15% czasu odnowienia"),
         new Skill("Święty oręż","+4 obrażenia podstawowe"),new Skill("Gniew przysięgi","Aktywna tarcza: +18% obrażeń"),new Skill("Pęknięcie światła","Pochłonięcie ciosu: fala 60% DMG, promień 80")},
        {new Skill("Długie echo","Premia po zabójstwie trwa 8 s"),new Skill("Pieśń wojny","Echo: +45% tempa ataku"),new Skill("Hymn życia","Co 5 zabójstw odzyskaj 1 HP"),
         new Skill("Długi refren","Hymn burzy: +1,5 s czasu działania"),new Skill("Pieśń bojowa","Hymn burzy: +55% tempa zamiast 45%"),new Skill("Rytm serca","Hymn burzy: -15% czasu odnowienia"),
         new Skill("Żywy akord","+1 maks. HP i +0,3 ataku/s"),new Skill("Szybkie encore","Zabójstwo skraca odnowienie mocy o 0,4 s"),new Skill("Harmonia","Co 3 oczyszczone pokoje +1 HP")}
    };
    public enum RoomType {
        START,FIGHT,TREASURE,SHOP,BOSS,SECRET,EVENT,ELITE,TRAP;
        public boolean combat(){return this==FIGHT||this==BOSS||this==ELITE||this==TRAP;}
    }
    public enum DungeonEvent {
        ALTAR("Ołtarz popiołu","Oddaj 1 HP (musisz mieć co najmniej 2) i zyskaj 5 monet.","ODDAJ KREW"),
        WELL("Studnia echa","Ofiaruj 3 monety, aby odzyskać 2 HP.","ULECZ"),
        CARTOGRAPHER("Zagubiony kartograf","Daj 2 monety, aby odkryć ukryty pokój na piętrze.","KUP MAPĘ");
        public final String title,description,action;
        DungeonEvent(String t,String d,String a){title=t;description=d;action=a;}
    }
    public enum ObstacleType { WALL,PIT }
    public static final class Obstacle {
        public final float x,y,w,h;public final ObstacleType type;
        Obstacle(float x,float y,float w,float h,ObstacleType type){this.x=x;this.y=y;this.w=w;this.h=h;this.type=type;}
        boolean overlaps(float px,float py,float radius){
            float cx=clamp(px,x,x+w),cy=clamp(py,y,y+h);
            return distance(px,py,cx,cy)<radius;
        }
        // Swept slab collision prevents fast projectiles passing through walls.
        boolean blocksShot(float x0,float y0,float x1,float y1,float r){
            if(type!=ObstacleType.WALL)return false;
            float dx=x1-x0,dy=y1-y0,lo=0,hi=1;
            if(Math.abs(dx)<.00001f){if(x0<x-r||x0>x+w+r)return false;}
            else{float a=(x-r-x0)/dx,b=(x+w+r-x0)/dx;lo=Math.max(lo,Math.min(a,b));hi=Math.min(hi,Math.max(a,b));if(lo>hi)return false;}
            if(Math.abs(dy)<.00001f){if(y0<y-r||y0>y+h+r)return false;}
            else{float a=(y-r-y0)/dy,b=(y+h+r-y0)/dy;lo=Math.max(lo,Math.min(a,b));hi=Math.min(hi,Math.max(a,b));}
            return lo<=hi;
        }
    }
    public enum Mode { MENU,SETTINGS,CLASSES,TUTORIAL,PLAY,RELIC,SHOP,REPLACE,DEVELOP,SKILLS,PAUSE,DEAD,VICTORY,STATS,EVENT,PROFILE,STORY,ENDING }
    public static final class Room {
        public final int x,y,seed; public RoomType type=RoomType.FIGHT;
        public boolean seen,cleared,taken,secretRevealed,shopHealed,shopRerolled; public int distance;
        public final Room[] exits=new Room[4]; public Relic[] offers;public final ArrayList<Obstacle> obstacles=new ArrayList<>();
        Room(int x,int y,int seed){this.x=x;this.y=y;this.seed=seed;}
    }
    public static final class Enemy {
        public final int type;public boolean elite;public float eliteCd,eliteWarning;public float x,y,hp,maxHp,r,cool,slow,phase,flash,windup,turn=1,chargeX,chargeY,chargeTime,poisonTime,poisonDamage;public int stage,attackIndex,pattern,volleyLeft,summons;public float volleyTimer,targetX,targetY;
        Enemy(int type,float x,float y,float hp,float r,float cool){this.type=type;this.x=x;this.y=y;this.hp=this.maxHp=hp;this.r=r;this.cool=cool;}
    }
    public static final class Shot {
        public float x,y,vx,vy,ttl,damage,r;public int pierce;public boolean hostile,crit,slow,explosive,spear;
        public final Set<Enemy> hit=Collections.newSetFromMap(new IdentityHashMap<>());
        Shot(float x,float y,float vx,float vy,float ttl,float damage,float r,int pierce,boolean hostile,boolean crit,boolean slow){this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.ttl=ttl;this.damage=damage;this.r=r;this.pierce=pierce;this.hostile=hostile;this.crit=crit;this.slow=slow;}
    }
    public enum HazardType { POISON,BEAM,SPIKE }
    public static final class Hazard {
        public final HazardType type;public final float x,y,x2,y2,r;
        public float warning,life;
        Hazard(HazardType type,float x,float y,float x2,float y2,float radius,float warning,float life){this.type=type;this.x=x;this.y=y;this.x2=x2;this.y2=y2;r=radius;this.warning=warning;this.life=life;}
        boolean touches(float px,float py,float radius){
            if(type!=HazardType.BEAM)return distance(x,y,px,py)<r+radius;
            float dx=x2-x,dy=y2-y,den=dx*dx+dy*dy;
            float t=den<.0001f?0:clamp(((px-x)*dx+(py-y)*dy)/den,0,1);
            return distance(px,py,x+t*dx,y+t*dy)<r+radius;
        }
    }
    public static final class FriendlyRay {public final float x,y,x2,y2;public float life=.22f;FriendlyRay(float x,float y,float x2,float y2){this.x=x;this.y=y;this.x2=x2;this.y2=y2;}}
    public static final class Spark {
        public float x,y,vx,vy,life,max; public int color;
        Spark(float x,float y,float vx,float vy,float l,int c){this.x=x;this.y=y;this.vx=vx;this.vy=vy;life=max=l;color=c;}
    }
    public final ArrayList<Room> rooms=new ArrayList<>();
    public final ArrayList<Enemy> enemies=new ArrayList<>();
    public final ArrayList<Shot> shots=new ArrayList<>();
    public final ArrayList<Spark> sparks=new ArrayList<>();
    public final ArrayList<Hazard> hazards=new ArrayList<>();public final ArrayList<FriendlyRay> friendlyRays=new ArrayList<>();
    public final EnumMap<Relic,Integer> relics=new EnumMap<>(Relic.class);
    public final ArrayList<Relic> inventory=new ArrayList<>();public static final int CAPACITY=6;
    public Ending ending=Ending.NONE;public RunMode runMode=RunMode.CLASSIC;public Difficulty difficulty=Difficulty.NORMAL;public Relic pendingRelic;public Mode offerMode;public Weapon weapon=Weapon.EMBER;public int forcedReplaceSlot=-1;public float slashTime,slashX,slashY,blastTime,blastX,blastY,blastRadius=52,eclipseBuff;public int attackCount;
    public int level=1,xp,points;public boolean levelPrompt,autoAttack;
    public Specialization specialization=Specialization.NONE;
    public float abilityCd,abilityTime,abilityFlash,trapClock,classBuffTime;public int trapWave;
    public long runId,dailyEpochDay=-1;
    public int runUnlockMask,eliteKills,secretsVisited,runChronicleMask;
    public final int[] killsByType=new int[11];
    public final EnumMap<Stat,Integer> investments=new EnumMap<>(Stat.class);public final boolean[] skillUnlocked=new boolean[SKILL_COUNT];
    public Hero hero=Hero.SCOUT;public Mode mode=Mode.MENU;public Mode priorMode=Mode.PLAY;
    public Room current;public int floor=1,coins,kills,hp,maxHp,score,event,roomsCleared;
    public float x,y,damage,speed,rate,guard,crit,fireCd,dashCd,dashTime,invuln,shieldCd,bardTime,roomLock,elapsed,aimX=1,aimY=0,hitFlash;
    public boolean shield,slow;public int pierce,split,leech;
    public float dashCooldown=3.0f; public String name="Wędrowiec"; public long runSeed;
    ReplayRandom rng=new ReplayRandom(0);
    final HashMap<Long,Room> grid=new HashMap<>();
    static long key(int x,int y){return ((long)x<<32)^(y&0xffffffffL);}
    static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(hi,x));}
    static float len(float x,float y){return (float)Math.sqrt(x*x+y*y);}
    public static float distance(float x,float y,float x2,float y2){return len(x-x2,y-y2);}
    public void start(Hero h,String name,long seed){start(h,name,seed,Difficulty.NORMAL,RunMode.CLASSIC);}
    public void start(Hero h,String name,long seed,Difficulty difficulty){start(h,name,seed,difficulty,RunMode.CLASSIC);}
    public void start(Hero h,String name,long seed,Difficulty difficulty,RunMode runStyle){start(h,name,seed,difficulty,runStyle,0,seed,-1);}
    public void startDaily(DailyChallenge daily,long id){start(daily.hero,"Wędrowiec",daily.seed,daily.difficulty,RunMode.DAILY,0,id,daily.day);}
    public void start(Hero h,String name,long seed,Difficulty difficulty,RunMode runStyle,int unlockMask,long id,long day){
        if(runStyle==RunMode.DAILY){DailyChallenge daily=DailyChallenge.forDay(day);if(seed!=daily.seed||h!=daily.hero||difficulty!=daily.difficulty)throw new IllegalArgumentException("Invalid daily run");unlockMask=0;}
        ending=Ending.NONE;runId=id;dailyEpochDay=runStyle==RunMode.DAILY?day:-1;runUnlockMask=unlockMask&15;
        eliteKills=secretsVisited=runChronicleMask=0;Arrays.fill(killsByType,0);
        specialization=Specialization.NONE;abilityCd=abilityTime=abilityFlash=classBuffTime=0;
        this.runMode=runStyle;
        this.difficulty=difficulty;inventory.clear();pendingRelic=null;offerMode=null;weapon=Weapon.EMBER;forcedReplaceSlot=-1;slashTime=blastTime=eclipseBuff=0;attackCount=0;level=1;xp=points=0;levelPrompt=false;investments.clear();Arrays.fill(skillUnlocked,false);
        this.hero=h;this.name=name==null||name.trim().isEmpty()?"Wędrowiec":name.trim().substring(0,Math.min(18,name.trim().length()));runSeed=seed;rng=new ReplayRandom(seed);
        floor=1;coins=kills=score=roomsCleared=0;elapsed=0;relics.clear();hp=maxHp=h.hp;damage=h.damage;speed=h.speed;rate=h.rate;guard=h.guard;crit=h.crit;
        pierce=h==Hero.MAGE?2:0;split=leech=0;slow=false;dashCooldown=h==Hero.SCOUT?1.8f:3;dashCd=0;shield=h==Hero.PALADIN;shieldCd=0;bardTime=0;invuln=0;event=0;
        generate();enter(rooms.get(0),-1);mode=Mode.PLAY;
    }
    public int biomeIndex(){return Math.floorMod(floor-1,FLOORS);}
    public int cycle(){return 1+(Math.max(1,floor)-1)/FLOORS;}
    public boolean isFinalFloor(){return runMode!=RunMode.ENDLESS&&floor>=FLOORS;}
    float endlessScale(){return runMode==RunMode.ENDLESS&&floor>FLOORS?1f+.10f*(floor-FLOORS):1f;}
    float bossScale(){return runMode==RunMode.ENDLESS&&floor>FLOORS?1f+.075f*(floor-FLOORS):1f;}
    int combatTier(){return Math.min(floor,12);}
    public void generate(){
        if(runMode!=RunMode.DAILY){generateLayout();return;}
        ReplayRandom combat=rng;rng=new ReplayRandom(runSeed^0x9e3779b97f4a7c15L*(long)floor);
        try{generateLayout();}finally{rng=combat;}
    }
    private void generateLayout(){
        rooms.clear();grid.clear();
        Room start=new Room(0,0,rng.nextInt());start.type=RoomType.START;start.cleared=true;rooms.add(start);grid.put(key(0,0),start);
        int target=roomCount(floor),d=rng.nextInt(4),side=(d+(rng.nextBoolean()?1:3))%4;
        Room a=addRoom(start,d),b=addRoom(start,side),corner=addRoom(a,side);
        b.exits[d]=corner;corner.exits[(d+2)%4]=b; // guaranteed alternate route, never through an unrevealed secret.
        while(rooms.size()<target-1){
            Room parent=rooms.get(rng.nextInt(rooms.size()));int dir=rng.nextInt(4);
            if(grid.containsKey(key(parent.x+DX[dir],parent.y+DY[dir])))continue;
            addRoom(parent,dir);
        }
        // Select the furthest non-square room; extra loops are left to the initial square.
        Room boss=Collections.max(rooms.subList(4,rooms.size()),Comparator.comparingInt(r->r.distance));boss.type=RoomType.BOSS;
        ArrayList<Room> pool=new ArrayList<>(rooms);pool.remove(start);pool.remove(boss);Collections.shuffle(pool,rng);
        Room treasure=pool.remove(0);treasure.type=RoomType.TREASURE;treasure.cleared=true;treasure.offers=offer();
        Room shop=pool.remove(0);shop.type=RoomType.SHOP;shop.cleared=true;shop.offers=offer();
        Room event=pool.remove(0);event.type=RoomType.EVENT;event.cleared=true;
        Room elite=pool.remove(0);elite.type=RoomType.ELITE;
        Room traps=pool.remove(0);traps.type=RoomType.TRAP;
        ArrayList<Room> parents=new ArrayList<>(rooms);parents.remove(boss);Collections.shuffle(parents,rng);
        parents.sort(Comparator.comparingInt(r->r.type.combat()?0:r.type==RoomType.START?2:1));
        outer:for(Room parent:parents){
            int offset=rng.nextInt(4);
            for(int i=0;i<4;i++){int dir=(i+offset)%4;if(grid.containsKey(key(parent.x+DX[dir],parent.y+DY[dir])))continue;
                Room secret=addRoom(parent,dir);secret.type=RoomType.SECRET;secret.cleared=true;secret.offers=offer();break outer;}
        }
        // Defensive fallback: finite graph must have an exterior free cell; the boss cannot be the only exterior room.
        if(rooms.size()!=target)throw new IllegalStateException("No secret entrance available");
        for(Room r:rooms)if(r.type.combat())generateObstacles(r);
    }
    private Room addRoom(Room parent,int dir){
        int nx=parent.x+DX[dir],ny=parent.y+DY[dir];
        Room r=new Room(nx,ny,rng.nextInt());r.distance=parent.distance+1;parent.exits[dir]=r;r.exits[(dir+2)%4]=parent;rooms.add(r);grid.put(key(nx,ny),r);return r;
    }
    public boolean visibleExit(Room from,int d){Room to=from.exits[d];return to!=null&&(to.type!=RoomType.SECRET||to.secretRevealed);}
    public int nearbySecret(){
        if(current==null||!current.cleared)return -1;
        for(int d=0;d<4;d++)if(current.exits[d]!=null&&current.exits[d].type==RoomType.SECRET&&!current.exits[d].secretRevealed){
            float dx=d==1?W:d==3?0:W/2,dy=d==0?0:d==2?H:H/2;
            if(distance(x,y,dx,dy)<86)return d;
        }
        return -1;
    }
    public boolean revealSecret(int dir){
        if(mode!=Mode.PLAY||nearbySecret()!=dir||dir<0)return false;Room target=current.exits[dir];target.secretRevealed=true;event=4;return true;
    }
    public DungeonEvent dungeonEvent(){return DungeonEvent.values()[Math.floorMod(current.seed,DungeonEvent.values().length)];}
    public boolean canChooseEvent(){
        if(mode!=Mode.EVENT||current==null||current.type!=RoomType.EVENT||current.taken)return false;
        return switch(dungeonEvent()){
            case ALTAR -> hp>1;
            case WELL -> coins>=3&&hp<maxHp;
            case CARTOGRAPHER -> coins>=2&&rooms.stream().anyMatch(r->r.type==RoomType.SECRET&&!r.secretRevealed);
        };
    }
    public boolean chooseEvent(boolean accept){
        if(mode!=Mode.EVENT||current.type!=RoomType.EVENT||current.taken)return false;
        if(accept){
            if(!canChooseEvent())return false;
            switch(dungeonEvent()){
                case ALTAR:hp--;coins+=5;break;
                case WELL:coins-=3;hp=Math.min(maxHp,hp+2);break;
                case CARTOGRAPHER:coins-=2;for(Room r:rooms)if(r.type==RoomType.SECRET)r.secretRevealed=true;break;
            }
        }
        current.taken=true;mode=Mode.PLAY;event=4;return true;
    }
    public boolean canShopHeal(){return mode==Mode.SHOP&&current!=null&&current.type==RoomType.SHOP&&!current.shopHealed&&coins>=3&&hp<maxHp;}
    public boolean canShopReroll(){return mode==Mode.SHOP&&current!=null&&current.type==RoomType.SHOP&&!current.shopRerolled&&!current.taken&&coins>=4;}
    public boolean shopHeal(){if(!canShopHeal())return false;coins-=3;hp=Math.min(maxHp,hp+2);current.shopHealed=true;event=4;return true;}
    public boolean shopReroll(){
        if(!canShopReroll())return false;
        ReplayRandom combat=rng;if(runMode==RunMode.DAILY)rng=new ReplayRandom(runSeed^((long)current.seed<<32)^0x5245524f4c4cL);
        try{return rerollFromRandom();}finally{if(runMode==RunMode.DAILY)rng=combat;}
    }
    private boolean rerollFromRandom(){
        Relic[] prior=current.offers;Relic[] next=offer();
        // Always replace at least one choice, even in the improbable event of identical sets.
        for(int k=0;k<8&&new HashSet<>(Arrays.asList(prior)).equals(new HashSet<>(Arrays.asList(next)));k++)next=offer();
        if(new HashSet<>(Arrays.asList(prior)).equals(new HashSet<>(Arrays.asList(next)))){for(Relic r:Relic.values())if(!r.isBossExclusive()&&relicAvailable(r)&&!Arrays.asList(prior).contains(r)){next[0]=r;break;}}
        current.offers=next;coins-=4;current.shopRerolled=true;event=4;return true;
    }
    void generateObstacles(Room r){
        Random local=new Random(r.seed^0x51c4a99b);
        // Four independent quadrants leave continuous centre and perimeter corridors.
        ArrayList<Integer> positions=new ArrayList<>(Arrays.asList(0,1,2,3));Collections.shuffle(positions,local);
        int n=r.type==RoomType.BOSS?2:2+local.nextInt(3);
        for(int i=0;i<n;i++){
            int pos=positions.get(i);float cx=(pos%2==0?W*.25f:W*.75f)+(local.nextFloat()-.5f)*34;
            float cy=(pos<2?H*.28f:H*.72f)+(local.nextFloat()-.5f)*22;
            float width=66+local.nextInt(40),height=48+local.nextInt(26);
            ObstacleType kind=i==0?ObstacleType.WALL:i==1?ObstacleType.PIT:local.nextBoolean()?ObstacleType.WALL:ObstacleType.PIT;
            r.obstacles.add(new Obstacle(cx-width/2,cy-height/2,width,height,kind));
        }
    }
    public boolean blocked(float px,float py,float radius){if(current==null)return false;for(Obstacle o:current.obstacles)if(o.overlaps(px,py,radius))return true;return false;}
    boolean wallHit(float x0,float y0,float x1,float y1,float r){for(Obstacle o:current.obstacles)if(o.blocksShot(x0,y0,x1,y1,r))return true;return false;}
    float[] move(float px,float py,float dx,float dy,float radius){
        int steps=Math.max(1,(int)Math.ceil(Math.max(Math.abs(dx),Math.abs(dy))/6f));
        for(int i=0;i<steps;i++){
            float nx=px+dx/steps,ny=py+dy/steps;
            if(!blocked(nx,py,radius))px=nx;
            if(!blocked(px,ny,radius))py=ny;
        }return new float[]{px,py};
    }
    public boolean relicAvailable(Relic r){
        if(r.ordinal()<Relic.ASH_ECHO.ordinal())return true;
        int bit=1<<(r.ordinal()-Relic.ASH_ECHO.ordinal());return runMode!=RunMode.DAILY&&(runUnlockMask&bit)!=0;
    }
    Relic[] offer(){
        ArrayList<Relic> pool=new ArrayList<>(Arrays.asList(Relic.values()));pool.removeIf(r->r.isBossExclusive()||!relicAvailable(r));Collections.shuffle(pool,rng);
        return new Relic[]{pool.get(0),pool.get(1),pool.get(2)};
    }
    Relic[] bossOffer(){
        if(runMode!=RunMode.DAILY)return bossOfferFromRandom();
        ReplayRandom combat=rng;rng=new ReplayRandom(runSeed^((long)current.seed<<32)^0x5b05b05L);
        try{return bossOfferFromRandom();}finally{rng=combat;}
    }
    private Relic[] bossOfferFromRandom(){
        ArrayList<Relic> pool=new ArrayList<>(Arrays.asList(Relic.values()));pool.removeIf(r->r.isWeapon()||r.isBossExclusive()||!relicAvailable(r));Collections.shuffle(pool,rng);
        ArrayList<Relic> weapons=new ArrayList<>(Arrays.asList(Relic.BLADE,Relic.SPEAR,Relic.BLAST));weapons.removeIf(inventory::contains);Collections.shuffle(weapons,rng);
        Relic unique=new Relic[]{Relic.GOLEM_CORE,Relic.SENTINEL_PRISM,Relic.ECLIPSE_EYE,Relic.QUEEN_HEART,Relic.ORACLE_STAR}[biomeIndex()];
        return new Relic[]{unique,pool.get(0),weapons.isEmpty()?Relic.BLADE:weapons.get(0)};
    }
    public void enter(Room room,int from){
        current=room;
        if(!room.seen&&room.type==RoomType.SECRET){secretsVisited++;runChronicleMask|=1<<biomeIndex();event=4;}
        current.seen=true;enemies.clear();shots.clear();sparks.clear();hazards.clear();friendlyRays.clear();roomLock=.4f;fireCd=.18f;trapClock=1.5f;trapWave=0;dashTime=0;hitFlash=0;slashTime=blastTime=abilityTime=abilityFlash=classBuffTime=0;
        x=W/2;y=H/2;
        if(from==0)y=35;else if(from==1)x=W-35;else if(from==2)y=H-35;else if(from==3)x=35;
        if(room.type==RoomType.SECRET)room.secretRevealed=true;
        if(!room.cleared){
            Random local=new Random(room.seed);
            if(room.type==RoomType.BOSS){enemies.add(new Enemy(FIRST_BOSS+biomeIndex(),W/2,H/2,(380+Math.min(floor,10)*180+(floor>=4?100*(Math.min(floor,10)-3):0))*difficulty.boss*bossScale(),37,1.1f));}
            else {
                int count=Math.min(8,3+floor+local.nextInt(2));
                for(int i=0;i<count;i++){
                    float a=local.nextFloat()*(float)(Math.PI*2);float ex=W/2+(float)Math.cos(a)*(130+local.nextFloat()*90);float ey=H/2+(float)Math.sin(a)*(95+local.nextFloat()*60);
                    ex=clamp(ex,50,W-50);ey=clamp(ey,50,H-50);
                    if(distance(x,y,ex,ey)<105){ex=x<W/2?W-70:70;ey=y<H/2?H-70:70;}
                    int type=local.nextInt(Math.min(FIRST_BOSS,2+Math.min(floor,4)));float mh=(new float[]{25,33,39,42,29,20}[type]+combatTier()*6)*difficulty.hp*endlessScale(),er=new float[]{15,17,19,21,16,12}[type];
                    // Search for a spawn away from the door and all solid obstacles.
                    for(int tries=0;tries<50&&(blocked(ex,ey,er+6)||distance(x,y,ex,ey)<105);tries++){
                        ex=35+local.nextFloat()*(W-70);ey=35+local.nextFloat()*(H-70);
                    }
                    if(blocked(ex,ey,er+6)||distance(x,y,ex,ey)<105){ex=x<W/2?W-32:32;ey=H/2;}
                    Enemy enemy=new Enemy(type,ex,ey,mh,er,.7f+local.nextFloat()*1.5f);if(room.type==RoomType.ELITE&&i==0){enemy.elite=true;enemy.hp=enemy.maxHp=mh*1.8f;enemy.eliteCd=1.9f;}enemy.turn=local.nextBoolean()?1:-1;enemies.add(enemy);
                }
            }
        }
        if((room.type==RoomType.TREASURE||room.type==RoomType.SECRET)&&!room.taken)mode=Mode.RELIC;
    }
    public void interact(){
        if(mode!=Mode.PLAY||current==null)return;
        int secret=nearbySecret();if(secret>=0){revealSecret(secret);return;}
        if(current.type==RoomType.SHOP){mode=Mode.SHOP;return;}
        if((current.type==RoomType.TREASURE||current.type==RoomType.SECRET)&&!current.taken){mode=Mode.RELIC;return;}
        if(current.type==RoomType.EVENT&&!current.taken){mode=Mode.EVENT;return;}
        if(current.type==RoomType.BOSS&&current.cleared){
            if(!current.taken&&current.offers!=null){mode=Mode.RELIC;return;}
            if(isFinalFloor()){mode=runMode==RunMode.CLASSIC?Mode.ENDING:Mode.VICTORY;event=4;return;}
            if(floor<Integer.MAX_VALUE)floor++;hp=Math.min(maxHp,hp+2);generate();enter(rooms.get(0),-1);event=4;
        }
    }
    public boolean chooseEnding(Ending choice){
        if(choice==null||choice==Ending.NONE||mode!=Mode.ENDING||runMode!=RunMode.CLASSIC||current==null||current.type!=RoomType.BOSS||!current.cleared||!current.taken||!isFinalFloor())return false;
        ending=choice;mode=Mode.VICTORY;event=5;return true;
    }
    public void chooseRelic(int i){
        if((mode!=Mode.RELIC&&mode!=Mode.SHOP)||current==null||current.taken||current.offers==null||i<0||i>2)return;
        if(mode==Mode.SHOP&&coins<6)return;
        Relic candidate=current.offers[i];if(!relicAvailable(candidate))return;if(candidate.isBossExclusive()&&inventory.contains(candidate))return;forcedReplaceSlot=-1;
        if(candidate.isWeapon())for(int slot=0;slot<inventory.size();slot++)if(inventory.get(slot).isWeapon()){forcedReplaceSlot=slot;break;}
        if(forcedReplaceSlot>=0||inventory.size()>=CAPACITY){pendingRelic=candidate;offerMode=mode;mode=Mode.REPLACE;return;}
        acceptRelic(current.offers[i],mode,-1);
    }
    public void cancelOffer(){
        if(mode==Mode.REPLACE){mode=offerMode;pendingRelic=null;forcedReplaceSlot=-1;return;}
        if(mode==Mode.RELIC||mode==Mode.SHOP){if(current.type==RoomType.BOSS)current.taken=true;resumeAfterReward();}
    }
    public void replaceRelic(int slot){
        if(mode!=Mode.REPLACE||pendingRelic==null||slot<0||slot>=inventory.size()||(forcedReplaceSlot>=0&&slot!=forcedReplaceSlot))return;
        if(offerMode==Mode.SHOP&&coins<6)return;
        acceptRelic(pendingRelic,offerMode,slot);pendingRelic=null;forcedReplaceSlot=-1;
    }
    private void acceptRelic(Relic r,Mode source,int slot){
        if(source==Mode.SHOP)coins-=6;
        if(slot>=0)inventory.set(slot,r);else inventory.add(r);
        rebuildStats(r);current.taken=true;resumeAfterReward();event=4;
    }
    private void resumeAfterReward(){mode=levelPrompt?Mode.DEVELOP:Mode.PLAY;levelPrompt=false;}
    public void apply(Relic r){if(!relicAvailable(r)||inventory.size()>=CAPACITY||r.isWeapon()&&inventory.stream().anyMatch(Relic::isWeapon)||r.isBossExclusive()&&inventory.contains(r))return;inventory.add(r);rebuildStats(r);}
    void rebuildStats(Relic newItem){
        int oldHp=hp;
        relics.clear();maxHp=hero.hp;damage=hero.damage;speed=hero.speed;rate=hero.rate;guard=hero.guard;crit=hero.crit;
        pierce=hero==Hero.MAGE?2:0;split=leech=0;slow=false;weapon=Weapon.EMBER;dashCooldown=hero==Hero.SCOUT?1.8f:3f;
        for(Relic r:inventory){
            relics.merge(r,1,Integer::sum);
            switch(r){
                case EMBER:damage+=7;break;
                case FROST:rate+=.85f;slow=true;break;
                case SEED:maxHp+=2;break;
                case WING:speed+=32;break;
                case GEM:crit=Math.min(.85f,crit+.14f);break;
                case ARMOR:guard=Math.min(.60f,guard+.12f);break;
                case SPLIT:split=Math.min(2,split+1);break;
                case LANCE:pierce=Math.min(6,pierce+1);break;
                case BOOTS:dashCooldown=Math.max(.65f,dashCooldown*.75f);break;
                case LEECH:leech++;break;
                case AURA:damage+=4;rate+=.45f;break;
                case HEART:maxHp++;break;
                case BLADE:weapon=Weapon.BLADE;break;
                case SPEAR:weapon=Weapon.SPEAR;break;
                case BLAST:weapon=Weapon.BLAST;break;
                case GOLEM_CORE:case SENTINEL_PRISM:case ECLIPSE_EYE:case QUEEN_HEART:case ORACLE_STAR:break;
                case ASH_ECHO:damage+=2;crit+=.05f;break;
                case MAP_SEAL:speed+=20;dashCooldown=Math.max(.65f,dashCooldown*.85f);break;
                case BLOOD_AMBER:maxHp++;rate+=.35f;break;
                case EMBER_CROWN:damage+=5;guard+=.06f;break;
            }
        }
        maxHp+=investments.getOrDefault(Stat.HEALTH,0);
        damage+=3*investments.getOrDefault(Stat.DAMAGE,0);
        speed+=12*investments.getOrDefault(Stat.SPEED,0);
        rate+=.25f*investments.getOrDefault(Stat.RATE,0);
        guard+=.04f*investments.getOrDefault(Stat.GUARD,0);
        crit+=.05f*investments.getOrDefault(Stat.CRIT,0);
        if(skillUnlocked[0])maxHp++;
        if(skillUnlocked[1])guard+=.08f;
        if(skillUnlocked[3])damage+=4;
        if(skillUnlocked[4])crit+=.08f;
        if(skillUnlocked[5])rate+=.60f;
        switch(hero){
            case SCOUT:if(skillUnlocked[6])speed+=24;if(skillUnlocked[7])dashCooldown=Math.max(.65f,dashCooldown*.75f);if(skillUnlocked[8])crit+=.16f;if(skillUnlocked[10])crit+=.10f;if(skillUnlocked[11])pierce=Math.min(6,pierce+1);break;
            case WARRIOR:if(skillUnlocked[6])guard+=.10f;if(skillUnlocked[7])maxHp+=2;if(skillUnlocked[8]){damage+=7;guard+=.05f;}if(skillUnlocked[12])maxHp+=2;break;
            case MAGE:if(skillUnlocked[6])pierce=Math.min(6,pierce+1);if(skillUnlocked[7])slow=true;if(skillUnlocked[8]){damage+=6;rate+=.60f;}if(skillUnlocked[12])slow=true;if(skillUnlocked[14])pierce=Math.min(6,pierce+1);break;
            case BERSERKER:if(skillUnlocked[12]){maxHp++;guard+=.06f;}break;
            case PALADIN:if(skillUnlocked[12])damage+=4;break;
            case BARD:if(skillUnlocked[12]){maxHp++;rate+=.30f;}break;
            default:break;
        }
        if(!hasRelic(Relic.ECLIPSE_EYE))eclipseBuff=0;else if(!hasSynergy(Synergy.STAR_CRIT))eclipseBuff=Math.min(eclipseBuff,3f);
        if(weapon==Weapon.SPEAR)pierce=Math.min(9,pierce+2+(hasSynergy(Synergy.PHASE_SPEAR)?1:0));guard=Math.min(.60f,guard);crit=Math.min(.85f,crit);rate=Math.min(12f,rate);
        hp=Math.min(maxHp,oldHp+(newItem==Relic.SEED?2:0));
        if(newItem==Relic.HEART)hp=maxHp;
    }
    public boolean hasRelic(Relic r){return relics.containsKey(r);}
    public boolean hasSynergy(Synergy s){return hasRelic(s.first)&&hasRelic(s.second);}
    public List<Synergy> synergies(){ArrayList<Synergy> result=new ArrayList<>();for(Synergy s:Synergy.values())if(hasSynergy(s))result.add(s);return Collections.unmodifiableList(result);}
    public Ability ability(){return Ability.values()[hero.ordinal()];}
    public float abilityCooldown(){return ability().cooldown*(specialization==Specialization.TEMPO?.75f:1f)*(skillUnlocked[hero==Hero.SCOUT?12:11]?.85f:1);}
    public String classBranchName(int branch){if(branch<0||branch>2)throw new IllegalArgumentException();return CLASS_BRANCHES[hero.ordinal()][branch];}
    public int learnedSkills(){int count=0;for(boolean learned:skillUnlocked)if(learned)count++;return count;}
    public static int requiredSkillLevel(int i){if(i<0||i>=SKILL_COUNT)throw new IllegalArgumentException();return i<9?1:3+2*(i%3);}
    public String skillRequirement(int i){if(skillUnlocked[i])return "ODBLOKOWANA";if(level<requiredSkillLevel(i))return "WYMAGA LVL "+requiredSkillLevel(i);if(i%3!=0&&!skillUnlocked[i-1])return "WYMAGA POPRZEDNIEJ";return points>0?"1 PKT • ODBLOKUJ":"BRAK PUNKTÓW";}
    public String activeDescription(){
        float p=abilityPower();
        return switch(hero){
            case SCOUT -> String.format(Locale.ROOT,"Zryw %.0f; osłona %.1f s",100*p*(skillUnlocked[14]?1.25f:1),.7f*p*(skillUnlocked[14]?1.25f:1));
            case WARRIOR -> String.format(Locale.ROOT,"Fala %.1f× DMG, promień %d",2.2f*p*(skillUnlocked[10]?1.25f:1),skillUnlocked[9]?115:92);
            case BERSERKER -> String.format(Locale.ROOT,"+35%% DMG, +%d%% tempa na %.1f s",skillUnlocked[10]?30:20,(4+(skillUnlocked[9]?1.5f:0))*p);
            case MAGE -> String.format(Locale.ROOT,"Promień %.1f× DMG, zasięg %d",2.6f*p*(skillUnlocked[10]?1.25f:1),skillUnlocked[9]?410:330);
            case PALADIN -> String.format(Locale.ROOT,"Fala %.1f× DMG; osłona %.1f s",1.4f*p,1.5f*p*(skillUnlocked[10]?1.25f:1));
            case BARD -> String.format(Locale.ROOT,"+%d%% tempa na %.1f s; spowolnienie",skillUnlocked[10]?55:45,(4+(skillUnlocked[9]?1.5f:0))*p);
        };
    }
    public boolean chooseSpecialization(Specialization choice){
        if(choice==null||choice==Specialization.NONE||specialization!=Specialization.NONE||level<3||
           (mode!=Mode.SKILLS&&mode!=Mode.DEVELOP))return false;
        specialization=choice;event=4;return true;
    }
    public boolean abilityReady(){return mode==Mode.PLAY&&current!=null&&!current.cleared&&!enemies.isEmpty()&&hp>0&&abilityCd<=0;}
    private float abilityPower(){return specialization==Specialization.POWER?1.25f:1f;}
    /** Consumes no normal attack and cannot be spammed, stacked or used in safe rooms. */
    public boolean castAbility(){
        if(!abilityReady())return false;
        float boost=abilityPower();
        abilityCd=abilityCooldown();abilityFlash=.40f;event=6;
        switch(ability()){
            case SHADOW:
                float shadow=boost*(skillUnlocked[14]?1.25f:1);float[] moved=move(x,y,aimX*100*shadow,aimY*100*shadow,R);
                x=clamp(moved[0],R,W-R);y=clamp(moved[1],R,H-R);
                invuln=Math.max(invuln,.7f*shadow);burst(x,y,0xff72dfcc,18);break;
            case BASH:
                float radius=skillUnlocked[9]?115:92;pulse(x,y,radius,damage*2.2f*boost*(skillUnlocked[10]?1.25f:1));
                slowArea(radius,2.4f*boost);break;
            case FURY:
                abilityTime=(4+(skillUnlocked[9]?1.5f:0))*boost;burst(x,y,0xfff36b64,22);break;
            case ARCANE:
                castArcane(damage*2.6f*boost*(skillUnlocked[10]?1.25f:1));break;
            case SANCTUARY:
                invuln=Math.max(invuln,1.5f*boost*(skillUnlocked[10]?1.25f:1));pulse(x,y,skillUnlocked[9]?135:110,damage*1.4f*boost);break;
            case HYMN:
                abilityTime=(4+(skillUnlocked[9]?1.5f:0))*boost;slowArea(155,2.5f*boost);burst(x,y,0xff99d98b,22);break;
        }
        return true;
    }
    private void slowArea(float radius,float seconds){
        for(Enemy e:enemies)if(e.hp>0&&distance(x,y,e.x,e.y)<radius+e.r&&!wallHit(x,y,e.x,e.y,0))e.slow=Math.max(e.slow,seconds);
    }
    private void castArcane(float amount){
        float xx=x,yy=y;
        for(float travel=6;travel<=(skillUnlocked[9]?410:330);travel+=6){
            float tx=x+aimX*travel,ty=y+aimY*travel;
            if(tx<0||tx>W||ty<0||ty>H||wallHit(xx,yy,tx,ty,3))break;xx=tx;yy=ty;
        }
        friendlyRays.add(new FriendlyRay(x,y,xx,yy));
        Hazard ray=new Hazard(HazardType.BEAM,x,y,xx,yy,9,0,0);
        for(Enemy e:enemies)if(e.hp>0&&ray.touches(e.x,e.y,e.r)&&!wallHit(x,y,e.x,e.y,0)){
            e.hp-=targetDamage(e,amount,false);e.flash=.14f;onPlayerHit(e,false);
        }
    }
    public int xpNeeded(){long n=Math.min(20_000L,Math.max(0L,(long)level-1));return (int)Math.min(500_000_000L,60+35*n+5*n*n);}
    public int xpFor(int type){long base=isBoss(type)?110+30L*floor:new int[]{14,19,24,28,30,18}[Math.max(0,Math.min(type,5))]+2L*floor;return (int)Math.min(5_000_000L,Math.round(base*(double)difficulty.xp));}
    public void gainXp(int amount){
        if(amount<=0||level==Integer.MAX_VALUE)return;long total=(long)xp+amount;
        while(level<Integer.MAX_VALUE&&total>=xpNeeded()){
            total-=xpNeeded();level++;if(points<Integer.MAX_VALUE)points++;levelPrompt=true;
        }xp=(int)Math.min(Integer.MAX_VALUE,total);
    }
    public Skill skill(int i){if(i<0||i>=SKILL_COUNT)throw new IllegalArgumentException();return i<6?COMMON[i]:CLASS_SKILLS[hero.ordinal()][i-6];}
    public boolean canLearn(int i){return i>=0&&i<SKILL_COUNT&&points>0&&level>=requiredSkillLevel(i)&&!skillUnlocked[i]&&(i%3==0||skillUnlocked[i-1]);}
    public boolean canSpend(Stat stat){return points>0&&(stat!=Stat.GUARD||guard<.60f)&&(stat!=Stat.CRIT||crit<.85f)&&(stat!=Stat.RATE||rate<12);}
    public boolean spendStat(Stat stat){
        if(!canSpend(stat))return false;
        int oldMax=maxHp;points--;investments.merge(stat,1,Integer::sum);rebuildStats(null);hp=Math.min(maxHp,hp+maxHp-oldMax);event=4;return true;
    }
    public boolean learn(int i){
        if(!canLearn(i))return false;int oldMax=maxHp;points--;skillUnlocked[i]=true;rebuildStats(null);hp=Math.min(maxHp,hp+maxHp-oldMax);event=4;return true;
    }
    public boolean rageActive(){return hero==Hero.BERSERKER&&hp<=(skillUnlocked[6]?.65f:.50f)*maxHp;}
    public float attackDamage(){return damage*(hero==Hero.SCOUT&&classBuffTime>0?1.20f:hero==Hero.PALADIN&&shield&&skillUnlocked[13]?1.18f:1)*(hero==Hero.BERSERKER&&abilityTime>0?1.35f:1)*(rageActive()?(skillUnlocked[7]?1.85f:1.5f):1)*(weapon==Weapon.BLADE?1.65f:weapon==Weapon.BLAST?.85f:weapon==Weapon.SPEAR?.95f:1);}
    public float attackRate(){return Math.min(12f,rate*(hero==Hero.BERSERKER&&abilityTime>0?(skillUnlocked[10]?1.30f:1.20f):hero==Hero.BARD&&abilityTime>0?(skillUnlocked[10]?1.55f:1.45f):1)*(rageActive()?(skillUnlocked[7]?1.45f:1.3f):1)*(hero==Hero.BARD&&bardTime>0?(skillUnlocked[7]?1.45f:1.25f):1)*(weapon==Weapon.BLADE?.70f:weapon==Weapon.BLAST?.72f:weapon==Weapon.SPEAR?.9f:1)*(eclipseBuff>0?1.25f:1));}
    /** Optional assistance is deliberately disabled in Nightmare, regardless of preference. */
    public boolean autoAttackAvailable(){return autoAttack&&difficulty!=Difficulty.NIGHTMARE&&runMode!=RunMode.DAILY;}
    public Enemy autoTarget(){
        if(!autoAttackAvailable()||current==null)return null;
        Enemy best=null;float nearest=Float.POSITIVE_INFINITY;
        for(Enemy e:enemies)if(e.hp>0){
            float d=distance(x,y,e.x,e.y);
            if(d<nearest&&(weapon!=Weapon.BLADE||d<=78+e.r)&&(weapon!=Weapon.BLAST||d<=448+e.r)&&!wallHit(x,y,e.x,e.y,5)){nearest=d;best=e;}
        }return best;
    }
    public void step(float dt,float mx,float my,float ax,float ay,boolean dash){step(dt,mx,my,ax,ay,dash,false);}
    public void step(float dt,float mx,float my,float ax,float ay,boolean dash,boolean ability){
        if(mode!=Mode.PLAY)return;
        dt=clamp(dt,0,.05f);elapsed+=dt;roomLock=Math.max(0,roomLock-dt);fireCd-=dt;dashCd=Math.max(0,dashCd-dt);dashTime=Math.max(0,dashTime-dt);invuln=Math.max(0,invuln-dt);hitFlash=Math.max(0,hitFlash-dt);bardTime=Math.max(0,bardTime-dt);slashTime=Math.max(0,slashTime-dt);blastTime=Math.max(0,blastTime-dt);eclipseBuff=Math.max(0,eclipseBuff-dt);abilityCd=Math.max(0,abilityCd-dt);abilityTime=Math.max(0,abilityTime-dt);abilityFlash=Math.max(0,abilityFlash-dt);classBuffTime=Math.max(0,classBuffTime-dt);
        for(int i=friendlyRays.size()-1;i>=0;i--){FriendlyRay ray=friendlyRays.get(i);ray.life-=dt;if(ray.life<=0)friendlyRays.remove(i);}
        if(hero==Hero.PALADIN&&!shield){shieldCd=Math.max(0,shieldCd-dt);if(shieldCd<=0)shield=true;}
        float ml=len(mx,my),al=len(ax,ay);
        if(al<=.2f){Enemy target=autoTarget();if(target!=null){ax=target.x-x;ay=target.y-y;al=len(ax,ay);}}
        if(ml>1){mx/=ml;my/=ml;} if(al>.2f){aimX=ax/al;aimY=ay/al;}
        if(ability)castAbility();
        if(dash&&dashCd<=0){dashCd=dashCooldown;dashTime=.19f;invuln=Math.max(invuln,.23f);if(hero==Hero.SCOUT&&skillUnlocked[13])classBuffTime=2f;if(hasRelic(Relic.GOLEM_CORE))pulse(x,y,hasSynergy(Synergy.SHOCK_STEP)?95:72,damage*.85f*(hasSynergy(Synergy.SHOCK_STEP)?1.25f:1));event=3;}
        if(dashTime>0&&ml<.15f){mx=aimX;my=aimY;}
        float v=speed*(dashTime>0?3.5f:1);
        float[] moved=move(x,y,mx*v*dt,my*v*dt,R);x=moved[0];y=moved[1];
        if(current.cleared&&roomLock<=0){
            int d=-1;
            if(y<R&&Math.abs(x-W/2)<45&&my<-.2f)d=0;
            else if(x>W-R&&Math.abs(y-H/2)<45&&mx>.2f)d=1;
            else if(y>H-R&&Math.abs(x-W/2)<45&&my>.2f)d=2;
            else if(x<R&&Math.abs(y-H/2)<45&&mx<-.2f)d=3;
            if(d>=0&&visibleExit(current,d)){enter(current.exits[d],(d+2)%4);return;}
        }
        x=clamp(x,R,W-R);y=clamp(y,R,H-R);
        if(al>.2f&&fireCd<=0){
            fireCd=1/Math.min(12,attackRate());attackCount++;
            if(weapon==Weapon.BLADE)swing(aimX,aimY);else{fire(aimX,aimY,0);for(int i=1;i<=split;i++){fire(aimX,aimY,.16f*i);fire(aimX,aimY,-.16f*i);}}
            if(hasRelic(Relic.SENTINEL_PRISM)&&attackCount%4==0)sentinelEcho(aimX,aimY);
            if(hasRelic(Relic.ORACLE_STAR)&&attackCount%5==0)oracleEcho(aimX,aimY);event=1;
        }
        for(int i=0,original=enemies.size();i<original;i++)enemyStep(enemies.get(i),dt);
        if(current.type==RoomType.TRAP&&!current.cleared)updateTraps(dt);
        updateHazards(dt);
        for(int i=shots.size()-1;i>=0;i--){
            Shot s=shots.get(i);float px=s.x,py=s.y;s.x+=s.vx*dt;s.y+=s.vy*dt;s.ttl-=dt;
            boolean hitWall=wallHit(px,py,s.x,s.y,s.r);
            boolean remove=hitWall||s.ttl<=0||s.x<-10||s.x>W+10||s.y<-10||s.y>H+10;
            if(!remove&&s.hostile&&distance(x,y,s.x,s.y)<R+s.r){hurt();remove=true;}
            if(!remove&&!s.hostile){
                for(Enemy e:enemies)if(e.hp>0&&!s.hit.contains(e)&&distance(e.x,e.y,s.x,s.y)<e.r+s.r){
                    e.hp-=targetDamage(e,s.damage,true);e.flash=.11f;if(s.slow)e.slow=Math.max(e.slow,slowDuration());onPlayerHit(e,s.crit);s.hit.add(e);burst(s.x,s.y,s.crit?0xffffe8a3:0xffff9855,5);
                    if(s.explosive||s.pierce--<=0){remove=true;break;}
                }
            }
            if(remove){if(s.explosive)explode(hitWall?px:s.x,hitWall?py:s.y,s.damage*.62f);shots.remove(i);}
        }
        for(int i=enemies.size()-1;i>=0;i--){
            Enemy e=enemies.get(i);if(e.hp<=0){
                enemies.remove(i);kills++;if(killsByType[e.type]<Integer.MAX_VALUE)killsByType[e.type]++;if(e.elite&&eliteKills<Integer.MAX_VALUE)eliteKills++;gainXp(e.elite?Math.round(xpFor(e.type)*1.65f):xpFor(e.type));score+=isBoss(e.type)?250:e.elite?80:25;if(e.elite)coins+=2;burst(e.x,e.y,0xffdb5964,isBoss(e.type)?35:13);event=2;
                if(hero==Hero.BARD){bardTime=skillUnlocked[6]?8:5;if(skillUnlocked[8]&&kills%5==0)hp=Math.min(maxHp,hp+1);if(skillUnlocked[13])abilityCd=Math.max(0,abilityCd-.4f);}
                if(rageActive()&&skillUnlocked[8]&&kills%5==0)hp=Math.min(maxHp,hp+1);
                if(leech>0&&kills%Math.max(3,10-leech)==0)hp=Math.min(maxHp,hp+1);
            }
        }
        if(enemies.isEmpty()&&!current.cleared){
            current.cleared=true;abilityTime=abilityFlash=0;roomsCleared++;if(hero==Hero.BERSERKER&&skillUnlocked[14]&&hp>0&&hp<=.5f*maxHp)hp=Math.min(maxHp,hp+1);if(hero==Hero.BARD&&skillUnlocked[14]&&roomsCleared%3==0&&hp>0)hp=Math.min(maxHp,hp+1);if(skillUnlocked[2]&&roomsCleared%4==0)hp=Math.min(maxHp,hp+1);if(hero==Hero.PALADIN&&skillUnlocked[7]){shield=true;shieldCd=0;}coins+=current.type==RoomType.BOSS?7:2;score+=50;shots.removeIf(s->s.hostile);hazards.clear();
            if(current.type==RoomType.BOSS||rng.nextFloat()<.24f){hp=Math.min(maxHp,hp+1);}event=4;
            if(current.type==RoomType.BOSS){current.offers=bossOffer();current.taken=false;mode=Mode.RELIC;}
        }
        for(int i=sparks.size()-1;i>=0;i--){Spark s=sparks.get(i);s.life-=dt;s.x+=s.vx*dt;s.y+=s.vy*dt;if(s.life<=0)sparks.remove(i);}
        if(hp<=0){mode=Mode.DEAD;event=5;}
        else if(mode==Mode.PLAY&&levelPrompt){mode=Mode.DEVELOP;levelPrompt=false;event=4;}
    }
    void swing(float dx,float dy){
        slashX=dx;slashY=dy;slashTime=.18f;
        boolean critical=rng.nextFloat()<crit;float d=attackDamage()*(critical?1.8f:1);
        for(Enemy e:enemies){
            float ex=e.x-x,ey=e.y-y,dist=Math.max(.01f,len(ex,ey));
            float arc=.50f-split*.17f;
            if(e.hp>0&&dist<=78+e.r&&(ex*dx+ey*dy)/dist>=arc&&!wallHit(x,y,e.x,e.y,2)){
                e.hp-=targetDamage(e,d,false);e.flash=.12f;if(slow)e.slow=Math.max(e.slow,slowDuration());onPlayerHit(e,critical);burst(e.x,e.y,critical?0xffffeb9c:0xffff9855,8);
            }
        }
        burst(x+dx*45,y+dy*45,0xffffb85f,7);
    }
    float targetDamage(Enemy e,float base,boolean projectile){
        if(hero==Hero.SCOUT&&skillUnlocked[9]&&projectile&&distance(x,y,e.x,e.y)>160)base*=1.18f;
        if(hero==Hero.MAGE&&skillUnlocked[13]&&e.slow>0)base*=1.15f;
        return base;
    }
    float slowDuration(){return hero==Hero.MAGE&&skillUnlocked[12]?2.3f:1.6f;}
    void onPlayerHit(Enemy e,boolean critical){
        if(critical&&hasRelic(Relic.ECLIPSE_EYE))eclipseBuff=hasSynergy(Synergy.STAR_CRIT)?4.5f:3;
        if(hasRelic(Relic.QUEEN_HEART)&&e.hp>0){e.poisonTime=2.5f;e.poisonDamage=Math.max(3,damage*.24f);}
    }
    void pulse(float xx,float yy,float radius,float d){
        blastTime=.25f;blastX=xx;blastY=yy;blastRadius=radius;burst(xx,yy,0xffff7845,20);
        for(Enemy e:enemies)if(e.hp>0&&distance(e.x,e.y,xx,yy)<radius+e.r&&!wallHit(xx,yy,e.x,e.y,0)){
            e.hp-=targetDamage(e,d,false);e.flash=.13f;onPlayerHit(e,false);
        }
    }
    void explode(float xx,float yy,float d){
        boolean ice=hasSynergy(Synergy.ICE_BLAST);
        pulse(xx,yy,ice?72:52,d);
        if(ice)for(Enemy e:enemies)if(e.hp>0&&distance(xx,yy,e.x,e.y)<72+e.r&&!wallHit(xx,yy,e.x,e.y,0))e.slow=Math.max(e.slow,2.5f);
    }
    void sentinelEcho(float dx,float dy){
        if(shots.size()>=220)return;
        Shot shard=new Shot(x+dx*17,y+dy*17,dx*650,dy*650,1.3f,damage*.65f,5,2,false,false,slow);shard.spear=true;shots.add(shard);
    }
    void oracleEcho(float dx,float dy){
        float central=(float)Math.atan2(dy,dx);
        Set<Enemy> hit=Collections.newSetFromMap(new IdentityHashMap<>());
        for(int j=-1;j<=1;j++){
            float a=central+j*.42f,ux=(float)Math.cos(a),uy=(float)Math.sin(a),xx=x,yy=y;
            for(float travel=6;travel<=208;travel+=6){
                float tx=x+ux*travel,ty=y+uy*travel;
                if(tx<0||tx>W||ty<0||ty>H||wallHit(xx,yy,tx,ty,3))break;xx=tx;yy=ty;
            }
            friendlyRays.add(new FriendlyRay(x,y,xx,yy));
            Hazard ray=new Hazard(HazardType.BEAM,x,y,xx,yy,8,0,0);
            for(Enemy e:enemies)if(e.hp>0&&ray.touches(e.x,e.y,e.r)&&hit.add(e)){e.hp-=targetDamage(e,damage*.70f,false);e.flash=.14f;onPlayerHit(e,false);}
        }
    }
    void fire(float dx,float dy,float angle){
        float c=(float)Math.cos(angle),s=(float)Math.sin(angle);float vx=dx*c-dy*s,vy=dx*s+dy*c;
        boolean critical=rng.nextFloat()<crit;
        float d=attackDamage()*(critical?1.8f:1)*(angle==0?1:.75f);
        float speed=weapon==Weapon.SPEAR?720:weapon==Weapon.BLAST?390:460;
        if(shots.size()<220){Shot shot=new Shot(x+vx*17,y+vy*17,vx*speed,vy*speed,weapon==Weapon.BLAST?1.15f:1.8f,d,weapon==Weapon.BLAST?8:5,pierce,false,critical,slow);
            shot.explosive=weapon==Weapon.BLAST;shot.spear=weapon==Weapon.SPEAR;shots.add(shot);}
    }
    void enemyStep(Enemy e,float dt){
        if(e.hp<=0)return;
        if(e.poisonTime>0){float t=Math.min(dt,e.poisonTime);e.poisonTime-=t;e.hp-=e.poisonDamage*t;if(e.hp<=0)return;}
        e.flash=Math.max(0,e.flash-dt);e.slow=Math.max(0,e.slow-dt);e.cool-=dt;e.phase+=dt;
        float dx=x-e.x,dy=y-e.y,d=Math.max(.01f,len(dx,dy)),nx=dx/d,ny=dy/d;
        float scale=(e.slow>0?.60f:1)*difficulty.speed*(e.elite?1.18f:1);float v=0;boolean wasCharging=e.chargeTime>0;
        if(e.type==0)v=94+combatTier()*7;
        if(e.type==1)v=d>180?68:(d<100?-45:0);
        if(e.type==2)v=d>265?36:0;
        if(e.type==3){v=65+combatTier()*5;if(e.chargeTime>0){e.chargeTime-=dt;nx=e.chargeX;ny=e.chargeY;v=330;}else if(e.windup>0){v=0;}}
        if(e.type==4)v=d>285?50:d<150?-60:0;
        if(e.type==5){v=125+combatTier()*5;float angle=(float)Math.sin(e.phase*6)*.60f;float c=(float)Math.cos(angle),ss=(float)Math.sin(angle);float old=nx;nx=nx*c-ny*ss;ny=old*ss+ny*c;}
        if(isBoss(e.type)){
            int stage=e.hp<e.maxHp/3?2:e.hp<e.maxHp*2/3?1:0;
            if(stage>e.stage){e.stage=stage;e.cool=Math.min(e.cool,.35f);burst(e.x,e.y,0xffff9955,20);
                if(e.type==FIRST_BOSS+3)spawnBrood(e,2);
            }
            v=54+combatTier()*7+stage*18;if(e.windup>0)v*=.18f;
            if(e.type==FIRST_BOSS&&e.chargeTime>0){e.chargeTime-=dt;nx=e.chargeX;ny=e.chargeY;v=365+stage*35;}
        }
        float vx=nx*v*scale*dt,vy=ny*v*scale*dt;
        float[] moved=move(e.x,e.y,vx,vy,e.r);
        if(v>0&&distance(moved[0],moved[1],e.x,e.y)<len(vx,vy)*.45f){
            if(e.chargeTime>0)e.chargeTime=0;
            else{float tx=-ny*e.turn*v*scale*dt,ty=nx*e.turn*v*scale*dt;moved=move(e.x,e.y,tx,ty,e.r);
                if(distance(moved[0],moved[1],e.x,e.y)<.2f){e.turn=-e.turn;moved=move(e.x,e.y,-tx,-ty,e.r);}}
        }
        e.x=clamp(moved[0],e.r,W-e.r);e.y=clamp(moved[1],e.r,H-e.r);
        if(e.type==1||e.type==2){
            if(e.cool<0){enemyShot(e,nx,ny,e.type==1?190:155,0);if(e.type==2){enemyShot(e,nx,ny,145,.23f);enemyShot(e,nx,ny,145,-.23f);}e.cool=(e.type==1?1.8f:2.5f)*difficulty.period;}
        }else if(e.type==3){
            if(e.windup>0){e.windup-=dt;if(e.windup<=0){e.chargeTime=.42f;e.cool=2.4f*difficulty.period;}}
            else if(e.chargeTime<=0&&e.cool<0){e.chargeX=nx;e.chargeY=ny;e.windup=.42f;}
        }else if(e.type==4){
            if(e.windup>0){e.windup-=dt;if(e.windup<=0){enemyShot(e,e.chargeX,e.chargeY,340,0);e.cool=2.7f*difficulty.period;}}
            else if(e.cool<0){e.windup=.48f;e.chargeX=nx;e.chargeY=ny;}
        }else if(isBoss(e.type)){
            bossUpdate(e,nx,ny,dt,wasCharging);
        }
        if(e.elite){
            if(e.eliteWarning>0){
                e.eliteWarning=Math.max(0,e.eliteWarning-dt);
                if(e.eliteWarning==0){for(int j=0;j<8;j++)enemyShot(e,1,0,165,j*(float)Math.PI/4);e.eliteCd=3.0f*difficulty.period;}
            }else if((e.eliteCd-=dt)<=0)e.eliteWarning=.65f;
        }
        if(distance(x,y,e.x,e.y)<R+e.r){hurt();float[] push=move(e.x,e.y,-nx*20,-ny*20,e.r);e.x=clamp(push[0],e.r,W-e.r);e.y=clamp(push[1],e.r,H-e.r);}
    }
    void updateTraps(float dt){
        if((trapClock-=dt)>0)return;trapClock=3.0f*difficulty.period;
        // Room seed shifts this predictable sequence; warning before any damage.
        int index=Math.floorMod(current.seed+trapWave++,5);
        float[] xs={W/2,105,W-105,W/2,W/2},ys={H/2,H/2,H/2,72,H-72};
        for(int k=0;k<xs.length;k++){
            int i=(index+k)%xs.length;float xx=xs[i],yy=ys[i];
            if(!blocked(xx,yy,27)){hazards.add(new Hazard(HazardType.SPIKE,xx,yy,xx,yy,35,.90f,.45f));break;}
        }
    }
    void updateHazards(float dt){
        for(int i=hazards.size()-1;i>=0;i--){
            Hazard h=hazards.get(i);
            if(h.warning>0){h.warning-=dt;continue;}
            h.life-=dt;if(h.life<=0){hazards.remove(i);continue;}
            if(h.touches(x,y,R))hurt();
        }
    }
    public String bossAttackName(Enemy e){
        if(!isBoss(e.type))return "";
        return switch(e.type-FIRST_BOSS){
            case 0->e.pattern==0?"FALA UDERZENIOWA":"SZARŻA";
            case 1->e.pattern==0?"SALWA KRYSZTAŁÓW":"SERIA KRYSZTAŁOWA";
            case 2->e.pattern==0?"WIR POPIOŁU":"PULSUJĄCA SPIRALA";
            case 3->e.pattern==0?"TOKSYCZNE POLA":"PRZYWOŁANIE ROJU";
            default->e.pattern==0?"WIĄZKI KRZYŻOWE":e.pattern==1?"WIĄZKI UKOŚNE":"PIERŚCIEŃ WYROCZNI";
        };
    }
    void bossUpdate(Enemy e,float nx,float ny,float dt,boolean wasCharging){
        int boss=e.type-FIRST_BOSS;
        if(boss==0&&wasCharging&&e.chargeTime<=0&&e.stage>0)radial(e,7+2*e.stage,170+20*e.stage,e.phase*.6f,-1,0);
        if(e.volleyLeft>0){
            e.volleyTimer-=dt;
            if(e.volleyTimer<=0){bossVolley(e);e.volleyLeft--;e.volleyTimer=boss==2?.21f:.23f;}
            if(e.volleyLeft>0)return;
        }
        if(e.windup>0){e.windup-=dt;if(e.windup<=0)finishBossAttack(e);return;}
        if(e.chargeTime>0||e.cool>=0)return;
        e.pattern=e.attackIndex++%(boss==4?3:2);e.chargeX=nx;e.chargeY=ny;e.targetX=x;e.targetY=y;
        e.windup=boss==0&&e.pattern==1?.58f:boss==4&&e.pattern<2?.78f:boss==3&&e.pattern==0?.58f:.44f;
        if(boss==4&&e.pattern<2){
            float offset=e.pattern==0?0:(float)Math.PI/4;
            int rays=e.stage==2?8:4;
            for(int j=0;j<rays;j++){float a=offset+(float)(j*2*Math.PI/rays);addBeam(e.x,e.y,a,e.windup,.30f);}
        }else if(boss==3&&e.pattern==0){
            int pools=2+e.stage;
            for(int j=0;j<pools;j++){float a=(float)(j*2*Math.PI/pools+e.phase);float radius=j==0?0:74+e.stage*10;
                float px=clamp(x+(float)Math.cos(a)*radius,36,W-36),py=clamp(y+(float)Math.sin(a)*radius,36,H-36);
                if(!blocked(px,py,12))hazards.add(new Hazard(HazardType.POISON,px,py,px,py,29+e.stage*5,e.windup,2.1f+e.stage*.25f));
            }
        }
    }
    float cyclePeriod(){return runMode==RunMode.ENDLESS?Math.max(.70f,1f-.035f*(cycle()-1)):1f;}
    void finishBossAttack(Enemy e){
        int boss=e.type-FIRST_BOSS,phase=e.stage;
        switch(boss){
            case 0:
                if(e.pattern==0)radial(e,10+phase*3,180+phase*24,e.phase*.4f,-1,0);
                else{e.chargeTime=.54f+phase*.06f;burst(e.x,e.y,0xffffa45c,18);}
                e.cool=(2.05f-phase*.20f)*difficulty.period*cyclePeriod();break;
            case 1:
                if(e.pattern==0){fan(e,e.chargeX,e.chargeY,260+phase*20,3+phase,.17f);}
                else{e.volleyLeft=3+phase;e.volleyTimer=0;}
                e.cool=(1.74f-phase*.18f)*difficulty.period*cyclePeriod();break;
            case 2:
                e.volleyLeft=(e.pattern==0?4:5)+phase;e.volleyTimer=0;e.cool=(1.55f-phase*.14f)*difficulty.period*cyclePeriod();break;
            case 3:
                if(e.pattern==0){fan(e,e.chargeX,e.chargeY,170+phase*16,2+phase,.23f);}
                else{spawnBrood(e,1+phase/2);radial(e,8+phase*2,160+phase*12,e.phase*.55f,1,1);}
                e.cool=(1.92f-phase*.18f)*difficulty.period*cyclePeriod();break;
            default:
                if(e.pattern<2){fan(e,e.chargeX,e.chargeY,240+phase*18,1+phase,.18f);}
                else{radial(e,14+phase*2,210+phase*18,e.phase*.8f,3,2);fan(e,e.chargeX,e.chargeY,270,phase+1,.20f);}
                e.cool=(1.62f-phase*.16f)*difficulty.period*cyclePeriod();break;
        }
    }
    void bossVolley(Enemy e){
        if(e.type==FIRST_BOSS+1){
            float spread=(e.volleyLeft%2==0?.18f:-.18f);float c=(float)Math.cos(spread),s=(float)Math.sin(spread);
            fan(e,e.chargeX*c-e.chargeY*s,e.chargeX*s+e.chargeY*c,280+e.stage*15,1+e.stage,.15f);
        }else if(e.type==FIRST_BOSS+2){
            int n=(e.pattern==0?12:9)+e.stage*3;
            float angle=(float)(e.phase*1.35+e.volleyLeft*.31);
            radial(e,n,170+e.stage*19,angle,(e.volleyLeft*2)%n,e.pattern==0?2:1);
        }
    }
    void fan(Enemy e,float dx,float dy,float speed,int half,float spacing){for(int j=-half;j<=half;j++)enemyShot(e,dx,dy,speed,j*spacing);}
    void radial(Enemy e,int n,float speed,float offset,int gap,int gapSize){
        for(int j=0;j<n;j++){if(gap>=0&&((j-gap+n)%n)<gapSize)continue;float a=offset+(float)(j*2*Math.PI/n);enemyShot(e,(float)Math.cos(a),(float)Math.sin(a),speed,0);}
    }
    void spawnBrood(Enemy queen,int requested){
        for(int i=0;i<requested&&queen.summons<6&&enemies.size()<6;i++){
            boolean placed=false;
            for(int trySlot=0;trySlot<4&&!placed;trySlot++){
                int k=(queen.summons+trySlot)%4;float sx=k<2?42:W-42,sy=k%2==0?H*.28f:H*.72f;
                if(distance(sx,sy,x,y)>100&&!blocked(sx,sy,19)){
                    enemies.add(new Enemy(queen.summons%2==0?0:5,sx,sy,44*difficulty.hp*endlessScale(),15,1.5f));queen.summons++;placed=true;
                }
            }if(!placed)break;
        }
    }
    void addBeam(float xx,float yy,float angle,float warn,float life){
        float dx=(float)Math.cos(angle),dy=(float)Math.sin(angle),endX=xx,endY=yy;
        for(float travel=6;travel<Math.max(W,H)*1.5f;travel+=6){
            float tx=xx+dx*travel,ty=yy+dy*travel;
            if(tx<0||tx>W||ty<0||ty>H||wallHit(endX,endY,tx,ty,4))break;
            endX=tx;endY=ty;
        }
        if(distance(xx,yy,endX,endY)>12)hazards.add(new Hazard(HazardType.BEAM,xx,yy,endX,endY,9,warn,life));
    }
    void enemyShot(Enemy e,float dx,float dy,float speed,float angle){
        if(shots.size()>220)return;float c=(float)Math.cos(angle),s=(float)Math.sin(angle);
        shots.add(new Shot(e.x,e.y,(dx*c-dy*s)*speed*difficulty.speed,(dx*s+dy*c)*speed*difficulty.speed,4,1,isBoss(e.type)?7:6,0,true,false,false));
    }
    public void hurt(){
        if(invuln>0||hp<=0)return;invuln=1.05f;
        if(shield){shield=false;shieldCd=skillUnlocked[6]?8.5f:12;if(hero==Hero.PALADIN&&skillUnlocked[8])hp=Math.min(maxHp,hp+1);if(hero==Hero.PALADIN&&skillUnlocked[14]&&current!=null)pulse(x,y,80,damage*.60f);burst(x,y,0xff82d7e9,12);event=3;return;}
        if(rng.nextFloat()<guard){if(hero==Hero.WARRIOR&&skillUnlocked[13]&&current!=null)pulse(x,y,72,damage*.50f);if(hero==Hero.WARRIOR&&skillUnlocked[14])abilityCd=Math.max(0,abilityCd-1.5f);burst(x,y,0xff82d7e9,9);event=3;return;}
        hp--;if(hero==Hero.BERSERKER&&skillUnlocked[13])abilityCd=Math.max(0,abilityCd-1.5f);hitFlash=.2f;burst(x,y,0xfff5697b,12);event=3;
    }
    void burst(float x,float y,int color,int amount){for(int i=0;i<amount&&sparks.size()<260;i++){float a=rng.nextFloat()*6.283f,v=40+rng.nextFloat()*105;sparks.add(new Spark(x,y,(float)Math.cos(a)*v,(float)Math.sin(a)*v,.2f+rng.nextFloat()*.35f,color));}}
}
