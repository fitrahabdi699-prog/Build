package com.ngnonton.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.*;
import android.widget.FrameLayout;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME = "https://" + HOST + "/index.html";
    private WebView web;
    private FrameLayout root;
    private View fullscreen;
    private SharedPreferences prefs;
    private volatile boolean blockAds = true;
    // Exact host or subdomain only; never match arbitrary URL substrings.
    private static final String[] AD_HOSTS = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "adnxs.com", "adsrvr.org", "popads.net",
        "popcash.net", "propellerads.com", "propellerclick.com",
        "adsterra.com", "adsterra.net", "exoclick.com", "exosrv.com",
        "trafficjunky.net", "juicyads.com", "ad-maven.com", "hilltopads.net"
    };
    private boolean adHost(String host) {
        if (host == null) return false;
        host = host.toLowerCase(Locale.ROOT);
        for (String d : AD_HOSTS) if (host.equals(d) || host.endsWith("." + d)) return true;
        return false;
    }
    private WebResourceResponse response(String mime, InputStream stream) {
        return new WebResourceResponse(mime, "UTF-8", stream);
    }
    private WebResourceResponse empty() {
        return new WebResourceResponse("text/plain", "UTF-8", 204, "No Content",
            Collections.singletonMap("Cache-Control", "no-store"), new ByteArrayInputStream(new byte[0]));
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ng", MODE_PRIVATE);
        blockAds = prefs.getBoolean("blockAds", true);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);
        web = new WebView(this);
        root.addView(web, new FrameLayout.LayoutParams(-1,-1));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSafeBrowsingEnabled(true);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                String host = u.getHost();
                if ("https".equals(u.getScheme()) && HOST.equals(host)) {
                    if ("/__adblock".equals(u.getPath())) {
                        if (req.isForMainFrame()) return empty();
                        String on = u.getQueryParameter("on");
                        if ("0".equals(on) || "1".equals(on)) {
                            blockAds = "1".equals(on);
                            prefs.edit().putBoolean("blockAds", blockAds).apply();
                        }
                        return empty();
                    }
                    String path = u.getPath();
                    if (path == null || path.equals("/")) path = "/index.html";
                    if (path.contains("..") || path.contains("\\")) return empty();
                    String file = path.substring(1);
                    String mime = file.endsWith(".html") ? "text/html" :
                        file.endsWith(".js") ? "application/javascript" :
                        file.endsWith(".css") ? "text/css" :
                        file.endsWith(".png") ? "image/png" :
                        file.endsWith(".webp") ? "image/webp" :
                        file.endsWith(".svg") ? "image/svg+xml" : "application/octet-stream";
                    try { return response(mime, getAssets().open(file)); }
                    catch (IOException e) { return empty(); }
                }
                if (blockAds && adHost(host)) return empty();
                return super.shouldInterceptRequest(view, req);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                String h = u.getHost();
                if (req.isForMainFrame() && req.hasGesture() && "https".equals(u.getScheme())
                        && ("wa.me".equals(h) || "instagram.com".equals(h))) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); }
                    catch (android.content.ActivityNotFoundException ignored) { }
                    return true;
                }
                if (req.isForMainFrame()) return !( "https".equals(u.getScheme()) && HOST.equals(u.getHost()));
                return !"https".equals(u.getScheme()) && !"about".equals(u.getScheme());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onCreateWindow(WebView v, boolean dialog, boolean gesture, android.os.Message msg) {
                // Never create an external popup WebView.
                return false;
            }
            @Override public void onShowCustomView(View view, CustomViewCallback cb) {
                if (fullscreen != null) { cb.onCustomViewHidden(); return; }
                fullscreen = view;
                root.addView(view, new FrameLayout.LayoutParams(-1,-1));
                web.setVisibility(View.GONE);
                view.setTag(cb);
                getWindow().getDecorView().setSystemUiVisibility(5894);
            }
            @Override public void onHideCustomView() {
                if (fullscreen == null) return;
                View v = fullscreen; fullscreen = null;
                root.removeView(v); web.setVisibility(View.VISIBLE);
                getWindow().getDecorView().setSystemUiVisibility(0);
                Object cb = v.getTag();
                if (cb instanceof CustomViewCallback) ((CustomViewCallback)cb).onCustomViewHidden();
            }
        });
        web.loadUrl(HOME);
    }
    @Override public void onBackPressed() {
        if (fullscreen != null) { web.getWebChromeClient().onHideCustomView(); return; }
        web.evaluateJavascript("(function(){var p=document.getElementById('playerModal'),d=document.getElementById('detailModal'); if(p&&p.classList.contains('open')){closePlayer();return true;} if(d&&d.classList.contains('open')){closeModal();return true;} return false;})()", result -> {
            if (!"true".equals(result)) {
                if (web.canGoBack()) web.goBack(); else super.onBackPressed();
            }
        });
    }
    @Override protected void onDestroy() {
        if (web != null) { root.removeView(web); web.destroy(); }
        super.onDestroy();
    }
}
