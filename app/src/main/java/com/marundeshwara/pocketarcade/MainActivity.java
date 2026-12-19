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
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class MainActivity extends Activity {
    private WebView game;
    private static final String NES_URL="file:///android_asset/nes.html";
    private static final String ARCADE_URL="file:///android_asset/arcade.html";
    private static final int PICK_ROM=73, MAX_ROM=4*1024*1024, MAX_ITEM=12*1024*1024;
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
        game.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
            @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return true;}
        });
        setContentView(game);
        game.loadUrl(NES_URL);
        immersive();
    }

    private File itemFile(String key) throws IOException {
        if(key==null || !key.matches("meta|rom[01]|clip_[a-zA-Z0-9_-]{1,64}")) throw new IOException("Invalid item key");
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
        @JavascriptInterface public void pickRom(int slot){
            if(slot<0||slot>1)return;
            runOnUiThread(()->{
                if(pendingSlot!=-1)return;
                pendingSlot=slot;
                try{
                    Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    pick.addCategory(Intent.CATEGORY_OPENABLE);
                    pick.setType("*/*");
                    startActivityForResult(pick,PICK_ROM);
                }catch(Exception e){pendingSlot=-1;sendRom(slot,"","Cannot open the file picker.");}
            });
        }
        @JavascriptInterface public void openArcade(){runOnUiThread(()->{if(game!=null)game.loadUrl(ARCADE_URL);});}
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=PICK_ROM)return;
        final int slot=pendingSlot;pendingSlot=-1;
        if(slot<0)return;
        if(resultCode!=RESULT_OK||data==null||data.getData()==null){sendRom(slot,"","Import cancelled.");return;}
        final Uri uri=data.getData();
        new Thread(()->{
            try(InputStream in=getContentResolver().openInputStream(uri); ByteArrayOutputStream out=new ByteArrayOutputStream()){
                if(in==null)throw new IOException("Cannot read the selected file.");
                byte[] chunk=new byte[16384];int n;
                while((n=in.read(chunk))!=-1){if(out.size()+n>MAX_ROM)throw new IOException("ROM is larger than 4 MB.");out.write(chunk,0,n);}
                byte[] raw=out.toByteArray();
                if(raw.length<16||raw[0]!=0x4e||raw[1]!=0x45||raw[2]!=0x53||raw[3]!=0x1a)throw new IOException("Please choose an uncompressed .nes ROM.");
                sendRom(slot,Base64.encodeToString(raw,Base64.NO_WRAP),"");
            }catch(Exception e){sendRom(slot,"",e.getMessage()==null?"Unable to import ROM.":e.getMessage());}
        },"rom-import").start();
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
