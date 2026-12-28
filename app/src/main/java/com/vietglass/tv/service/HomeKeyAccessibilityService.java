package com.vietglass.tv.service;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import com.vietglass.tv.MainActivity;
import com.vietglass.tv.data.PrefsStore;

import java.util.List;

/**
 * Dịch vụ Hỗ trợ tiếp cận 2 lớp để giữ nút Home trên điều khiển TV luôn mở Việt Glass TV:
 * - Lớp 1: Chặn trực tiếp KEYCODE_HOME qua onKeyEvent (nhận cả nhấn 1 lần & nhấn đúp).
 * - Lớp 2: Bắt sự kiện chuyển cửa sổ TYPE_WINDOW_STATE_CHANGED khi Google TV / OEM
 *   cố tự động mở Launcher gốc và chuyển ngược về Việt Glass TV tức thì.
 */
public final class HomeKeyAccessibilityService extends AccessibilityService {
    public static final String EXTRA_HOME_ACTION = "com.vietglass.tv.HOME_ACTION";
    public static final int ACTION_NONE = 0;
    public static final int ACTION_OPEN_LAUNCHER_SETTINGS = 1;
    public static final int ACTION_OPEN_TV_SETTINGS = 2;

    private static volatile boolean sRunning = false;
    private static final HomeOverrideGuard sGuard = new HomeOverrideGuard();

    private PrefsStore prefs;
    private String currentWindowPackage = "";

    public static boolean isRunning() {
        return sRunning;
    }

    public static void clearBypass() {
        sGuard.clearTemporaryBypass();
    }

    public static boolean isEnabledInSystem(Context context) {
        if (sRunning) {
            return true;
        }
        try {
            String enabled = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            );
            if (enabled == null || enabled.isEmpty()) {
                return false;
            }
            String flat = new ComponentName(context, HomeKeyAccessibilityService.class).flattenToString();
            String shortFlat = new ComponentName(context, HomeKeyAccessibilityService.class).flattenToShortString();
            return enabled.contains(flat) || enabled.contains(shortFlat);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean openStockLauncher(Context context) {
        String targetPkg = resolveStockLauncherPackage(context);
        if (targetPkg == null) {
            return false;
        }
        sGuard.allowStockLauncherTemporarily(SystemClock.elapsedRealtime(), 20_000L);
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_HOME);
            intent.setPackage(targetPkg);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            try {
                Intent fallback = context.getPackageManager().getLaunchIntentForPackage(targetPkg);
                if (fallback != null) {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(fallback);
                    return true;
                }
            } catch (Exception ignored) {
            }
            return false;
        }
    }

    public static String resolveStockLauncherPackage(Context context) {
        String known = sGuard.getDetectedStockLauncher();
        String selfPkg = context.getPackageName();
        PackageManager pm = context.getPackageManager();
        Intent homeIntent = new Intent(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        try {
            List<ResolveInfo> candidates = pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
            if (candidates != null) {
                for (ResolveInfo ri : candidates) {
                    if (ri.activityInfo == null) continue;
                    String pkg = ri.activityInfo.packageName;
                    if (!selfPkg.equals(pkg) && !sGuard.isProtectedPackage(pkg)) {
                        sGuard.setDetectedStockLauncher(pkg);
                        return pkg;
                    }
                }
            }
            List<ResolveInfo> all = pm.queryIntentActivities(homeIntent, 0);
            if (all != null) {
                for (ResolveInfo ri : all) {
                    if (ri.activityInfo == null) continue;
                    String pkg = ri.activityInfo.packageName;
                    if (!selfPkg.equals(pkg) && !sGuard.isProtectedPackage(pkg)) {
                        sGuard.setDetectedStockLauncher(pkg);
                        return pkg;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return known;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        prefs = new PrefsStore(this);
        sRunning = true;

        try {
            AccessibilityServiceInfo info = getServiceInfo();
            if (info == null) {
                info = new AccessibilityServiceInfo();
            }
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            if (Build.VERSION.SDK_INT >= 21) {
                info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
            }
            info.notificationTimeout = 50;
            setServiceInfo(info);
        } catch (Exception ignored) {
        }

        resolveStockLauncherPackage(this);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (event == null || event.getKeyCode() != KeyEvent.KEYCODE_HOME) {
            return false;
        }
        boolean enabled = prefs == null || prefs.isHomeOverrideEnabled();
        if (!enabled) {
            return false;
        }
        long now = SystemClock.elapsedRealtime();
        if (sGuard.isBypassActive(now)) {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            boolean isDouble = sGuard.registerHomePressAndCheckDouble(now);
            if (isDouble && prefs != null) {
                int doubleAction = prefs.getHomeDoubleAction();
                if (doubleAction == PrefsStore.HOME_DOUBLE_SETTINGS) {
                    launchSelf(ACTION_OPEN_LAUNCHER_SETTINGS);
                    return true;
                } else if (doubleAction == PrefsStore.HOME_DOUBLE_TV_SETTINGS) {
                    launchSelf(ACTION_OPEN_TV_SETTINGS);
                    return true;
                }
            }
            if (sGuard.shouldInterceptHomeKey(enabled, currentWindowPackage, now)) {
                launchSelf(ACTION_NONE);
                return true;
            }
        }
        return true;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }
        CharSequence pkgCs = event.getPackageName();
        if (pkgCs == null) {
            return;
        }
        String pkg = pkgCs.toString();
        currentWindowPackage = pkg;

        boolean enabled = prefs == null || prefs.isHomeOverrideEnabled();
        long now = SystemClock.elapsedRealtime();
        if (sGuard.shouldRedirectWindowPackage(enabled, pkg, now)) {
            launchSelf(ACTION_NONE);
        }
    }

    @Override
    public void onInterrupt() {
        // Không cần xử lý
    }

    @Override
    public boolean onUnbind(Intent intent) {
        sRunning = false;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        sRunning = false;
        super.onDestroy();
    }

    private void launchSelf(int action) {
        try {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            );
            intent.putExtra(EXTRA_HOME_ACTION, action);
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }
}
