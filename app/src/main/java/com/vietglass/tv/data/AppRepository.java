package com.vietglass.tv.data;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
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
 * Quét ứng dụng Android TV (Leanback) và tải banner/icon đầy đủ, luôn render sang Bitmap ARGB_8888
 * phần mềm và kiểm tra pixel hiển thị để không bao giờ bị mất icon hay ô trắng/đen rỗng.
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

        // Ưu tiên chỉ lấy ứng dụng Android TV (Leanback)
        Intent tvIntent = new Intent(Intent.ACTION_MAIN);
        tvIntent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> list = safeQuery(tvIntent);
        addResolveInfos(list, selfPkg, map);

        // Chỉ dự phòng CATEGORY_LAUNCHER nếu máy không có ứng dụng Leanback nào (TV Box AOSP cũ)
        if (map.isEmpty()) {
            Intent stdIntent = new Intent(Intent.ACTION_MAIN);
            stdIntent.addCategory(Intent.CATEGORY_LAUNCHER);
            addResolveInfos(safeQuery(stdIntent), selfPkg, map);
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

    private void addResolveInfos(List<ResolveInfo> list, String selfPkg, Map<String, AppInfo> map) {
        for (ResolveInfo ri : list) {
            ActivityInfo act = ri.activityInfo;
            if (act == null) continue;
            String pkg = act.packageName;
            if (pkg == null || selfPkg.equals(pkg) || map.containsKey(pkg)) continue;
            ApplicationInfo ai = act.applicationInfo;
            ComponentName cn = new ComponentName(pkg, act.name);
            String label = safeLabel(ri, pkg);
            boolean sys = ai != null && (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            map.put(pkg, new AppInfo(pkg, cn, label, sys, act, ai));
        }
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
                Bitmap bmp = null;
                boolean isBanner = false;

                // Bước A: Thử đầy đủ chuỗi banner chuẩn Android TV (chỉ nhận tỉ lệ ngang hợp lệ & có pixel hiển thị)
                Drawable[] bannerCandidates = new Drawable[4];
                bannerCandidates[0] = safeGetActivityBanner(info.componentName);
                bannerCandidates[1] = safeGetApplicationBanner(pkg);
                bannerCandidates[2] = safeLoadActivityBanner(info.activityInfo);
                bannerCandidates[3] = safeLoadApplicationBanner(info.applicationInfo);

                for (Drawable d : bannerCandidates) {
                    if (d == null) continue;
                    int iw = d.getIntrinsicWidth();
                    int ih = d.getIntrinsicHeight();
                    if (iw > 0 && ih > 0 && iw <= ih * 1.15f) {
                        continue; // Bỏ qua drawable vuông/dọc không phải banner TV
                    }
                    Bitmap candidate = renderSoftwareBitmap(d, 320, 180);
                    if (candidate != null && hasVisiblePixels(candidate)) {
                        bmp = candidate;
                        isBanner = true;
                        break;
                    } else if (candidate != null && !candidate.isRecycled()) {
                        candidate.recycle();
                    }
                }

                // Bước B: Nếu không có banner hợp lệ -> thử đầy đủ chuỗi icon chuẩn (luôn render phần mềm ARGB_8888)
                if (bmp == null) {
                    Drawable[] iconCandidates = new Drawable[5];
                    iconCandidates[0] = safeGetActivityIcon(info.componentName);
                    iconCandidates[1] = safeLoadActivityIcon(info.activityInfo);
                    iconCandidates[2] = safeGetApplicationIcon(pkg);
                    iconCandidates[3] = safeLoadApplicationIcon(info.applicationInfo);
                    iconCandidates[4] = safeDefaultIcon();

                    for (Drawable d : iconCandidates) {
                        if (d == null) continue;
                        Bitmap candidate = renderSoftwareBitmap(d, 144, 144);
                        if (candidate != null && hasVisiblePixels(candidate)) {
                            bmp = candidate;
                            isBanner = false;
                            break;
                        } else if (candidate != null && !candidate.isRecycled()) {
                            candidate.recycle();
                        }
                    }
                }

                int accent = bmp != null ? extractAccentColor(bmp) : 0xFF0EA5E9;
                if (bmp != null) {
                    bitmapCache.put(pkg, bmp);
                    isBannerMap.put(pkg, isBanner);
                    accentColorMap.put(pkg, accent);
                }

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

    private Drawable safeGetActivityBanner(ComponentName cn) {
        try {
            return cn != null ? pm.getActivityBanner(cn) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Drawable safeGetApplicationBanner(String pkg) {
        try {
            return pm.getApplicationBanner(pkg);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Drawable safeLoadActivityBanner(ActivityInfo ai) {
        try {
            return ai != null ? ai.loadBanner(pm) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Drawable safeLoadApplicationBanner(ApplicationInfo ai) {
        try {
            return ai != null ? ai.loadBanner(pm) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Drawable safeGetActivityIcon(ComponentName cn) {
        try {
            return cn != null ? pm.getActivityIcon(cn) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Drawable safeLoadActivityIcon(ActivityInfo ai) {
        try {
            return ai != null ? ai.loadIcon(pm) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Drawable safeGetApplicationIcon(String pkg) {
        try {
            return pm.getApplicationIcon(pkg);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Drawable safeLoadApplicationIcon(ApplicationInfo ai) {
        try {
            return ai != null ? ai.loadIcon(pm) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Drawable safeDefaultIcon() {
        try {
            return pm.getDefaultActivityIcon();
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Luôn vẽ drawable ra Bitmap ARGB_8888 phần mềm mới để tránh lỗi HARDWARE bitmap,
     * AdaptiveIconDrawable, VectorDrawable và LayerDrawable trên Android 8–15.
     */
    private static Bitmap renderSoftwareBitmap(Drawable drawable, int targetW, int targetH) {
        try {
            int w = targetW;
            int h = targetH;
            int iw = drawable.getIntrinsicWidth();
            int ih = drawable.getIntrinsicHeight();
            if (iw > 0 && ih > 0) {
                float scale = Math.min((float) targetW / iw, (float) targetH / ih);
                w = Math.max(1, Math.round(iw * scale));
                h = Math.max(1, Math.round(ih * scale));
            }
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            drawable.setBounds(0, 0, w, h);
            drawable.draw(canvas);
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Quét lưới 8×8 kiểm tra drawable thực sự có pixel hiển thị (loại bỏ banner/icon trong suốt rỗng).
     */
    private static boolean hasVisiblePixels(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        if (w <= 0 || h <= 0) return false;
        int steps = 8;
        for (int iy = 0; iy < steps; iy++) {
            int y = Math.min(h - 1, (iy * h) / steps + h / (steps * 2));
            for (int ix = 0; ix < steps; ix++) {
                int x = Math.min(w - 1, (ix * w) / steps + w / (steps * 2));
                if (Color.alpha(bmp.getPixel(x, y)) > 24) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean launchApp(AppInfo info) {
        try {
            Intent intent = pm.getLeanbackLaunchIntentForPackage(info.packageName);
            if (intent == null) {
                intent = pm.getLaunchIntentForPackage(info.packageName);
            }
            if (intent == null && info.componentName != null) {
                intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
                intent.setComponent(info.componentName);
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
                return 0xFF0EA5E9;
            }
            int r = (int) (rSum / count);
            int g = (int) (gSum / count);
            int b = (int) (bSum / count);
            return Color.argb(255, r, g, b);
        } catch (Exception e) {
            return 0xFF0EA5E9;
        }
    }
}
