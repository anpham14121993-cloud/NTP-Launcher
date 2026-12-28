package com.vietglass.tv.data;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import com.vietglass.tv.util.ViDateFormatter;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Quét ứng dụng TV & ứng dụng cài ngoài (Sideload), kèm bộ nhớ đệm icon/banner LruCache
 * giới hạn chặt 12 MB cho TV Box 32-bit cấu hình thấp.
 */
public final class AppRepository {
    public interface LoadCallback {
        void onAppsLoaded(List<AppInfo> allApps);
    }

    public interface ArtworkCallback {
        void onArtworkReady(Bitmap artwork, boolean isBanner, int accentColor);
    }

    private final Context appContext;
    private final PackageManager pm;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final LruCache<String, Bitmap> bitmapCache;
    private final Map<String, Boolean> isBannerMap = Collections.synchronizedMap(new HashMap<String, Boolean>());
    private final Map<String, Integer> accentColorMap = Collections.synchronizedMap(new HashMap<String, Integer>());

    public AppRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.pm = this.appContext.getPackageManager();
        int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024L);
        int cacheKb = Math.min(12 * 1024, Math.max(2 * 1024, maxKb / 8));
        this.bitmapCache = new LruCache<String, Bitmap>(cacheKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return Math.max(1, value.getByteCount() / 1024);
            }
        };
    }

    public void loadAppsAsync(final LoadCallback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final List<AppInfo> apps = queryInstalledApps();
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onAppsLoaded(apps);
                    }
                });
            }
        });
    }

    private List<AppInfo> queryInstalledApps() {
        String selfPkg = appContext.getPackageName();
        Map<String, AppInfo> map = new LinkedHashMap<String, AppInfo>();

        // 1. Ứng dụng Android TV (Leanback)
        Intent tvIntent = new Intent(Intent.ACTION_MAIN);
        tvIntent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> tvList = safeQuery(tvIntent);
        for (ResolveInfo ri : tvList) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (selfPkg.equals(pkg) || map.containsKey(pkg)) continue;
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            String label = safeLabel(ri, pkg);
            boolean sys = ai != null && (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            map.put(pkg, new AppInfo(pkg, label, true, sys, ai));
        }

        // 2. Ứng dụng cài ngoài / điện thoại (Sideload)
        Intent stdIntent = new Intent(Intent.ACTION_MAIN);
        stdIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> stdList = safeQuery(stdIntent);
        for (ResolveInfo ri : stdList) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (selfPkg.equals(pkg) || map.containsKey(pkg)) continue;
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            String label = safeLabel(ri, pkg);
            boolean sys = ai != null && (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            map.put(pkg, new AppInfo(pkg, label, false, sys, ai));
        }

        List<AppInfo> result = new ArrayList<AppInfo>(map.values());
        final Collator viCollator = Collator.getInstance(ViDateFormatter.VI_LOCALE);
        Collections.sort(result, new Comparator<AppInfo>() {
            @Override
            public int compare(AppInfo a, AppInfo b) {
                return viCollator.compare(a.label, b.label);
            }
        });
        return result;
    }

    private List<ResolveInfo> safeQuery(Intent intent) {
        try {
            List<ResolveInfo> res = pm.queryIntentActivities(intent, 0);
            return res == null ? Collections.<ResolveInfo>emptyList() : res;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String safeLabel(ResolveInfo ri, String fallbackPkg) {
        try {
            CharSequence cs = ri.loadLabel(pm);
            if (cs != null && cs.length() > 0) {
                return cs.toString().trim();
            }
        } catch (Exception ignored) {
        }
        return fallbackPkg;
    }

    public void loadArtworkAsync(final AppInfo info, final ArtworkCallback callback) {
        final String pkg = info.packageName;
        Bitmap cached = bitmapCache.get(pkg);
        Boolean cachedIsBanner = isBannerMap.get(pkg);
        Integer cachedAccent = accentColorMap.get(pkg);
        if (cached != null && !cached.isRecycled() && cachedIsBanner != null && cachedAccent != null) {
            callback.onArtworkReady(cached, cachedIsBanner, cachedAccent);
            return;
        }

        executor.execute(new Runnable() {
            @Override
            public void run() {
                Drawable drawable = null;
                boolean isBanner = false;
                try {
                    drawable = pm.getApplicationBanner(pkg);
                    if (drawable != null) {
                        isBanner = true;
                    }
                } catch (Exception ignored) {
                }
                if (drawable == null && info.applicationInfo != null) {
                    try {
                        drawable = info.applicationInfo.loadBanner(pm);
                        if (drawable != null) {
                            isBanner = true;
                        }
                    } catch (Exception ignored) {
                    }
                }
                if (drawable == null) {
                    try {
                        drawable = pm.getApplicationIcon(pkg);
                    } catch (Exception ignored) {
                    }
                }

                Bitmap bmp = null;
                if (drawable != null) {
                    int targetW = isBanner ? 320 : 128;
                    int targetH = isBanner ? 180 : 128;
                    bmp = drawableToBitmap(drawable, targetW, targetH);
                }
                int accent = bmp != null ? extractAccentColor(bmp) : 0xFF38BDF8;
                if (bmp != null) {
                    bitmapCache.put(pkg, bmp);
                }
                isBannerMap.put(pkg, isBanner);
                accentColorMap.put(pkg, accent);

                final Bitmap finalBmp = bmp;
                final boolean finalBanner = isBanner;
                final int finalAccent = accent;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onArtworkReady(finalBmp, finalBanner, finalAccent);
                    }
                });
            }
        });
    }

    public boolean launchApp(String packageName) {
        try {
            Intent intent = pm.getLeanbackLaunchIntentForPackage(packageName);
            if (intent == null) {
                intent = pm.getLaunchIntentForPackage(packageName);
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                appContext.startActivity(intent);
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public void invalidatePackage(String packageName) {
        bitmapCache.remove(packageName);
        isBannerMap.remove(packageName);
        accentColorMap.remove(packageName);
    }

    public void clearCache() {
        bitmapCache.evictAll();
        isBannerMap.clear();
        accentColorMap.clear();
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private static Bitmap drawableToBitmap(Drawable drawable, int targetW, int targetH) {
        if (drawable instanceof BitmapDrawable) {
            Bitmap b = ((BitmapDrawable) drawable).getBitmap();
            if (b != null && !b.isRecycled()) {
                if (b.getWidth() > targetW * 1.5f || b.getHeight() > targetH * 1.5f) {
                    float scale = Math.min((float) targetW / b.getWidth(), (float) targetH / b.getHeight());
                    int nw = Math.max(1, Math.round(b.getWidth() * scale));
                    int nh = Math.max(1, Math.round(b.getHeight() * scale));
                    return Bitmap.createScaledBitmap(b, nw, nh, true);
                }
                return b;
            }
        }
        int w = drawable.getIntrinsicWidth() > 0 ? Math.min(drawable.getIntrinsicWidth(), targetW) : targetW;
        int h = drawable.getIntrinsicHeight() > 0 ? Math.min(drawable.getIntrinsicHeight(), targetH) : targetH;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        drawable.setBounds(0, 0, w, h);
        drawable.draw(canvas);
        return out;
    }

    private static int extractAccentColor(Bitmap bmp) {
        try {
            Bitmap tiny = Bitmap.createScaledBitmap(bmp, 8, 8, true);
            long rSum = 0, gSum = 0, bSum = 0;
            int count = 0;
            for (int y = 0; y < tiny.getHeight(); y++) {
                for (int x = 0; x < tiny.getWidth(); x++) {
                    int px = tiny.getPixel(x, y);
                    int a = Color.alpha(px);
                    if (a < 100) continue;
                    int r = Color.red(px);
                    int g = Color.green(px);
                    int b = Color.blue(px);
                    // Bỏ qua điểm ảnh quá tối/quá trắng để lấy màu đặc trưng đẹp
                    int lum = (r * 299 + g * 587 + b * 114) / 1000;
                    if (lum < 25 || lum > 240) continue;
                    rSum += r;
                    gSum += g;
                    bSum += b;
                    count++;
                }
            }
            if (tiny != bmp) {
                tiny.recycle();
            }
            if (count == 0) {
                return 0xFF38BDF8;
            }
            int r = (int) (rSum / count);
            int g = (int) (gSum / count);
            int b = (int) (bSum / count);
            return Color.argb(255, r, g, b);
        } catch (Exception e) {
            return 0xFF38BDF8;
        }
    }
}
