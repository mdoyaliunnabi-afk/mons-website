package com.wahedpharmacy.customer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import org.json.JSONArray;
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
        window.setStatusBarColor(Color.rgb(11, 52, 112));
        window.getDecorView().setSystemUiVisibility(0);
        webView = new WebView(this);
        setContentView(webView);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        webView.clearCache(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && (host.equals("mdoyaliunnabi-afk.github.io") || host.endsWith(".github.io"))) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) {}
                return true;
            }
        });
        webView.loadUrl("https://mdoyaliunnabi-afk.github.io/mons-website/wahed-pharmacy/customer-app/");
        checkForApkUpdate();
    }

    private void checkForApkUpdate() {
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://api.github.com/repos/mdoyaliunnabi-afk/mons-website/releases?per_page=100");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("User-Agent", "WahedPharmacyCustomer");
                if (connection.getResponseCode() != 200) return;
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONArray releases = new JSONArray(body.toString());
                JSONObject latest = null;
                String prefix = "wahed-customer-v";
                for (int i = 0; i < releases.length(); i++) {
                    JSONObject release = releases.getJSONObject(i);
                    String tag = release.optString("tag_name", "");
                    if (!tag.startsWith(prefix)) continue;
                    JSONArray assets = release.optJSONArray("assets");
                    boolean hasApk = false;
                    if (assets != null) {
                        for (int j = 0; j < assets.length(); j++) {
                            if ("WahedPharmacy.apk".equals(assets.getJSONObject(j).optString("name"))) hasApk = true;
                        }
                    }
                    if (hasApk && (latest == null || isNewerVersion(tag, latest.optString("tag_name", "")))) latest = release;
                }
                if (latest != null) {
                    String tag = latest.optString("tag_name", "");
                    if (isNewerVersion(tag, BuildConfig.VERSION_NAME)) {
                        String apkUrl = "https://github.com/mdoyaliunnabi-afk/mons-website/releases/download/" + tag + "/WahedPharmacy.apk";
                        new Handler(Looper.getMainLooper()).post(() -> showApkUpdateDialog(tag, apkUrl));
                    }
                }
            } catch (Exception ignored) {
                // Update checks are optional; the customer app remains usable if GitHub is unavailable.
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private boolean isNewerVersion(String first, String second) {
        String[] a = first.replaceAll("[^0-9.]", "").split("\\.");
        String[] b = second.replaceAll("[^0-9.]", "").split("\\.");
        try {
            for (int i = 0; i < Math.max(a.length, b.length); i++) {
                int x = i < a.length ? Integer.parseInt(a[i]) : 0;
                int y = i < b.length ? Integer.parseInt(b[i]) : 0;
                if (x != y) return x > y;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private void showApkUpdateDialog(String version, String apkUrl) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this)
            .setTitle("নতুন আপডেট পাওয়া গেছে")
            .setMessage("Wahed Pharmacy Customer App-এর নতুন সংস্করণ " + version + " পাওয়া গেছে। এখন আপডেট করবেন?")
            .setPositiveButton("এখন আপডেট করুন", (dialog, which) ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl))))
            .setNegativeButton("পরে", null)
            .show();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
