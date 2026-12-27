package pl.cinderdepths.game;

import android.content.Context;
import android.media.*;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Original score rendered off the UI thread, with independent sound and music settings. */
final class DungeonAudio {
    private final Context context;
    private final AudioManager manager;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final AtomicInteger generation=new AtomicInteger();
    private final AudioAttributes musicAttributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    private final AudioFocusRequest focus;
    private AudioTrack current;
    private SoundPool effects;
    private final int[] effectIds=new int[7];
    private final boolean[] ready=new boolean[7];
    private boolean foreground,focused,duck,enabled=true,paused,disposed,hasFocusRequest;
    private int wanted=-1,loaded=-1;
    private float volume=.35f;
    DungeonAudio(Context context){
        this.context=context.getApplicationContext();
        manager=(AudioManager)context.getSystemService(Context.AUDIO_SERVICE);
        focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(musicAttributes).setOnAudioFocusChangeListener(this::focusChanged,main).build();
        try{prepareEffects();}catch(RuntimeException ignored){}
    }
    private void focusChanged(int change){
        if(disposed)return;
        focused=change==AudioManager.AUDIOFOCUS_GAIN||change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK;
        duck=change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK;
        if(change==AudioManager.AUDIOFOCUS_LOSS)hasFocusRequest=false;
        syncPlayback();
    }
    void resume(){
        if(disposed)return;foreground=true;
        if(!hasFocusRequest&&manager!=null)try{
            int result=manager.requestAudioFocus(focus);hasFocusRequest=result==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;focused=hasFocusRequest;duck=false;
        }catch(RuntimeException ignored){focused=false;}
        syncPlayback();
    }
    void suspend(){
        foreground=false;focused=false;duck=false;
        if(manager!=null&&hasFocusRequest)try{manager.abandonAudioFocusRequest(focus);}catch(RuntimeException ignored){}
        hasFocusRequest=false;syncPlayback();if(effects!=null)effects.autoPause();
    }
    void select(int track,boolean useMusic,float gain,boolean isPaused){
        if(disposed)return;
        enabled=useMusic;volume=Math.max(0,Math.min(1,gain));paused=isPaused;
        if(wanted!=track){
            wanted=track;int token=generation.incrementAndGet();generationPending=false;
            // Pause an obsolete track before preparing the next one.
            syncPlayback();
            if(enabled&&track>=0)prepareTrack(track,token);
        }else if(enabled&&track>=0&&loaded!=track&&!generationPending){
            prepareTrack(track,generation.incrementAndGet());
        }
        syncPlayback();
    }
    private boolean generationPending;
    private void prepareTrack(int track,int token){
        generationPending=true;
        worker.execute(()->{
            AudioTrack created=null;
            try{
                if(token==generation.get()){
                    short[] pcm=ScoreSynth.render(track);
                    if(token==generation.get()){
                        created=new AudioTrack.Builder().setAudioAttributes(musicAttributes)
                                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(ScoreSynth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.length*2).build();
                        if(created.getState()==AudioTrack.STATE_UNINITIALIZED||created.write(pcm,0,pcm.length)!=pcm.length||created.getState()!=AudioTrack.STATE_INITIALIZED||created.setLoopPoints(0,pcm.length/2,-1)!=AudioTrack.SUCCESS){created.release();created=null;}
                    }
                }
            }catch(RuntimeException ex){if(created!=null)created.release();created=null;}
            AudioTrack result=created;
            main.post(()->{
                if(disposed||token!=generation.get()){if(result!=null)result.release();return;}
                generationPending=false;if(result==null){if(current!=null){current.release();current=null;}loaded=track;return;}
                if(current!=null)current.release();current=result;loaded=track;syncPlayback();
            });
        });
    }
    private void syncPlayback(){
        if(current==null)return;
        try{
            current.setVolume(volume*(duck?.22f:1f));
            boolean play=foreground&&focused&&enabled&&!paused&&loaded==wanted;
            if(play&&current.getPlayState()!=AudioTrack.PLAYSTATE_PLAYING)current.play();
            else if(!play&&current.getPlayState()==AudioTrack.PLAYSTATE_PLAYING)current.pause();
        }catch(RuntimeException ignored){}
    }
    private void prepareEffects(){
        effects=new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        effects.setOnLoadCompleteListener((pool,id,status)->{if(!disposed&&status==0)for(int i=1;i<effectIds.length;i++)if(effectIds[i]==id)ready[i]=true;});
        SoundPool pool=effects;
        worker.execute(()->{
            for(int i=1;i<=6;i++){
                File file=new File(context.getCacheDir(),"cinder-effect-v1-"+i+".wav");
                try{
                    try(FileOutputStream out=new FileOutputStream(file)){writeWav(out,ScoreSynth.effect(i));}
                    final int event=i;main.post(()->{if(!disposed)try{effectIds[event]=pool.load(file.getPath(),1);}catch(RuntimeException ignored){}});
                }catch(IOException ignored){}
            }
        });
    }
    private static void writeWav(OutputStream out,short[] pcm)throws IOException{
        out.write(new byte[]{'R','I','F','F'});le(out,36+pcm.length*2,4);out.write(new byte[]{'W','A','V','E','f','m','t',' '});le(out,16,4);
        le(out,1,2);le(out,1,2);le(out,ScoreSynth.RATE,4);le(out,ScoreSynth.RATE*2,4);le(out,2,2);le(out,16,2);
        out.write(new byte[]{'d','a','t','a'});le(out,pcm.length*2,4);byte[] bytes=new byte[pcm.length*2];for(int i=0;i<pcm.length;i++){bytes[2*i]=(byte)pcm[i];bytes[2*i+1]=(byte)(pcm[i]>>>8);}out.write(bytes);
    }
    private static void le(OutputStream out,int v,int n)throws IOException{for(int i=0;i<n;i++)out.write(v>>>(i*8)&255);}
    void effect(int event,boolean useSfx){
        if(disposed||!foreground||!focused||paused||!useSfx||event<=0||event>=effectIds.length||!ready[event]||effects==null)return;
        try{float v=duck?.16f:.46f;effects.play(effectIds[event],v,v,1,0,1);}catch(RuntimeException ignored){}
    }
    void release(){
        if(disposed)return;suspend();disposed=true;generation.incrementAndGet();worker.shutdownNow();
        if(current!=null){current.release();current=null;}if(effects!=null){effects.release();effects=null;}
    }
}
