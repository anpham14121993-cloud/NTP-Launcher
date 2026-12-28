package com.vietglass.tv.data;

import android.content.pm.ApplicationInfo;

/**
 * Thông tin ứng dụng đã cài trên TV.
 */
public final class AppInfo {
    public final String packageName;
    public final String label;
    public final boolean isTvApp;
    public final boolean isSystemApp;
    public final ApplicationInfo applicationInfo;

    public AppInfo(String packageName, String label, boolean isTvApp,
                   boolean isSystemApp, ApplicationInfo applicationInfo) {
        this.packageName = packageName;
        this.label = label;
        this.isTvApp = isTvApp;
        this.isSystemApp = isSystemApp;
        this.applicationInfo = applicationInfo;
    }
}
