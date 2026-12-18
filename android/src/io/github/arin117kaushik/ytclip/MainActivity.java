package io.github.arin117kaushik.ytclip;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Sniply page in an app window. The page is served by app.py, which this app runs on the
 * Python, yt-dlp and ffmpeg it carries inside (from youtubedl-android). Nothing else to install.
 */
public class MainActivity extends Activity {
    // Not 8765: that one belongs to the Termux version, which may still be running on the same phone.
    static final String HOME = "http://127.0.0.1:8770/";
    static final int WAIT_TRIES = 80;  // about a minute; the very first start unpacks Python
    static Process server;  // one per app process, survives the window being recreated

    final Handler handler = new Handler(Looper.getMainLooper());
    WebView web;
    String target = HOME;
    int tries;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);  // the page remembers quality and format
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) waitForServer();
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if ("127.0.0.1".equals(url.getHost())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, url));  // other links open in the browser
                return true;
            }
        });
        setContentView(web);
        readShare(getIntent());
        if (Build.VERSION.SDK_INT <= 29
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        }
        keepAlive();
        start();
    }

    /** A running service tells Android this app is busy, so a long download is not frozen or killed in the background. */
    void keepAlive() {
        Intent service = new Intent(this, KeepAliveService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
            else startService(service);
        } catch (RuntimeException refused) {
            // Without it the app still works while it stays on screen.
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readShare(intent);
        tries = 0;
        web.loadUrl(target);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    /** A link shared from YouTube or Instagram becomes ?url=... on the page, which fills it in. */
    void readShare(Intent intent) {
        target = HOME;
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        Matcher link = Pattern.compile("https?://\\S+").matcher(text == null ? "" : text);
        if (link.find()) target = HOME + "?url=" + Uri.encode(link.group());
    }

    void start() {
        if (alive(server)) {
            web.loadUrl(target);
            return;
        }
        show("Getting Sniply ready", "The first start takes about half a minute.");
        new Thread(() -> {
            try {
                startServer();
                handler.post(() -> { tries = 0; web.loadUrl(target); });
            } catch (Exception e) {
                handler.post(() -> show("Sniply could not start", String.valueOf(e)));
            }
        }).start();
    }

    /** Unpacks the bundled programs (first start only), then runs app.py on the bundled Python. */
    void startServer() throws Exception {
        YoutubeDL.getInstance().init(getApplication());
        FFmpeg.getInstance().init(getApplication());
        updateYtDlp();
        File code = new File(getFilesDir(), "sniply");
        copyAssets(getAssets(), "sniply", code);  // every start, so an update always runs the new code

        String bin = getApplicationInfo().nativeLibraryDir;
        File packages = new File(getNoBackupFilesDir(), "youtubedl-android/packages");
        String python = new File(packages, "python/usr").getPath();
        ProcessBuilder pb = new ProcessBuilder(bin + "/libpython.so", new File(code, "sniply_android.py").getPath(),
                "--no-browser", "--port", "8770");
        Map<String, String> env = pb.environment();
        // The same environment youtubedl-android gives yt-dlp.
        env.put("LD_LIBRARY_PATH", python + "/lib:" + packages + "/ffmpeg/usr/lib");
        env.put("SSL_CERT_FILE", python + "/etc/tls/cert.pem");
        env.put("PYTHONHOME", python);
        env.put("HOME", getFilesDir().getPath());
        env.put("TMPDIR", getCacheDir().getPath());
        env.put("SNIPLY_BIN", bin);
        env.put("SNIPLY_YTDLP", new File(getNoBackupFilesDir(), "youtubedl-android/yt-dlp/yt-dlp").getPath());
        pb.redirectErrorStream(true);
        pb.redirectOutput(new File(getFilesDir(), "server.log"));
        server = pb.start();
    }

    /**
     * YouTube changes every few weeks and the yt-dlp bundled in the app goes stale, which makes every
     * download route fail. This fetches the newest release (a quick no-op when already current) before
     * the server starts, but never holds the start-up for more than 30 seconds.
     */
    void updateYtDlp() {
        Thread update = new Thread(() -> {
            try {
                YoutubeDL.getInstance().updateYoutubeDL(getApplication(), YoutubeDL.UpdateChannel._STABLE);
            } catch (Exception offline) {
                // No network or GitHub is slow. The bundled copy still works for a while.
            }
        });
        update.start();
        try {
            update.join(30000);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    static void copyAssets(AssetManager assets, String from, File to) throws IOException {
        String[] names = assets.list(from);
        if (names == null || names.length == 0) {  // a file
            to.getParentFile().mkdirs();
            try (InputStream in = assets.open(from); OutputStream out = new FileOutputStream(to)) {
                byte[] buf = new byte[65536];
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            }
            return;
        }
        for (String name : names) copyAssets(assets, from + "/" + name, new File(to, name));
    }

    void waitForServer() {
        tries += 1;
        if (server != null && !alive(server)) {
            show("Sniply stopped", "Close the app fully and open it again.");
            return;
        }
        if (tries > WAIT_TRIES) {
            show("Sniply is taking too long", "Close the app fully and open it again.");
            return;
        }
        show("Getting Sniply ready", "The first start takes about half a minute.");
        handler.postDelayed(() -> web.loadUrl(target), 750);
    }

    static boolean alive(Process p) {  // Process.isAlive() needs Android 8
        if (p == null) return false;
        try {
            p.exitValue();
            return false;
        } catch (IllegalThreadStateException running) {
            return true;
        }
    }

    void show(String title, String detail) {
        web.loadDataWithBaseURL(null,
            "<meta name=viewport content='width=device-width'>"
            + "<body style='background:#000;color:#fff;font:16px/1.5 sans-serif;padding:24px'>"
            + "<h2>" + Html.escapeHtml(title) + "</h2><p style='color:#a1a7b0'>" + Html.escapeHtml(detail) + "</p>",
            "text/html", "utf-8", null);
    }
}
