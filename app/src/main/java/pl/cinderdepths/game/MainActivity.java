package pl.cinderdepths.game;

import android.app.*;
import android.content.*;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.text.InputFilter;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.regex.*;

public final class MainActivity extends Activity {
    private GameView view;
    private final ExecutorService updates=Executors.newSingleThreadExecutor();
    private boolean checking=false;
    private static final String REPO="https://github.com/Wojtekadamski/CinderDepths";
    private static final String API="https://api.github.com/repos/Wojtekadamski/CinderDepths/releases?per_page=20";
    private static final Pattern TAG=Pattern.compile("v[0-9]+\\.[0-9]+\\.[0-9]+(?:-alpha|-beta)?-build([0-9]+)");
    @Override public void onCreate(Bundle state){
        super.onCreate(state);setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);immersive();
        view=new GameView(this);setContentView(view);
        long now=System.currentTimeMillis(),last=getPreferences(MODE_PRIVATE).getLong("lastUpdate",0);
        if(now-last>24*60*60*1000L)checkUpdates(false);
    }
    private void immersive(){getWindow().getDecorView().setSystemUiVisibility(
        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|
        View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus){immersive();if(view!=null)view.returnedFromDialog();}}
    @Override protected void onResume(){super.onResume();if(view!=null)view.resumeAudio();}
    @Override protected void onPause(){super.onPause();if(view!=null)view.suspend();}
    @Override protected void onDestroy(){updates.shutdownNow();if(view!=null)view.dispose();super.onDestroy();}
    @Override public void onBackPressed(){if(view!=null)view.back();else super.onBackPressed();}
    void editName(String old){
        EditText name=new EditText(this);name.setSingleLine(true);name.setText(old);name.setHint("np. Ash");name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(18)});
        new AlertDialog.Builder(this).setTitle("Imię postaci").setView(name).setPositiveButton("Zapisz",(d,w)->view.nameChanged(name.getText().toString())).setNegativeButton("Anuluj",null).setOnDismissListener(d->view.returnedFromDialog()).show();
    }
    private boolean profileWritable=true;
    MetaProfile loadProfile(){
        File f=new File(getFilesDir(),"profile.cdp");
        try{if(!f.isFile())return new MetaProfile();if(f.length()>65536)throw new IOException("Profile too large");return MetaProfile.decode(java.nio.file.Files.readAllBytes(f.toPath()));}
        catch(IOException e){
            File backup=new File(getFilesDir(),"profile.corrupt."+System.currentTimeMillis());
            profileWritable=f.renameTo(backup);
            notice(profileWritable?"Nie udało się odczytać profilu. Zachowano kopię; rozpoczynam nowy profil.":"Nie udało się odczytać profilu. Oryginał zachowano bez nadpisywania.");
            return new MetaProfile();
        }
    }
    boolean storeProfile(byte[] data){
        if(!profileWritable||data.length>65536)return false;
        File file=new File(getFilesDir(),"profile.cdp"),tmp=new File(getFilesDir(),"profile.tmp");
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);out.getFD().sync();}
            try{java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}
            catch(java.nio.file.AtomicMoveNotSupportedException e){java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
            return true;
        }catch(IOException e){tmp.delete();return false;}
    }
    private File checkpointFile(){return new File(getFilesDir(),"checkpoint.cdr");}
    boolean hasCheckpoint(){return checkpointFile().isFile();}
    byte[] readCheckpoint() throws IOException{
        File file=checkpointFile();if(!file.isFile()||file.length()>RunSave.MAX_BYTES)throw new IOException("Invalid checkpoint");
        return java.nio.file.Files.readAllBytes(file.toPath());
    }
    boolean storeCheckpoint(byte[] bytes){
        File file=checkpointFile(),tmp=new File(getFilesDir(),"checkpoint.tmp");
        try{
            if(bytes.length>RunSave.MAX_BYTES)return false;
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);out.getFD().sync();}
            try{java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}
            catch(java.nio.file.AtomicMoveNotSupportedException e){java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
            return true;
        }catch(IOException e){tmp.delete();return false;}
    }
    void deleteCheckpoint(){checkpointFile().delete();}
    void notice(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    void confirmNewRun(Runnable start){new AlertDialog.Builder(this).setTitle("Rozpocząć nową wyprawę?").setMessage("Obecny zapis zostanie zastąpiony.").setPositiveButton("Rozpocznij",(d,w)->start.run()).setNegativeButton("Anuluj",null).show();}
    void confirmAbandon(Runnable exit){new AlertDialog.Builder(this).setTitle("Porzucić wyprawę?").setMessage("Utracisz bieżący zapis. Rekord zostanie zachowany.").setPositiveButton("Porzuć",(d,w)->exit.run()).setNegativeButton("Anuluj",null).show();}
    private long buildCode(){try{PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);return android.os.Build.VERSION.SDK_INT>=28?info.getLongVersionCode():info.versionCode;}catch(Exception e){return 1;}}
    void checkUpdates(boolean manual){
        if(checking)return;checking=true;getPreferences(MODE_PRIVATE).edit().putLong("lastUpdate",System.currentTimeMillis()).apply();
        if(manual)Toast.makeText(this,"Sprawdzanie wydania…",Toast.LENGTH_SHORT).show();
        long installed=buildCode();
        updates.execute(()->{
            String candidate=null,label=null;String error=null;HttpURLConnection con=null;
            try{
                con=(HttpURLConnection)new URL(API).openConnection();con.setInstanceFollowRedirects(false);con.setConnectTimeout(10000);con.setReadTimeout(10000);
                con.setRequestProperty("Accept","application/vnd.github+json");con.setRequestProperty("User-Agent","CinderDepths-Android");
                if(con.getResponseCode()!=200)throw new IOException("HTTP "+con.getResponseCode());
                String body;try(InputStream in=con.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>1024*1024)throw new IOException("Oversized response");out.write(b,0,n);}body=out.toString(StandardCharsets.UTF_8.name());
                }
                JSONArray list=new JSONArray(body);long highest=installed;
                for(int i=0;i<list.length();i++){
                    JSONObject r=list.getJSONObject(i);if(r.optBoolean("draft"))continue;
                    String tag=r.optString("tag_name");Matcher m=TAG.matcher(tag);if(!m.matches())continue;long code;try{code=Long.parseLong(m.group(1));}catch(NumberFormatException e){continue;}if(code<=highest)continue;
                    JSONArray assets=r.optJSONArray("assets");if(assets==null)continue;String exact=REPO+"/releases/download/"+tag+"/CinderDepths.apk";
                    for(int j=0;j<assets.length();j++){JSONObject a=assets.getJSONObject(j);if(a.optString("name").equals("CinderDepths.apk")&&exact.equals(a.optString("browser_download_url"))){candidate=exact;label=tag;highest=code;break;}}
                }
            }catch(Exception e){error="Nie udało się sprawdzić aktualizacji. Sprawdź internet lub GitHub.";}finally{if(con!=null)con.disconnect();}
            final String next=candidate,tag=label,err=error;
            runOnUiThread(()->{
                checking=false;if(isFinishing()||isDestroyed())return;
                if(next!=null){view.suspend();new AlertDialog.Builder(this).setTitle("Nowa wersja Cinder Depths").setMessage(tag+" jest dostępna. Pobierz APK z GitHuba i zainstaluj jako aktualizację, bez odinstalowywania gry.").setPositiveButton("Pobierz",(d,w)->open(next)).setNegativeButton("Później",null).show();}
                else if(manual){new AlertDialog.Builder(this).setTitle("Aktualizacje").setMessage(err==null?"Nie ma nowszego wydania APK.":err).setPositiveButton("OK",null).setNeutralButton("GitHub",(d,w)->open(REPO+"/releases")).show();}
            });
        });
    }
    private void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){Toast.makeText(this,"Brak przeglądarki",Toast.LENGTH_SHORT).show();}}
}
