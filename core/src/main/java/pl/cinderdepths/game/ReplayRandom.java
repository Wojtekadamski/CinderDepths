package pl.cinderdepths.game;
import java.util.Random;
/** Portable SplitMix64 state, persisted as a single signed 64-bit value. Not cryptographic. */
final class ReplayRandom extends Random {
    private long state;
    ReplayRandom(long seed){super(0);state=seed;}
    long state(){return state;}
    @Override public synchronized void setSeed(long seed){state=seed;}
    @Override protected synchronized int next(int bits){
        long z=(state+=0x9E3779B97F4A7C15L);
        z=(z^(z>>>30))*0xBF58476D1CE4E5B9L;
        z=(z^(z>>>27))*0x94D049BB133111EBL;
        z^=z>>>31;return (int)(z>>>(64-bits));
    }
}
