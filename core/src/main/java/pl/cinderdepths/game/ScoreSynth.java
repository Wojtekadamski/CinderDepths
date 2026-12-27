package pl.cinderdepths.game;

import java.util.Random;

/**
 * Original procedural score for Cinder Depths. No recordings, external samples, or
 * borrowed melodies. Eleven authored arrangement palettes, rendered offline to PCM.
 */
public final class ScoreSynth {
    public static final int RATE=22050, TRACKS=11;
    private static final float[] SINE=new float[4096];
    static{for(int i=0;i<SINE.length;i++)SINE[i]=(float)Math.sin(i*2*Math.PI/SINE.length);}
    private static final int[] ROOT={45,45,48,50,43,47};
    private static final int[] BPM={72,83,98,111,90,77};
    private static final int[][] SCALE={
        {0,2,3,5,7,8,10},{0,2,3,5,7,8,10},{0,2,3,5,7,9,10},
        {0,1,3,5,7,8,10},{0,2,3,5,7,9,10},{0,1,3,5,6,8,10}
    };
    private static final int[][] ROOTS={
        {0,3,5,2,0,6,3,4},{0,0,5,3,0,6,2,4},{0,2,4,5,2,0,6,3},
        {0,1,4,3,0,5,1,4},{0,5,2,4,0,3,6,2},{0,2,5,1,0,4,3,1}
    };
    // Hand-authored melodic cells (scale degrees, -99 = silence). Each is 8 eighth notes.
    private static final int[][] CELLS={
        {7,-99,9,-99,5,4,-99,2},
        {4,-99,2,3,-99,0,5,-99},
        {7,2,8,-99,4,6,2,-99},
        {0,1,4,3,6,-99,4,1},
        {5,2,-99,6,3,-99,1,4},
        {6,-99,4,-99,1,3,-99,0}
    };
    private ScoreSynth(){}
    public static String title(int track){
        String[] names={"Ostatnia Iskra","Echo grobowców","Szklane wspomnienia","Serce żaru","Pod korzeniami","Za pieczęcią","Żelazny krok","Pękające szkło","Czarne słońce","Serce roju","Wyrok popiołu"};
        if(track<0||track>=TRACKS)throw new IllegalArgumentException("Invalid track");return names[track];
    }
    public static short[] render(int track){
        if(track<0||track>=TRACKS)throw new IllegalArgumentException("Invalid track");
        boolean boss=track>=6;int biome=boss?track-5:track;
        int bpm=boss?122+biome*5:BPM[biome];double beat=60.0/bpm;
        int n=(int)Math.round(32*beat*RATE);float[] l=new float[n],r=new float[n];
        // Differences in mode, tempo, timbre, register and rhythm make each environment distinct.
        for(int bar=0;bar<8;bar++){
            double t=bar*4*beat;int chord=ROOTS[biome][bar];
            for(int j=0;j<3;j++){
                int deg=chord+(j==0?0:j==1?2:4);
                note(l,r,t+j*.035,beat*3.86,freq(biome,deg,0),boss?.055f:.073f,(j-1)*.52f,0);
            }
            int[] bass=boss?new int[]{0,0,4,0,2,0,4,6}:biome==3?new int[]{0,4,0,2}:new int[]{0,4};
            for(int j=0;j<bass.length;j++){double span=4*beat/bass.length;note(l,r,t+j*span,span*.78,freq(biome,chord+bass[j],-1),boss?.15f:.095f,-.1f,1);}
            for(int j=0;j<8;j++){
                int cell=CELLS[biome][(j+(boss?bar:0))%8];if(cell==-99||!boss&&bar%4==3&&j>=5)continue;
                int degree=cell+(bar%4==2?2:0)+(boss&&j%3==0?chord:0);
                note(l,r,t+j*beat/2,beat*(boss?.44:.68),freq(biome,degree,0),boss?.12f:.077f,(j%2==0?-.44f:.44f),2+biome%3);
            }
            // Resonant, off-beat counterline; the menu remains gentler than combat.
            if(bar%2==0)for(int j=0;j<(boss?4:2);j++){
                note(l,r,t+(j+.53)*beat*(boss?1:2),beat*.6,freq(biome,chord+4+j%2,1),boss?.042f:.04f,j%2==0?.62f:-.62f,4);
            }
            if(biome!=0||boss){
                for(int b=0;b<4;b++){
                    double when=t+b*beat;boolean kick=b==0||boss&&b==2||biome==3&&b==3;
                    if(kick)drum(l,r,when,.24,boss?.18f:.085f,0,track*1000+bar*8+b);
                    if(b%2==1)drum(l,r,when,.16,boss?.09f:.039f,1,track*1000+bar*8+b);
                    if(boss||biome==2||biome==3)drum(l,r,when+beat*.5,.08,boss?.05f:.024f,2,track*1000+bar*8+b);
                }
            }
        }
        // Stereo circular delay produces a soft ambience with phase-consistent tails across the loop.
        float[] dl=l.clone(),dr=r.clone();int a=(int)(RATE*beat*.73),b=(int)(RATE*beat*1.17);
        float peak=0;for(int i=0;i<n;i++){
            int ia=(i-a+n)%n,ib=(i-b+n)%n;
            l[i]+=.15f*dr[ia]+.055f*dl[ib];r[i]+=.15f*dl[ia]+.055f*dr[ib];
        }
        // Smooth a tiny boundary interval without changing the authored duration.
        for(int j=0;j<96;j++){float x=(j+1)/96f;int i=n-96+j;l[i]=l[i]*(1-x)+l[0]*x;r[i]=r[i]*(1-x)+r[0]*x;}
        for(int i=0;i<n;i++)peak=Math.max(peak,Math.max(Math.abs(l[i]),Math.abs(r[i])));
        float gain=peak>.01f?.78f/peak:1;short[] pcm=new short[n*2];
        for(int i=0;i<n;i++){pcm[2*i]=(short)Math.round(l[i]*gain*32767);pcm[2*i+1]=(short)Math.round(r[i]*gain*32767);}return pcm;
    }
    private static double freq(int b,int degree,int octave){
        int midi=ROOT[b]+SCALE[b][Math.floorMod(degree,7)]+12*(Math.floorDiv(degree,7)+octave);
        return 440*Math.pow(2,(midi-69)/12.0);
    }
    private static float os(double cycles){return SINE[(int)(cycles*SINE.length)&(SINE.length-1)];}
    private static void note(float[] l,float[] r,double time,double seconds,double f,float volume,float pan,int timbre){
        int start=(int)Math.round(time*RATE),len=Math.max(1,(int)(seconds*RATE));
        float lg=(1-pan)*.6f,rg=(1+pan)*.6f;double inc=f/RATE;
        for(int i=0;i<len;i++){
            double t=i/(double)RATE,p=i*inc;
            double attack=timbre==0?.20:timbre==1?.012:.024,release=timbre==0?.32:.12;
            double env=Math.min(1,t/attack)*Math.min(1,(len-i)/(RATE*release));
            float v;
            switch(timbre){
                case 0:v=.58f*os(p)+.21f*os(p*2)+.13f*os(p*3)+.08f*os(p*1.003+os(t*2.7)*.025);break;
                case 1:v=.72f*os(p)+.21f*os(p*2)+.07f*os(p*4);env*=Math.exp(-1.6*t);break;
                case 2:v=.65f*os(p)+.22f*os(p*2.01)+.13f*os(p*3.98);env*=Math.exp(-3.1*t);break;
                case 3:v=.66f*os(p+os(p*1.5)*.12)+.20f*os(p*3)+.14f*os(p*2);env*=Math.exp(-1.8*t);break;
                default:v=.72f*os(p)+.18f*os(p*2.76)+.1f*os(p*5.31);env*=Math.exp(-4.2*t);break;
            }
            int at=(start+i)%l.length;float val=(float)(v*env*volume);l[at]+=val*lg;r[at]+=val*rg;
        }
    }
    private static void drum(float[] l,float[] r,double time,double dur,float vol,int kind,int seed){
        Random random=new Random(seed);float previous=0;int len=(int)(dur*RATE),start=(int)(time*RATE);
        for(int i=0;i<len;i++){
            double t=i/(double)RATE,env=Math.min(1,i/60f)*Math.exp(-t*(kind==0?18:kind==1?25:55));
            float noise=random.nextFloat()*2-1,high=noise-previous;previous=noise;
            float v=kind==0?os(53*t+3.8*(1-Math.exp(-45*t))):kind==1?.5f*noise+.5f*os(t*155):high*.7f;
            int at=(start+i)%l.length;float val=(float)(v*vol*env);l[at]+=val*.68f;r[at]+=val*(kind==2?.95f:.68f);
        }
    }
    public static short[] effect(int event){
        double seconds=event==4?.44:event==5?.66:event==2?.24:event==6?.36:.13;
        int n=(int)(seconds*RATE);short[] out=new short[n];Random random=new Random(0x44455054L+event);double phase=0;float prev=0;
        for(int i=0;i<n;i++){
            double t=i/(double)RATE,q=i/(double)n,env=Math.min(1,t/.008)*Math.pow(1-q,1.9);double f;
            switch(event){case 1:f=650-420*q;break;case 2:f=220-120*q;break;case 3:f=135-55*q;break;case 4:f=q<.33?392:q<.67?493.88:587.33;break;case 5:f=210-110*q;break;default:f=230+300*q;break;}
            phase+=f/RATE;float noise=random.nextFloat()*2-1,high=noise-prev;prev=noise;
            float v=event==2?.55f*noise+.45f*os(phase):event==3?.22f*noise+.78f*os(phase):event==5?.23f*noise+.77f*os(phase)+.17f*os(phase*.5):event==6?.45f*high+.55f*os(phase):.75f*os(phase)+.22f*os(phase*2);
            out[i]=(short)Math.round(Math.max(-1,Math.min(1,v*env*.72))*32767);
        }return out;
    }
}
