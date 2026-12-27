package pl.cinderdepths.game;

import java.time.LocalDate;
import java.time.ZoneOffset;

/** All offline clients use the same UTC day, seed, hero and difficulty. */
public final class DailyChallenge {
    public final long day,seed;
    public final Game.Hero hero;
    public final Game.Difficulty difficulty=Game.Difficulty.HARD;
    private DailyChallenge(long day){
        this.day=day;
        long z=day^0x43494e444552L;z=(z^(z>>>30))*0xbf58476d1ce4e5b9L;
        z=(z^(z>>>27))*0x94d049bb133111ebL;seed=z^(z>>>31);
        hero=Game.Hero.values()[Math.floorMod(seed,Game.Hero.values().length)];
    }
    public static DailyChallenge forDay(long day){if(day<0||day>365000)throw new IllegalArgumentException("Invalid day");return new DailyChallenge(day);}
    public static DailyChallenge today(){return forDay(LocalDate.now(ZoneOffset.UTC).toEpochDay());}
    public String label(){return LocalDate.ofEpochDay(day).toString();}
}
