package pl.cinderdepths.game;

import java.io.IOException;
import java.util.Arrays;
import java.util.Base64;

/** Conflict planner for future authenticated transport; never mutates a run. */
public final class CloudMerge {
    private CloudMerge(){}
    public enum Choice { SAME, UPLOAD_LOCAL, DOWNLOAD_CLOUD, CHOOSE_RUN }
    public static final class Snapshot {
        public final long revision;
        public final int bestClassic,bestEndless;
        private final byte[] checkpoint;
        public Snapshot(long revision,int bestClassic,int bestEndless,byte[] checkpoint)throws IOException{
            if(revision<0||bestClassic<0||bestEndless<0)throw new IOException("Invalid cloud metadata");
            if(checkpoint!=null)RunSave.decode(checkpoint);
            this.revision=revision;this.bestClassic=bestClassic;this.bestEndless=bestEndless;this.checkpoint=checkpoint==null?null:checkpoint.clone();
        }
        public byte[] run(){return checkpoint==null?null:checkpoint.clone();}
        public String encodedRun(){return checkpoint==null?null:Base64.getEncoder().encodeToString(checkpoint);}
        public static byte[] decodeRun(String data)throws IOException{
            if(data==null)return null;if(data.length()>87384)throw new IOException("Cloud save too large");
            try{byte[] bytes=Base64.getDecoder().decode(data);RunSave.decode(bytes);return bytes;}catch(IllegalArgumentException e){throw new IOException("Invalid cloud encoding",e);}
        }
    }
    public static final class Plan {
        public final Choice choice;public final int bestClassic,bestEndless;public final long expectedRevision;
        Plan(Choice c,Snapshot local,Snapshot remote){choice=c;bestClassic=Math.max(local.bestClassic,remote.bestClassic);bestEndless=Math.max(local.bestEndless,remote.bestEndless);expectedRevision=remote.revision;}
    }
    /** A null base means first sync. A real base may hold a null checkpoint (tombstone). */
    public static Plan plan(Snapshot local,Snapshot remote,Snapshot base){
        if(Arrays.equals(local.checkpoint,remote.checkpoint))return new Plan(Choice.SAME,local,remote);
        if(base==null){
            if(remote.revision==0)return new Plan(Choice.UPLOAD_LOCAL,local,remote);
            if(local.checkpoint==null&&remote.checkpoint!=null)return new Plan(Choice.DOWNLOAD_CLOUD,local,remote);
            return new Plan(Choice.CHOOSE_RUN,local,remote);
        }
        boolean localChanged=!Arrays.equals(local.checkpoint,base.checkpoint),remoteChanged=!Arrays.equals(remote.checkpoint,base.checkpoint);
        return new Plan(localChanged&&remoteChanged?Choice.CHOOSE_RUN:localChanged?Choice.UPLOAD_LOCAL:Choice.DOWNLOAD_CLOUD,local,remote);
    }
}
