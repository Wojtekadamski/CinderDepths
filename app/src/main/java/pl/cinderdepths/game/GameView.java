package pl.cinderdepths.game;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.media.AudioManager;
import android.media.ToneGenerator;
import java.io.*;
import java.util.*;

final class GameView extends View {
    private static final float VW=1000,VH=600,L=160,T=104;
    private static final int[] BIOME_GLOW={0xffa791b5,0xff83c8ff,0xffff9952,0xff8ad889,0xffbd9bff};
    private static final int BG=0xff12101b,PANEL=0xff201c2b,EDGE=0xff504052,INK=0xffe8ddce,MUTED=0xffb9a7b3,GOLD=0xffffbd72,RED=0xfff16c77,TEAL=0xff7ddac5;
    private Game game=new Game();
    private final MainActivity host;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<String,Bitmap> art=new HashMap<>();
    private final String[] actor={"scarab","wraith","spore","charger","sniper","bat","golem","sentinel","eclipse","queen","oracle"};
    private final String[] portraits={"scout","warrior","berserker","mage","paladin","bard"};
    private final String[] relicArt={"ember","frost","seed","blade","spear","blast","golem_core","sentinel_prism","eclipse_eye","queen_heart","oracle_star"};
    private final int[] classColors={0xff72dfcc,0xffdccaaf,0xfff36b64,0xffaa83f7,0xffffcf71,0xff99d98b};
    private float scale=1,ox,oy;private long last=0;
    private int moveId=-1,aimId=-1,selection=0;
    private float mx,my,ax,ay,gmx,gmy,gax,gay;
    private boolean dash,cast,controller,menuAxisLatch,sound=true;
    private final DungeonAudio audio;
    private long soundTime=0;
    private boolean music=true,storyScenes=true,reducedMotion;
    private int musicVolume=2;
    private Bitmap floorTexture;private Game.Room textureRoom;
    private final IdentityHashMap<Game.Enemy,Float> observedHp=new IdentityHashMap<>();
    private final ArrayList<DamageFloat> damageFloats=new ArrayList<>();
    private Game.Room observedRoom;
    private float shake;
    private static final class DamageFloat {final float x,y;final int amount;final boolean player;float life=.72f;DamageFloat(float x,float y,int amount,boolean player){this.x=x;this.y=y;this.amount=amount;this.player=player;}}

    private String heroName="";
    private final MetaProfile profile;
    private int profileTab,lorePage,skillTab=1;
    private boolean profileDirty,finalizedRun;
    private final java.security.SecureRandom runIds=new java.security.SecureRandom();
    private boolean hasCheckpoint;private long checkpointStamp=Long.MIN_VALUE;private int bestClassic,bestEndless;private Game.RunMode chosenRunMode=Game.RunMode.CLASSIC;private boolean autoAttack;private Game.Mode settingsReturn=Game.Mode.MENU;private Game.Difficulty chosenDifficulty=Game.Difficulty.NORMAL;private int tutorialPage;private boolean tutorialFromStart;
    GameView(MainActivity host){
        super(host);this.host=host;setFocusable(true);setFocusableInTouchMode(true);requestFocus();
        profile=host.loadProfile();hasCheckpoint=host.hasCheckpoint();bestClassic=host.getPreferences(Context.MODE_PRIVATE).getInt("bestClassic",host.getPreferences(Context.MODE_PRIVATE).getInt("best",0));
        bestEndless=host.getPreferences(Context.MODE_PRIVATE).getInt("bestEndless",0);
        chosenRunMode=host.getPreferences(Context.MODE_PRIVATE).getBoolean("endless",false)?Game.RunMode.ENDLESS:Game.RunMode.CLASSIC;
        autoAttack=host.getPreferences(Context.MODE_PRIVATE).getBoolean("autoAttack",false);sound=host.getPreferences(Context.MODE_PRIVATE).getBoolean("sound",true);game.autoAttack=autoAttack;
        music=host.getPreferences(Context.MODE_PRIVATE).getBoolean("music",true);
        musicVolume=Math.max(1,Math.min(4,host.getPreferences(Context.MODE_PRIVATE).getInt("musicVolume",2)));
        storyScenes=host.getPreferences(Context.MODE_PRIVATE).getBoolean("storyScenes",true);
        reducedMotion=host.getPreferences(Context.MODE_PRIVATE).getBoolean("reducedMotion",false);
        audio=new DungeonAudio(host);
        String[] sprites={"hero","scarab","wraith","spore","golem","sentinel","eclipse","chest","ember","frost","seed","coin","scout","warrior","berserker","mage","paladin","bard","charger","sniper","bat","queen","oracle","blade","spear","blast","golem_core","sentinel_prism","eclipse_eye","queen_heart","oracle_star"};
        for(String s:sprites)try(InputStream in=host.getAssets().open("sprites/"+s+".png")){art.put(s,BitmapFactory.decodeStream(in));}catch(IOException ignored){}
    }
    void suspend(){audio.suspend();recordMeta(false);flushProfile();checkpoint(true);clearInput();last=0;if(game.mode==Game.Mode.PLAY){game.mode=Game.Mode.PAUSE;selection=0;}invalidate();}
    void dispose(){audio.release();if(floorTexture!=null){floorTexture.recycle();floorTexture=null;}}
    void clearInput(){moveId=aimId=-1;mx=my=ax=ay=gmx=gmy=gax=gay=0;dash=cast=false;}
    void resumeAudio(){audio.resume();}
    void returnedFromDialog(){audio.resume();requestFocus();last=0;invalidate();}
    void nameChanged(String name){heroName=name;returnedFromDialog();}
    private int bestForMode(){return game.runMode==Game.RunMode.DAILY?profile.bestDaily(game.dailyEpochDay):game.runMode==Game.RunMode.ENDLESS?bestEndless:bestClassic;}
    private void recordMeta(boolean finished){if(game.current!=null&&profile.record(game,finished))profileDirty=true;}
    private void flushProfile(){if(!profileDirty)return;try{if(host.storeProfile(profile.encode()))profileDirty=false;}catch(IOException ignored){}}
    private void openProfile(){game.mode=Game.Mode.PROFILE;profileTab=0;lorePage=0;selection=0;clearInput();}
    private void startDaily(){
        DailyChallenge daily=DailyChallenge.today();Runnable start=()->{deleteCheckpoint();game.startDaily(daily,runIds.nextLong());game.autoAttack=false;finalizedRun=false;selection=0;clearInput();recordMeta(false);checkpoint(true);};
        if(hasCheckpoint)host.confirmNewRun(start);else start.run();
    }
    private void saveBest(){if(game.runMode==Game.RunMode.DAILY)return;if(game.score>bestForMode()){if(game.runMode==Game.RunMode.ENDLESS){bestEndless=game.score;host.getPreferences(Context.MODE_PRIVATE).edit().putInt("bestEndless",bestEndless).apply();}else{bestClassic=game.score;host.getPreferences(Context.MODE_PRIVATE).edit().putInt("bestClassic",bestClassic).apply();}}}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){scale=Math.min(w/VW,h/VH);ox=(w-VW*scale)*.5f;oy=(h-VH*scale)*.5f;}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);long now=System.nanoTime();float dt=last==0?0:Math.min(.045f,(now-last)/1_000_000_000f);last=now;
        if(game.mode==Game.Mode.PLAY){
            float mX=moveId>=0?mx:gmx,mY=moveId>=0?my:gmy,aX=aimId>=0?ax:gax,aY=aimId>=0?ay:gay;
            Game.Room lastRoom=game.current;int oldHp=game.hp;
            if(observedRoom!=lastRoom){observedRoom=lastRoom;observedHp.clear();damageFloats.clear();}
            for(Game.Enemy e:game.enemies)observedHp.putIfAbsent(e,e.hp);
            game.step(dt,mX,mY,aX,aY,dash,cast);dash=cast=false;
            updateDamageFeedback(dt,lastRoom,oldHp);
            if(game.event!=0){recordMeta(false);if(game.event!=5)sfx(game.event);game.event=0;}
            if(game.mode==Game.Mode.DEVELOP||game.mode==Game.Mode.RELIC){selection=0;clearInput();}
            if(game.mode==Game.Mode.PLAY&&game.current!=null&&game.current.cleared)checkpoint(false);
        }
        if((game.mode==Game.Mode.DEAD||game.mode==Game.Mode.VICTORY)&&!finalizedRun){
            finalizedRun=true;selection=0;clearInput();sfx(5);recordMeta(true);flushProfile();saveBest();deleteCheckpoint();
        }
        boolean audioPaused=game.mode==Game.Mode.PAUSE||game.mode==Game.Mode.SETTINGS&&settingsReturn==Game.Mode.PAUSE;
        audio.select(musicTrack(),music,musicVolume*.18f,audioPaused);
        c.drawColor(BG);c.save();c.translate(ox,oy);c.scale(scale,scale);
        if(game.mode==Game.Mode.MENU) menu(c);
        else if(game.mode==Game.Mode.SETTINGS) settings(c);
        else if(game.mode==Game.Mode.PROFILE) profileScreen(c);
        else if(game.mode==Game.Mode.STORY) storyScreen(c);
        else if(game.mode==Game.Mode.ENDING) endingScreen(c);
        else if(game.mode==Game.Mode.CLASSES) classes(c);
        else if(game.mode==Game.Mode.TUTORIAL) tutorial(c);
        else{
            arena(c);
            if(game.mode==Game.Mode.RELIC||game.mode==Game.Mode.SHOP) relicScreen(c);
            else if(game.mode==Game.Mode.REPLACE) replaceScreen(c);
            else if(game.mode==Game.Mode.EVENT) dungeonEventScreen(c);
            else if(game.mode==Game.Mode.DEVELOP) development(c);
            else if(game.mode==Game.Mode.SKILLS) skillTree(c);
            else if(game.mode==Game.Mode.PAUSE) pauseScreen(c);
            else if(game.mode==Game.Mode.STATS) statsScreen(c);
            else if(game.mode==Game.Mode.DEAD||game.mode==Game.Mode.VICTORY) endScreen(c);
        }
        c.restore();postInvalidateOnAnimation();
    }
    private int musicTrack(){
        if(game.current==null||game.mode==Game.Mode.MENU||game.mode==Game.Mode.PROFILE||game.mode==Game.Mode.CLASSES||game.mode==Game.Mode.TUTORIAL||game.mode==Game.Mode.SETTINGS&&settingsReturn==Game.Mode.MENU)return 0;
        return game.current.type==Game.RoomType.BOSS&&!game.current.cleared?6+game.biomeIndex():1+game.biomeIndex();
    }
    private void sfx(int event){if(!sound)return;long now=SystemClockCompat.ms();if(event==1&&now-soundTime<65)return;soundTime=now;audio.effect(event,sound);}
    private void updateDamageFeedback(float dt,Game.Room prior,int oldHp){
        shake=Math.max(0,shake-dt);for(int i=damageFloats.size()-1;i>=0;i--)if((damageFloats.get(i).life-=dt)<=0)damageFloats.remove(i);
        if(game.current!=prior){observedRoom=game.current;observedHp.clear();damageFloats.clear();shake=0;return;}
        Iterator<Map.Entry<Game.Enemy,Float>> it=observedHp.entrySet().iterator();
        while(it.hasNext()){Map.Entry<Game.Enemy,Float> entry=it.next();Game.Enemy enemy=entry.getKey();float diff=entry.getValue()-Math.max(0,enemy.hp);
            if(diff>=1||enemy.hp<=0){if(diff>0)addDamage(enemy.x,enemy.y-enemy.r,Math.max(1,Math.round(diff)),false);entry.setValue(Math.max(0,enemy.hp));}
            if(enemy.hp<=0||!game.enemies.contains(enemy)){if(Game.isBoss(enemy.type)&&enemy.hp<=0)shake=.22f;it.remove();}
        }
        if(game.hp<oldHp){addDamage(game.x,game.y-22,oldHp-game.hp,true);shake=.18f;}
    }
    private void addDamage(float x,float y,int amount,boolean player){if(damageFloats.size()>=36)damageFloats.remove(0);damageFloats.add(new DamageFloat(x,y,amount,player));}
    private static class SystemClockCompat{static long ms(){return android.os.SystemClock.uptimeMillis();}}
    private void rect(Canvas c,float x,float y,float w,float h,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRect(x,y,x+w,y+h,p);}
    private void round(Canvas c,float x,float y,float w,float h,float r,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
    private void line(Canvas c,float x,float y,float x2,float y2,int color,float width){p.setColor(color);p.setStrokeWidth(width);p.setStyle(Paint.Style.STROKE);c.drawLine(x,y,x2,y2,p);p.setStyle(Paint.Style.FILL);}
    private void circle(Canvas c,float x,float y,float r,int color){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,r,p);}
    private void ring(Canvas c,float x,float y,float r,int color,float width){p.setColor(color);p.setStrokeWidth(width);p.setStyle(Paint.Style.STROKE);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);}
    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold,boolean center){
        p.setColor(color);p.setTextSize(size);p.setTypeface(bold?Typeface.create("sans-serif-condensed",Typeface.BOLD):Typeface.create("sans-serif",Typeface.NORMAL));p.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);p.setStyle(Paint.Style.FILL);c.drawText(s,x,y,p);
    }
    private void image(Canvas c,String id,float x,float y,float w,float h){Bitmap b=art.get(id);if(b==null)return;p.setColor(Color.WHITE);p.setFilterBitmap(false);c.drawBitmap(b,null,new RectF(x,y,x+w,y+h),p);}
    private void sprite(Canvas c,String id,float x,float y,float size){image(c,id,x-size/2,y-size/2,size,size);}
    private void box(Canvas c,float x,float y,float w,float h,int fill,int outline){round(c,x,y,w,h,9,outline);round(c,x+2,y+2,w-4,h-4,8,fill);}
    private void button(Canvas c,float x,float y,float w,float h,String label,boolean sel){box(c,x,y,w,h,sel?0xff513543:PANEL,sel?GOLD:EDGE);text(c,label,x+w/2,y+h/2+6,19,sel?GOLD:INK,true,true);}
    private void dim(Canvas c){rect(c,0,0,VW,VH,0xdd0c0a13);}
    private void menu(Canvas c){
        for(int i=0;i<20;i++){float x=(i*173+31)%1000,y=(i*67+25)%600;circle(c,x,y,2+(i%3),0x445d3749);}
        image(c,"ember",412,46,176,176);text(c,"CINDER DEPTHS",500,267,59,GOLD,true,true);text(c,"Zejdź w głąb. Płoń. Zacznij od nowa.",500,305,19,MUTED,false,true);
        if(hasCheckpoint){button(c,170,326,310,49,"NOWA WYPRAWA",selection==0);button(c,520,326,310,49,"KONTYNUUJ",selection==1);}
        else button(c,335,326,330,49,"NOWA WYPRAWA",selection==0);
        int shift=hasCheckpoint?1:0;
        button(c,335,383,330,49,"SAMOUCZEK",selection==1+shift);
        button(c,335,440,330,49,"SPRAWDŹ AKTUALIZACJE",selection==2+shift);
        button(c,335,497,330,49,"USTAWIENIA",selection==3+shift);
        button(c,744,26,232,54,"PROFIL I KRONIKA",selection==4+shift);
        text(c,"Rekord klasyk: "+bestClassic+"   •   Bez końca: "+bestEndless+"   •   1.1.0 α",500,558,15,MUTED,false,true);
        text(c,"DOTYK  /  KONTROLER",22,576,13,TEAL,true,false);
    }
    private void profileScreen(Canvas c){
        text(c,"PROFIL WĘDROWCA",24,43,32,GOLD,true,false);
        text(c,"Lokalny profil • "+profile.totalRuns+" wypraw • "+profile.achievementCount()+"/10 osiągnięć",755,43,16,MUTED,false,true);
        String[] tabs={"OSIĄGNIĘCIA","RELIKWIE","BESTIARIUSZ","KRONIKA","WYZWANIE"};
        for(int i=0;i<5;i++)button(c,20+i*192,61,184,47,tabs[i],profileTab==i);
        if(profileTab==0){
            MetaProfile.Achievement[] all=MetaProfile.Achievement.values();
            for(int i=0;i<all.length;i++){MetaProfile.Achievement a=all[i];float x=24+(i%2)*480,y=126+(i/2)*77;boolean unlocked=profile.achieved(a);
                box(c,x,y,464,67,PANEL,unlocked?TEAL:EDGE);text(c,unlocked?"✓":"○",x+22,y+29,20,unlocked?TEAL:MUTED,true,false);text(c,a.title,x+60,y+27,21,unlocked?GOLD:MUTED,true,false);text(c,a.description,x+60,y+49,15,INK,false,false);}
            text(c,"Zabójstwa "+profile.totalKills+"  •  Elity "+profile.totalEliteKills+"  •  Sekrety "+profile.totalSecrets+"  •  Bez końca "+profile.deepestEndless,500,532,16,TEAL,true,true);
        }else if(profileTab==1){
            Game.Relic[] added={Game.Relic.ASH_ECHO,Game.Relic.MAP_SEAL,Game.Relic.BLOOD_AMBER,Game.Relic.EMBER_CROWN};String[] goals={"Pierwszy boss","Odwiedź 5 sekretów","50 zabójstw","Ukończ klasykę"};
            text(c,"Nowe artefakty pojawią się w kolejnej zwykłej wyprawie",500,143,18,TEAL,true,true);
            for(int i=0;i<4;i++){Game.Relic r=added[i];float x=24+i%2*480,y=166+i/2*166;boolean unlocked=(profile.unlockMask()&(1<<i))!=0;
                box(c,x,y,464,148,PANEL,unlocked?TEAL:EDGE);sprite(c,relicArt[r.art],x+60,y+73,80);text(c,r.name,x+115,y+35,23,unlocked?GOLD:MUTED,true,false);wrap(c,r.description,x+115,y+67,327,16,INK,19);text(c,unlocked?"ODBLOKOWANO":"Wymaganie: "+goals[i],x+115,y+115,16,unlocked?TEAL:MUTED,true,false);}
        }else if(profileTab==2){
            for(int i=0;i<Lore.ENEMY_NAMES.length;i++){float x=24+(i%2)*480,y=123+(i/2)*67;boolean known=profile.enemyKills[i]>0;
                box(c,x,y,464,60,PANEL,known?TEAL:EDGE);if(known)sprite(c,actor[i],x+32,y+30,42);else text(c,"?",x+32,y+37,23,MUTED,true,true);
                text(c,known?Lore.ENEMY_NAMES[i]:"Nieznana istota",x+62,y+23,17,known?GOLD:MUTED,true,false);text(c,known?Lore.ENEMY_LORE[i]:"Pokonaj ją, aby odblokować wpis.",x+62,y+43,12,INK,false,false);if(known)text(c,"×"+profile.enemyKills[i],x+435,y+24,14,TEAL,true,true);}
        }else if(profileTab==3){
            text(c,Lore.TITLE,500,162,32,GOLD,true,true);
            if(lorePage==0){wrap(c,Lore.INTRO,93,207,814,21,INK,30);text(c,"Wędrowcy Popiołu",93,327,20,GOLD,true,false);for(int i=0;i<6;i++)text(c,Lore.MOTIVES[i],93,353+i*25,15,MUTED,false,false);}
            else if(lorePage==6){
                text(c,"Epilogi",500,209,26,TEAL,true,true);
                wrap(c,(profile.endingMask&1)!=0?"Pieczęć odnowiona: "+Lore.SEAL_END:"Pieczęć odnowiona: ukończ klasykę, wybierając odnowienie pieczęci.",75,255,850,18,INK,25);
                wrap(c,(profile.endingMask&2)!=0?"Serce uwolnione: "+Lore.RELEASE_END:"Serce uwolnione: ukończ klasykę, wybierając uwolnienie Serca.",75,385,850,18,INK,25);
            }else{boolean known=(profile.chronicleMask&(1<<(lorePage-1)))!=0;text(c,Lore.CHAPTERS[lorePage-1],500,220,24,TEAL,true,true);wrap(c,known?Lore.PAGES[lorePage-1]:"Nieodkryty wpis. Odnajdź tajny pokój w tym biomie.",105,278,790,23,known?INK:MUTED,32);}
            button(c,24,492,180,43,"◀ POPRZEDNI",false);text(c,"Strona "+(lorePage+1)+"/7",500,520,17,MUTED,true,true);button(c,796,492,180,43,"NASTĘPNY ▶",false);
        }else{
            DailyChallenge d=DailyChallenge.today();image(c,portraits[d.hero.ordinal()],160,165,215,215);
            text(c,"WYZWANIE DNIA",640,178,34,GOLD,true,true);text(c,d.label()+"  •  UTC",640,214,21,TEAL,true,true);text(c,d.hero.name+"  •  "+d.difficulty.title+"  •  5 pięter",640,257,22,INK,true,true);
            text(c,"Rekord lokalny: "+profile.bestDaily(d.day)+" pkt",640,303,23,GOLD,true,true);
            text(c,"Wszyscy mają ten sam seed, klasę i trudność.",640,348,17,MUTED,false,true);text(c,"Bez autoataku i relikwii meta; brak tabeli online.",640,376,17,MUTED,false,true);
            button(c,340,432,320,58,"ROZPOCZNIJ [A]",true);
        }
        button(c,340,551,320,42,"WRÓĆ [B]",false);
    }
    private void maybeStory(){
        if(storyScenes&&game.runMode!=Game.RunMode.DAILY&&(game.floor<=Game.FLOORS||game.floor==Game.FLOORS+1)){
            game.mode=Game.Mode.STORY;selection=0;clearInput();
        }
    }
    private void closeStory(){game.mode=Game.Mode.PLAY;clearInput();selection=0;checkpoint(true);}
    private void interactGame(){
        int before=game.floor;clearInput();game.interact();selection=0;
        if(game.floor!=before)maybeStory();
        if(game.mode==Game.Mode.STORY||game.mode==Game.Mode.ENDING)checkpoint(true);
    }
    private void storyScreen(Canvas c){
        for(int i=0;i<32;i++)circle(c,(i*117+29)%1000,(i*73+57)%600,1+i%3,0x44684c4c);
        String title=game.floor>Game.FLOORS?"Pęknięcie rzeczywistości":Lore.CHAPTERS[game.biomeIndex()];
        text(c,Lore.TITLE,500,59,24,TEAL,true,true);text(c,title,500,114,42,GOLD,true,true);
        image(c,actor[Game.FIRST_BOSS+game.biomeIndex()],428,145,144,144);ring(c,500,217,83,0x66ffbd72,2);
        String narration=game.floor==1?Lore.INTRO:game.floor>Game.FLOORS?Lore.ENDLESS_SCENE:Lore.SCENES[game.biomeIndex()];
        wrap(c,narration,138,324,724,24,INK,32);
        if(game.floor==1)wrap(c,Lore.MOTIVES[game.hero.ordinal()],138,447,724,17,TEAL,23);
        button(c,340,505,320,58,"WEJDŹ  [A / B]",true);
    }
    private void endingScreen(Canvas c){
        text(c,"OSTATNIA ISKRA — WYBÓR",500,68,34,GOLD,true,true);
        image(c,"ember",447,100,106,106);ring(c,500,153,68,0x99ffbd72,4);
        wrap(c,Lore.ENDING_INTRO,95,241,810,21,INK,29);
        box(c,36,343,448,163,PANEL,selection==0?GOLD:EDGE);
        text(c,"ODNOWIĆ PIECZĘĆ",260,383,26,TEAL,true,true);wrap(c,"Przywróć świt. Pozostaw Serce w więzieniu.",60,419,400,19,INK,24);text(c,"Wybierz [A]",260,482,16,GOLD,true,true);
        box(c,516,343,448,163,PANEL,selection==1?GOLD:EDGE);
        text(c,"UWOLNIĆ SERCE",740,383,26,RED,true,true);wrap(c,"Oddaj światu ogień. Przyjmij ryzyko nieznanej mocy.",540,419,400,19,INK,24);text(c,"Wybierz [A]",740,482,16,GOLD,true,true);
        button(c,340,530,320,45,"WRÓĆ DO PORTALU [B]",false);
    }
    private void classes(Canvas c){
        text(c,"STWÓRZ POSTAĆ",28,49,32,GOLD,true,false);
        button(c,505,15,265,44,chosenRunMode==Game.RunMode.ENDLESS?"BEZ KOŃCA [LB]":"KLASYK [LB]",chosenRunMode==Game.RunMode.ENDLESS);
        button(c,786,15,186,44,heroName.isEmpty()?"Imię: Wędrowiec":heroName,false);
        for(int i=0;i<6;i++){
            int col=i%3,row=i/3;float x=24+col*325,y=76+row*218;Game.Hero h=Game.Hero.values()[i];
            box(c,x,y,308,204,i==selection?0xff352a3b:PANEL,i==selection?GOLD:EDGE);
            image(c,portraits[i],x+10,y+17,114,114);
            text(c,h.name,x+130,y+30,22,classColors[i],true,false);
            text(c,"HP "+h.hp+"  DMG "+(int)h.damage,x+130,y+58,16,INK,true,false);
            text(c,"SPD "+(int)h.speed+"  ATK/s "+fmt(h.rate),x+130,y+80,14,MUTED,false,false);
            text(c,"BLK "+Math.round(h.guard*100)+"%  CRIT "+Math.round(h.crit*100)+"%",x+130,y+103,14,MUTED,false,false);
            text(c,"MOC: "+Game.Ability.values()[i].title,x+130,y+126,13,TEAL,true,false);
            text(c,h.passive,x+13,y+150,17,GOLD,true,false);
            wrap(c,h.description,x+13,y+171,282,13,MUTED,17);
        }
        button(c,24,526,155,51,"WRÓĆ",false);button(c,196,526,330,51,"TRUDNOŚĆ: "+chosenDifficulty.title+"  [Y]",false);button(c,678,526,294,51,"ROZPOCZNIJ  /  A",true);
        text(c,"EXP ×"+fmt(chosenDifficulty.xp),601,557,13,MUTED,false,true);
    }
    private String fmt(float n){return String.format(Locale.US,"%.1f",n);}
    private void wrap(Canvas c,String s,float x,float y,float width,float size,int color,float lineHeight){
        String[] words=s.split(" ");String row="";
        p.setTextSize(size);p.setTypeface(Typeface.DEFAULT);
        for(String w:words){String next=row.isEmpty()?w:row+" "+w;if(p.measureText(next)>width&&!row.isEmpty()){text(c,row,x,y,size,color,false,false);y+=lineHeight;row=w;}else row=next;}
        if(!row.isEmpty())text(c,row,x,y,size,color,false,false);
    }
    private void drawFloorTexture(Canvas c){
        if(textureRoom!=game.current||floorTexture==null){
            if(floorTexture!=null)floorTexture.recycle();textureRoom=game.current;
            int biome=game.biomeIndex();int[] base={0xff292231,0xff29223d,0xff36262a,0xff213436,0xff292140};
            int[] highlight={0xff473442,0xff55446b,0xff663628,0xff365b4b,0xff4b3466};
            int[] mark={0x556e526d,0x5577c5ee,0x66f07948,0x5574b875,0x558d74cd};
            floorTexture=Bitmap.createBitmap((int)Game.W,(int)Game.H,Bitmap.Config.ARGB_8888);Canvas fc=new Canvas(floorTexture);
            p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,Game.W,Game.H,base[biome],highlight[biome],Shader.TileMode.CLAMP));fc.drawRect(0,0,Game.W,Game.H,p);p.setShader(null);
            Random tile=new Random(game.current.seed);
            for(int gy=0;gy<14;gy++)for(int gx=0;gx<23;gx++){
                float xx=gx*30,yy=gy*30;int v=tile.nextInt(14);
                rect(fc,xx,yy,Math.min(29,Game.W-xx),29,v==0?0x447e687e:v==1?0x550f1018:0x14000000);
                if(v<2)line(fc,xx+5,yy+7,xx+21,yy+13,mark[biome],1);
                if(v==0)switch(biome){
                    case 0:line(fc,xx+7,yy+20,xx+16,yy+8,mark[biome],2);circle(fc,xx+19,yy+20,2,mark[biome]);break;
                    case 1:line(fc,xx+4,yy+22,xx+15,yy+5,mark[biome],2);line(fc,xx+15,yy+5,xx+23,yy+16,mark[biome],2);break;
                    case 2:line(fc,xx+3,yy+20,xx+20,yy+4,mark[biome],2);circle(fc,xx+13,yy+13,2,0xaaff9c49);break;
                    case 3:circle(fc,xx+10,yy+11,4,mark[biome]);circle(fc,xx+22,yy+20,3,mark[biome]);break;
                    case 4:ring(fc,xx+15,yy+15,8,mark[biome],1);line(fc,xx+7,yy+15,xx+23,yy+15,mark[biome],1);break;
                }
            }
        }
        p.setColor(Color.WHITE);p.setFilterBitmap(false);c.drawBitmap(floorTexture,L,T,p);
    }
    private void arena(Canvas c){
        if(game.current==null)return;
        c.save();if(!reducedMotion&&shake>0)c.translate((float)Math.sin(game.elapsed*105)*shake*21,(float)Math.cos(game.elapsed*91)*shake*15);
        round(c,L-12,T-12,Game.W+24,Game.H+24,5,0xff15131e);drawFloorTexture(c);
        if(!reducedMotion)for(int i=0;i<18;i++){
            float xx=L+Math.floorMod(game.current.seed+i*137,660)+10,yy=T+10+((Math.floorMod(game.current.seed+i*57,400)+(game.elapsed*(5+i%4)))%400);
            float pulse=.55f+.45f*(float)Math.sin(game.elapsed*1.6+i);int col=BIOME_GLOW[game.biomeIndex()];
            circle(c,xx+(float)Math.sin(game.elapsed*.7+i)*8,yy,1+i%2,(col&0xffffff)|((int)(65*pulse)<<24));
        }
        // Obstacles are generated in independent quadrants with open corridors.
        for(Game.Obstacle o:game.current.obstacles)drawObstacle(c,L+o.x,T+o.y,o.w,o.h,o.type);
        // stone borders and glowing doorway markers
        rect(c,L-8,T-8,Game.W+16,8,EDGE);rect(c,L-8,T+Game.H,Game.W+16,8,EDGE);
        rect(c,L-8,T,8,Game.H,EDGE);rect(c,L+Game.W,T,8,Game.H,EDGE);
        for(int dir=0;dir<4;dir++)if(game.current.exits[dir]!=null){
            if(!game.visibleExit(game.current,dir)){
                float xx=L+(dir==1?Game.W:dir==3?0:Game.W/2),yy=T+(dir==0?0:dir==2?Game.H:Game.H/2);
                // Small bronze crack: the route is absent from the minimap until discovered.
                line(c,xx-10,yy-9,xx-2,yy-1,0xffa8815e,2);line(c,xx-2,yy-1,xx+7,yy+7,0xffa8815e,2);
                if(game.nearbySecret()==dir){ring(c,xx,yy,19,GOLD,2);text(c,"SEKRET [B]",xx+(dir==1?-50:dir==3?50:0),yy+(dir==2?-21:24),12,GOLD,true,true);}
                continue;
            }
            boolean open=game.current.cleared;int col=open?TEAL:RED;
            if(dir==0||dir==2){float yy=dir==0?T-10:T+Game.H;rect(c,L+Game.W/2-45,yy,90,10,col);for(int j=0;j<5;j++)rect(c,L+Game.W/2-38+j*17,yy+2,9,6,0xff30243b);}
            else{float xx=dir==3?L-10:L+Game.W;rect(c,xx,T+Game.H/2-45,10,90,col);for(int j=0;j<5;j++)rect(c,xx+2,T+Game.H/2-38+j*17,6,9,0xff30243b);}
        }
        for(int i=0;i<4;i++){float xx=L+(i%2==0?24:Game.W-24),yy=T+(i<2?24:Game.H-24);circle(c,xx,yy,15,0x334f343c);circle(c,xx,yy,5,0xffed8459);circle(c,xx,yy,2,GOLD);}
        if(game.current.type==Game.RoomType.SHOP||((game.current.type==Game.RoomType.TREASURE||game.current.type==Game.RoomType.SECRET)&&!game.current.taken)){sprite(c,"chest",L+Game.W/2,T+Game.H/2,80);text(c,game.current.type==Game.RoomType.SHOP?"KUPIEC":game.current.type==Game.RoomType.SECRET?"UKRYTA RELIKWIA":"RELIKWIA",L+Game.W/2,T+Game.H/2+48,13,GOLD,true,true);}
        if(game.current.type==Game.RoomType.EVENT&&!game.current.taken){circle(c,L+Game.W/2,T+Game.H/2,50,0x44698da8);ring(c,L+Game.W/2,T+Game.H/2,38,TEAL,3);text(c,"?",L+Game.W/2,T+Game.H/2+13,45,GOLD,true,true);text(c,game.dungeonEvent().title+" [B]",L+Game.W/2,T+Game.H/2+65,13,TEAL,true,true);}
        if(game.current.type==Game.RoomType.BOSS&&game.current.cleared){circle(c,L+Game.W/2,T+Game.H/2,42,0x335ca88d);ring(c,L+Game.W/2,T+Game.H/2,34+(float)Math.sin(game.elapsed*4)*4,TEAL,3);sprite(c,"frost",L+Game.W/2,T+Game.H/2,52);box(c,L+Game.W/2-106,T+Game.H/2+47,212,37,0xff25363e,TEAL);text(c,game.isFinalFloor()?"ZAKOŃCZ WYPRAWĘ  [B]":"DOTKNIJ, ABY ZEJŚĆ  [B]",L+Game.W/2,T+Game.H/2+72,15,TEAL,true,true);}
        for(Game.Hazard hz:game.hazards){
            boolean warning=hz.warning>0;
            if(hz.type==Game.HazardType.POISON){
                circle(c,L+hz.x,T+hz.y,hz.r,warning?0x2248e6a0:0x663ee88a);
                ring(c,L+hz.x,T+hz.y,hz.r,warning?0xff67ebad:0xff9aff87,warning?2:4);
                if(!warning){circle(c,L+hz.x-7,T+hz.y+4,4,0xff85e87a);circle(c,L+hz.x+9,T+hz.y-8,3,0xffa5f8a0);}
            }else if(hz.type==Game.HazardType.SPIKE){
                circle(c,L+hz.x,T+hz.y,hz.r,warning?0x44ffb364:0x99f16c77);ring(c,L+hz.x,T+hz.y,hz.r,warning?GOLD:RED,3);
                for(int j=-1;j<=1;j++){float xx=L+hz.x+j*14,yy=T+hz.y;line(c,xx-6,yy+9,xx,yy-12,warning?GOLD:INK,3);line(c,xx,yy-12,xx+6,yy+9,warning?GOLD:INK,3);}
            }else{
                line(c,L+hz.x,T+hz.y,L+hz.x2,T+hz.y2,warning?0x9cffb366:0xbbad72ed,warning?3:25);
                if(!warning)line(c,L+hz.x,T+hz.y,L+hz.x2,T+hz.y2,0xffffe8fc,8);
            }
        }
        for(Game.Shot s:game.shots){float xx=L+s.x,yy=T+s.y;
            if(s.spear){float len=Math.max(1,Game.len(s.vx,s.vy));line(c,xx-s.vx/len*12,yy-s.vy/len*12,xx+s.vx/len*9,yy+s.vy/len*9,TEAL,4);}
            circle(c,xx,yy,s.r+3,s.hostile?0x55fa4455:s.explosive?0x66ff5326:0x55ffc46b);
            circle(c,xx,yy,s.r,s.hostile?RED:s.explosive?0xffff8053:s.slow?0xff90d1ff:s.crit?0xfffff2b0:GOLD);
        }
        for(Game.FriendlyRay ray:game.friendlyRays){float a=ray.life/.22f;line(c,L+ray.x,T+ray.y,L+ray.x2,T+ray.y2,((int)(170*a)<<24)|0xba8dff,13);line(c,L+ray.x,T+ray.y,L+ray.x2,T+ray.y2,((int)(255*a)<<24)|0xffe6ff,4);}
        if(game.blastTime>0){float a=game.blastTime/.25f;ring(c,L+game.blastX,T+game.blastY,game.blastRadius*(1-a*.4f),((int)(220*a)<<24)|0xff7046,5);circle(c,L+game.blastX,T+game.blastY,game.blastRadius*.8f*(1-a*.4f),((int)(65*a)<<24)|0xff9951);}
        for(Game.Enemy e:game.enemies){
            float xx=L+e.x,yy=T+e.y,sz=Game.isBoss(e.type)?110:e.type==3?58:e.type==5?38:47;circle(c,xx,yy+e.r*.65f,e.r,0x66000000);
            sprite(c,actor[e.type],xx,yy+(reducedMotion?0:(float)Math.sin(e.phase*6+e.type)*2),sz*(e.flash>0&&!reducedMotion?1.06f:1));if(e.elite){ring(c,xx,yy,e.r+6,GOLD,3);text(c,"ELITA",xx,yy-e.r-21,11,GOLD,true,true);if(e.eliteWarning>0)ring(c,xx,yy,e.r+20,RED,4);}if(e.flash>0)ring(c,xx,yy,e.r,0xffffd6a5,2);if(e.poisonTime>0)ring(c,xx,yy,e.r+3,0xff75e795,2);
            if(!Game.isBoss(e.type)&&e.hp<e.maxHp){rect(c,xx-18,yy-e.r-14,36,4,0xff371d2a);rect(c,xx-18,yy-e.r-14,36*Game.clamp(e.hp/e.maxHp,0,1),4,RED);}
            if((e.type==3||e.type==4)&&e.windup>0){line(c,xx,yy,xx+e.chargeX*(e.type==4?200:115),yy+e.chargeY*(e.type==4?200:115),0xbaffb25c,3);ring(c,xx,yy,e.r+6,GOLD,2);}
            if(Game.isBoss(e.type)){if(e.windup>0){ring(c,xx,yy,e.r+12,0xffffb25c,3);ring(c,xx,yy,e.r+21,0x88ffb25c,2);if(e.type==Game.FIRST_BOSS&&e.pattern==1)line(c,xx,yy,xx+e.chargeX*200,yy+e.chargeY*200,0xccffac60,4);}rect(c,L+130,T+9,420,9,0xff3f2636);rect(c,L+130,T+9,420*Game.clamp(e.hp/e.maxHp,0,1),9,RED);text(c,new String[]{"WĘGLOWY GOLEM","KRYSZTAŁOWY STRAŻNIK","SŁOŃCE POPIOŁU","KRÓLOWA ROJU","WYROCZNIA POPIOŁU"}[e.type-Game.FIRST_BOSS]+"  •  FAZA "+(e.stage+1),L+340,T+34,14,INK,true,true);if(e.windup>0||e.chargeTime>0||e.volleyLeft>0)text(c,game.bossAttackName(e),L+340,T+53,13,GOLD,true,true);}
        }
        float px=L+game.x,py=T+game.y;
        if(game.slashTime>0){float a=game.slashTime/.18f,theta=(float)Math.toDegrees(Math.atan2(game.slashY,game.slashX));float sweep=120+game.split*18;
            p.setColor(((int)(220*a)<<24)|0xffb66b);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(11*a+3);c.drawArc(px-73,py-73,px+73,py+73,theta-sweep/2,sweep,false,p);p.setStyle(Paint.Style.FILL);}
        circle(c,px,py+10,15,0x88000000);ring(c,px,py,16,classColors[game.hero.ordinal()],2);
        if(game.shield)ring(c,px,py,24,0xff8adbec,2);
        if(game.abilityFlash>0||game.abilityTime>0||game.classBuffTime>0)ring(c,px,py,32+(float)Math.sin(game.elapsed*12)*3,classColors[game.hero.ordinal()],4);
        if(reducedMotion||game.invuln<=0||((int)(game.invuln*14))%2==0){sprite(c,portraits[game.hero.ordinal()],px,py-5+(reducedMotion?0:(float)Math.sin(game.elapsed*(game.dashTime>0?24:9))*2),47);circle(c,px+game.aimX*18,py+game.aimY*18,3,GOLD);}
        for(Game.Spark s:game.sparks){int alpha=(int)(255*Game.clamp(s.life/s.max,0,1));circle(c,L+s.x,T+s.y,2.4f,(s.color&0xffffff)|(alpha<<24));}
        for(DamageFloat hit:damageFloats){
            int alpha=(int)(255*Game.clamp(hit.life/.72f,0,1));float yy=T+hit.y-(reducedMotion?0:30*(1-hit.life/.72f));text(c,(hit.player?"−":"")+hit.amount,L+hit.x,yy,hit.player?21:17,((hit.player?RED:GOLD)&0xffffff)|(alpha<<24),true,true);
        }
        if(game.hitFlash>0)rect(c,L,T,Game.W,Game.H,reducedMotion?0x10ff4e69:0x2dff4e69);
        c.restore();hud(c);controls(c);
    }
    private void hud(Canvas c){
        text(c,game.name+"  •  "+game.hero.name,22,28,21,classColors[game.hero.ordinal()],true,false);
        text(c,(game.runMode==Game.RunMode.ENDLESS?"PIĘTRO "+game.floor+" ∞":(game.runMode==Game.RunMode.DAILY?"DZIENNE ":"")+"PIĘTRO "+game.floor+"/"+Game.FLOORS)+"    •    "+game.kills+" pokonanych    •    "+game.score+" pkt  •  "+game.difficulty.title,22,52,13,MUTED,false,false);
        text(c,"HP "+game.hp+"/"+game.maxHp,22,82,17,RED,true,false);
        rect(c,106,65,215,16,0xff402a38);rect(c,106,65,215*(float)Math.max(0,game.hp)/game.maxHp,16,RED);
        sprite(c,"coin",366,74,25);text(c,String.valueOf(game.coins),383,80,17,GOLD,true,false);
        text(c,"DMG "+(int)game.attackDamage()+"   ATK/s "+fmt(game.attackRate())+"   SPD "+(int)game.speed,425,32,14,INK,true,false);
        text(c,"BLK "+Math.round(game.guard*100)+"%   CRIT "+Math.round(game.crit*100)+"%   "+game.inventory.size()+"/6 artefaktów",425,53,14,MUTED,false,false);
        text(c,"LVL "+game.level+"  •  EXP "+game.xp+"/"+game.xpNeeded(),425,76,15,GOLD,true,false);
        rect(c,425,82,220,7,0xff3d3044);rect(c,425,82,220*Game.clamp((float)game.xp/game.xpNeeded(),0,1),7,TEAL);
        if(game.classBuffTime>0)text(c,"KONTRA "+fmt(game.classBuffTime)+"s",657,79,14,TEAL,true,false);
        else if(game.rageActive())text(c,"SZAŁ",662,79,14,RED,true,false);
        else if(game.hero==Game.Hero.BARD&&game.bardTime>0)text(c,"ECHO "+fmt(game.bardTime)+"s",657,79,14,TEAL,true,false);
        else if(game.hero==Game.Hero.PALADIN)text(c,game.shield?"TARCZA ✓":"TARCZA "+fmt(game.shieldCd)+"s",655,79,14,TEAL,true,false);
        if(game.eclipseBuff>0)text(c,"OKO "+fmt(game.eclipseBuff)+"s",655,96,12,GOLD,true,false);
        button(c,824,14,74,41,"STAT",false);button(c,908,14,70,41,"II",false);
        if(game.current!=null)minimap(c,881,104);
        text(c,(game.current.type==Game.RoomType.ELITE?"ELITA • ":game.current.type==Game.RoomType.TRAP?"PUŁAPKI • ":game.current.type==Game.RoomType.SECRET?"SEKRET • ":game.current.type==Game.RoomType.EVENT?"WYDARZENIE • ":"")+(game.current.cleared?"POKÓJ OCZYSZCZONY":"WALKA: "+game.enemies.size())+"  •  "+new String[]{"KRYPTA","KRYSZTAŁY","ŻAR","ROJOWISKO","WYROCZNIA"}[game.biomeIndex()],500,568,15,game.current.cleared?TEAL:RED,true,true);
    }
    private void minimap(Canvas c,float x,float y){
        int minX=0,maxX=0,minY=0,maxY=0;for(Game.Room r:game.rooms){if(r.type==Game.RoomType.SECRET&&!r.secretRevealed)continue;minX=Math.min(minX,r.x);maxX=Math.max(maxX,r.x);minY=Math.min(minY,r.y);maxY=Math.max(maxY,r.y);}
        float unit=Math.min(13,Math.min(105f/(maxX-minX+1),103f/(maxY-minY+1)));
        for(Game.Room r:game.rooms){if(r.type==Game.RoomType.SECRET&&!r.secretRevealed)continue;boolean visible=r.seen||r.secretRevealed;for(Game.Room e:r.exits)if(e!=null&&e.seen)visible=true;if(!visible)continue;
            float xx=x+(r.x-minX)*unit,yy=y+(r.y-minY)*unit;
            for(int d=0;d<4;d++)if(game.visibleExit(r,d)&&(r.seen||r.exits[d].seen||r.exits[d].secretRevealed))line(c,xx+unit/2,yy+unit/2,xx+unit/2+Game.DX[d]*unit,yy+unit/2+Game.DY[d]*unit,0xff6a5462,2);
            rect(c,xx+2,yy+2,unit-4,unit-4,r==game.current?GOLD:r.type==Game.RoomType.SECRET?0xffbc8cf1:r.seen&&r.cleared?TEAL:r.type==Game.RoomType.ELITE?RED:r.type==Game.RoomType.EVENT?0xffa1cffa:0xff756477);
        }
    }
    private void controls(Canvas c){
        text(c,game.weapon.title,80,151,15,GOLD,true,true);
        joystick(c,80,427,moveId>=0?mx:gmx,moveId>=0?my:gmy,"RUCH");
        joystick(c,920,427,aimId>=0?ax:gax,aimId>=0?ay:gay,"ATAK");
        button(c,16,175,128,60,game.points>0?"PUNKTY "+game.points+" [Y]":"ROZWÓJ [Y]",game.points>0);
        button(c,16,253,128,56,game.dashCd>0?"UNIK "+fmt(game.dashCd):"UNIK  [A]",game.dashCd<=0);
        box(c,853,216,132,34,game.abilityReady()?0xff30443c:PANEL,game.abilityReady()?TEAL:EDGE);
        text(c,game.abilityCd>0?"MOC "+fmt(game.abilityCd)+"s":"MOC [RB]",919,239,16,game.abilityReady()?TEAL:MUTED,true,true);
        if(canInteract())button(c,853,253,132,56,game.nearbySecret()>=0?"SEKRET [B]":game.current.type==Game.RoomType.BOSS?(game.isFinalFloor()?"FINAŁ [B]":"ZEJDŹ [B]"):"OTWÓRZ [B]",true);
        text(c,(controller?"KONTROLER":"DWA ANALOGI")+(game.autoAttackAvailable()?"  •  AUTO ATAK":game.runMode==Game.RunMode.DAILY?"  •  WYZWANIE DNIA":autoAttack&&game.difficulty==Game.Difficulty.NIGHTMARE?"  •  AUTO WYŁĄCZONY (KOSZMAR)":""),500,589,12,game.autoAttackAvailable()?TEAL:MUTED,false,true);
    }
    private boolean canInteract(){
        return game.current!=null&&game.current.cleared&&(game.nearbySecret()>=0||game.current.type==Game.RoomType.BOSS||game.current.type==Game.RoomType.SHOP||(!game.current.taken&&(game.current.type==Game.RoomType.TREASURE||game.current.type==Game.RoomType.SECRET||game.current.type==Game.RoomType.EVENT)));
    }
    private void dungeonEventScreen(Canvas c){
        dim(c);Game.DungeonEvent event=game.dungeonEvent();
        box(c,128,95,744,393,PANEL,EDGE);text(c,"LOSOWE WYDARZENIE",500,143,21,TEAL,true,true);
        text(c,event.title,500,209,38,GOLD,true,true);wrap(c,event.description,172,267,650,23,INK,30);
        text(c,"HP "+game.hp+"/"+game.maxHp+" • Monety "+game.coins,500,341,19,MUTED,true,true);
        button(c,170,380,318,64,event.action,selection==0&&game.canChooseEvent());
        button(c,512,380,318,64,"ZOSTAW [B]",selection==1);
        if(!game.canChooseEvent())text(c,"Warunki oferty nie są spełnione",330,467,14,RED,true,true);
    }
    private void joystick(Canvas c,float x,float y,float dx,float dy,String title){
        circle(c,x,y,64,0xff211d2b);ring(c,x,y,64,EDGE,2);ring(c,x,y,39,0xff3a3243,1);circle(c,x+dx*41,y+dy*41,23,0xff544459);ring(c,x+dx*41,y+dy*41,23,0xff9a798e,2);text(c,title,x,y+92,17,MUTED,true,true);
    }
    private void relicScreen(Canvas c){
        dim(c);boolean shop=game.mode==Game.Mode.SHOP;
        text(c,shop?"KUPIEC POPIOŁU":game.current.type==Game.RoomType.BOSS?"NAGRODA BOSSA":game.current.type==Game.RoomType.SECRET?"UKRYTY SKARB":"WYBIERZ ARTEFAKT",500,103,39,GOLD,true,true);
        text(c,shop?"Każdy kosztuje 6 monet  •  Masz "+game.coins+"  •  Sloty "+game.inventory.size()+"/6":"Wybierz jeden artefakt  •  Sloty "+game.inventory.size()+"/6",500,140,17,MUTED,false,true);if(game.current.type==Game.RoomType.SECRET)text(c,"Wpis kroniki odkryty — znajdziesz go w Profilu",500,164,15,TEAL,true,true);
        if(game.current.offers==null)return;
        for(int i=0;i<3;i++){float x=65+i*300;Game.Relic r=game.current.offers[i];box(c,x,183,270,265,i==selection?0xff392a38:PANEL,i==selection?GOLD:r.isBossExclusive()?TEAL:EDGE);if(r.isBossExclusive())text(c,"UNIKAT BOSSA",x+135,202,13,TEAL,true,true);image(c,relicArt[r.art],x+80,206,110,110);
            text(c,r.name,x+135,344,23,GOLD,true,true);wrap(c,r.description,x+17,370,235,14,INK,16);
            for(Game.Synergy sy:Game.Synergy.values())if((sy.first==r&&game.hasRelic(sy.second))||(sy.second==r&&game.hasRelic(sy.first))){text(c,"SYNERGIA: "+sy.title,x+135,414,13,TEAL,true,true);break;}boolean duplicate=r.isBossExclusive()&&game.inventory.contains(r);text(c,duplicate?"JUŻ POSIADANY":shop&&game.current.taken?"SPRZEDANO":shop?"6 monet":"WEŹ",x+135,430,16,duplicate||shop&&(game.coins<6||game.current.taken)?RED:TEAL,true,true);
        }button(c,365,490,270,50,shop?"WRÓĆ [B]":"POMIŃ  /  B",selection==3);
        if(shop){button(c,65,490,270,50,game.current.shopHealed?"Leczenie użyte":"Leczenie 3 monety",selection==4&&game.canShopHeal());
            button(c,665,490,270,50,game.current.shopRerolled?"Wymiana użyta":"Nowa oferta 4 monety",selection==5&&game.canShopReroll());}
    }
    private void development(Canvas c){
        dim(c);text(c,"ROZWÓJ POSTACI",500,66,35,GOLD,true,true);
        text(c,"Poziom "+game.level+"   •   Punkty: "+game.points+"   •   Talenty "+game.learnedSkills()+"/"+Game.SKILL_COUNT,500,103,23,TEAL,true,true);
        button(c,65,123,340,43,"STATYSTYKI",true);button(c,595,123,340,43,"TALENTY  [Y]",false);
        Game.Stat[] stats=Game.Stat.values();
        for(int i=0;i<6;i++){
            Game.Stat st=stats[i];float x=43+(i%3)*309,y=188+(i/3)*153;
            boolean usable=game.canSpend(st);box(c,x,y,294,135,selection==i?0xff39303e:PANEL,selection==i?GOLD:EDGE);
            text(c,st.title,x+13,y+32,23,GOLD,true,false);
            String current=switch(st){case HEALTH->game.hp+"/"+game.maxHp+" HP";case DAMAGE->fmt(game.attackDamage())+" DMG";case SPEED->(int)game.speed+" SPD";case RATE->fmt(game.attackRate())+" ATK/s";case GUARD->Math.round(game.guard*100)+"% BLK";case CRIT->Math.round(game.crit*100)+"% CRIT";};
            text(c,current,x+13,y+59,18,INK,true,false);wrap(c,st.description,x+13,y+82,268,16,MUTED,19);
            text(c,usable?"KOSZT 1 PUNKT":"NIEDOSTĘPNE",x+147,y+121,14,usable?TEAL:MUTED,true,true);
        }
        button(c,330,522,340,55,"WRÓĆ DO GRY  [B]",false);
        text(c,"Wydaj punkt albo zachowaj na później",500,505,15,MUTED,false,true);
    }
    private int skillCols(){return skillTab==1?3:2;}
    private int skillBase(){return skillTab==1?6:0;}
    private float skillX(int col){return skillTab==1?47+col*309:47+col*466;}
    private float skillW(){return skillTab==1?291:440;}
    private void openSkillTree(int tab){game.mode=Game.Mode.SKILLS;skillTab=tab;selection=0;clearInput();}
    private void skillTree(Canvas c){
        dim(c);text(c,skillTab==1?"TALENTY KLASY: "+game.hero.name.toUpperCase(Locale.ROOT):"TALENTY PODSTAWOWE",500,61,31,GOLD,true,true);
        text(c,"LVL "+game.level+" • Punkty "+game.points+" • Talenty "+game.learnedSkills()+"/"+Game.SKILL_COUNT+"  •  Y: zakładki",500,97,19,TEAL,true,true);
        button(c,24,116,302,41,"STATYSTYKI",false);button(c,349,116,302,41,"PODSTAWY",skillTab==0);button(c,674,116,302,41,"KLASA",skillTab==1);
        for(int col=0;col<skillCols();col++){
            float x=skillX(col),w=skillW();String branch=skillTab==1?game.classBranchName(col):col==0?"PRZETRWANIE":"SIŁA OGNIA";
            text(c,branch,x+w/2,184,19,skillTab==1?classColors[game.hero.ordinal()]:GOLD,true,true);
            for(int tier=0;tier<3;tier++){
                int cell=col*3+tier,i=skillBase()+cell;float y=198+tier*103;boolean learned=game.skillUnlocked[i];boolean unlocked=game.canLearn(i);
                if(tier>0)line(c,x+w/2,y-13,x+w/2,y,game.skillUnlocked[i-1]?TEAL:EDGE,4);
                box(c,x,y,w,90,learned?0xff283a39:selection==cell?0xff3d2c3c:PANEL,learned?TEAL:selection==cell?GOLD:EDGE);
                Game.Skill sk=game.skill(i);text(c,sk.title,x+11,y+25,20,learned?TEAL:GOLD,true,false);
                wrap(c,sk.description,x+11,y+46,w-24,14,INK,17);
                text(c,(learned?"✓ ":"")+game.skillRequirement(i),x+w/2,y+80,12,learned?TEAL:unlocked?GOLD:MUTED,true,true);
            }
        }
        String specialization=game.specialization==Game.Specialization.NONE?(game.level<3?"Specjalizacja od poziomu 3":"Wybierz jedną specjalizację na wyprawę"):game.specialization==Game.Specialization.POWER?"Wybrano: "+game.ability().specialization:"Wybrano: Błysk";
        text(c,specialization,500,513,14,TEAL,true,true);
        button(c,24,525,286,52,game.ability().specialization+" +25% [LB]",game.specialization==Game.Specialization.POWER);
        button(c,330,525,340,52,"WRÓĆ DO GRY  [B]",false);
        button(c,690,525,286,52,"Błysk −25% CD [RB]",game.specialization==Game.Specialization.TEMPO);
    }
    private void openDevelopment(){clearInput();game.mode=Game.Mode.DEVELOP;selection=0;}
    private void closeDevelopment(){game.mode=Game.Mode.PLAY;clearInput();selection=0;}
    private void settings(Canvas c){
        text(c,"USTAWIENIA",500,60,37,GOLD,true,true);
        String[] titles={"Automatyczny atak","Efekty dźwiękowe","Muzyka","Głośność muzyki","Sceny fabularne","Ogranicz ruch"};
        String[] desc={"Normalny i Trudny. Nigdy Koszmar lub dzienne.","Wystrzały, obrażenia i nagrody.","Oryginalne utwory biomów i bossów.","Dostosuj poziom muzyki.","Sceny między piętrami; finał pozostaje.","Mniej drgań, migania i animacji."};
        String[] value={autoAttack?"WŁ.":"WYŁ.",sound?"WŁ.":"WYŁ.",music?"WŁ.":"WYŁ.",(musicVolume*25)+"%",storyScenes?"WŁ.":"WYŁ.",reducedMotion?"WŁ.":"WYŁ."};
        for(int i=0;i<6;i++){float x=24+i%2*480,y=92+(i/2)*139;
            box(c,x,y,464,124,PANEL,selection==i?GOLD:EDGE);
            text(c,titles[i],x+16,y+29,23,GOLD,true,false);wrap(c,desc[i],x+16,y+60,302,16,INK,20);
            button(c,x+326,y+43,118,55,value[i],selection==i);}
        button(c,330,530,340,51,"WRÓĆ [B]",selection==6);
    }
    private void toggleAuto(){autoAttack=!autoAttack;game.autoAttack=autoAttack;host.getPreferences(Context.MODE_PRIVATE).edit().putBoolean("autoAttack",autoAttack).apply();}
    private void toggleSound(){sound=!sound;host.getPreferences(Context.MODE_PRIVATE).edit().putBoolean("sound",sound).apply();}
    private void changeSetting(int i){
        switch(i){
            case 0:toggleAuto();break;case 1:toggleSound();break;
            case 2:music=!music;host.getPreferences(Context.MODE_PRIVATE).edit().putBoolean("music",music).apply();break;
            case 3:musicVolume=musicVolume%4+1;host.getPreferences(Context.MODE_PRIVATE).edit().putInt("musicVolume",musicVolume).apply();break;
            case 4:storyScenes=!storyScenes;host.getPreferences(Context.MODE_PRIVATE).edit().putBoolean("storyScenes",storyScenes).apply();break;
            case 5:reducedMotion=!reducedMotion;host.getPreferences(Context.MODE_PRIVATE).edit().putBoolean("reducedMotion",reducedMotion).apply();break;
            default:back();break;
        }
    }
    private void openSettings(Game.Mode from){settingsReturn=from;game.mode=Game.Mode.SETTINGS;selection=0;clearInput();}
    private void pauseScreen(Canvas c){dim(c);text(c,"PAUZA",500,119,44,GOLD,true,true);
        button(c,310,155,380,49,"WZNÓW",selection==0);button(c,310,214,380,49,"STATYSTYKI",selection==1);button(c,310,273,380,49,"USTAWIENIA",selection==2);
        button(c,310,332,380,49,RunSave.canSave(game)?"ZAPISZ I WYJDŹ":"ZAPIS PO OCZYSZCZENIU",selection==3&&RunSave.canSave(game));button(c,310,391,380,49,"ZAKOŃCZ WYPRAWĘ",selection==4);
        text(c,"Zapis wraca do bezpiecznego pokoju • Start/B — powrót",500,488,16,MUTED,false,true);
    }
    private boolean checkpoint(boolean force){
        if(!RunSave.canSave(game))return false;recordMeta(false);flushProfile();
        long stamp=((long)game.floor<<32)^game.runSeed^Objects.hash(game.current.seed,game.current.taken,game.hp,game.coins,game.kills,game.score,game.level,game.xp,game.points,game.inventory,game.investments,game.specialization,game.current.shopHealed,game.current.shopRerolled,game.rooms.stream().anyMatch(r->r.secretRevealed),Arrays.hashCode(game.skillUnlocked));
        if(!force&&stamp==checkpointStamp)return true;
        try{if(host.storeCheckpoint(RunSave.encode(game))){checkpointStamp=stamp;hasCheckpoint=true;return true;}}catch(IOException ignored){}return false;
    }
    private void deleteCheckpoint(){host.deleteCheckpoint();hasCheckpoint=false;checkpointStamp=Long.MIN_VALUE;}
    private void saveAndExit(){if(!RunSave.canSave(game)){host.notice("Najpierw oczyść pokój i odbierz nagrodę.");return;}if(checkpoint(true)){game.mode=Game.Mode.MENU;selection=0;clearInput();}else host.notice("Nie udało się zapisać gry. Nie zakończono wyprawy.");}
    private void abandonRun(){recordMeta(false);flushProfile();saveBest();deleteCheckpoint();game.mode=Game.Mode.MENU;selection=0;clearInput();}
    private void resumeSaved(){
        try{game=RunSave.decode(host.readCheckpoint());game.autoAttack=autoAttack;finalizedRun=false;recordMeta(false);flushProfile();checkpointStamp=Long.MIN_VALUE;clearInput();selection=0;last=0;}
        catch(IOException e){host.notice("Nie udało się odczytać zapisu gry. Możesz rozpocząć nową wyprawę.");}
    }
    private void statsScreen(Canvas c){dim(c);text(c,"STATYSTYKI POSTACI",500,75,35,GOLD,true,true);image(c,portraits[game.hero.ordinal()],75,104,235,235);
        text(c,game.name+" • "+game.hero.name+" • LVL "+game.level,340,131,28,INK,true,false);text(c,game.hero.passive,340,159,20,GOLD,true,false);wrap(c,game.hero.description,340,187,620,16,MUTED,22);
        String[] stats={"HP: "+game.hp+"/"+game.maxHp,"Obrażenia: "+fmt(game.attackDamage()),"Ruch: "+(int)game.speed,"Tempo: "+fmt(game.attackRate())+"/s","Blok: "+Math.round(game.guard*100)+"%","Krytyk: "+Math.round(game.crit*100)+"%","Przebicie: "+game.pierce,"Unik: "+fmt(game.dashCooldown)+" s"};
        for(int i=0;i<stats.length;i++)text(c,stats[i],340+i%2*287,229+i/2*30,20,INK,true,false);
        text(c,"ARTEFAKTY  •  "+game.weapon.title+"  •  Punkty: "+game.points+"  •  Talenty "+game.learnedSkills()+"/"+Game.SKILL_COUNT,90,381,18,GOLD,true,false);
        int i=0;for(Game.Relic r:game.inventory){float x=90+(i%3)*280,y=412+(i/3)*40;image(c,relicArt[r.art],x,y-22,27,27);text(c,r.name,x+32,y,15,INK,false,false);i++;}text(c,"Sloty: "+game.inventory.size()+"/6",730,381,18,TEAL,true,false);
        if(i==0)text(c,"Brak zebranych reliktów",90,417,16,MUTED,false,false);
        text(c,"MOC: "+game.ability().title+"  •  "+fmt(game.abilityCooldown())+" s CD",90,484,16,TEAL,true,false);
        text(c,game.activeDescription(),90,503,15,MUTED,false,false);
        String synergy=game.synergies().stream().map(s->s.title).collect(java.util.stream.Collectors.joining(" • "));
        text(c,"Synergie: "+(synergy.isEmpty()?"brak":synergy),90,523,14,GOLD,true,false);
        button(c,365,536,270,48,"WRÓĆ",true);
    }
    private void endScreen(Canvas c){
        dim(c);boolean victory=game.mode==Game.Mode.VICTORY;
        image(c,victory?"ember":"eclipse",440,44,120,120);
        String title=!victory?"POPIOŁEM BYŁEŚ":game.ending==Game.Ending.SEAL?"PIECZĘĆ ODNOWIONA":game.ending==Game.Ending.RELEASE?"SERCE UWOLNIONE":"POCHODNIA PŁONIE";
        text(c,title,500,218,40,victory?GOLD:RED,true,true);text(c,game.hero.name+" • piętro "+game.floor+" • "+game.kills+" zabójstw • "+game.score+" pkt • "+game.runMode.title,500,254,19,INK,false,true);
        text(c,"Rekord "+bestForMode()+"   •   Seed "+game.runSeed,500,282,15,MUTED,false,true);
        if(game.ending!=Game.Ending.NONE)wrap(c,game.ending==Game.Ending.SEAL?Lore.SEAL_END:Lore.RELEASE_END,105,317,790,18,INK,25);
        button(c,330,425,340,52,"NOWA WYPRAWA",selection==0);button(c,330,487,340,52,"MENU",selection==1);
    }
    private void playStart(){
        if(!host.getPreferences(Context.MODE_PRIVATE).getBoolean("tutorialSeen",false)){tutorialFromStart=true;tutorialPage=0;game.mode=Game.Mode.TUTORIAL;clearInput();return;}startRun();
    }
    private void startRun(){Game.Hero h=Game.Hero.values()[Math.max(0,Math.min(selection,5))];Runnable start=()->{deleteCheckpoint();game.start(h,heroName,System.nanoTime(),chosenDifficulty,chosenRunMode,profile.unlockMask(),runIds.nextLong(),-1);game.autoAttack=autoAttack;finalizedRun=false;recordMeta(false);selection=0;clearInput();checkpoint(true);maybeStory();};if(hasCheckpoint){game.mode=Game.Mode.CLASSES;host.confirmNewRun(start);}else start.run();}
    private void nextRunMode(){chosenRunMode=chosenRunMode==Game.RunMode.CLASSIC?Game.RunMode.ENDLESS:Game.RunMode.CLASSIC;host.getPreferences(Context.MODE_PRIVATE).edit().putBoolean("endless",chosenRunMode==Game.RunMode.ENDLESS).apply();}
    private void nextDifficulty(){chosenDifficulty=Game.Difficulty.values()[(chosenDifficulty.ordinal()+1)%Game.Difficulty.values().length];}
    private void finishTutorial(){host.getPreferences(Context.MODE_PRIVATE).edit().putBoolean("tutorialSeen",true).apply();if(tutorialFromStart)startRun();else{game.mode=Game.Mode.MENU;selection=0;}}
    private void nextTutorial(){if(tutorialPage>=5)finishTutorial();else tutorialPage++;}
    private void drawObstacle(Canvas c,float x,float y,float w,float h,Game.ObstacleType type){
        if(type==Game.ObstacleType.WALL){
            rect(c,x+3,y+7,w,h,0x77000000);rect(c,x,y,w,h,0xff6a5669);rect(c,x+3,y+3,w-6,h-6,0xff403549);rect(c,x+4,y+3,w-8,5,0xff8a6774);
            for(float yy=y+19;yy<y+h-2;yy+=19){line(c,x+3,yy,x+w-3,yy,0xff211c29,2);for(float xx=x+20+(int)((yy-y)/19)%2*13;xx<x+w-4;xx+=26)line(c,xx,yy-16,xx,yy,0xff27212f,2);}
        }else{
            rect(c,x,y,w,h,0xff15131f);rect(c,x+4,y+4,w-8,h-8,0xff0a0910);line(c,x+4,y+5,x+w-4,y+5,0xff4b3b58,3);line(c,x+4,y+5,x+4,y+h-4,0xff4b3b58,3);
            circle(c,x+w/2,y+h/2,Math.min(w,h)*.15f,0xff141321);ring(c,x+w/2,y+h/2,Math.min(w,h)*.22f,0xff252035,1);
        }
    }
    private void replaceScreen(Canvas c){
        dim(c);text(c,game.forcedReplaceSlot>=0?"ZAMIEŃ BROŃ":"EKWIPUNEK PEŁNY  •  6/6",500,64,33,GOLD,true,true);
        text(c,"Nowy artefakt: "+(game.pendingRelic==null?"":game.pendingRelic.name),500,97,20,TEAL,true,true);
        if(game.pendingRelic!=null)text(c,game.pendingRelic.description,500,124,16,INK,false,true);
        for(int i=0;i<game.inventory.size();i++){Game.Relic r=game.inventory.get(i);float x=40+(i%3)*309,y=150+(i/3)*169;
            boolean eligible=game.forcedReplaceSlot<0||game.forcedReplaceSlot==i;box(c,x,y,292,152,selection==i&&eligible?0xff382a40:PANEL,selection==i&&eligible?GOLD:EDGE);
            image(c,relicArt[r.art],x+10,y+12,80,80);text(c,r.name,x+99,y+38,21,GOLD,true,false);
            wrap(c,r.description,x+99,y+67,183,15,INK,20);text(c,eligible?"USUŃ I ZASTĄP":"ZACHOWAJ",x+146,y+133,15,eligible?RED:MUTED,true,true);
        }
        button(c,305,513,390,54,"ANULUJ WYMIANĘ  /  B",false);
    }
    private void tutorial(Canvas c){
        text(c,"SAMOUCZEK  "+(tutorialPage+1)+"/6",500,65,35,GOLD,true,true);
        box(c,110,92,780,399,PANEL,EDGE);
        String[] titles={"Ruch i mapa","Atak i unik","Mur i przepaść","Artefakty","Boss i portal","Poziomy i umiejętności"};
        String[] help={
            "Lewy analog porusza bohaterem. Po oczyszczeniu pokoju przejdź przez turkusowe drzwi do sąsiedniego pokoju. Mini-mapa pokazuje odkryte pokoje. Przy pękniętej ścianie użyj B lub SEKRET, aby odkryć przejście.",
            "Prawy analog celuje i strzela. Unik [A] daje krótki zryw. MOC [RB] uruchamia zdolność klasy w walce; jej czas odnowienia jest widoczny na przycisku.",
            "Mury zatrzymują postać i pociski obu stron. Przepaści zatrzymują postać i wrogów, ale pociski przelatują nad nimi. Pomarańczowa zapowiedź oznacza pułapkę; opuść jej obszar. Elity świecą złotem i wystrzeliwują salwy.",
            "Kufry, kupiec i bossowie oferują artefakty zmieniające statystyki. Masz 6 slotów. Miecz, włócznia lub wybuchowy ostrzał zmieniają broń; tylko jedna transformacja broni może być aktywna. Wymień artefakt albo pozostaw obecny zestaw.",
            "Bossowie mają różne fazy i ostrzeżenia: szarże, salwy, spirale, zielone pola i runiczne wiązki. Po walce wybierz nagrodę i dotknij portalu lub B. Klasyk kończy się po pięciu piętrach; Bez końca trwa aż do śmierci. STAT/X pokazuje build, Start pauzuje.",
            "Za przeciwników i bossów zdobywasz EXP. Wyższa trudność daje mnożnik. Każdy poziom przyznaje punkt: wydaj go na statystykę lub odblokuj węzeł drzewka. Y przełącza statystyki, talenty klasy i podstawy. Nowe ścieżki otwierają się na LVL 3, 5 i 7; specjalizacja od LVL 3."
        };
        text(c,titles[tutorialPage],500,145,30,GOLD,true,true);
        if(tutorialPage==0){joystick(c,300,265,.8f,-.5f,"RUCH");sprite(c,"hero",500,257,90);line(c,550,257,680,257,TEAL,5);rect(c,693,219,13,76,TEAL);}
        else if(tutorialPage==1){joystick(c,300,265,.5f,-.8f,"ATAK");sprite(c,"hero",500,257,75);for(int i=0;i<4;i++)circle(c,550+i*28,245-i*10,8,GOLD);button(c,656,295,140,48,"UNIK [A]",true);}
        else if(tutorialPage==2){drawObstacle(c,260,205,130,100,Game.ObstacleType.WALL);text(c,"MUR",325,333,17,INK,true,true);drawObstacle(c,570,205,130,100,Game.ObstacleType.PIT);text(c,"PRZEPAŚĆ",635,333,17,INK,true,true);line(c,445,256,390,256,RED,4);line(c,530,256,740,256,TEAL,4);}
        else if(tutorialPage==3){for(int i=0;i<6;i++){box(c,240+i*86,214,78,88,PANEL,EDGE);sprite(c,relicArt[i%3],279+i*86,258,64);}text(c,"6 / 6 SLOTÓW",500,335,19,TEAL,true,true);}
        else if(tutorialPage==4){sprite(c,"golem",360,262,135);ring(c,360,262,72,GOLD,3);ring(c,640,262,48,TEAL,3);sprite(c,"frost",640,262,72);text(c,"BOSS",360,343,17,RED,true,true);text(c,"PORTAL [B]",640,343,17,TEAL,true,true);}
        else {for(int col=0;col<3;col++){float x=310+col*190;for(int row=0;row<3;row++){float y=193+row*55;box(c,x-50,y,100,42,row==0?0xff304c48:PANEL,row==0?TEAL:EDGE);if(row<2)line(c,x,y+42,x,y+55,EDGE,3);text(c,row==0?"✓":"?",x,y+27,23,row==0?TEAL:GOLD,true,true);}}}
        wrap(c,help[tutorialPage],145,384,710,20,INK,26);
        button(c,110,512,180,53,"WRÓĆ",false);button(c,400,512,200,53,"POMIŃ  /  B",false);button(c,710,512,180,53,tutorialPage==5?"GOTOWE":"DALEJ  /  A",true);
    }
    private void pause(){if(game.mode==Game.Mode.PLAY){clearInput();game.mode=Game.Mode.PAUSE;selection=0;}else if(game.mode==Game.Mode.PAUSE){game.mode=Game.Mode.PLAY;clearInput();}}
    private void stats(){game.priorMode=game.mode;game.mode=Game.Mode.STATS;clearInput();}
    void back(){
        if(game.mode==Game.Mode.SETTINGS){game.mode=settingsReturn;selection=0;}
        else if(game.mode==Game.Mode.CLASSES||game.mode==Game.Mode.PROFILE){game.mode=Game.Mode.MENU;selection=0;}
        else if(game.mode==Game.Mode.PLAY||game.mode==Game.Mode.PAUSE)pause();
        else if(game.mode==Game.Mode.STORY)closeStory();
        else if(game.mode==Game.Mode.ENDING){game.mode=Game.Mode.PLAY;clearInput();selection=0;}
        else if(game.mode==Game.Mode.STATS){game.mode=game.priorMode;selection=0;}
        else if(game.mode==Game.Mode.RELIC||game.mode==Game.Mode.SHOP||game.mode==Game.Mode.REPLACE){game.cancelOffer();selection=0;}
        else if(game.mode==Game.Mode.EVENT){game.chooseEvent(false);selection=0;}
        else if(game.mode==Game.Mode.TUTORIAL){finishTutorial();}
        else if(game.mode==Game.Mode.DEVELOP||game.mode==Game.Mode.SKILLS){closeDevelopment();}
        else if(game.mode==Game.Mode.DEAD||game.mode==Game.Mode.VICTORY){game.mode=Game.Mode.MENU;selection=0;}
        else host.finish();
    }
    private boolean in(float x,float y,float left,float top,float w,float h){return x>=left&&x<=left+w&&y>=top&&y<=top+h;}
    private void tap(float x,float y){
        switch(game.mode){
            case MENU:
                if(in(x,y,744,26,232,54)){openProfile();break;}
                if(hasCheckpoint&&in(x,y,520,326,310,49)){resumeSaved();break;}
                if(in(x,y,hasCheckpoint?170:335,326,hasCheckpoint?310:330,49)){game.mode=Game.Mode.CLASSES;selection=0;}
                else if(in(x,y,335,383,330,49)){tutorialFromStart=false;tutorialPage=0;game.mode=Game.Mode.TUTORIAL;}
                else if(in(x,y,335,440,330,49))host.checkUpdates(true);
                else if(in(x,y,335,497,330,49))openSettings(Game.Mode.MENU);
                break;
            case PROFILE:
                for(int i=0;i<5;i++)if(in(x,y,20+i*192,61,184,47)){profileTab=i;return;}
                if(in(x,y,340,551,320,42))back();
                else if(profileTab==3&&in(x,y,24,492,180,43))lorePage=Math.max(0,lorePage-1);
                else if(profileTab==3&&in(x,y,796,492,180,43))lorePage=Math.min(6,lorePage+1);
                else if(profileTab==4&&in(x,y,340,432,320,58))startDaily();
                break;
            case SETTINGS:
                for(int i=0;i<6;i++)if(in(x,y,24+i%2*480,92+(i/2)*139,464,124)){selection=i;changeSetting(i);return;}
                if(in(x,y,330,530,340,51))back();break;
            case STORY:if(in(x,y,340,505,320,58))closeStory();break;
            case ENDING:
                if(in(x,y,36,343,448,163))game.chooseEnding(Game.Ending.SEAL);
                else if(in(x,y,516,343,448,163))game.chooseEnding(Game.Ending.RELEASE);
                else if(in(x,y,340,530,320,45))back();break;
            case CLASSES:
                if(in(x,y,505,15,265,44)){nextRunMode();break;}
                if(in(x,y,786,15,186,44)){host.editName(heroName);break;}
                if(in(x,y,24,526,155,51)){back();break;}
                if(in(x,y,196,526,330,51)){nextDifficulty();break;}
                if(in(x,y,678,526,294,51)){playStart();break;}
                for(int i=0;i<6;i++)if(in(x,y,24+i%3*325,76+i/3*218,308,204))selection=i;break;
            case TUTORIAL:
                if(in(x,y,710,512,180,53))nextTutorial();else if(in(x,y,400,512,200,53))finishTutorial();else if(in(x,y,110,512,180,53)){if(tutorialPage>0)tutorialPage--;else if(tutorialFromStart)game.mode=Game.Mode.CLASSES;else{game.mode=Game.Mode.MENU;selection=0;}}break;
            case PLAY:
                int secret=game.nearbySecret();
                if(secret>=0&&Game.distance(x,y,L+(secret==1?Game.W:secret==3?0:Game.W/2),T+(secret==0?0:secret==2?Game.H:Game.H/2))<36){game.revealSecret(secret);break;}
                if(canInteract()&&(Game.distance(x,y,L+Game.W/2,T+Game.H/2)<65||in(x,y,L+Game.W/2-110,T+Game.H/2+43,220,43))){interactGame();}
                else if(in(x,y,908,14,70,41))pause();else if(in(x,y,824,14,74,41))stats();
                else if(in(x,y,16,175,128,60))openDevelopment();
                else if(in(x,y,16,253,128,56))dash=true;
                else if(in(x,y,853,216,132,34))cast=true;
                else if(in(x,y,853,253,132,56)&&canInteract()){interactGame();}
                break;
            case EVENT:
                if(in(x,y,170,380,318,64)){game.chooseEvent(true);selection=0;}
                else if(in(x,y,512,380,318,64))back();break;
            case RELIC:case SHOP:
                if(game.mode==Game.Mode.SHOP){
                    if(in(x,y,65,490,270,50)){game.shopHeal();selection=4;break;}
                    if(in(x,y,665,490,270,50)){game.shopReroll();selection=5;break;}
                }
                for(int i=0;i<3;i++)if(in(x,y,65+i*300,183,270,265)){game.chooseRelic(i);selection=game.mode==Game.Mode.REPLACE&&game.forcedReplaceSlot>=0?game.forcedReplaceSlot:0;return;}
                if(in(x,y,365,490,270,50))back();break;
            case REPLACE:
                for(int i=0;i<game.inventory.size();i++)if(in(x,y,40+(i%3)*309,150+(i/3)*169,292,152)){game.replaceRelic(i);selection=0;return;}
                if(in(x,y,305,513,390,54))back();break;
            case DEVELOP:
                if(in(x,y,595,123,340,43)){openSkillTree(1);break;}
                for(int i=0;i<6;i++)if(in(x,y,43+(i%3)*309,188+(i/3)*153,294,135)){game.spendStat(Game.Stat.values()[i]);selection=i;return;}
                if(in(x,y,330,522,340,55))closeDevelopment();break;
            case SKILLS:
                if(in(x,y,24,116,302,41)){game.mode=Game.Mode.DEVELOP;selection=0;break;}
                if(in(x,y,349,116,302,41)){openSkillTree(0);break;}
                if(in(x,y,674,116,302,41)){openSkillTree(1);break;}
                for(int col=0;col<skillCols();col++)for(int tier=0;tier<3;tier++)if(in(x,y,skillX(col),198+tier*103,skillW(),90)){int cell=col*3+tier;game.learn(skillBase()+cell);selection=cell;return;}
                if(in(x,y,24,525,286,52))game.chooseSpecialization(Game.Specialization.POWER);
                else if(in(x,y,690,525,286,52))game.chooseSpecialization(Game.Specialization.TEMPO);
                else if(in(x,y,330,525,340,52))closeDevelopment();break;
            case PAUSE:
                if(in(x,y,310,155,380,49))pause();else if(in(x,y,310,214,380,49))stats();else if(in(x,y,310,273,380,49))openSettings(Game.Mode.PAUSE);else if(in(x,y,310,332,380,49))saveAndExit();else if(in(x,y,310,391,380,49))host.confirmAbandon(this::abandonRun);
                break;
            case STATS:if(in(x,y,365,536,270,48))back();break;
            case DEAD:case VICTORY:
                if(in(x,y,330,425,340,52)){game.mode=Game.Mode.CLASSES;selection=0;}else if(in(x,y,330,487,340,52)){game.mode=Game.Mode.MENU;selection=0;}break;
        }
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent ev){
        controller=false;int action=ev.getActionMasked(),idx=ev.getActionIndex(),id=ev.getPointerId(idx);float x=(ev.getX(idx)-ox)/scale,y=(ev.getY(idx)-oy)/scale;
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            if(game.mode==Game.Mode.PLAY&&Game.distance(x,y,80,427)<85&&moveId<0){moveId=id;updateStick(true,x,y);}
            else if(game.mode==Game.Mode.PLAY&&Game.distance(x,y,920,427)<85&&aimId<0){aimId=id;updateStick(false,x,y);}
            else tap(x,y);
        }else if(action==MotionEvent.ACTION_MOVE){
            for(int i=0;i<ev.getPointerCount();i++){id=ev.getPointerId(i);x=(ev.getX(i)-ox)/scale;y=(ev.getY(i)-oy)/scale;if(id==moveId)updateStick(true,x,y);if(id==aimId)updateStick(false,x,y);}
        }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){if(id==moveId){moveId=-1;mx=my=0;}if(id==aimId){aimId=-1;ax=ay=0;}if(action==MotionEvent.ACTION_UP)performClick();}
        else if(action==MotionEvent.ACTION_CANCEL)clearInput();
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    private void updateStick(boolean move,float x,float y){float a=(x-(move?80:920))/42,b=(y-427)/42,l=Game.len(a,b);if(l>1){a/=l;b/=l;}if(l<.13){a=b=0;}if(move){mx=a;my=b;}else{ax=a;ay=b;}}
    private float axis(MotionEvent e,int a){InputDevice d=e.getDevice();if(d==null)return 0;InputDevice.MotionRange r=d.getMotionRange(a,e.getSource());if(r==null)return 0;float v=e.getAxisValue(a);return Math.abs(v)>Math.max(.15f,r.getFlat())?v:0;}
    @Override public boolean onGenericMotionEvent(MotionEvent e){
        if((e.getSource()&InputDevice.SOURCE_JOYSTICK)==InputDevice.SOURCE_JOYSTICK&&e.getAction()==MotionEvent.ACTION_MOVE){
            controller=true;gmx=axis(e,MotionEvent.AXIS_X);gmy=axis(e,MotionEvent.AXIS_Y);
            float z=axis(e,MotionEvent.AXIS_Z),rz=axis(e,MotionEvent.AXIS_RZ),rx=axis(e,MotionEvent.AXIS_RX),ry=axis(e,MotionEvent.AXIS_RY);
            if(Game.len(rx,ry)>Game.len(z,rz)){gax=rx;gay=ry;}else{gax=z;gay=rz;}
            float hx=axis(e,MotionEvent.AXIS_HAT_X),hy=axis(e,MotionEvent.AXIS_HAT_Y);
            if(game.mode==Game.Mode.PLAY){if(Math.abs(hx)>.5||Math.abs(hy)>.5){gmx=hx;gmy=hy;}}
            else{float nx=Math.abs(hx)>.5?hx:gmx,ny=Math.abs(hy)>.5?hy:gmy;if(Math.max(Math.abs(nx),Math.abs(ny))>.55){if(!menuAxisLatch){nav(Math.abs(nx)>Math.abs(ny)?(nx>0?1:-1):0,Math.abs(ny)>=Math.abs(nx)?(ny>0?1:-1):0);menuAxisLatch=true;}}else menuAxisLatch=false;}
            return true;
        }return super.onGenericMotionEvent(e);
    }
    private void nav(int x,int y){if(game.mode==Game.Mode.PROFILE){if(x!=0)profileTab=Math.floorMod(profileTab+x,5);if(y!=0&&profileTab==3)lorePage=Math.max(0,Math.min(6,lorePage+y));return;}if(game.mode==Game.Mode.TUTORIAL||game.mode==Game.Mode.STATS||game.mode==Game.Mode.STORY)return;if(game.mode==Game.Mode.REPLACE&&game.forcedReplaceSlot>=0){selection=game.forcedReplaceSlot;return;}int n=game.mode==Game.Mode.SKILLS?skillCols()*3:game.mode==Game.Mode.CLASSES||game.mode==Game.Mode.REPLACE||game.mode==Game.Mode.DEVELOP?6:game.mode==Game.Mode.PAUSE?5:game.mode==Game.Mode.MENU?(hasCheckpoint?6:5):game.mode==Game.Mode.SHOP?6:game.mode==Game.Mode.ENDING||game.mode==Game.Mode.EVENT?2:game.mode==Game.Mode.SETTINGS?7:game.mode==Game.Mode.RELIC?4:game.mode==Game.Mode.DEAD||game.mode==Game.Mode.VICTORY?2:3;int delta=game.mode==Game.Mode.SKILLS?3*x+y:game.mode==Game.Mode.CLASSES||game.mode==Game.Mode.REPLACE||game.mode==Game.Mode.DEVELOP?x+3*y:game.mode==Game.Mode.RELIC||game.mode==Game.Mode.SHOP?x+y:y+x;selection=(selection+delta+n)%n;}
    private void confirm(){
        switch(game.mode){
            case MENU:if(selection==0){game.mode=Game.Mode.CLASSES;selection=0;}else if(hasCheckpoint&&selection==1)resumeSaved();else if(selection==(hasCheckpoint?2:1)){tutorialFromStart=false;tutorialPage=0;game.mode=Game.Mode.TUTORIAL;}else if(selection==(hasCheckpoint?3:2))host.checkUpdates(true);else if(selection==(hasCheckpoint?4:3))openSettings(Game.Mode.MENU);else openProfile();break;
            case PROFILE:if(profileTab==4)startDaily();break;
            case SETTINGS:changeSetting(selection);break;
            case STORY:closeStory();break;
            case ENDING:game.chooseEnding(selection==0?Game.Ending.SEAL:Game.Ending.RELEASE);break;
            case CLASSES:playStart();break;
            case TUTORIAL:nextTutorial();break;
            case PLAY:dash=true;break;
            case EVENT:if(selection==1)back();else game.chooseEvent(true);selection=0;break;
            case RELIC:case SHOP:if(selection==3)back();else if(game.mode==Game.Mode.SHOP&&selection==4){game.shopHeal();break;}else if(game.mode==Game.Mode.SHOP&&selection==5){game.shopReroll();break;}else game.chooseRelic(selection);selection=game.mode==Game.Mode.REPLACE&&game.forcedReplaceSlot>=0?game.forcedReplaceSlot:0;break;
            case REPLACE:game.replaceRelic(selection);selection=0;break;
            case DEVELOP:game.spendStat(Game.Stat.values()[Math.max(0,Math.min(selection,5))]);break;
            case SKILLS:game.learn(skillBase()+selection);break;
            case PAUSE:if(selection==0)pause();else if(selection==1)stats();else if(selection==2)openSettings(Game.Mode.PAUSE);else if(selection==3)saveAndExit();else host.confirmAbandon(this::abandonRun);break;
            case STATS:back();break;
            case DEAD:case VICTORY:game.mode=selection==0?Game.Mode.CLASSES:Game.Mode.MENU;selection=0;break;
        }
    }
    @Override public boolean onKeyDown(int code,KeyEvent ev){
        if(ev.getRepeatCount()>0)return true;
        switch(code){
            case KeyEvent.KEYCODE_BUTTON_A:controller=true;confirm();return true;
            case KeyEvent.KEYCODE_BUTTON_B:controller=true;if(game.mode==Game.Mode.PLAY){interactGame();}else back();return true;
            case KeyEvent.KEYCODE_BUTTON_START:controller=true;if(game.mode==Game.Mode.PLAY||game.mode==Game.Mode.PAUSE)pause();return true;
            case KeyEvent.KEYCODE_BUTTON_X:controller=true;if(game.mode==Game.Mode.PLAY)stats();return true;
            case KeyEvent.KEYCODE_BUTTON_L1:controller=true;if(game.mode==Game.Mode.CLASSES)nextRunMode();else if(game.mode==Game.Mode.SKILLS)game.chooseSpecialization(Game.Specialization.POWER);else if(game.mode==Game.Mode.PROFILE)profileTab=Math.floorMod(profileTab-1,5);return true;
            case KeyEvent.KEYCODE_BUTTON_R1:controller=true;if(game.mode==Game.Mode.PLAY)cast=true;else if(game.mode==Game.Mode.SKILLS)game.chooseSpecialization(Game.Specialization.TEMPO);else if(game.mode==Game.Mode.PROFILE)profileTab=Math.floorMod(profileTab+1,5);return true;
            case KeyEvent.KEYCODE_BUTTON_Y:controller=true;if(game.mode==Game.Mode.CLASSES)nextDifficulty();else if(game.mode==Game.Mode.PLAY)openDevelopment();else if(game.mode==Game.Mode.DEVELOP)openSkillTree(1);else if(game.mode==Game.Mode.SKILLS){if(skillTab==1)openSkillTree(0);else{game.mode=Game.Mode.DEVELOP;selection=0;}}return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:if(game.mode!=Game.Mode.PLAY)nav(-1,0);else gmx=-1;return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:if(game.mode!=Game.Mode.PLAY)nav(1,0);else gmx=1;return true;
            case KeyEvent.KEYCODE_DPAD_UP:if(game.mode!=Game.Mode.PLAY)nav(0,-1);else gmy=-1;return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:if(game.mode!=Game.Mode.PLAY)nav(0,1);else gmy=1;return true;
        }return super.onKeyDown(code,ev);
    }
    @Override public boolean onKeyUp(int code,KeyEvent ev){switch(code){case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_DPAD_RIGHT:gmx=0;return true;case KeyEvent.KEYCODE_DPAD_UP:case KeyEvent.KEYCODE_DPAD_DOWN:gmy=0;return true;}return super.onKeyUp(code,ev);}
}
