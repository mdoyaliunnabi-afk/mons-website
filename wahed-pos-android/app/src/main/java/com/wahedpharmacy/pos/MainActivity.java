package com.wahedpharmacy.pos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        window.setStatusBarColor(Color.rgb(91, 33, 182));
        window.getDecorView().setSystemUiVisibility(0);

        webView = new WebView(this);
        setContentView(webView);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        // Always fetch the live POS website; do not keep an old HTML page in WebView cache.
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        webView.clearCache(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && host.equals("mdoyaliunnabi-afk.github.io")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) {}
                return true;
            }
        });
        webView.loadUrl("https://mdoyaliunnabi-afk.github.io/mons-website/wahed-pharmacy/");
        checkForApkUpdate();
    }


    private void checkForApkUpdate() {
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://api.github.com/repos/mdoyaliunnabi-afk/mons-website/releases/latest");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(7000);
                connection.setReadTimeout(7000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("User-Agent", "WahedPharmacyPOS");
                if (connection.getResponseCode() != 200) return;
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONObject release = new JSONObject(body.toString());
                String tag = release.optString("tag_name", "");
                String current = BuildConfig.VERSION_NAME;
                if (isNewerVersion(tag, current)) {
                    new Handler(Looper.getMainLooper()).post(() -> showApkUpdateDialog(tag));
                }
            } catch (Exception ignored) {
                // Update checks are optional; the POS remains usable if GitHub is unavailable.
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private boolean isNewerVersion(String tag, String current) {
        String latest = tag.replaceAll("[^0-9.]", "");
        String installed = current.replaceAll("[^0-9.]", "");
        String[] a = latest.split("\\.");
        String[] b = installed.split("\\.");
        try {
            for (int i = 0; i < Math.max(a.length, b.length); i++) {
                int x = i < a.length ? Integer.parseInt(a[i]) : 0;
                int y = i < b.length ? Integer.parseInt(b[i]) : 0;
                if (x != y) return x > y;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private void showApkUpdateDialog(String version) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this)
            .setTitle("নতুন আপডেট পাওয়া গেছে")
            .setMessage("Wahed Pharmacy POS-এর নতুন সংস্করণ " + version + " পাওয়া গেছে। আপডেট করলে আপনার অনলাইন বিক্রি, স্টক বা Supabase-এর তথ্য মুছে যাবে না।")
            .setPositiveButton("এখন আপডেট করুন", (dialog, which) -> {
                Intent intent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/mdoyaliunnabi-afk/mons-website/releases/latest/download/WahedPharmacyPOS.apk"));
                startActivity(intent);
            })
            .setNegativeButton("পরে", null)
            .show();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
