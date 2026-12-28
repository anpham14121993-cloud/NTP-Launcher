-optimizationpasses 5
-repackageclasses 'v'
-allowaccessmodification

# Keep Android entry points declared in AndroidManifest.xml
-keep public class com.vietglass.tv.MainActivity { *; }
-keep public class com.vietglass.tv.service.HomeKeyAccessibilityService { *; }

# Keep API-gated helper inner classes referenced safely behind SDK_INT guards
-keep class com.vietglass.tv.glass.LiquidGlassDrawable$Api33Helper { *; }
-keep class com.vietglass.tv.glass.AmbientBackdropView$Api31Helper { *; }

# Strip debug/verbose/info logging in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
