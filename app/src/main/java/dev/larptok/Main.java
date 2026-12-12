package dev.larptok;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebViewFeature;
import java.io.*;
import java.util.concurrent.Executor;
import org.json.JSONObject;

public class Main extends Activity {
    private static final String V2 = "com.v2ray.ang";
    private SharedPreferences prefs;
    private JSONObject options;
    private WebView settings, feed;
    private FrameLayout root;
    private LinearLayout viewer;
    private boolean busy;
    private String feedScript;
    private final Executor ui = new Executor(){
        @Override public void execute(Runnable r){runOnUiThread(r);}
    };

    private ValueCallback<Uri[]> chooser;
    private boolean checking;
    private String tr(String ru,String en,String es){
        int l=options.optInt("lang",0);
        return l==1?en:l==2?es:ru;
    }
    private void channel(String post){
        try{
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://t.me/larptokk"+(post==null?"":"/"+post))));
        }catch(ActivityNotFoundException e){notifyUser("https://t.me/larptokk");}
    }
    private void check(boolean manual){
        if(checking)return;
        checking=true;
        if(manual)notifyUser(tr("Проверяем Telegram…","Checking Telegram…","Consultando Telegram…"));
        new Thread(()->{
            java.net.HttpURLConnection c=null;
            try{
                c=(java.net.HttpURLConnection)new java.net.URL("https://t.me/s/larptokk").openConnection();
                c.setConnectTimeout(7000);
                c.setReadTimeout(7000);
                c.setInstanceFollowRedirects(false);
                c.setRequestProperty("User-Agent","Mozilla/5.0 (Android) LarpTok/0.2.0");
                if(c.getResponseCode()!=200)throw new IOException();
                try(InputStream input=c.getInputStream();ByteArrayOutputStream buf=new ByteArrayOutputStream()){
                    byte[] data=new byte[8192];
                    int n;
                    while((n=input.read(data))!=-1){
                        if(buf.size()+n>1500000)throw new IOException();
                        buf.write(data,0,n);
                    }
                    String[] result=Releases.find(buf.toString("UTF-8"));
                    runOnUiThread(()->{
                        if(isFinishing()||isDestroyed()||(!manual&&!options.optBoolean("updates")))return;
                        if(result[1]!=null)new AlertDialog.Builder(this).setTitle("LarpTok "+result[0])
                            .setMessage(tr("Открыть пост обновления?","Open update post?","¿Abrir el anuncio de actualización?"))
                            .setPositiveButton("Telegram",(d,w)->channel(result[1]))
                            .setNegativeButton(android.R.string.cancel,null).show();
                        else if(manual)notifyUser(tr("Новых версий в последних постах нет","No newer version in recent posts","Sin versiones nuevas en los últimos mensajes"));
                    });
                }
            }catch(Exception e){
                if(manual)runOnUiThread(()->notifyUser(tr("Канал недоступен","Channel unavailable","Canal no disponible")));
            }finally{
                if(c!=null)c.disconnect();
                runOnUiThread(()->checking=false);
            }
        }).start();
    }
    private void finishChoice(Uri selected){
        ValueCallback<Uri[]> callback=chooser;
        chooser=null;
        if(callback!=null)callback.onReceiveValue(selected==null?null:new Uri[]{selected});
    }
    private boolean studioPage(){
        if(feed==null||feed.getUrl()==null)return false;
        Uri u=Uri.parse(feed.getUrl());
        return "https".equals(u.getScheme())&&"www.tiktok.com".equals(u.getHost())&&
            u.getPath()!=null&&(u.getPath().startsWith("/tiktokstudio/")||u.getPath().startsWith("/upload"));
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=81)return;
        Uri file=result==RESULT_OK&&data!=null?data.getData():null;
        try{
            if(file!=null&&"content".equals(file.getScheme())&&studioPage()){
                String mime=getContentResolver().getType(file);
                if(mime!=null&&mime.startsWith("video/")){finishChoice(file);return;}
            }
        }catch(SecurityException ignored){}
        finishChoice(null);
    }
    private String asset(String file){
        try(InputStream input=getAssets().open(file);ByteArrayOutputStream buf=new ByteArrayOutputStream()){
            byte[] data=new byte[8192];
            int n;
            while((n=input.read(data))!=-1) buf.write(data,0,n);
            return buf.toString("UTF-8");
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    private void notifyUser(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private int dp(int size){return Math.round(getResources().getDisplayMetrics().density*size);}
    private void theme(){
        boolean light=options.optBoolean("material");
        int bg=Color.parseColor(light?"#FDF7FF":"#0E100F");
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(light?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
        settings.setBackgroundColor(bg);
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("settings",MODE_PRIVATE);
        try{options=new JSONObject(prefs.getString("ui","{}"));}catch(Exception e){options=new JSONObject();}
        root=new FrameLayout(this);
        setContentView(root);
        settings=new WebView(this);
        root.addView(settings);
        theme();
        WebSettings ws=settings.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setBlockNetworkLoads(true);
        ws.setAllowContentAccess(false);
        ws.setAllowFileAccess(false);
        settings.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
        });
        settings.addJavascriptInterface(new Bridge(),"Larp");
        settings.loadDataWithBaseURL("https://settings.invalid/",asset("index.html"),"text/html","UTF-8",null);
        feedScript=asset("feed.js");
        if(options.optBoolean("updates"))check(false);
    }
    public final class Bridge {
        @JavascriptInterface public String read(){return prefs.getString("ui","{}");}
        @JavascriptInterface public void save(String value){
            runOnUiThread(()->{
                try{
                    JSONObject next=new JSONObject(value);
                    if(next.optBoolean("note")!=options.optBoolean("note")) changeIcon(next.optBoolean("note"));
                    options=next;
                    prefs.edit().putString("ui",options.toString()).apply();
                    theme();
                }catch(Exception e){notifyUser(tr("Не удалось сохранить настройки","Could not save settings","Error al guardar ajustes"));settings.reload();}
            });
        }
        @JavascriptInterface public void open(){runOnUiThread(()->connect(false));}
        @JavascriptInterface public void upload(){runOnUiThread(()->connect(true));}
        @JavascriptInterface public void telegram(){runOnUiThread(()->channel(null));}
        @JavascriptInterface public void updates(){runOnUiThread(()->check(true));}
        @JavascriptInterface public void vpn(){runOnUiThread(()->importLink());}
    }
    private void changeIcon(boolean note){
        PackageManager pm=getPackageManager();
        ComponentName l=new ComponentName(this,"dev.larptok.Larp"),t=new ComponentName(this,"dev.larptok.Note");
        pm.setComponentEnabledSetting(note?t:l,PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(note?l:t,PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
        notifyUser(tr("Значок изменён. Лаунчер может обновиться с задержкой.","Icon changed. Your launcher may take a moment.","Icono cambiado. Puede tardar un momento."));
    }
    private void importLink(){
        int client=options.optInt("client",0);
        String app=client==1?"Happ":client==2?"INCY":"v2rayNG";
        String pkg=client==1?"com.happproxy":client==2?"llc.itdev.incy":V2;
        EditText link=new EditText(this);
        link.setHint("https://… или vless://…");
        link.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        link.setSingleLine(true);
        link.setSaveEnabled(false);
        link.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("VLESS · "+app)
            .setMessage(tr("Отправить ссылку в ","Send the link to ","Enviar el enlace a ")+app+"?").setView(link)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(tr("Передать","Send","Enviar"),null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.setOnDismissListener(x->link.setText(""));
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String url=link.getText().toString().trim();
            Uri u=Uri.parse(url);
            if((!"https".equals(u.getScheme())&&!"vless".equals(u.getScheme()))||u.getHost()==null||url.matches("(?s).*\\s.*")){
                link.setError(tr("Нужна ссылка HTTPS или VLESS","Enter an HTTPS or VLESS link","Introduce un enlace HTTPS o VLESS"));return;
            }
            // UrlSchemeViewModel decodes the query parameter one additional time.
            Uri uri=client==1?Uri.parse("happ://add/"+url)
                :client==2?Uri.parse((url.startsWith("https:")?"incy://import/":"incy://add/")+url)
                :new Uri.Builder().scheme("v2rayng").authority(url.startsWith("https:")?"install-sub":"install-config")
                .appendQueryParameter("url",Uri.encode(url)).build();
            try{
                startActivity(new Intent(Intent.ACTION_VIEW,uri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));
                d.dismiss();
            }catch(ActivityNotFoundException|SecurityException ex){notifyUser(app+tr(" не поддерживает импорт или не установлен"," unavailable or unsupported"," no está disponible"));}
        });
    }
    private void connect(boolean upload){
        if(busy||viewer!=null)return;
        String proxy=options.optString("proxy","");
        busy=true;
        Runnable ready=()->{
            busy=false;
            if(!isFinishing()&&!isDestroyed()&&viewer==null) showFeed(upload);
        };
        try{
            if(!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)){
                if(proxy.isEmpty())ready.run();
                else{busy=false;notifyUser(tr("Прокси не поддерживается. Обновите Android System WebView.","Update Android System WebView for proxy support.","Actualiza Android System WebView para usar el proxy."));}
            }else if(proxy.isEmpty())ProxyController.getInstance().clearProxyOverride(ui,ready);
            else ProxyController.getInstance().setProxyOverride(new ProxyConfig.Builder().addProxyRule(proxy).build(),ui,ready);
        }catch(RuntimeException e){busy=false;notifyUser(tr("Не удалось применить настройки сети. Лента не открыта.","Could not apply network settings.","Error al aplicar ajustes de red."));}
    }
    private static boolean allowed(Uri uri){
        String h=uri.getHost();
        return "https".equals(uri.getScheme())&&h!=null&&(h.equals("tiktok.com")||h.endsWith(".tiktok.com"));
    }
    private void showFeed(boolean upload){
        viewer=new LinearLayout(this);
        viewer.setOrientation(LinearLayout.VERTICAL);
        viewer.setKeepScreenOn(options.optBoolean("awake"));
        boolean light=options.optBoolean("material");
        viewer.setBackgroundColor(Color.parseColor(light?"#FDF7FF":"#0E100F"));
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=new TextView(this);
        title.setText("   LarpTok  ·  tiktok.com");
        title.setTextSize(15);
        title.setTextColor(Color.parseColor(light?"#6750A4":"#C1FA77"));
        row.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        for(String glyph:new String[]{"↻","⚙"}){
            TextView btn=new TextView(this);
            btn.setText(glyph);btn.setTextSize(24);btn.setTextColor(title.getCurrentTextColor());
            btn.setGravity(Gravity.CENTER);
            btn.setContentDescription(glyph.equals("↻")?tr("Обновить","Reload","Recargar"):tr("Настройки LarpTok","LarpTok settings","Ajustes de LarpTok"));
            btn.setOnClickListener(v->{if(glyph.equals("↻"))feed.reload();else closeFeed();});
            row.addView(btn,dp(52),dp(48));
        }
        viewer.addView(row,-1,dp(48));
        feed=new WebView(this);
        viewer.addView(feed,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(viewer);
        settings.setVisibility(View.GONE);
        WebSettings ws=feed.getSettings();
        ws.setAllowFileAccess(false);ws.setAllowContentAccess(false);
        ws.setDomStorageEnabled(true);ws.setJavaScriptEnabled(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        ws.setMediaPlaybackRequiresUserGesture(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(feed,false);
        if(upload){
            ws.setUserAgentString("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");
            ws.setUseWideViewPort(true);
            ws.setLoadWithOverviewMode(true);
            ws.setBuiltInZoomControls(true);
            ws.setDisplayZoomControls(false);
        }
        feed.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(!upload||!studioPage()||w!=feed||chooser!=null)return false;
                chooser=cb;
                try{
                    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*")
                        .addCategory(Intent.CATEGORY_OPENABLE),81);
                }catch(ActivityNotFoundException e){finishChoice(null);}
                return true;
            }
        });
        feed.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest req){
                return req.isForMainFrame()&&!allowed(req.getUrl());
            }
            @Override public void onReceivedError(WebView w,WebResourceRequest req,WebResourceError e){
                if(req.isForMainFrame()&&feed==w) notifyUser(tr("Лента недоступна. Проверьте сеть и настройки прокси.","Check your network and proxy.","Revisa la red y el proxy."));
            }
            @Override public void onPageFinished(WebView w,String url){
                if(upload||feed!=w||!allowed(Uri.parse(url)))return;
                try{
                    // Only display preferences may enter the page. Never include proxy settings.
                    JSONObject display=new JSONObject();
                    for(String key:new String[]{"actions","caption","bars","promo","mute","skip"})display.put(key,options.optBoolean(key));
                    if(options.optBoolean("skip"))display.put("rules",options.optString("rules",""));
                    display.put("speed",options.optDouble("speed",1));
                    w.evaluateJavascript(feedScript+"("+display.toString()+")",null);
                }catch(Exception e){notifyUser(tr("Настройки ленты не применены","Could not apply feed settings","Error al aplicar ajustes de vídeos"));}
            }
        });
        feed.loadUrl(upload?"https://www.tiktok.com/tiktokstudio/upload":"https://www.tiktok.com/");
    }
    private void closeFeed(){
        if(feed==null)return;
        finishChoice(null);
        root.removeView(viewer);viewer.removeView(feed);
        feed.stopLoading();feed.destroy();
        viewer=null;feed=null;settings.setVisibility(View.VISIBLE);
    }
    @Override public void onBackPressed(){
        if(feed!=null){if(feed.canGoBack())feed.goBack();else closeFeed();}
        else settings.evaluateJavascript("back()",v->{if(!"true".equals(v))finish();});
    }
    @Override protected void onPause(){if(feed!=null)feed.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();if(feed!=null)feed.onResume();}
    @Override protected void onDestroy(){
        closeFeed();root.removeView(settings);settings.destroy();super.onDestroy();
    }
}
