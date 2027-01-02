package com.wahedpharmacy.pos;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.print.PrintManager;
import android.print.PrintAttributes;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.view.Window;
import android.view.WindowManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    private WebView webView;
    private WebView popupWebView;
    private Dialog popupDialog;

    private void showPdfSavedNotification(String filename, Uri uri) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        String channelId = "wahed_pdf_downloads";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "PDF downloads", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Wahed Pharmacy POS PDF download notifications");
            manager.createNotificationChannel(channel);
        }
        Intent open = new Intent(Intent.ACTION_VIEW);
        open.setDataAndType(uri, "application/pdf");
        open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pending = PendingIntent.getActivity(this, 701, Intent.createChooser(open, "PDF Preview"),
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(this, channelId) : new Notification.Builder(this);
        builder.setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("PDF ডাউনলোড সম্পন্ন")
            .setContentText(filename + " — খুলতে চাপ দিন")
            .setAutoCancel(true)
            .setContentIntent(pending);
        manager.notify((int) (System.currentTimeMillis() & 0x0fffffff), builder.build());
    }

    private final class PdfBridge {
        private final WebView source;
        PdfBridge(WebView source) { this.source = source; }

        @JavascriptInterface
        public void savePdf(String base64, String filename) {
            new Thread(() -> {
                try {
                    byte[] bytes;
                    bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
                    String safeName = filename == null ? "Wahed-Pharmacy.pdf" : filename.replaceAll("[^a-zA-Z0-9._-]", "_");
                    if (!safeName.toLowerCase().endsWith(".pdf")) safeName += ".pdf";
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Downloads.DISPLAY_NAME, safeName);
                    values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Wahed Pharmacy");
                        values.put(MediaStore.Downloads.IS_PENDING, 1);
                    }
                    Uri collection = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        ? MediaStore.Downloads.EXTERNAL_CONTENT_URI
                        : MediaStore.Files.getContentUri("external");
                    Uri uri = getContentResolver().insert(collection, values);
                    if (uri == null) throw new Exception("Downloads folder তৈরি করা যায়নি");
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        if (out == null) throw new Exception("ফাইল লেখা যায়নি");
                        out.write(bytes);
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ContentValues done = new ContentValues();
                        done.put(MediaStore.Downloads.IS_PENDING, 0);
                        getContentResolver().update(uri, done, null, null);
                    }
                    final String notificationName = safeName;
                    runOnUiThread(() -> {
                        showPdfSavedNotification(notificationName, uri);
                        try {
                            Intent viewPdf = new Intent(Intent.ACTION_VIEW);
                            viewPdf.setDataAndType(uri, "application/pdf");
                            viewPdf.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(Intent.createChooser(viewPdf, "PDF Preview"));
                        } catch (Exception openError) {
                            Toast.makeText(MainActivity.this, "PDF Downloads/Wahed Pharmacy-তে সেভ হয়েছে। PDF viewer পাওয়া যায়নি।", Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "PDF সেভ হয়নি: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            }).start();
        }

        @JavascriptInterface
        public void printPage(String title) {
            runOnUiThread(() -> startNativePrint(source, title));
        }
    }

    private void configureWebView(WebView target) {
        WebSettings settings = target.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        target.addJavascriptInterface(new PdfBridge(target), "WahedAndroid");
        target.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            try {
                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                request.setMimeType(mimeType);
                request.addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url));
                request.addRequestHeader("User-Agent", userAgent);
                request.setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType));
                request.setDescription("Wahed Pharmacy download");
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                    URLUtil.guessFileName(url, contentDisposition, mimeType));
                ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(request);
                Toast.makeText(this, "ডাউনলোড শুরু হয়েছে", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "ডাউনলোড শুরু করা যায়নি", Toast.LENGTH_LONG).show();
            }
        });
        target.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, android.os.Message resultMsg) {
                openPopupWindow(resultMsg);
                return true;
            }

            @Override
            public void onCloseWindow(WebView window) {
                closePopupWindow();
            }
        });
        target.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectNativeHelpers(view);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && (host.equals("mdoyaliunnabi-afk.github.io") || host.equals("blob"))) return false;
                if ("about".equals(uri.getScheme()) || "blob".equals(uri.getScheme()) || "data".equals(uri.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) {}
                return true;
            }
        });
    }

    private void injectNativeHelpers(WebView target) {
        String script = "(function(){try{" +
            "if(window.__wahedNativeHooks)return;window.__wahedNativeHooks=true;" +
            "window.print=function(){try{WahedAndroid.printPage(document.title||'Wahed Pharmacy')}catch(e){}};" +
            "var nativeDocWrite=Document.prototype.write;Document.prototype.write=function(){var args=Array.prototype.map.call(arguments,function(v){return String(v).replace(/<\\/head>/i, '<script>window.print=function(){WahedAndroid.printPage(document.title||\\'Wahed Pharmacy\\')}<\\/script></head>')});return nativeDocWrite.apply(this,args)};" +
            "document.addEventListener('click',function(e){" +
            "var a=e.target&&e.target.closest?e.target.closest('a[download]'):null;if(!a)return;" +
            "var h=a.href||'';if(h.indexOf('blob:')!==0)return;e.preventDefault();e.stopImmediatePropagation();" +
            "fetch(h).then(function(r){return r.blob()}).then(function(b){" +
            "var fr=new FileReader();fr.onload=function(){var x=String(fr.result).split(',')[1]||'';WahedAndroid.savePdf(x,a.download||'Wahed-Pharmacy.pdf')};fr.readAsDataURL(b)" +
            "}).catch(function(){alert('PDF ফাইল পড়া যায়নি। আবার চেষ্টা করুন।')});" +
            "},true);" +
            "}catch(e){}})();";
        target.evaluateJavascript(script, null);
    }

    private void openPopupWindow(android.os.Message resultMsg) {
        closePopupWindow();
        popupWebView = new WebView(this);
        configureWebView(popupWebView);
        popupDialog = new Dialog(this);
        popupDialog.setContentView(popupWebView);
        popupDialog.setCancelable(true);
        popupDialog.setCanceledOnTouchOutside(false);
        popupDialog.setOnKeyListener((dialog, keyCode, event) -> {
            if (keyCode == android.view.KeyEvent.KEYCODE_BACK && event.getAction() == android.view.KeyEvent.ACTION_UP) {
                closePopupWindow();
                return true;
            }
            return false;
        });
        popupDialog.setOnDismissListener(d -> {
            if (popupWebView != null) {
                popupWebView.stopLoading();
                popupWebView.destroy();
                popupWebView = null;
            }
            popupDialog = null;
        });
        popupDialog.show();
        popupDialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
        transport.setWebView(popupWebView);
        resultMsg.sendToTarget();
    }

    private void closePopupWindow() {
        if (popupDialog != null && popupDialog.isShowing()) popupDialog.dismiss();
    }

    private void startNativePrint(WebView source, String title) {
        if (source == null || isFinishing() || isDestroyed()) {
            Toast.makeText(this, "Print page পাওয়া যায়নি। আবার চেষ্টা করুন।", Toast.LENGTH_LONG).show();
            return;
        }
        final String jobName = (title == null || title.trim().isEmpty()) ? "Wahed Pharmacy" : title;
        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] started = {false};
        Runnable launchPrint = () -> {
            if (started[0]) return;
            started[0] = true;
            if (isFinishing() || isDestroyed()) return;
            try {
                PrintManager printManager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                if (printManager == null) throw new IllegalStateException("Print service পাওয়া যায়নি");
                PrintAttributes printAttributes = new PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setResolution(new PrintAttributes.Resolution("wahed_pharmacy", "Wahed Pharmacy", 300, 300))
                    .setMinMargins(new PrintAttributes.Margins(250, 250, 250, 250))
                    .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                    .build();
                printManager.print(jobName, source.createPrintDocumentAdapter(jobName), printAttributes);
            } catch (Exception e) {
                Toast.makeText(this, "Print চালু করা যায়নি: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        };
        // Wait until the popup/report WebView has actually drawn its latest content.
        // This prevents Android's print adapter from capturing a blank or stale page.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                source.postVisualStateCallback(1L, new WebView.VisualStateCallback() {
                    @Override
                    public void onComplete(long requestId) { handler.postDelayed(launchPrint, 250); }
                });
                handler.postDelayed(launchPrint, 1800);
            } catch (Exception e) {
                handler.postDelayed(launchPrint, 500);
            }
        } else {
            handler.postDelayed(launchPrint, 500);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 702);
        }
        Window window = getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        window.setStatusBarColor(Color.rgb(91, 33, 182));
        window.getDecorView().setSystemUiVisibility(0);

        webView = new WebView(this);
        setContentView(webView);
        configureWebView(webView);
        webView.clearCache(false);
        webView.loadUrl("https://mdoyaliunnabi-afk.github.io/mons-website/wahed-pharmacy/");
        checkForApkUpdate();
    }

    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_BACK &&
            event.getAction() == android.view.KeyEvent.ACTION_UP) {
            if (popupDialog != null && popupDialog.isShowing()) {
                closePopupWindow();
                return true;
            }
            if (webView != null && webView.canGoBack()) {
                webView.goBack();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (popupDialog != null && popupDialog.isShowing()) {
            closePopupWindow();
            return;
        }
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        super.onBackPressed();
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
                connection.setRequestProperty("User-Agent", "WahedPharmacyPOS");
                if (connection.getResponseCode() != 200) return;
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONArray releases = new JSONArray(body.toString());
                JSONObject latest = null;
                String prefix = "wahed-pos-v";
                for (int i = 0; i < releases.length(); i++) {
                    JSONObject release = releases.getJSONObject(i);
                    String tag = release.optString("tag_name", "");
                    if (!tag.startsWith(prefix)) continue;
                    JSONArray assets = release.optJSONArray("assets");
                    boolean hasApk = false;
                    if (assets != null) {
                        for (int j = 0; j < assets.length(); j++) {
                            if ("WahedPharmacyPOS.apk".equals(assets.getJSONObject(j).optString("name"))) hasApk = true;
                        }
                    }
                    if (hasApk && (latest == null || isNewerVersion(tag, latest.optString("tag_name", "")))) latest = release;
                }
                if (latest != null) {
                    String tag = latest.optString("tag_name", "");
                    SharedPreferences prefs = getSharedPreferences("wahed_update_prefs", MODE_PRIVATE);
                    String dismissedVersion = prefs.getString("dismissed_update_version", "");
                    if (isNewerVersion(tag, BuildConfig.VERSION_NAME) && !tag.equals(dismissedVersion)) {
                        String apkUrl = "https://github.com/mdoyaliunnabi-afk/mons-website/releases/download/" + tag + "/WahedPharmacyPOS.apk";
                        new Handler(Looper.getMainLooper()).post(() -> showApkUpdateDialog(tag, apkUrl));
                    }
                }
            } catch (Exception ignored) {
                // Update checks are optional; the POS remains usable if GitHub is unavailable.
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
            .setMessage("Wahed Pharmacy POS-এর নতুন সংস্করণ " + version + " পাওয়া গেছে। এখন আপডেট করবেন?")
            .setPositiveButton("এখন আপডেট করুন", (dialog, which) -> {
                getSharedPreferences("wahed_update_prefs", MODE_PRIVATE)
                    .edit().putString("dismissed_update_version", version).apply();
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)));
            })
            .setNegativeButton("পরে", (dialog, which) ->
                getSharedPreferences("wahed_update_prefs", MODE_PRIVATE)
                    .edit().putString("dismissed_update_version", version).apply())
            .show();
    }
}
