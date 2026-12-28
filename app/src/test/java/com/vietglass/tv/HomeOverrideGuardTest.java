package com.vietglass.tv;

import com.vietglass.tv.service.HomeOverrideGuard;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HomeOverrideGuardTest {
    @Test
    public void redirectsStockLauncherAndDebounces() {
        HomeOverrideGuard g = new HomeOverrideGuard();
        assertTrue(g.shouldRedirectWindowPackage(true, "com.google.android.apps.tv.launcherx", 1000L));
        // Debounce trong vòng 400ms
        assertFalse(g.shouldRedirectWindowPackage(true, "com.google.android.apps.tv.launcherx", 1200L));
        // Sau 400ms cho phép lại
        assertTrue(g.shouldRedirectWindowPackage(true, "com.google.android.tvlauncher", 1500L));
    }

    @Test
    public void protectsSystemSettingsAndSelf() {
        HomeOverrideGuard g = new HomeOverrideGuard();
        assertFalse(g.shouldRedirectWindowPackage(true, "com.ntp.launcher", 5000L));
        assertFalse(g.shouldRedirectWindowPackage(true, "com.android.tv.settings", 5000L));
        assertFalse(g.shouldRedirectWindowPackage(true, "com.android.systemui", 5000L));
    }

    @Test
    public void temporaryBypassAllowsStockLauncher() {
        HomeOverrideGuard g = new HomeOverrideGuard();
        g.allowStockLauncherTemporarily(1000L, 20_000L);
        assertFalse(g.shouldRedirectWindowPackage(true, "com.google.android.tvlauncher", 5000L));
        assertFalse(g.shouldInterceptHomeKey(true, "com.google.android.tvlauncher", 5000L));
        g.clearTemporaryBypass();
        assertTrue(g.shouldRedirectWindowPackage(true, "com.google.android.tvlauncher", 5500L));
    }

    @Test
    public void detectsDoublePressWithinWindow() {
        HomeOverrideGuard g = new HomeOverrideGuard();
        assertFalse(g.registerHomePressAndCheckDouble(1000L));
        assertTrue(g.registerHomePressAndCheckDouble(1250L));
        assertFalse(g.registerHomePressAndCheckDouble(1400L));
    }
}
