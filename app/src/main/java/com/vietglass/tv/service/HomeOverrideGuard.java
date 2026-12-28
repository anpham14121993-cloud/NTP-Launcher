package com.vietglass.tv.service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Bộ bảo vệ chống vòng lặp & lọc thông minh cho dịch vụ Hỗ trợ tiếp cận nút Home.
 * Thuần Java để kiểm thử đơn vị độc lập với Android framework.
 */
public final class HomeOverrideGuard {
    public static final String SELF_PACKAGE = "com.ntp.launcher";
    public static final long DEBOUNCE_MS = 400L;
    public static final long DOUBLE_PRESS_WINDOW_MS = 350L;

    private static final Set<String> KNOWN_STOCK_LAUNCHERS = new HashSet<String>(Arrays.asList(
        "com.google.android.tvlauncher",
        "com.google.android.apps.tv.launcherx",
        "com.google.android.leanbacklauncher",
        "com.mitv.tvhome",
        "com.xiaomi.mitv.tvhome",
        "com.amazon.tv.launcher",
        "com.sony.dtv.homelauncher",
        "com.tcl.tv.launcher",
        "com.tcl.cyberui",
        "com.android.launcher",
        "com.android.launcher3",
        "com.droidlogic.mboxlauncher"
    ));

    private static final Set<String> PROTECTED_PACKAGES = new HashSet<String>(Arrays.asList(
        SELF_PACKAGE,
        "com.android.tv.settings",
        "com.android.settings",
        "com.android.systemui",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.google.android.backdrop",
        "com.android.dreams.basic",
        "com.android.dreams.phototable"
    ));

    private String detectedStockLauncher = null;
    private long lastRedirectMs = 0L;
    private long lastHomePressMs = 0L;
    private long bypassUntilMs = 0L;

    public void setDetectedStockLauncher(String packageName) {
        if (packageName != null && !packageName.trim().isEmpty()
                && !SELF_PACKAGE.equals(packageName)
                && !PROTECTED_PACKAGES.contains(packageName)) {
            this.detectedStockLauncher = packageName;
        }
    }

    public String getDetectedStockLauncher() {
        return detectedStockLauncher;
    }

    public boolean isStockLauncherPackage(String packageName) {
        if (packageName == null || packageName.isEmpty() || SELF_PACKAGE.equals(packageName)) {
            return false;
        }
        return KNOWN_STOCK_LAUNCHERS.contains(packageName)
            || packageName.equals(detectedStockLauncher);
    }

    public boolean isProtectedPackage(String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return true;
        }
        return PROTECTED_PACKAGES.contains(packageName);
    }

    public void allowStockLauncherTemporarily(long nowMs, long durationMs) {
        this.bypassUntilMs = nowMs + Math.max(0L, durationMs);
    }

    public void clearTemporaryBypass() {
        this.bypassUntilMs = 0L;
    }

    public boolean isBypassActive(long nowMs) {
        return nowMs < bypassUntilMs;
    }

    public boolean shouldInterceptHomeKey(boolean enabled, String currentPkg, long nowMs) {
        if (!enabled || isBypassActive(nowMs)) {
            return false;
        }
        if (nowMs - lastRedirectMs < DEBOUNCE_MS) {
            return false;
        }
        // Không chặn khi người dùng đang mở hộp thoại cấp quyền / cài gói quan trọng
        if ("com.google.android.permissioncontroller".equals(currentPkg)
                || "com.android.permissioncontroller".equals(currentPkg)) {
            return false;
        }
        lastRedirectMs = nowMs;
        return true;
    }

    public boolean shouldRedirectWindowPackage(boolean enabled, String windowPkg, long nowMs) {
        if (!enabled || isBypassActive(nowMs)) {
            return false;
        }
        if (windowPkg == null || windowPkg.isEmpty()) {
            return false;
        }
        if (isProtectedPackage(windowPkg)) {
            return false;
        }
        if (!isStockLauncherPackage(windowPkg)) {
            return false;
        }
        if (nowMs - lastRedirectMs < DEBOUNCE_MS) {
            return false;
        }
        lastRedirectMs = nowMs;
        return true;
    }

    /**
     * Ghi nhận lần nhấn nút Home và trả về true nếu là nhấn đúp (trong vòng 350ms).
     */
    public boolean registerHomePressAndCheckDouble(long nowMs) {
        boolean isDouble = (lastHomePressMs > 0L) && (nowMs - lastHomePressMs <= DOUBLE_PRESS_WINDOW_MS);
        lastHomePressMs = isDouble ? 0L : nowMs;
        return isDouble;
    }
}
