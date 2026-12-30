package com.curva.ppob;

import android.annotation.TargetApi;
import android.app.Activity;
import android.app.DownloadManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import androidx.core.content.FileProvider;
import android.util.Base64;
import android.util.SparseArray;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewStructure;
import android.view.Window;
import android.view.WindowManager;
import android.view.autofill.AutofillValue;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebBackForwardList;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import android.window.OnBackInvokedDispatcher;
import android.window.OnBackInvokedCallback;

import com.bumptech.glide.Glide;
import com.google.firebase.messaging.FirebaseMessaging;
import com.journeyapps.barcodescanner.CaptureActivity;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {

    private WebView webView;
    private RelativeLayout splash;
    private ImageView splashBgImage;
    private Bitmap splashPosterBitmap;
    private TextureView splashVideoView;
    private MediaPlayer splashMediaPlayer;
    private View topStatusStrip;
    private android.app.Dialog activeUpdateDialog;
    private Handler splashHandler = new Handler(Looper.getMainLooper());
    private Handler delayHandler = new Handler(Looper.getMainLooper());

    private String fcmToken = "";
    private ValueCallback<Uri[]> filePathCallback;

    private Object backInvokedCallback;

    private static final int FILE_CHOOSER_REQUEST = 1001;
    private static final int REQUEST_CONTACT_PERMISSION = 1002;
    private static final int PICK_CONTACT_REQUEST = 1003;
    private static final int BARCODE_SCAN_REQUEST = 1004;
    private static final int REQUEST_BLUETOOTH_PERMISSION = 1005;
    private static final int REQUEST_NOTIFICATION_PERMISSION = 1006;
    private static final int REQUEST_STORAGE_PERMISSION = 1007;
    private static final int REQUEST_APP_LOCK = 9999;

    private static final String PAGE_BG_COLOR = "#F3F4F6";
    private String activeThemeColor = "#1791f4";

    private boolean isAppUnlocked = false;
    private boolean doubleBackToExitPressedOnce = false;

    private boolean pageReady = false;
    private boolean lockPassed = false;
    private boolean splashHidden = false;
    private boolean videoSplashActive = false;
    private boolean videoSplashDone = false;

    // =======================================================
    // TARGET GITHUB ACTIONS (JANGAN UBAH BARIS INI MANUAL)
    // =======================================================
    private String APP_URL = "https://curva.web.id/ppob/";
    public int SPLASH_TIME = 1000;
    // =======================================================

    @TargetApi(Build.VERSION_CODES.O)
    private static class NoAutofillWebView extends WebView {

        public NoAutofillWebView(Context context) {
            super(context);
        }

        @Override
        public int getImportantForAutofill() {
            return View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS;
        }

        @Override
        public void onProvideAutofillVirtualStructure(ViewStructure structure, int flags) {
        }

        @Override
        public void autofill(SparseArray<AutofillValue> values) {
        }
    }

    // Bridge Native langsung tersedia sejak halaman pertama kali dimuat
    public class WebAppInterface {
        @JavascriptInterface
        public String getContacts() {
            return getContactsFromDevice();
        }

        @JavascriptInterface
        public void requestContactPermission() {
            MainActivity.this.requestContactPermission();
        }

        @JavascriptInterface
        public void showToast(String message) {
            MainActivity.this.showToast(message);
        }

        @JavascriptInterface
        public void openContactPicker() {
            MainActivity.this.openContactPicker();
        }

        @JavascriptInterface
        public void scanBarcode() {
            MainActivity.this.scanBarcode();
        }

        @JavascriptInterface
        public void printReceipt(String data) {
            autoPrintReceipt(data, "");
        }

        @JavascriptInterface
        public void printReceipt(String data, String base64) {
            autoPrintReceipt(data, base64 == null ? "" : base64);
        }

        @JavascriptInterface
        public void shareImage(String base64) {
            MainActivity.this.shareImage(base64);
        }

        @JavascriptInterface
        public void shareReceiptText(String base64) {
            MainActivity.this.shareReceiptText(base64, "Berikut adalah bukti pembayaran.");
        }

        @JavascriptInterface
        public void shareReceiptText(String base64, String caption) {
            MainActivity.this.shareReceiptText(base64, caption == null ? "" : caption);
        }

        @JavascriptInterface
        public void saveImage(String base64, String filename) {
            MainActivity.this.saveImage(base64, filename);
        }

        @JavascriptInterface
        public void openApp(String url) {
            openAppNative(url);
        }

        @JavascriptInterface
        public void updateFCMToken() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    sendFcmTokenToWeb();
                }
            });
        }

        @JavascriptInterface
        public void onAdminLogin(String tenantId) {
            handleAdminLogin(tenantId);
        }

        @JavascriptInterface
        public void onAdminLogout() {
            handleAdminLogout();
        }

        @JavascriptInterface
        public void setTenantId(String tenantId) {
            if (tenantId != null && !tenantId.trim().isEmpty()) {
                getSharedPreferences("CurvaPrefs", MODE_PRIVATE).edit()
                        .putString("tenant_id", tenantId.trim())
                        .apply();
            }
        }

        @JavascriptInterface
        public void setAppLock(String status) {
            getSharedPreferences("CurvaPrefs", MODE_PRIVATE).edit()
                    .putBoolean("is_app_lock_enabled", "true".equalsIgnoreCase(status))
                    .apply();
        }

        @JavascriptInterface
        public void setThemeColor(String hex) {
            applyDynamicThemeColor(hex);
        }

        @JavascriptInterface
        public String getPrinters() {
            return getPairedPrintersList();
        }

        @JavascriptInterface
        public void printReceiptMAC(String data) {
            String textToPrint = "";
            String logoBase64 = "";
            String macAddress = "";
            if (data != null && data.contains("|||SPLIT|||")) {
                String[] parts = data.split("\\|\\|\\|SPLIT\\|\\|\\|");
                textToPrint = parts.length > 0 ? parts[0] : "";
                logoBase64 = parts.length > 1 ? parts[1] : "";
                macAddress = parts.length > 2 ? parts[2] : "";
            }
            printToSpecificPrinter(textToPrint, logoBase64, macAddress);
        }

        @JavascriptInterface
        public String savePdf(String base64, String filename) {
            savePdfNative(base64, (filename == null || filename.isEmpty()) ? "File.pdf" : filename, "application/pdf");
            return "OK";
        }

        @JavascriptInterface
        public String saveFile(String base64, String filename, String mime) {
            savePdfNative(
                base64,
                (filename == null || filename.isEmpty()) ? "File.pdf" : filename,
                (mime == null || mime.isEmpty()) ? "application/pdf" : mime
            );
            return "OK";
        }

        @JavascriptInterface
        public void flushCookies() {
            saveCookies();
        }
    }

    private boolean isAdminApplication() {
        String pkg = getPackageName() == null ? "" : getPackageName().toLowerCase();
        if (pkg.contains("admin")) {
            return true;
        }
        String url = APP_URL == null ? "" : APP_URL.toLowerCase();
        return url.contains("/admin");
    }

    private String getHomeUrl() {
        String raw = APP_URL == null ? "" : APP_URL.trim();
        String base = raw;
        String query = "";

        int qIdx = raw.indexOf('?');
        if (qIdx >= 0) {
            base = raw.substring(0, qIdx);
            query = raw.substring(qIdx);
        }

        String lowerBase = base.toLowerCase();
        if (lowerBase.endsWith(".html") || lowerBase.endsWith(".php")) {
            return base + query;
        }

        if (!base.endsWith("/")) {
            base += "/";
        }

        if (isAdminApplication()) {
            base += "login.php";
        } else {
            base += "index.php";
        }
        return base + query;
    }

    private String getRootApiUrl() {
        String raw = APP_URL == null ? "" : APP_URL.trim();
        int qIdx = raw.indexOf('?');
        if (qIdx >= 0) {
            raw = raw.substring(0, qIdx);
        }
        try {
            Uri uri = Uri.parse(raw);
            String path = uri.getPath();
            if (path == null) path = "/";
            path = path.replaceAll("/(auth|admin)(/.*)?$", "/");
            path = path.replaceAll("/[^/]+\\.(php|html)$", "/");
            if (!path.endsWith("/")) path += "/";
            return uri.getScheme() + "://" + uri.getAuthority() + path;
        } catch (Exception e) {
            if (!raw.endsWith("/")) raw += "/";
            return raw.replace("admin/", "");
        }
    }

    private String getTenantSlugFromAppUrl() {
        try {
            if (APP_URL != null && !APP_URL.trim().isEmpty()) {
                String appParam = Uri.parse(APP_URL.trim()).getQueryParameter("app");
                if (appParam != null && !appParam.trim().isEmpty()) {
                    return appParam.trim();
                }
            }
        } catch (Exception e) {}
        return "";
    }

    private boolean isColorLight(int color) {
        double luminance = (0.299 * Color.red(color))
                + (0.587 * Color.green(color))
                + (0.114 * Color.blue(color));
        return luminance >= 180.0;
    }

    private Bitmap decodeSampledResource(int resId, int maxDimTarget) {
        if (resId == 0) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(), resId, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            int sampleSize = 1;
            int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxDim / sampleSize > maxDimTarget) {
                sampleSize *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize;
            return BitmapFactory.decodeResource(getResources(), resId, opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private Bitmap loadVideoPosterFrame(int videoResId) {
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        AssetFileDescriptor afd = null;
        try {
            afd = getResources().openRawResourceFd(videoResId);
            if (afd == null) return null;
            mmr.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            return mmr.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
        } catch (Throwable t) {
            return null;
        } finally {
            try { mmr.release(); } catch (Throwable ignored) {}
            if (afd != null) {
                try { afd.close(); } catch (IOException ignored) {}
            }
        }
    }

    private int extractCornerColor(Bitmap bmp, int fallbackColor) {
        if (bmp == null || bmp.getWidth() < 4 || bmp.getHeight() < 4) return fallbackColor;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] pts = {
            bmp.getPixel(2, 2),
            bmp.getPixel(w - 3, 2),
            bmp.getPixel(2, h - 3),
            bmp.getPixel(w - 3, h - 3)
        };
        int r = 0, g = 0, b = 0;
        for (int px : pts) {
            r += Color.red(px);
            g += Color.green(px);
            b += Color.blue(px);
        }
        return Color.rgb(r / 4, g / 4, b / 4);
    }

    private boolean isBitmapBottomLight(Bitmap bmp, int fallbackBgColor) {
        if (bmp == null) {
            return isColorLight(fallbackBgColor);
        }
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            int startX = (int) (w * 0.2f);
            int endX = Math.max(startX + 1, (int) (w * 0.8f));
            int startY = (int) (h * 0.72f);
            int endY = Math.max(startY + 1, (int) (h * 0.96f));

            int bgR = Color.red(fallbackBgColor);
            int bgG = Color.green(fallbackBgColor);
            int bgB = Color.blue(fallbackBgColor);

            double totalLum = 0;
            int count = 0;
            int stepX = Math.max(1, (endX - startX) / 10);
            int stepY = Math.max(1, (endY - startY) / 6);

            for (int y = startY; y < endY; y += stepY) {
                for (int x = startX; x < endX; x += stepX) {
                    int px = bmp.getPixel(x, y);
                    float alpha = Color.alpha(px) / 255f;
                    int r = (int) (Color.red(px) * alpha + bgR * (1f - alpha));
                    int g = (int) (Color.green(px) * alpha + bgG * (1f - alpha));
                    int b = (int) (Color.blue(px) * alpha + bgB * (1f - alpha));
                    totalLum += (0.299 * r) + (0.587 * g) + (0.114 * b);
                    count++;
                }
            }
            return count > 0 ? (totalLum / count) >= 180.0 : isColorLight(fallbackBgColor);
        } catch (Throwable t) {
            return isColorLight(fallbackBgColor);
        }
    }

    private boolean isSplashBottomLight(int resId, int fallbackBgColor) {
        if (resId == 0) {
            return isColorLight(fallbackBgColor);
        }
        Bitmap bmp = null;
        try {
            bmp = decodeSampledResource(resId, 128);
            return isBitmapBottomLight(bmp, fallbackBgColor);
        } finally {
            if (bmp != null && !bmp.isRecycled()) {
                bmp.recycle();
            }
        }
    }

    private void updateVideoFitCenter(TextureView tv, int videoWidth, int videoHeight) {
        if (tv == null || splash == null || videoWidth <= 0 || videoHeight <= 0) return;
        int parentW = splash.getWidth();
        int parentH = splash.getHeight();
        if (parentW <= 0 || parentH <= 0) return;

        float videoRatio = (float) videoWidth / (float) videoHeight;
        float parentRatio = (float) parentW / (float) parentH;

        int fitW;
        int fitH;
        if (videoRatio > parentRatio) {
            fitW = parentW;
            fitH = Math.max(1, Math.round(parentW / videoRatio));
        } else {
            fitH = parentH;
            fitW = Math.max(1, Math.round(parentH * videoRatio));
        }

        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(fitW, fitH);
        lp.addRule(RelativeLayout.CENTER_IN_PARENT);
        tv.setLayoutParams(lp);
        tv.setTransform(null);
    }

    private void releaseSplashVideo() {
        if (splashMediaPlayer != null) {
            try {
                if (splashMediaPlayer.isPlaying()) {
                    splashMediaPlayer.stop();
                }
            } catch (Throwable ignored) {}
            try {
                splashMediaPlayer.release();
            } catch (Throwable ignored) {}
            splashMediaPlayer = null;
        }
    }

    private void releaseSplashPoster() {
        if (splashBgImage != null) {
            try { splashBgImage.setImageDrawable(null); } catch (Throwable ignored) {}
        }
        if (splashPosterBitmap != null) {
            try {
                if (!splashPosterBitmap.isRecycled()) {
                    splashPosterBitmap.recycle();
                }
            } catch (Throwable ignored) {}
            splashPosterBitmap = null;
        }
    }

    private void finishVideoSplashAndLock() {
        if (videoSplashDone) return;
        videoSplashDone = true;
        triggerNativeAppLock();
    }

    private void setupSplashVideoPlayback(final int videoResId) {
        splashVideoView = new TextureView(this);
        splashVideoView.setOpaque(false);
        splashVideoView.setAlpha(0f);
        splashVideoView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
                if (splashHidden || isFinishing()) return;
                AssetFileDescriptor afd = null;
                try {
                    releaseSplashVideo();
                    afd = getResources().openRawResourceFd(videoResId);
                    if (afd == null) {
                        finishVideoSplashAndLock();
                        return;
                    }
                    MediaPlayer mp = new MediaPlayer();
                    splashMediaPlayer = mp;
                    mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
                    afd.close();
                    afd = null;

                    mp.setSurface(new Surface(surface));
                    mp.setVolume(0f, 0f);
                    mp.setLooping(false);

                    mp.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() {
                        @Override
                        public void onVideoSizeChanged(MediaPlayer mediaPlayer, int vw, int vh) {
                            updateVideoFitCenter(splashVideoView, vw, vh);
                        }
                    });
                    mp.setOnInfoListener(new MediaPlayer.OnInfoListener() {
                        @Override
                        public boolean onInfo(MediaPlayer mediaPlayer, int what, int extra) {
                            if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && splashVideoView != null) {
                                splashVideoView.setAlpha(1f);
                            }
                            return false;
                        }
                    });
                    mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                        @Override
                        public void onPrepared(MediaPlayer mediaPlayer) {
                            if (splashHidden || isFinishing()) {
                                releaseSplashVideo();
                                return;
                            }
                            updateVideoFitCenter(splashVideoView, mediaPlayer.getVideoWidth(), mediaPlayer.getVideoHeight());
                            try {
                                mediaPlayer.start();
                                splashHandler.postDelayed(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (splashVideoView != null && splashVideoView.getAlpha() < 1f) {
                                            splashVideoView.setAlpha(1f);
                                        }
                                    }
                                }, 180);
                            } catch (Throwable t) {
                                finishVideoSplashAndLock();
                            }
                        }
                    });
                    mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                        @Override
                        public void onCompletion(MediaPlayer mediaPlayer) {
                            finishVideoSplashAndLock();
                        }
                    });
                    mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                        @Override
                        public boolean onError(MediaPlayer mediaPlayer, int what, int extra) {
                            releaseSplashVideo();
                            finishVideoSplashAndLock();
                            return true;
                        }
                    });
                    mp.prepareAsync();
                } catch (Throwable t) {
                    if (afd != null) {
                        try { afd.close(); } catch (IOException ignored) {}
                    }
                    releaseSplashVideo();
                    finishVideoSplashAndLock();
                }
            }

            @Override
            public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
            }

            @Override
            public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
                releaseSplashVideo();
                return true;
            }

            @Override
            public void onSurfaceTextureUpdated(SurfaceTexture surface) {
            }
        });
    }

    private class ModernSpinner extends View {
        private static final int DOT_COUNT = 8;
        private static final long CYCLE_MS = 900L;

        private final android.graphics.Paint dotPaint;
        private final float maxDot;
        private final float minDot;
        private final long startTime = android.os.SystemClock.uptimeMillis();

        public ModernSpinner(Context context, int spinnerColor) {
            super(context);
            float density = context.getResources().getDisplayMetrics().density;
            maxDot = density * 3.2f;
            minDot = density * 1.1f;
            dotPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            dotPaint.setColor(spinnerColor);
            dotPaint.setStyle(android.graphics.Paint.Style.FILL);
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);

            long t = android.os.SystemClock.uptimeMillis() - startTime;
            float head = ((t % CYCLE_MS) / (float) CYCLE_MS) * DOT_COUNT;

            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float orbit = Math.min(getWidth(), getHeight()) / 2f - maxDot - 1f;

            for (int i = 0; i < DOT_COUNT; i++) {
                double angle = Math.toRadians(i * (360.0 / DOT_COUNT) - 90.0);
                float x = cx + (float) Math.cos(angle) * orbit;
                float y = cy + (float) Math.sin(angle) * orbit;

                float behind = (head - i + DOT_COUNT) % DOT_COUNT;
                float intensity = 1f - (behind / DOT_COUNT);
                intensity = intensity * intensity;

                dotPaint.setAlpha((int) (50 + 205 * intensity));
                canvas.drawCircle(x, y, minDot + (maxDot - minDot) * intensity, dotPaint);
            }
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String savedTheme = getSharedPreferences("CurvaPrefs", MODE_PRIVATE).getString("tenant_theme_color", "");
        if (savedTheme != null && savedTheme.matches("^#[0-9a-fA-F]{6}$")) {
            activeThemeColor = savedTheme;
        }
        if (activeThemeColor == null || !activeThemeColor.matches("^#[0-9a-fA-F]{6}$")) {
            activeThemeColor = "#1791f4";
        }

        try {
            if (isAdminApplication()) {
                boolean isAdminLoggedIn = getSharedPreferences("CurvaPrefs", MODE_PRIVATE)
                        .getBoolean("is_admin_logged_in", false);
                if (!isAdminLoggedIn) {
                    FirebaseMessaging.getInstance().unsubscribeFromTopic("admin_notif");
                    String savedTid = getSharedPreferences("CurvaPrefs", MODE_PRIVATE)
                            .getString("admin_tenant_id", "");
                    if (savedTid != null && !savedTid.isEmpty()) {
                        FirebaseMessaging.getInstance().unsubscribeFromTopic("admin_notif_tenant_" + savedTid);
                    }
                }
            } else {
                FirebaseMessaging.getInstance().subscribeToTopic("all_users");
                String tenantSlug = getTenantSlugFromAppUrl();
                if (!tenantSlug.isEmpty()) {
                    String safeTopicSlug = tenantSlug.replaceAll("[^a-zA-Z0-9_-]", "_");
                    FirebaseMessaging.getInstance().subscribeToTopic("tenant_" + safeTopicSlug);
                }
            }
        } catch (Throwable t) {}

        setSystemBarColors();

        getWindow().setBackgroundDrawable(
                new android.graphics.drawable.ColorDrawable(Color.parseColor(PAGE_BG_COLOR)));

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor(PAGE_BG_COLOR));

        View bottomWhiteBg = new View(this);
        bottomWhiteBg.setBackgroundColor(Color.WHITE);
        int navHeight = (int) (100 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams bottomParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, navHeight);
        bottomParams.gravity = Gravity.BOTTOM;
        root.addView(bottomWhiteBg, bottomParams);

        int statusId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        int statusH = statusId > 0
                ? getResources().getDimensionPixelSize(statusId)
                : (int) (24 * getResources().getDisplayMetrics().density);
        topStatusStrip = new View(this);
        topStatusStrip.setBackgroundColor(Color.parseColor(activeThemeColor));
        FrameLayout.LayoutParams topParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, statusH);
        topParams.gravity = Gravity.TOP;
        root.addView(topStatusStrip, topParams);

        FrameLayout contentWrapper = new FrameLayout(this);
        contentWrapper.setFitsSystemWindows(true);

        webView = new NoAutofillWebView(this);
        webView.setBackgroundColor(Color.parseColor(PAGE_BG_COLOR));

        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);

        webView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN ||
                    event.getAction() == MotionEvent.ACTION_UP) {
                    if (!v.hasFocus()) {
                        v.requestFocus();
                    }
                }
                return false;
            }
        });

        contentWrapper.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        root.addView(contentWrapper, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        int themeColorInt = Color.parseColor(activeThemeColor);

        splash = new RelativeLayout(this);
        splash.setBackgroundColor(themeColorInt);
        splash.setClickable(true);
        splash.setFocusable(true);

        int splashResId = getResources().getIdentifier("splash_logo", "drawable", getPackageName());
        if (splashResId == 0) {
            splashResId = getResources().getIdentifier("splash", "drawable", getPackageName());
        }
        int splashVideoResId = getResources().getIdentifier("splash_video", "raw", getPackageName());
        int splashGifResId = getResources().getIdentifier("splash_anim", "raw", getPackageName());

        splashBgImage = new ImageView(this);
        splashBgImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        splash.addView(splashBgImage, new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.MATCH_PARENT));

        int splashBgColor = themeColorInt;
        boolean isLightSplash;

        if (SPLASH_TIME > 0 && splashVideoResId != 0) {
            videoSplashActive = true;
            splashBgImage.setScaleType(ImageView.ScaleType.FIT_CENTER);

            Bitmap inspectBmp = null;
            boolean ownInspectBmp = false;
            if (splashResId != 0) {
                splashBgImage.setImageResource(splashResId);
                inspectBmp = decodeSampledResource(splashResId, 256);
                ownInspectBmp = true;
            } else {
                splashPosterBitmap = loadVideoPosterFrame(splashVideoResId);
                if (splashPosterBitmap != null) {
                    splashBgImage.setImageBitmap(splashPosterBitmap);
                    inspectBmp = splashPosterBitmap;
                }
            }

            if (inspectBmp != null) {
                splashBgColor = extractCornerColor(inspectBmp, themeColorInt);
                isLightSplash = isBitmapBottomLight(inspectBmp, splashBgColor);
                if (ownInspectBmp && !inspectBmp.isRecycled()) {
                    inspectBmp.recycle();
                }
            } else {
                isLightSplash = isColorLight(splashBgColor);
            }

            splash.setBackgroundColor(splashBgColor);
            setupSplashVideoPlayback(splashVideoResId);

            RelativeLayout.LayoutParams videoParams = new RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.MATCH_PARENT);
            videoParams.addRule(RelativeLayout.CENTER_IN_PARENT);
            splash.addView(splashVideoView, videoParams);
        } else {
            if (splashResId != 0) {
                splashBgImage.setImageResource(splashResId);
            }
            if (SPLASH_TIME > 0 && splashGifResId != 0) {
                try {
                    if (splashResId != 0) {
                        Glide.with(this)
                                .asGif()
                                .load(splashGifResId)
                                .placeholder(splashResId)
                                .centerCrop()
                                .into(splashBgImage);
                    } else {
                        Glide.with(this)
                                .asGif()
                                .load(splashGifResId)
                                .centerCrop()
                                .into(splashBgImage);
                    }
                } catch (Throwable ignored) {}
            }
            isLightSplash = isSplashBottomLight(splashResId, themeColorInt);
        }

        int spinnerColor = isLightSplash
                ? (!isColorLight(themeColorInt) ? themeColorInt : Color.parseColor("#334155"))
                : Color.WHITE;
        int loadingTextColor = isLightSplash ? Color.parseColor("#334155") : Color.WHITE;
        int versionTextColor = isLightSplash ? Color.parseColor("#64748B") : Color.parseColor("#EEEEEE");

        LinearLayout bottomLayout = new LinearLayout(this);
        bottomLayout.setOrientation(LinearLayout.VERTICAL);
        bottomLayout.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams splashBottomParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.MATCH_PARENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT);
        splashBottomParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        splashBottomParams.bottomMargin = (int) (40 * getResources().getDisplayMetrics().density);
        splash.addView(bottomLayout, splashBottomParams);

        LinearLayout loadingRow = new LinearLayout(this);
        loadingRow.setOrientation(LinearLayout.HORIZONTAL);
        loadingRow.setGravity(Gravity.CENTER);

        ModernSpinner spinner = new ModernSpinner(this, spinnerColor);
        LinearLayout.LayoutParams spinnerParams = new LinearLayout.LayoutParams(
                (int) (28 * getResources().getDisplayMetrics().density),
                (int) (28 * getResources().getDisplayMetrics().density)
        );
        spinnerParams.rightMargin = (int) (10 * getResources().getDisplayMetrics().density);
        spinner.setLayoutParams(spinnerParams);

        TextView loadingText = new TextView(this);
        loadingText.setText("Loading...");
        loadingText.setTextColor(loadingTextColor);
        loadingText.setTextSize(14);
        if (!isLightSplash) {
            loadingText.setShadowLayer(3, 1, 1, Color.parseColor("#40000000"));
        }

        loadingRow.addView(spinner);
        loadingRow.addView(loadingText);
        bottomLayout.addView(loadingRow);

        String appVersion = "1.0.0";
        try {
            PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            appVersion = pInfo.versionName;
        } catch (Exception e) {}

        TextView version = new TextView(this);
        version.setText("Versi " + appVersion);
        version.setTextColor(versionTextColor);
        version.setTextSize(11);
        if (!isLightSplash) {
            version.setShadowLayer(3, 1, 1, Color.parseColor("#40000000"));
        }

        LinearLayout.LayoutParams vParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        vParams.topMargin = (int) (12 * getResources().getDisplayMetrics().density);
        bottomLayout.addView(version, vParams);

        root.addView(splash, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);

        bottomLayout.setAlpha(0f);
        bottomLayout.animate().alpha(1f).setDuration(350).start();

        disableAutofill(root, contentWrapper);

        if (SPLASH_TIME <= 0) {
            splash.setVisibility(View.GONE);
            splashHidden = true;
            isAppUnlocked = true;
            lockPassed = true;
            checkNotificationPermission();
            checkForAppUpdate();
        }

        setupWebView();
        setupCookies();
        loadFcmToken();

        webView.setWebViewClient(new WebViewClient() {
            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url.startsWith("intent://") || url.startsWith("market://") ||
                    url.startsWith("whatsapp://") || url.startsWith("tg://")) {
                    try {
                        view.getContext().startActivity(Intent.parseUri(url, Intent.URI_INTENT_SCHEME));
                        return true;
                    } catch (Exception e) {}
                    return true;
                }
                return false;
            }

            @TargetApi(Build.VERSION_CODES.N)
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return shouldOverrideUrlLoading(view, request.getUrl().toString());
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                pageReady = true;
                tryHideSplash();

                saveCookies();
                sendFcmTokenToWeb();

                disableAutofill(null, null);

                String javascript =
                    "(function() {" +
                    "var forms = document.querySelectorAll('form');" +
                    "forms.forEach(function(form) {" +
                    "form.setAttribute('autocomplete','off');" +
                    "});" +
                    "var inputs = document.querySelectorAll('input');" +
                    "inputs.forEach(function(input) {" +
                    "input.setAttribute('autocomplete','off');" +
                    "input.setAttribute('autocorrect','off');" +
                    "input.setAttribute('autocapitalize','off');" +
                    "input.setAttribute('spellcheck','false');" +
                    "});" +
                    "})();";

                view.evaluateJavascript(javascript, null);
            }

            @SuppressWarnings("deprecation")
            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                showOfflineScreen(view);
            }

            @TargetApi(Build.VERSION_CODES.M)
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    showOfflineScreen(view);
                }
            }
        });

        String initialUrl = handleDeepLink(getIntent());
        if (isNetworkAvailable()) {
            checkRemoteCacheWipeAndLoad(initialUrl);
        } else {
            showOfflineScreen(webView);
        }

        if (SPLASH_TIME > 0) {
            if (videoSplashActive) {
                splashHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        finishVideoSplashAndLock();
                    }
                }, 6000);

                splashHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        pageReady = true;
                        finishVideoSplashAndLock();
                        tryHideSplash();
                    }
                }, 7500);
            } else {
                int effectiveSplashTime = (splashGifResId != 0) ? Math.max(SPLASH_TIME, 2500) : SPLASH_TIME;
                splashHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        triggerNativeAppLock();
                    }
                }, effectiveSplashTime);

                splashHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        pageReady = true;
                        tryHideSplash();
                    }
                }, Math.max(5000, effectiveSplashTime + 3000));
            }
        }

        setupBackNavigation();
    }

    @Override
    protected void onPause() {
        saveCookies();
        super.onPause();
    }

    @Override
    protected void onStop() {
        saveCookies();
        super.onStop();
    }

    private void setupBackNavigation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            OnBackInvokedCallback callback = new OnBackInvokedCallback() {
                @Override
                public void onBackInvoked() {
                    handleCustomBack();
                }
            };
            backInvokedCallback = callback;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_OVERLAY,
                callback
            );
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        handleCustomBack();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            handleCustomBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        saveCookies();
        releaseSplashVideo();
        releaseSplashPoster();
        if (activeUpdateDialog != null && activeUpdateDialog.isShowing()) {
            try { activeUpdateDialog.dismiss(); } catch (Exception ignored) {}
            activeUpdateDialog = null;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backInvokedCallback != null) {
            try {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                    (OnBackInvokedCallback) backInvokedCallback
                );
            } catch (Exception e) {}
            backInvokedCallback = null;
        }
        if (splashHandler != null) {
            splashHandler.removeCallbacksAndMessages(null);
        }
        if (delayHandler != null) {
            delayHandler.removeCallbacksAndMessages(null);
        }
        super.onDestroy();
    }

    private void applyDynamicThemeColor(final String hexColor) {
        if (hexColor == null || !hexColor.matches("^#[0-9a-fA-F]{6}$")) return;
        activeThemeColor = hexColor;
        getSharedPreferences("CurvaPrefs", MODE_PRIVATE).edit().putString("tenant_theme_color", hexColor).apply();
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    int color = Color.parseColor(hexColor);
                    if (topStatusStrip != null) topStatusStrip.setBackgroundColor(color);
                    if (splash != null && !videoSplashActive) splash.setBackgroundColor(color);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        getWindow().setStatusBarColor(color);
                    }
                } catch (Exception e) {}
            }
        });
    }

    private void disableAutofill(View root, View contentWrapper) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getWindow().getDecorView().setImportantForAutofill(
                View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            );
            if (webView != null) {
                webView.setImportantForAutofill(
                    View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                );
            }
            if (root != null) {
                root.setImportantForAutofill(
                    View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                );
            }
            if (contentWrapper != null) {
                contentWrapper.setImportantForAutofill(
                    View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                );
            }
        }
    }

    private String fetchCacheVersionLine(String fullUrl) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(fullUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(2500);
            conn.setUseCaches(false);
            if (conn.getResponseCode() == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String rawLine = br.readLine();
                br.close();
                return rawLine != null ? rawLine.trim() : "";
            }
        } catch (Exception e) {
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return "";
    }

    private void checkRemoteCacheWipeAndLoad(final String targetUrl) {
        final AtomicBoolean urlLoaded = new AtomicBoolean(false);

        final Runnable loadOnce = new Runnable() {
            @Override
            public void run() {
                if (urlLoaded.compareAndSet(false, true) && webView != null && !isFinishing()) {
                    webView.loadUrl(targetUrl);
                }
            }
        };

        delayHandler.postDelayed(loadOnce, 2800);

        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean shouldClear = false;
                String newServerVersion = "";

                try {
                    long now = System.currentTimeMillis();
                    String globalVer = fetchCacheVersionLine(getRootApiUrl() + "api/cache_version.txt?t=" + now);

                    String savedTenantId = getSharedPreferences("CurvaPrefs", MODE_PRIVATE)
                            .getString("tenant_id", "");
                    String tenantIdVer = "";
                    if (savedTenantId != null && !savedTenantId.trim().isEmpty()) {
                        String safeTid = savedTenantId.trim().replaceAll("[^0-9]", "");
                        if (!safeTid.isEmpty()) {
                            tenantIdVer = fetchCacheVersionLine(getRootApiUrl() + "api/cache_version_" + safeTid + ".txt?t=" + now);
                        }
                    }

                    String tenantSlug = getTenantSlugFromAppUrl();
                    String tenantSlugVer = "";
                    if (!tenantSlug.isEmpty()) {
                        String safeSlug = tenantSlug.replaceAll("[^a-zA-Z0-9_-]", "_");
                        tenantSlugVer = fetchCacheVersionLine(getRootApiUrl() + "api/cache_version_" + safeSlug + ".txt?t=" + now);
                    }

                    if (!globalVer.isEmpty() || !tenantIdVer.isEmpty() || !tenantSlugVer.isEmpty()) {
                        newServerVersion = globalVer + "|" + tenantIdVer + "|" + tenantSlugVer;
                        String localVersion = getSharedPreferences("CurvaPrefs", MODE_PRIVATE)
                                .getString("native_cache_version", "");

                        if (!newServerVersion.equals(localVersion)) {
                            shouldClear = true;
                        }
                    }
                } catch (Exception e) {}

                final boolean clearBeforeLoad = shouldClear;
                final String versionToSave = newServerVersion;

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        delayHandler.removeCallbacks(loadOnce);
                        if (webView != null && clearBeforeLoad) {
                            webView.clearCache(true);
                            getSharedPreferences("CurvaPrefs", MODE_PRIVATE).edit()
                                    .putString("native_cache_version", versionToSave)
                                    .apply();
                        }
                        loadOnce.run();
                    }
                });
            }
        }).start();
    }

    private boolean canWebViewGoBackSafely() {
        if (webView == null || !webView.canGoBack()) {
            return false;
        }
        try {
            WebBackForwardList list = webView.copyBackForwardList();
            int currentIndex = list.getCurrentIndex();
            if (currentIndex > 0) {
                String prevUrl = list.getItemAtIndex(currentIndex - 1).getUrl();
                if (prevUrl != null && (prevUrl.equals("about:blank") || prevUrl.startsWith("data:"))) {
                    return false;
                }
            }
        } catch (Exception e) {}
        return true;
    }

    private void handleCustomBack() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (webView != null) {
                    webView.evaluateJavascript(
                        "(function() { var overlays = document.querySelectorAll('.show'); if (overlays.length > 0) { overlays.forEach(function(el) { el.classList.remove('show'); }); return 'true'; } return 'false'; })()",
                        new ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String value) {
                                if (!"\"true\"".equals(value) && !"true".equals(value)) {
                                    if (canWebViewGoBackSafely()) {
                                        webView.goBack();
                                    } else {
                                        performDoubleBackToExit();
                                    }
                                }
                            }
                        }
                    );
                } else {
                    performDoubleBackToExit();
                }
            }
        });
    }

    private void performDoubleBackToExit() {
        if (doubleBackToExitPressedOnce) {
            finish();
            return;
        }
        this.doubleBackToExitPressedOnce = true;
        showToast("Tekan sekali lagi untuk keluar aplikasi");
        delayHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                doubleBackToExitPressedOnce = false;
            }
        }, 2000);
    }

    private void triggerNativeAppLock() {
        if (isAppUnlocked) return;
        if (!getSharedPreferences("CurvaPrefs", MODE_PRIVATE).getBoolean("is_app_lock_enabled", false)) {
            unlockAppAndHideSplash();
            return;
        }
        android.app.KeyguardManager keyguardManager = (android.app.KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && keyguardManager != null && keyguardManager.isKeyguardSecure()) {
            Intent intent = keyguardManager.createConfirmDeviceCredentialIntent("Keamanan Aplikasi", "Gunakan identitas Anda untuk masuk.");
            if (intent != null) {
                startActivityForResult(intent, REQUEST_APP_LOCK);
                return;
            }
        }
        unlockAppAndHideSplash();
    }

    private void unlockAppAndHideSplash() {
        isAppUnlocked = true;
        lockPassed = true;
        tryHideSplash();
    }

    private void tryHideSplash() {
        if (splashHidden || !lockPassed || !pageReady) return;
        splashHidden = true;
        splash.animate().alpha(0f).setDuration(250).withEndAction(new Runnable() {
            @Override
            public void run() {
                releaseSplashVideo();
                splash.setVisibility(View.GONE);
                releaseSplashPoster();
                checkNotificationPermission();
                checkForAppUpdate();
            }
        }).start();
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.NotificationManager notificationManager = (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null) {
                String channelId = getPackageName() + "_popup_v1";
                android.app.NotificationChannel channel = new android.app.NotificationChannel(channelId, "Notifikasi Transaksi", android.app.NotificationManager.IMPORTANCE_HIGH);
                channel.enableVibration(true);
                notificationManager.createNotificationChannel(channel);
            }
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQUEST_NOTIFICATION_PERMISSION);
        }
    }

    private boolean isVersionOlder(String currentVersion, String serverVersion) {
        if (currentVersion == null || serverVersion == null) return false;
        String cleanCurrent = currentVersion.replaceAll("^[^0-9]+", "").trim();
        String cleanServer = serverVersion.replaceAll("^[^0-9]+", "").trim();
        if (cleanCurrent.isEmpty() || cleanServer.isEmpty()) return false;

        String[] currentParts = cleanCurrent.split("\\.");
        String[] serverParts = cleanServer.split("\\.");
        int length = Math.max(currentParts.length, serverParts.length);

        for (int i = 0; i < length; i++) {
            String cDigits = i < currentParts.length ? currentParts[i].replaceAll("[^0-9]", "") : "0";
            String sDigits = i < serverParts.length ? serverParts[i].replaceAll("[^0-9]", "") : "0";
            int currentPart = cDigits.isEmpty() ? 0 : Integer.parseInt(cDigits);
            int serverPart = sDigits.isEmpty() ? 0 : Integer.parseInt(sDigits);
            if (currentPart < serverPart) { return true; }
            if (currentPart > serverPart) { return false; }
        }
        return false;
    }

    private void checkForAppUpdate() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String pkgName = getPackageName();
                    final boolean isAdminApp = isAdminApplication();
                    final String tenantSlug = getTenantSlugFromAppUrl();
                    final String savedTenantId = getSharedPreferences("CurvaPrefs", MODE_PRIVATE)
                            .getString("tenant_id", "");
                    final String currentVersion = getPackageManager().getPackageInfo(pkgName, 0).versionName;

                    Uri.Builder uriBuilder = Uri.parse(getRootApiUrl() + "api/check_version.php").buildUpon()
                            .appendQueryParameter("package", pkgName)
                            .appendQueryParameter("app_type", isAdminApp ? "admin" : "member")
                            .appendQueryParameter("current_version", currentVersion)
                            .appendQueryParameter("timestamp", String.valueOf(System.currentTimeMillis()));

                    if (!isAdminApp) {
                        if (!tenantSlug.isEmpty()) {
                            uriBuilder.appendQueryParameter("app", tenantSlug);
                        }
                        if (savedTenantId != null && !savedTenantId.trim().isEmpty()) {
                            uriBuilder.appendQueryParameter("tenant_id", savedTenantId.trim());
                        }
                    }

                    URL url = new URL(uriBuilder.build().toString());
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setUseCaches(false);
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36");
                    conn.setRequestProperty("Accept", "application/json");
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);

                    if (conn.getResponseCode() == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder response = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                        reader.close();

                        JSONObject json = new JSONObject(response.toString());
                        if (json.optBoolean("success", false)) {
                            String respPkg = json.optString("package_name", "").trim();
                            if (!respPkg.isEmpty() && !respPkg.equalsIgnoreCase(pkgName)) {
                                return;
                            }

                            if (!isAdminApp) {
                                String respSlug = json.optString("tenant_slug", json.optString("app", "")).trim();
                                if (!tenantSlug.isEmpty() && !respSlug.isEmpty() && !respSlug.equalsIgnoreCase(tenantSlug)) {
                                    return;
                                }
                            }

                            final String serverVersion = json.optString("latest_version_name", "1.0.0").trim();
                            final boolean forceUpdate = json.optBoolean("force_update", false);
                            final String updateUrl = json.optString("update_url", "").trim();
                            final String releaseNotes = json.optString("release_notes", "Pembaruan aplikasi tersedia.");

                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    if (isVersionOlder(currentVersion, serverVersion) && !isFinishing()) {
                                        showUpdateDialog(forceUpdate, updateUrl, releaseNotes);
                                    }
                                }
                            });
                        }
                    }
                } catch (Exception e) {}
            }
        }).start();
    }

    private void showUpdateDialog(final boolean isForced, final String url, String notes) {
        if (activeUpdateDialog != null && activeUpdateDialog.isShowing()) {
            return;
        }
        final android.app.Dialog dialog = new android.app.Dialog(MainActivity.this);
        activeUpdateDialog = dialog;
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(!isForced);
        dialog.setCanceledOnTouchOutside(!isForced);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(60, 60, 60, 60);

        android.graphics.drawable.GradientDrawable bgShape = new android.graphics.drawable.GradientDrawable();
        bgShape.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bgShape.setCornerRadius(50);
        bgShape.setColor(Color.WHITE);
        root.setBackground(bgShape);

        TextView title = new TextView(this);
        title.setText("Pembaruan Tersedia \uD83D\uDE80");
        title.setTextSize(22);
        title.setTextColor(Color.parseColor("#1e293b"));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView message = new TextView(this);
        message.setText(notes);
        message.setTextSize(15);
        message.setTextColor(Color.parseColor("#64748b"));
        message.setGravity(Gravity.LEFT);
        message.setLineSpacing(0, 1.2f);

        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        msgParams.setMargins(0, 50, 0, 60);
        root.addView(message, msgParams);

        TextView btnUpdate = new TextView(this);
        btnUpdate.setText("Perbarui Sekarang");
        btnUpdate.setTextColor(Color.WHITE);
        btnUpdate.setTextSize(16);
        btnUpdate.setTypeface(null, android.graphics.Typeface.BOLD);
        btnUpdate.setGravity(Gravity.CENTER);
        btnUpdate.setPadding(0, 35, 0, 35);

        android.graphics.drawable.GradientDrawable btnShape = new android.graphics.drawable.GradientDrawable();
        btnShape.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        btnShape.setCornerRadius(50);
        btnShape.setColor(Color.parseColor(activeThemeColor));
        btnUpdate.setBackground(btnShape);

        btnUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isForced) {
                    dialog.dismiss();
                }
                try {
                    String fallbackDownload = getRootApiUrl() + "download.php";
                    String tenantSlug = getTenantSlugFromAppUrl();
                    if (!isAdminApplication() && !tenantSlug.isEmpty()) {
                        fallbackDownload += "?app=" + Uri.encode(tenantSlug);
                    }
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse((url != null && !url.isEmpty()) ? url : fallbackDownload)));
                } catch (Exception e) {}
            }
        });
        root.addView(btnUpdate);

        if (!isForced) {
            TextView btnLater = new TextView(this);
            btnLater.setText("Nanti Saja");
            btnLater.setTextColor(Color.parseColor("#94a3b8"));
            btnLater.setTextSize(15);
            btnLater.setTypeface(null, android.graphics.Typeface.BOLD);
            btnLater.setGravity(Gravity.CENTER);
            btnLater.setPadding(0, 25, 0, 25);

            LinearLayout.LayoutParams laterParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            laterParams.setMargins(0, 30, 0, 0);

            btnLater.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
            root.addView(btnLater, laterParams);
        }

        dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface d) {
                if (activeUpdateDialog == dialog) {
                    activeUpdateDialog = null;
                }
            }
        });

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.85), android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void showOfflineScreen(WebView view) {
        String offlineHtml = "<html><head><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"></head><body style=\"display:flex;flex-direction:column;justify-content:center;align-items:center;height:100vh;margin:0;background-color:#f8fafc;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;text-align:center;padding:20px;\"><h2 style=\"color:#1e293b;margin:0 0 10px;font-size:22px;font-weight:800;\">Koneksi Terputus</h2><p style=\"color:#64748b;font-size:15px;margin-bottom:24px;\">Silakan periksa jaringan internet Anda.</p><button onclick=\"prompt('AndroidBridge:retryConnection', '')\" style=\"background:" + activeThemeColor + ";color:#fff;border:none;padding:14px 32px;border-radius:16px;font-size:16px;font-weight:bold;cursor:pointer;width:100%;max-width:250px;\">Coba Lagi</button></body></html>";
        view.loadDataWithBaseURL(null, offlineHtml, "text/html", "UTF-8", null);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getExtras() != null) {
            String newUrl = handleDeepLink(intent);
            if (!newUrl.equals(getHomeUrl())) {
                if (isNetworkAvailable()) {
                    webView.loadUrl(newUrl);
                } else {
                    showOfflineScreen(webView);
                }
            }
        }
    }

    private String handleDeepLink(Intent intent) {
        String urlToLoad = getHomeUrl();
        if (intent != null && intent.getExtras() != null) {
            String type = intent.getStringExtra("type");
            if ("deposit_success".equals(type)) {
                String notifId = intent.getStringExtra("notification_id");
                urlToLoad = getRootApiUrl() + (notifId != null ? "user/notifications.php?show_id=" + notifId : "user/notifications.php");
            } else if ("transaction_success".equals(type) || "transaction_failed".equals(type)) {
                String trxId = intent.getStringExtra("transaction_id");
                if (trxId != null) {
                    urlToLoad = getRootApiUrl() + "user/transaction_detail.php?id=" + trxId;
                }
            } else if (intent.hasExtra("target_url")) {
                String target = intent.getStringExtra("target_url");
                if (target != null && !target.isEmpty()) {
                    urlToLoad = target.startsWith("http") ? target : getRootApiUrl() + (target.startsWith("/") ? target.substring(1) : target);
                }
            }
        }
        return urlToLoad;
    }

    private void handleAdminLogin(String tenantId) {
        final String cleanTid = (tenantId == null || tenantId.trim().isEmpty()) ? "1" : tenantId.trim();
        getSharedPreferences("CurvaPrefs", MODE_PRIVATE).edit()
                .putBoolean("is_admin_logged_in", true)
                .putString("admin_tenant_id", cleanTid)
                .apply();
        try {
            if ("1".equals(cleanTid)) {
                FirebaseMessaging.getInstance().subscribeToTopic("admin_notif");
            } else {
                FirebaseMessaging.getInstance().unsubscribeFromTopic("admin_notif");
                FirebaseMessaging.getInstance().subscribeToTopic("admin_notif_tenant_" + cleanTid);
            }
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(new com.google.android.gms.tasks.OnCompleteListener<String>() {
                @Override
                public void onComplete(com.google.android.gms.tasks.Task<String> task) {
                    if (task.isSuccessful() && task.getResult() != null) {
                        fcmToken = task.getResult();
                        sendFcmTokenToWeb();
                    }
                }
            });
        } catch (Throwable t) {}
    }

    private void handleAdminLogout() {
        String oldTid = getSharedPreferences("CurvaPrefs", MODE_PRIVATE).getString("admin_tenant_id", "1");
        getSharedPreferences("CurvaPrefs", MODE_PRIVATE).edit()
                .putBoolean("is_admin_logged_in", false)
                .remove("admin_tenant_id")
                .apply();
        fcmToken = "";
        try {
            FirebaseMessaging.getInstance().unsubscribeFromTopic("admin_notif");
            if (oldTid != null && !oldTid.isEmpty()) {
                FirebaseMessaging.getInstance().unsubscribeFromTopic("admin_notif_tenant_" + oldTid);
            }
            FirebaseMessaging.getInstance().deleteToken();
        } catch (Throwable t) {}
    }

    private boolean handleAndroidBridge(String message, String defaultValue, JsPromptResult result) {
        if (message != null && message.startsWith("AndroidBridge:")) {
            String action = message.replace("AndroidBridge:", "");

            if (action.equals("getContacts")) {
                result.confirm(getContactsFromDevice());
                return true;
            } else if (action.equals("requestContactPermission")) {
                requestContactPermission();
                result.confirm("");
                return true;
            } else if (action.equals("showToast")) {
                showToast(defaultValue);
                result.confirm("");
                return true;
            } else if (action.equals("openContactPicker")) {
                openContactPicker();
                result.confirm("");
                return true;
            } else if (action.equals("scanBarcode")) {
                scanBarcode();
                result.confirm("");
                return true;
            } else if (action.equals("shareImage")) {
                shareImage(defaultValue);
                result.confirm("");
                return true;
            } else if (action.equals("openApp")) {
                openAppNative(defaultValue);
                result.confirm("");
                return true;
            } else if (action.equals("updateFCMToken")) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        sendFcmTokenToWeb();
                    }
                });
                result.confirm("");
                return true;
            } else if (action.equals("onAdminLogin")) {
                handleAdminLogin(defaultValue);
                result.confirm("OK");
                return true;
            } else if (action.equals("onAdminLogout")) {
                handleAdminLogout();
                result.confirm("OK");
                return true;
            } else if (action.equals("setTenantId")) {
                if (defaultValue != null && !defaultValue.trim().isEmpty()) {
                    getSharedPreferences("CurvaPrefs", MODE_PRIVATE).edit()
                            .putString("tenant_id", defaultValue.trim())
                            .apply();
                }
                result.confirm("OK");
                return true;
            } else if (action.equals("setAppLock")) {
                getSharedPreferences("CurvaPrefs", MODE_PRIVATE).edit().putBoolean("is_app_lock_enabled", defaultValue.equals("true")).apply();
                result.confirm("");
                return true;
            } else if (action.equals("setThemeColor")) {
                applyDynamicThemeColor(defaultValue);
                result.confirm("");
                return true;
            } else if (action.equals("retryConnection")) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isNetworkAvailable()) {
                            webView.loadUrl(getHomeUrl());
                        } else {
                            showToast("Koneksi internet masih terputus.");
                        }
                    }
                });
                result.confirm("");
                return true;
            } else if (action.equals("shareReceiptText")) {
                String base64Str = defaultValue;
                String captionStr = "Berikut adalah bukti pembayaran.";
                if (defaultValue != null && defaultValue.contains("|||SPLIT|||")) {
                    String[] parts = defaultValue.split("\\|\\|\\|SPLIT\\|\\|\\|");
                    base64Str = parts.length > 0 ? parts[0] : "";
                    captionStr = parts.length > 1 ? parts[1] : "";
                }
                shareReceiptText(base64Str, captionStr);
                result.confirm("");
                return true;
            } else if (action.equals("saveImage")) {
                String base64Str = defaultValue;
                String fileNameStr = "QRIS_Deposit.png";
                if (defaultValue != null && defaultValue.contains("|||SPLIT|||")) {
                    String[] parts = defaultValue.split("\\|\\|\\|SPLIT\\|\\|\\|");
                    base64Str = parts.length > 0 ? parts[0] : "";
                    fileNameStr = parts.length > 1 ? parts[1] : "QRIS_Deposit.png";
                }
                saveImage(base64Str, fileNameStr);
                result.confirm("");
                return true;
            } else if (action.equals("savePdf") || action.equals("saveFile")) {
                String b64   = defaultValue == null ? "" : defaultValue;
                String fname = "Branding.pdf";
                String mime  = "application/pdf";
                if (defaultValue != null && defaultValue.contains("|||SPLIT|||")) {
                    String[] parts = defaultValue.split("\\|\\|\\|SPLIT\\|\\|\\|");
                    b64   = parts.length > 0 ? parts[0] : "";
                    fname = parts.length > 1 ? parts[1] : "Branding.pdf";
                    mime  = parts.length > 2 ? parts[2] : "application/pdf";
                }
                result.confirm("OK");
                savePdfNative(b64, fname, mime);
                return true;
            } else if (action.equals("printReceipt")) {
                String textToPrint = defaultValue;
                String logoBase64 = "";
                if (defaultValue != null && defaultValue.contains("|||SPLIT|||")) {
                    String[] parts = defaultValue.split("\\|\\|\\|SPLIT\\|\\|\\|");
                    textToPrint = parts.length > 0 ? parts[0] : "";
                    logoBase64 = parts.length > 1 ? parts[1] : "";
                }
                autoPrintReceipt(textToPrint, logoBase64);
                result.confirm("");
                return true;
            } else if (action.equals("getPrinters")) {
                result.confirm(getPairedPrintersList());
                return true;
            } else if (action.equals("printReceiptMAC")) {
                String textToPrint = "";
                String logoBase64 = "";
                String macAddress = "";
                if (defaultValue != null && defaultValue.contains("|||SPLIT|||")) {
                    String[] parts = defaultValue.split("\\|\\|\\|SPLIT\\|\\|\\|");
                    textToPrint = parts.length > 0 ? parts[0] : "";
                    logoBase64 = parts.length > 1 ? parts[1] : "";
                    macAddress = parts.length > 2 ? parts[2] : "";
                }
                printToSpecificPrinter(textToPrint, logoBase64, macAddress);
                result.confirm("");
                return true;
            }
        }
        return false;
    }

    private void setupWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        settings.setSaveFormData(false);
        settings.setSavePassword(false);
        webView.clearFormData();

        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setLoadsImagesAutomatically(true);
        settings.setBlockNetworkImage(false);
        settings.setUserAgentString(settings.getUserAgentString() + " CurvaApp");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        // Daftarkan window.Android sejak awal sebelum halaman dimuat
        webView.addJavascriptInterface(new WebAppInterface(), "Android");

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {
                if (MainActivity.this.filePathCallback != null) {
                    MainActivity.this.filePathCallback.onReceiveValue(null);
                }
                MainActivity.this.filePathCallback = filePathCallback;
                String[] acceptTypes = fileChooserParams.getAcceptTypes();
                Intent intent;
                String chooserTitle;

                boolean acceptsVideo = false;
                boolean acceptsImage = false;
                if (acceptTypes != null) {
                    for (String t : acceptTypes) {
                        if (t == null) continue;
                        if (t.contains("video")) acceptsVideo = true;
                        if (t.contains("image")) acceptsImage = true;
                    }
                }

                if (acceptsImage && !acceptsVideo) {
                    intent = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                    intent.setType("image/*");
                    chooserTitle = "Pilih Aplikasi Foto";
                } else if (acceptsImage && acceptsVideo) {
                    intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/mp4"});
                    chooserTitle = "Pilih Gambar / GIF / Video MP4";
                } else {
                    intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    chooserTitle = "Pilih Aplikasi File Manager";
                }

                Intent chooserIntent = Intent.createChooser(intent, chooserTitle);
                try {
                    startActivityForResult(chooserIntent, FILE_CHOOSER_REQUEST);
                    return true;
                } catch (ActivityNotFoundException e) {
                    MainActivity.this.filePathCallback = null;
                    return false;
                }
            }

            @Override
            public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, JsPromptResult result) {
                if (MainActivity.this.handleAndroidBridge(message, defaultValue, result)) {
                    return true;
                }
                return super.onJsPrompt(view, url, message, defaultValue, result);
            }
        });

        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimeType, long contentLength) {
                if (url == null) return;

                if (url.startsWith("blob:") || url.startsWith("data:")) {
                    showToast("File ini harus disimpan lewat tombol aplikasi");
                    return;
                }
                try {
                    String name = URLUtil.guessFileName(url, contentDisposition, mimeType);
                    DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));

                    String cookie = CookieManager.getInstance().getCookie(url);
                    if (cookie != null) req.addRequestHeader("Cookie", cookie);
                    if (userAgent != null) req.addRequestHeader("User-Agent", userAgent);

                    req.setTitle(name);
                    req.setDescription("Mengunduh file aplikasi");
                    req.setMimeType(mimeType == null ? "application/octet-stream" : mimeType);
                    req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);

                    DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                    if (dm != null) {
                        dm.enqueue(req);
                        showToast("Mengunduh " + name);
                    }
                } catch (Exception e) {
                    showToast("Gagal memulai unduhan: " + e.getMessage());
                }
            }
        });
    }

    private void savePdfNative(final String base64String, final String fileName, final String mimeType) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String pure = base64String == null ? "" : base64String.trim();
                    if (pure.startsWith("data:")) {
                        int c = pure.indexOf(',');
                        if (c > 0) pure = pure.substring(c + 1);
                    }
                    if (pure.isEmpty()) { notifyPdfResult(false, "Data PDF kosong"); return; }

                    final byte[] bytes = Base64.decode(pure, Base64.DEFAULT);
                    if (bytes.length < 5 || bytes[0] != '%' || bytes[1] != 'P'
                            || bytes[2] != 'D' || bytes[3] != 'F') {
                        notifyPdfResult(false, "Data yang diterima bukan file PDF");
                        return;
                    }

                    String name = (fileName == null || fileName.trim().isEmpty())
                            ? "Branding.pdf" : fileName.trim();
                    name = name.replaceAll("[^A-Za-z0-9._-]", "_");
                    if (!name.toLowerCase().endsWith(".pdf")) name += ".pdf";
                    final String finalName = name;
                    final String mime = (mimeType == null || mimeType.isEmpty())
                            ? "application/pdf" : mimeType;

                    Uri savedUri;

                    if (Build.VERSION.SDK_INT >= 29) {
                        ContentValues v = new ContentValues();
                        v.put(MediaStore.Downloads.DISPLAY_NAME, finalName);
                        v.put(MediaStore.Downloads.MIME_TYPE, mime);
                        v.put(MediaStore.Downloads.IS_PENDING, 1);

                        ContentResolver cr = getContentResolver();
                        Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                        if (uri == null) throw new IOException("MediaStore menolak file");

                        OutputStream os = cr.openOutputStream(uri);
                        if (os == null) throw new IOException("Stream tidak tersedia");
                        os.write(bytes);
                        os.flush();
                        os.close();

                        v.clear();
                        v.put(MediaStore.Downloads.IS_PENDING, 0);
                        cr.update(uri, v, null, null);
                        savedUri = uri;

                    } else {
                        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(
                                android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                != PackageManager.PERMISSION_GRANTED) {
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    requestPermissions(new String[]{
                                            android.Manifest.permission.WRITE_EXTERNAL_STORAGE},
                                            REQUEST_STORAGE_PERMISSION);
                                }
                            });
                            notifyPdfResult(false, "Izinkan akses penyimpanan, lalu ulangi Download");
                            return;
                        }
                        File dir = Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS);
                        if (!dir.exists()) dir.mkdirs();
                        File f = new File(dir, finalName);
                        FileOutputStream fos = new FileOutputStream(f);
                        fos.write(bytes);
                        fos.flush();
                        fos.close();
                        sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(f)));
                        savedUri = FileProvider.getUriForFile(MainActivity.this,
                                getPackageName() + ".fileprovider", f);
                    }

                    notifyPdfResult(true, "PDF tersimpan di folder Download: " + finalName);
                    openSavedPdf(savedUri, mime);

                } catch (final Exception e) {
                    notifyPdfResult(false, "Gagal menyimpan PDF: " + e.getMessage());
                }
            }
        }).start();
    }

    private void openSavedPdf(final Uri uri, final String mime) {
        if (uri == null) return;
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    i.setDataAndType(uri, mime);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception e) {}
            }
        });
    }

    private void notifyPdfResult(final boolean ok, final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
                String js = "javascript:if(typeof onPdfSaveResult==='function'){onPdfSaveResult("
                        + (ok ? "true" : "false") + ", " + JSONObject.quote(msg) + ");}";
                webView.evaluateJavascript(js, null);
            }
        });
    }

    private String getPairedPrintersList() {
        final BluetoothAdapter bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            return "NOT_SUPPORTED";
        }
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"}, REQUEST_BLUETOOTH_PERMISSION);
            return "[]";
        }

        JSONArray arr = new JSONArray();
        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();

        for (BluetoothDevice device : pairedDevices) {
            try {
                String name = device.getName() != null ? device.getName() : "Printer";
                int majorClass = device.getBluetoothClass() != null ? device.getBluetoothClass().getMajorDeviceClass() : -1;
                if (majorClass == BluetoothClass.Device.Major.IMAGING || name.toLowerCase().contains("print") || name.toLowerCase().contains("mtp") || name.toLowerCase().contains("zj") || name.toLowerCase().contains("58") || name.toLowerCase().contains("80") || name.toLowerCase().contains("pt-") || name.toLowerCase().contains("blue")) {
                    JSONObject obj = new JSONObject();
                    obj.put("name", name);
                    obj.put("mac", device.getAddress());
                    arr.put(obj);
                }
            } catch (Exception e) {}
        }
        return arr.toString();
    }

    private void printToSpecificPrinter(final String textToPrint, final String logoBase64, final String macAddress) {
        final BluetoothAdapter bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled() || macAddress == null || macAddress.isEmpty()) {
            notifyWebPrintFailed("Gagal menyambung. Bluetooth tidak aktif atau MAC salah.");
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    BluetoothDevice device = bluetoothAdapter.getRemoteDevice(macAddress);
                    UUID uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
                    byte[] imageBytes = null;

                    if (logoBase64 != null && logoBase64.startsWith("data:image")) {
                        try {
                            String pureBase64 = logoBase64.substring(logoBase64.indexOf(",") + 1);
                            byte[] decodedString = Base64.decode(pureBase64, Base64.DEFAULT);
                            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                            if (bitmap != null) {
                                int targetWidth = 360;
                                targetWidth = (targetWidth / 8) * 8;
                                int targetHeight = (int) (bitmap.getHeight() * ((float) targetWidth / bitmap.getWidth()));
                                Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true);
                                imageBytes = decodeBitmapToEscPos(scaledBitmap);
                            }
                        } catch (Exception e) {}
                    }

                    BluetoothSocket socket = device.createRfcommSocketToServiceRecord(uuid);
                    socket.connect();
                    OutputStream outputStream = socket.getOutputStream();
                    outputStream.write(new byte[]{27, 64});

                    if (imageBytes != null) {
                        outputStream.write(new byte[]{27, 97, 1});
                        outputStream.flush();
                        int chunkSize = 256;
                        for (int i = 0; i < imageBytes.length; i += chunkSize) {
                            int length = Math.min(chunkSize, imageBytes.length - i);
                            outputStream.write(imageBytes, i, length);
                            outputStream.flush();
                            Thread.sleep(15);
                        }
                        outputStream.write("\n\n".getBytes());
                        outputStream.flush();
                        Thread.sleep(400);
                    }

                    outputStream.write(textToPrint.getBytes("UTF-8"));
                    outputStream.write("\n\n\n".getBytes());
                    outputStream.flush();
                    socket.close();

                    final String pName = device.getName();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            webView.evaluateJavascript("javascript:if(typeof onPrintResult === 'function'){onPrintResult(true, 'Berhasil mencetak di printer: " + pName + "');}", null);
                        }
                    });
                } catch (Exception e) {
                    notifyWebPrintFailed("Gagal terhubung ke printer. Pastikan printer menyala.");
                }
            }
        }).start();
    }

    private void notifyWebPrintFailed(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                webView.evaluateJavascript("javascript:if(typeof onPrintResult === 'function'){onPrintResult(false, '" + msg + "');}", null);
            }
        });
    }

    private void autoPrintReceipt(final String textToPrint, final String logoBase64) {
        final BluetoothAdapter bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null) {
            notifyWebPrintFailed("Perangkat tidak mendukung Bluetooth");
            return;
        }
        if (!bluetoothAdapter.isEnabled()) {
            notifyWebPrintFailed("Silakan aktifkan Bluetooth HP Anda");
            return;
        }
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"}, REQUEST_BLUETOOTH_PERMISSION);
            notifyWebPrintFailed("Izin Bluetooth belum diberikan");
            return;
        }

        final Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
        if (pairedDevices.size() == 0) {
            notifyWebPrintFailed("Belum ada printer yang di-pairing");
            return;
        }

        final ArrayList<BluetoothDevice> likelyPrinters = new ArrayList<>();
        final ArrayList<BluetoothDevice> otherDevices = new ArrayList<>();

        for (BluetoothDevice device : pairedDevices) {
            String name = device.getName() != null ? device.getName().toLowerCase() : "";
            int majorClass = device.getBluetoothClass() != null ? device.getBluetoothClass().getMajorDeviceClass() : -1;
            if (majorClass == BluetoothClass.Device.Major.AUDIO_VIDEO || majorClass == BluetoothClass.Device.Major.PHONE || majorClass == BluetoothClass.Device.Major.COMPUTER) {
                continue;
            }
            if (majorClass == BluetoothClass.Device.Major.IMAGING || name.toLowerCase().contains("print") || name.toLowerCase().contains("mtp") || name.toLowerCase().contains("zj") || name.toLowerCase().contains("58") || name.toLowerCase().contains("80") || name.toLowerCase().contains("pt-") || name.toLowerCase().contains("blue")) {
                likelyPrinters.add(device);
            } else {
                otherDevices.add(device);
            }
        }

        final ArrayList<BluetoothDevice> devicesToTry = new ArrayList<>();
        devicesToTry.addAll(likelyPrinters);
        devicesToTry.addAll(otherDevices);

        if (devicesToTry.isEmpty()) {
            notifyWebPrintFailed("Tidak ada perangkat tipe printer");
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean isPrinted = false;
                String printerName = "";
                UUID uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
                byte[] imageBytes = null;

                if (logoBase64 != null && logoBase64.startsWith("data:image")) {
                    try {
                        String pureBase64 = logoBase64.substring(logoBase64.indexOf(",") + 1);
                        byte[] decodedString = Base64.decode(pureBase64, Base64.DEFAULT);
                        Bitmap bitmap = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                        if (bitmap != null) {
                            int targetWidth = 360;
                            targetWidth = (targetWidth / 8) * 8;
                            int targetHeight = (int) (bitmap.getHeight() * ((float) targetWidth / bitmap.getWidth()));
                            Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true);
                            imageBytes = decodeBitmapToEscPos(scaledBitmap);
                        }
                    } catch (Exception e) {}
                }

                for (BluetoothDevice device : devicesToTry) {
                    try {
                        BluetoothSocket socket = device.createRfcommSocketToServiceRecord(uuid);
                        socket.connect();
                        OutputStream outputStream = socket.getOutputStream();
                        outputStream.write(new byte[]{27, 64});

                        if (imageBytes != null) {
                            outputStream.write(new byte[]{27, 97, 1});
                            outputStream.flush();
                            int chunkSize = 256;
                            for (int i = 0; i < imageBytes.length; i += chunkSize) {
                                int length = Math.min(chunkSize, imageBytes.length - i);
                                outputStream.write(imageBytes, i, length);
                                outputStream.flush();
                                Thread.sleep(15);
                            }
                            outputStream.write("\n\n".getBytes());
                            outputStream.flush();
                            Thread.sleep(400);
                        }

                        outputStream.write(textToPrint.getBytes("UTF-8"));
                        outputStream.write("\n\n\n".getBytes());
                        outputStream.flush();
                        socket.close();
                        isPrinted = true;
                        printerName = device.getName();
                        break;
                    } catch (Exception e) {
                        continue;
                    }
                }

                if (isPrinted) {
                    final String pN = printerName;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            webView.evaluateJavascript("javascript:if(typeof onPrintResult === 'function'){onPrintResult(true, 'Berhasil mencetak di printer: " + pN + "');}", null);
                        }
                    });
                } else {
                    notifyWebPrintFailed("Gagal terhubung ke seluruh printer paired.");
                }
            }
        }).start();
    }

    private byte[] decodeBitmapToEscPos(Bitmap bmp) {
        int width = bmp.getWidth();
        int height = bmp.getHeight();
        int xBytes = (width + 7) / 8;
        byte[] data = new byte[8 + (xBytes * height)];
        data[0] = 0x1D; data[1] = 0x76; data[2] = 0x30; data[3] = 0x00;
        data[4] = (byte) (xBytes % 256); data[5] = (byte) (xBytes / 256);
        data[6] = (byte) (height % 256); data[7] = (byte) (height / 256);
        int idx = 8;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < xBytes * 8; x += 8) {
                byte b = 0;
                for (int k = 0; k < 8; k++) {
                    if (x + k < width) {
                        int pixel = bmp.getPixel(x + k, y);
                        if (Color.alpha(pixel) < 128) continue;
                        int luminance = (int) (Color.red(pixel) * 0.299 + Color.green(pixel) * 0.587 + Color.blue(pixel) * 0.114);
                        if (luminance < 235) {
                            b |= (1 << (7 - k));
                        }
                    }
                }
                data[idx++] = b;
            }
        }
        return data;
    }

    private void shareImage(String base64Data) {
        try {
            byte[] decodedString = Base64.decode(base64Data, Base64.DEFAULT);
            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
            File cachePath = new File(getCacheDir(), "images");
            cachePath.mkdirs();
            File file = new File(cachePath, "struk_pembayaran.png");
            FileOutputStream stream = new FileOutputStream(file);
            decodedByte.compress(Bitmap.CompressFormat.PNG, 100, stream);
            stream.close();
            Uri contentUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);

            if (contentUri != null) {
                Intent shareIntent = new Intent();
                shareIntent.setAction(Intent.ACTION_SEND);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                shareIntent.setDataAndType(contentUri, getContentResolver().getType(contentUri));
                shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
                shareIntent.putExtra(Intent.EXTRA_TEXT, "Berikut adalah bukti pembayaran.");
                startActivity(Intent.createChooser(shareIntent, "Bagikan Struk Melalui..."));
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void shareReceiptText(String base64Data, String customCaption) {
        try {
            byte[] decodedString = Base64.decode(base64Data, Base64.DEFAULT);
            Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
            File cachePath = new File(getCacheDir(), "images");
            cachePath.mkdirs();
            File file = new File(cachePath, "struk_pembayaran.png");
            FileOutputStream stream = new FileOutputStream(file);
            decodedByte.compress(Bitmap.CompressFormat.PNG, 100, stream);
            stream.close();
            Uri contentUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);

            if (contentUri != null) {
                Intent shareIntent = new Intent();
                shareIntent.setAction(Intent.ACTION_SEND);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                shareIntent.setDataAndType(contentUri, getContentResolver().getType(contentUri));
                shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
                shareIntent.putExtra(Intent.EXTRA_TEXT, customCaption);
                startActivity(Intent.createChooser(shareIntent, "Bagikan Struk Melalui..."));
            }
        } catch (IOException e) {
            e.printStackTrace();
            showToast("Gagal memproses gambar struk");
        }
    }

    public void saveImage(String base64String, String fileName) {
        try {
            byte[] decodedString = android.util.Base64.decode(base64String, android.util.Base64.DEFAULT);
            android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
            android.content.ContentValues values = new android.content.ContentValues();
            values.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 1);
            }

            android.content.ContentResolver resolver = MainActivity.this.getContentResolver();
            android.net.Uri uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

            if (uri != null) {
                java.io.OutputStream out = resolver.openOutputStream(uri);
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
                out.flush();
                out.close();
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    values.clear();
                    values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0);
                    resolver.update(uri, values, null, null);
                }
                MainActivity.this.runOnUiThread(new Runnable() {
                    public void run() {
                        android.widget.Toast.makeText(MainActivity.this, "Gambar berhasil disimpan ke Galeri", android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                throw new Exception("URI is null");
            }
        } catch (Exception e) {
            e.printStackTrace();
            MainActivity.this.runOnUiThread(new Runnable() {
                public void run() {
                    android.widget.Toast.makeText(MainActivity.this, "Gagal menyimpan gambar", android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void scanBarcode() {
        try {
            Intent intent = new Intent(this, CaptureActivity.class);
            intent.putExtra("SCAN_MODE", "QR_CODE_MODE,PRODUCT_MODE");
            intent.putExtra("ORIENTATION_LOCK", true);
            startActivityForResult(intent, BARCODE_SCAN_REQUEST);
        } catch (Exception e) {
            try {
                Intent intent = new Intent("com.google.zxing.client.android.SCAN");
                intent.putExtra("SCAN_MODE", "QR_CODE_MODE,PRODUCT_MODE");
                startActivityForResult(intent, BARCODE_SCAN_REQUEST);
            } catch (Exception ex) {}
        }
    }

    private void openContactPicker() {
        if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.READ_CONTACTS}, REQUEST_CONTACT_PERMISSION);
            return;
        }
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType(ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE);
        startActivityForResult(intent, PICK_CONTACT_REQUEST);
    }

    private String getContactsFromDevice() {
        if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return "[]";
        }
        JSONArray contactsArray = new JSONArray();
        ContentResolver cr = getContentResolver();

        try {
            Cursor cursor = cr.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null, null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            if (cursor != null && cursor.getCount() > 0) {
                int nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                int phoneIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);
                while (cursor.moveToNext()) {
                    String name = cursor.getString(nameIndex);
                    String phone = cursor.getString(phoneIndex);
                    if (phone != null) {
                        phone = phone.replaceAll("[^0-9]", "");
                        if (phone.startsWith("62")) { phone = "0" + phone.substring(2); }
                        if (phone.length() > 13) { phone = phone.substring(phone.length() - 13); }
                    }
                    if (name != null && phone != null && phone.length() >= 10) {
                        JSONObject contact = new JSONObject();
                        contact.put("name", name);
                        contact.put("tel", phone);
                        contactsArray.put(contact);
                    }
                }
                cursor.close();
            }
        } catch (Exception e) {}

        return contactsArray.toString();
    }

    private void requestContactPermission() {
        requestPermissions(new String[]{android.Manifest.permission.READ_CONTACTS}, REQUEST_CONTACT_PERMISSION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CONTACT_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openContactPicker();
            } else {
                webView.evaluateJavascript("javascript:onAndroidContactsError('Izin ditolak')", null);
            }
        }
        if (requestCode == REQUEST_STORAGE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showToast("Izin diberikan. Silakan tekan Download lagi.");
            } else {
                showToast("Izin penyimpanan ditolak. PDF tidak bisa disimpan.");
            }
        }
    }

    private void setSystemBarColors() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);

            window.setStatusBarColor(Color.parseColor(activeThemeColor));
            window.setNavigationBarColor(Color.WHITE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                int flags = window.getDecorView().getSystemUiVisibility();
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                window.getDecorView().setSystemUiVisibility(flags);
            }
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }

    private void setupCookies() {
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cookieManager.setAcceptThirdPartyCookies(webView, true);
        }
    }

    private void saveCookies() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                CookieManager.getInstance().flush();
            } catch (Exception e) {}
        }
    }

    private void loadFcmToken() {
        try {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken().addOnCompleteListener(new com.google.android.gms.tasks.OnCompleteListener<String>() {
                @Override
                public void onComplete(com.google.android.gms.tasks.Task<String> task) {
                    if (!task.isSuccessful()) { fcmToken = ""; return; }
                    fcmToken = task.getResult();
                    sendFcmTokenToWeb();
                }
            });
        } catch (Throwable t) {
            fcmToken = "";
        }
    }

    public void sendFcmTokenToWeb() {
        if (webView == null) return;

        if (isAdminApplication()) {
            boolean isAdminLoggedIn = getSharedPreferences("CurvaPrefs", MODE_PRIVATE)
                    .getBoolean("is_admin_logged_in", false);
            if (!isAdminLoggedIn) {
                return;
            }
        }

        if (fcmToken == null || fcmToken.equals("")) { loadFcmToken(); return; }

        try {
            String token = java.net.URLEncoder.encode(fcmToken, "UTF-8");
            String device = java.net.URLEncoder.encode("Android WebView", "UTF-8");
            final String js = "javascript:(function(){ try{var xhr=new XMLHttpRequest(); xhr.open('POST','" + getRootApiUrl() + "api/save_fcm_token.php',true); xhr.setRequestHeader('Content-Type','application/x-www-form-urlencoded'); xhr.send('token=" + token + "&device_name=" + device + "');}catch(e){} })()";

            webView.post(new Runnable() {
                @Override
                public void run() {
                    if (webView != null) {
                        webView.evaluateJavascript(js, null);
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void showToast(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openAppNative(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            try {
                if (url.startsWith("whatsapp://")) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url.replace("whatsapp://send?phone=", "https://wa.me/"))));
                } else if (url.startsWith("tg://")) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url.replace("tg://resolve?domain=", "https://t.me/"))));
                }
            } catch (Exception ex) {}
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_CHOOSER_REQUEST) {
            if (filePathCallback == null) return;
            Uri[] results = null;
            if (resultCode == Activity.RESULT_OK && data != null) {
                String dataString = data.getDataString();
                if (dataString != null) {
                    results = new Uri[]{Uri.parse(dataString)};
                } else if (data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    results = new Uri[count];
                    for (int i = 0; i < count; i++) {
                        results[i] = data.getClipData().getItemAt(i).getUri();
                    }
                }
            }
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
            return;
        }

        if (requestCode == REQUEST_APP_LOCK) {
            if (resultCode == RESULT_OK) {
                unlockAppAndHideSplash();
            } else {
                showToast("Autentikasi batal/gagal.");
                finish();
            }
            return;
        }

        if (requestCode == PICK_CONTACT_REQUEST) {
            if (resultCode == RESULT_OK && data != null) {
                Uri contactData = data.getData();
                Cursor cursor = getContentResolver().query(contactData, null, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                    int numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);
                    String name = cursor.getString(nameIndex);
                    String number = cursor.getString(numberIndex);
                    cursor.close();

                    if (number != null) {
                        number = number.replaceAll("[^0-9]", "");
                        if (number.startsWith("62")) {
                            number = "0" + number.substring(2);
                        }
                    }

                    final String finalName = name != null ? name : "";
                    final String finalNumber = number != null ? number : "";

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String js = "javascript:(function(){" +
                                        "if(typeof onContactSelected === 'function') { onContactSelected('" + finalName + "', '" + finalNumber + "'); }" +
                                        "else if(typeof setContact === 'function') { setContact('" + finalName + "', '" + finalNumber + "'); }" +
                                        "else {" +
                                        "   var inputs = document.querySelectorAll('input[type=tel], input[name=tujuan], input[name=nomor], input[name=phone], #tujuan, #nomor, #phone');" +
                                        "   if(inputs.length > 0) {" +
                                        "       inputs[0].value = '" + finalNumber + "';" +
                                        "       inputs[0].dispatchEvent(new Event('input', { bubbles: true }));" +
                                        "       inputs[0].dispatchEvent(new Event('change', { bubbles: true }));" +
                                        "   }" +
                                        "}" +
                                        "})()";
                            webView.evaluateJavascript(js, null);
                        }
                    });
                }
            }
            return;
        }

        if (requestCode == BARCODE_SCAN_REQUEST) {
            if (resultCode == RESULT_OK && data != null) {
                String scanResult = data.getStringExtra("SCAN_RESULT");
                if (scanResult == null) {
                    try {
                        com.google.zxing.integration.android.IntentResult result = com.google.zxing.integration.android.IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
                        if (result != null) scanResult = result.getContents();
                    } catch (Exception e) {}
                }

                final String finalScanResult = scanResult;
                if (finalScanResult != null) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            webView.evaluateJavascript("javascript:if(typeof onBarcodeScanned === 'function'){onBarcodeScanned('" + finalScanResult + "');}", null);
                        }
                    });
                }
            }
            return;
        }
    }
}
