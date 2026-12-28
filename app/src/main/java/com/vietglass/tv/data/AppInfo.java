package com.vietglass.tv.data;

import android.content.ComponentName;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;

/**
 * Thông tin ứng dụng TV đã cài trên máy.
 */
public final class AppInfo {
    public final String packageName;
    public final ComponentName componentName;
    public final String label;
    public final boolean isSystemApp;
    public final ActivityInfo activityInfo;
    public final ApplicationInfo applicationInfo;

    public AppInfo(
            String packageName,
            ComponentName componentName,
            String label,
            boolean isSystemApp,
            ActivityInfo activityInfo,
            ApplicationInfo applicationInfo) {
        this.packageName = packageName;
        this.componentName = componentName;
        this.label = label;
        this.isSystemApp = isSystemApp;
        this.activityInfo = activityInfo;
        this.applicationInfo = applicationInfo;
    }
}
