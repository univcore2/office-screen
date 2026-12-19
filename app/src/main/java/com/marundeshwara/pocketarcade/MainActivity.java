package com.marundeshwara.pocketarcade;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.graphics.Color;
import android.net.Uri;
import android.util.AtomicFile;
import android.util.Base64;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebChromeClient;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import org.json.JSONObject;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashSet;
import android.text.TextUtils;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class MainActivity extends Activity {
    private WebView game;
    private static final String NES_URL="file:///android_asset/nes.html";
    private static final String ARCADE_URL="file:///android_asset/arcade.html";
    private static final int PICK_ROM=73, PICK_MOVIE=74, MAX_ROM=4*1024*1024, MAX_MOVIE=8*1024*1024, MAX_ITEM=12*1024*1024;
    private int pendingSlot=-1;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp=getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        game=new WebView(this);
        game.setBackgroundColor(Color.rgb(7,11,23));
        game.setOverScrollMode(View.OVER_SCROLL_NEVER);
        game.setVerticalScrollBarEnabled(false);
        game.setHorizontalScrollBarEnabled(false);
        game.getSettings().setJavaScriptEnabled(true);
        game.getSettings().setAllowContentAccess(false);
        game.getSettings().setAllowFileAccess(false);
        game.getSettings().setBlockNetworkLoads(true);
        game.getSettings().setMediaPlaybackRequiresUserGesture(true);
        game.addJavascriptInterface(new ArcadeBridge(),"AndroidArcade");
        game.setWebChromeClient(new WebChromeClient());
        game.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
            @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return true;}
        });
        setContentView(game);
        game.loadUrl(NES_URL);
        immersive();
    }

    private File itemFile(String key) throws IOException {
        if(key==null || !key.matches("meta|movie_temp|rom[01]|clip_[a-zA-Z0-9_-]{1,64}")) throw new IOException("Invalid item key");
        File folder=new File(getFilesDir(),"nes");
        if(!folder.exists() && !folder.mkdirs()) throw new IOException("Storage unavailable");
        return new File(folder,key+".json");
    }

    private final class ArcadeBridge {
        @JavascriptInterface public String loadItem(String key){
            try{
                AtomicFile item=new AtomicFile(itemFile(key));
                if(!item.getBaseFile().exists()) return "";
                byte[] bytes=item.readFully();
                if(bytes.length>MAX_ITEM) return "";
                return new String(bytes,StandardCharsets.UTF_8);
            }catch(Exception e){return "";}
        }
        @JavascriptInterface public boolean saveItem(String key,String value){
            FileOutputStream out=null; AtomicFile item=null;
            try{
                if(value==null || value.length()>MAX_ITEM) return false;
                byte[] bytes=value.getBytes(StandardCharsets.UTF_8);
                if(bytes.length>MAX_ITEM) return false;
                item=new AtomicFile(itemFile(key));
                out=item.startWrite();out.write(bytes);item.finishWrite(out);return true;
            }catch(Exception e){if(item!=null && out!=null)item.failWrite(out);return false;}
        }
        @JavascriptInterface public boolean deleteItem(String key){
            try{new AtomicFile(itemFile(key)).delete();return true;}catch(Exception e){return false;}
        }
        @JavascriptInterface public void pickRom(int slot){pick(slot,PICK_ROM);}
        @JavascriptInterface public void pickMovie(int slot){pick(slot,PICK_MOVIE);}
        private void pick(int slot,int request){
            if(slot<0||slot>1)return;
            runOnUiThread(()->{
                if(pendingSlot!=-1)return;
                pendingSlot=slot;
                try{
                    Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    pick.addCategory(Intent.CATEGORY_OPENABLE);
                    pick.setType("*/*");
                    startActivityForResult(pick,request);
                }catch(Exception e){
                    pendingSlot=-1;
                    if(request==PICK_ROM)sendRom(slot,"","Cannot open the file picker.");
                    else sendMovie(slot,"Cannot open the file picker.");
                }
            });
        }
        @JavascriptInterface public String getRomHashes(int slot){
            if(slot<0||slot>1)return "";
            try{
                byte[] rom=Base64.decode(loadItem("rom"+slot),Base64.DEFAULT);
                if(rom.length<16)return "";
                LinkedHashSet<String> hashes=new LinkedHashSet<>();
                hashes.add(md5(rom));
                hashes.add(md5(Arrays.copyOfRange(rom,16,rom.length)));
                int offset=16+(((rom[6]&4)!=0)?512:0);
                if(offset<=rom.length){
                    hashes.add(md5(Arrays.copyOfRange(rom,offset,rom.length)));
                    int size=(rom[4]&255)*16384+(rom[5]&255)*8192;
                    if(size>0&&offset+size<=rom.length)hashes.add(md5(Arrays.copyOfRange(rom,offset,offset+size)));
                }
                return TextUtils.join(",",hashes);
            }catch(Exception e){return "";}
        }
        private String md5(byte[] bytes)throws Exception{
            byte[] d=MessageDigest.getInstance("MD5").digest(bytes);
            StringBuilder b=new StringBuilder(32);
            for(byte x:d)b.append(String.format(java.util.Locale.US,"%02x",x&255));
            return b.toString();
        }
        @JavascriptInterface public void openArcade(){runOnUiThread(()->{if(game!=null)game.loadUrl(ARCADE_URL);});}
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=PICK_ROM&&requestCode!=PICK_MOVIE)return;
        final int slot=pendingSlot;pendingSlot=-1;
        if(slot<0)return;
        final boolean movie=requestCode==PICK_MOVIE;
        if(resultCode!=RESULT_OK||data==null||data.getData()==null){
            if(movie)sendMovie(slot,"Import cancelled.");
            else sendRom(slot,"","Import cancelled.");
            return;
        }
        final Uri uri=data.getData();final int cap=movie?MAX_MOVIE:MAX_ROM;
        new Thread(()->{
            try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                if(in==null)throw new IOException("Cannot read the selected file.");
                byte[] chunk=new byte[16384];int n;
                while((n=in.read(chunk))!=-1){if(out.size()+n>cap)throw new IOException(movie?"Movie is larger than 8 MB.":"ROM is larger than 4 MB.");out.write(chunk,0,n);}
                byte[] raw=out.toByteArray();
                if(movie){
                    if(!new ArcadeBridge().saveItem("movie_temp",new String(raw,StandardCharsets.UTF_8)))throw new IOException("Unable to read movie into private storage.");
                    sendMovie(slot,"");
                }else{
                    if(raw.length<16||raw[0]!=0x4e||raw[1]!=0x45||raw[2]!=0x53||raw[3]!=0x1a)throw new IOException("Please choose an uncompressed .nes ROM.");
                    sendRom(slot,Base64.encodeToString(raw,Base64.NO_WRAP),"");
                }
            }catch(Exception e){
                String message=e.getMessage()==null?"Unable to import file.":e.getMessage();
                if(movie)sendMovie(slot,message);else sendRom(slot,"",message);
            }
        },"arcade-import").start();
    }
    private void sendMovie(int slot,String error){
        runOnUiThread(()->{if(game!=null)game.evaluateJavascript("window.onMoviePicked && window.onMoviePicked("+slot+","+JSONObject.quote(error)+")",null);});
    }
    private void sendRom(int slot,String rom,String error){
        runOnUiThread(()->{if(game!=null)game.evaluateJavascript("window.onRomPicked && window.onRomPicked("+slot+","+JSONObject.quote(rom)+","+JSONObject.quote(error)+")",null);});
    }

    private void immersive(){
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c=getWindow().getInsetsController();
            if(c!=null){c.hide(WindowInsets.Type.statusBars()|WindowInsets.Type.navigationBars());c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);}
        }else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)immersive();}
    @Override protected void onPause(){if(game!=null){game.evaluateJavascript("window.onNativePause && window.onNativePause()",null);game.onPause();game.pauseTimers();}super.onPause();}
    @Override protected void onResume(){super.onResume();if(game!=null){game.resumeTimers();game.onResume();}immersive();}
    @Override public void onBackPressed(){
        if(game==null){super.onBackPressed();return;}
        if(ARCADE_URL.equals(game.getUrl())){game.loadUrl(NES_URL);return;}
        game.evaluateJavascript("window.onNativeBack ? window.onNativeBack() : false",result->{if(!"true".equals(result))super.onBackPressed();});
    }
    @Override protected void onDestroy(){if(game!=null){game.removeJavascriptInterface("AndroidArcade");game.stopLoading();game.destroy();game=null;}super.onDestroy();}
}

