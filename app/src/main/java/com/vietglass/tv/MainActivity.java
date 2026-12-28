package com.vietglass.tv;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.vietglass.tv.data.AppInfo;
import com.vietglass.tv.data.AppRepository;
import com.vietglass.tv.data.PrefsStore;
import com.vietglass.tv.data.VietnamProvinces;
import com.vietglass.tv.data.WeatherClient;
import com.vietglass.tv.data.WeatherModels;
import com.vietglass.tv.data.WeatherParser;
import com.vietglass.tv.glass.AmbientBackdropView;
import com.vietglass.tv.glass.GlassIconView;
import com.vietglass.tv.glass.LiquidGlassDrawable;
import com.vietglass.tv.service.HomeKeyAccessibilityService;
import com.vietglass.tv.ui.AccessibilityGuideOverlay;
import com.vietglass.tv.ui.AppCardView;
import com.vietglass.tv.ui.AppContextMenuOverlay;
import com.vietglass.tv.ui.CityPickerOverlay;
import com.vietglass.tv.ui.SettingsDrawerOverlay;
import com.vietglass.tv.ui.TopGlassBar;
import com.vietglass.tv.ui.UiUtil;
import com.vietglass.tv.ui.WeatherOverlay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Màn hình chính Việt Glass TV — Ultra-light (< 1 MB), 32-bit armeabi-v7a, 0 thư viện ngoài.
 */
public final class MainActivity extends Activity {
    private static final int REQ_PICK_WALLPAPER = 1001;
    private static final long WEATHER_REFRESH_INTERVAL_MS = 45L * 60L * 1000L;

    private PrefsStore prefs;
    private AppRepository appRepo;
    private WeatherClient weatherClient;

    private FrameLayout rootFrame;
    private AmbientBackdropView backdropView;
    private LinearLayout mainCol;
    private TopGlassBar topBar;
    private LinearLayout a11yBanner;
    private TextView reorderHintBanner;
    private ScrollView mainScroll;
    private LinearLayout contentColumn;
    private FrameLayout overlayHost;
    private View lastFocusedBeforeOverlay;
    private SettingsDrawerOverlay activeSettingsDrawer;

    private List<AppInfo> allApps = new ArrayList<AppInfo>();
    private Map<String, AppInfo> appMap = new HashMap<String, AppInfo>();
    private WeatherModels.WeatherData weatherData;
    private String reorderingPkg = null;
    private boolean receiversRegistered = false;
    private boolean defaultsSeeded = false;

    private final BroadcastReceiver systemReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String action = intent.getAction();
            if (Intent.ACTION_TIME_TICK.equals(action)
                    || Intent.ACTION_TIME_CHANGED.equals(action)
                    || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
                updateClockAndBackdrop();
            } else if (ConnectivityManager.CONNECTIVITY_ACTION.equals(action)) {
                updateNetworkStatus();
            }
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && intent.getData() != null) {
                appRepo.invalidatePackage(intent.getData().getSchemeSpecificPart());
            }
            reloadApps();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = new PrefsStore(this);
        appRepo = new AppRepository(this);
        weatherClient = new WeatherClient();
        weatherData = WeatherParser.fromCacheJson(prefs.getWeatherCacheJson());

        buildRootLayout();
        updateClockAndBackdrop();
        updateWeatherBar();
        updateNetworkStatus();
        registerReceivers();

        reloadApps();
        refreshWeatherIfStale(false);
        handleHomeIntentAction(getIntent());
    }

    private void buildRootLayout() {
        rootFrame = new FrameLayout(this);
        rootFrame.setClipChildren(false);
        rootFrame.setClipToPadding(false);

        // 1. Nền động Liquid Glass 0 KB
        backdropView = new AmbientBackdropView(this);
        rootFrame.addView(backdropView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        // 2. Lớp nội dung chính (vùng an toàn TV)
        mainCol = new LinearLayout(this);
        mainCol.setOrientation(LinearLayout.VERTICAL);
        mainCol.setClipChildren(false);
        mainCol.setClipToPadding(false);
        int padH = UiUtil.dp(this, 32);
        int padV = UiUtil.dp(this, 22);
        mainCol.setPadding(padH, padV, padH, UiUtil.dp(this, 10));

        // Thanh Liquid Glass trên cùng
        topBar = new TopGlassBar(this, prefs.getGlassQuality(), new TopGlassBar.Listener() {
            @Override
            public void onWeatherClicked() {
                showWeatherOverlay();
            }

            @Override
            public void onNetworkClicked() {
                openSystemSettingsSafe(Settings.ACTION_WIFI_SETTINGS);
            }

            @Override
            public void onTvSettingsClicked() {
                openSystemSettingsSafe(Settings.ACTION_SETTINGS);
            }

            @Override
            public void onLauncherSettingsClicked() {
                showSettingsDrawer();
            }
        });
        mainCol.addView(topBar, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        // Thông báo gọn khi chưa bật Hỗ trợ tiếp cận nút Home
        a11yBanner = buildA11yBanner();
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        abLp.topMargin = UiUtil.dp(this, 14);
        mainCol.addView(a11yBanner, abLp);

        // Thanh chỉ dẫn khi đang di chuyển vị trí ứng dụng
        LiquidGlassDrawable reorderBg = new LiquidGlassDrawable(
            UiUtil.dpf(this, 14), getResources().getDisplayMetrics().density
        );
        reorderBg.setHighlighted(true);
        reorderHintBanner = UiUtil.makeText(this, getString(R.string.reorder_mode_hint), 13.5f, 0xFFFDE047, true);
        reorderHintBanner.setBackground(reorderBg);
        reorderHintBanner.setGravity(Gravity.CENTER);
        reorderHintBanner.setPadding(UiUtil.dp(this, 16), UiUtil.dp(this, 9), UiUtil.dp(this, 16), UiUtil.dp(this, 9));
        reorderHintBanner.setVisibility(View.GONE);
        LinearLayout.LayoutParams rhLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rhLp.topMargin = UiUtil.dp(this, 12);
        mainCol.addView(reorderHintBanner, rhLp);

        // Khu vực cuộn danh sách ứng dụng
        mainScroll = new ScrollView(this);
        mainScroll.setVerticalScrollBarEnabled(false);
        mainScroll.setClipChildren(false);
        mainScroll.setClipToPadding(false);
        mainScroll.setPadding(0, UiUtil.dp(this, 12), 0, UiUtil.dp(this, 26));

        contentColumn = new LinearLayout(this);
        contentColumn.setOrientation(LinearLayout.VERTICAL);
        contentColumn.setClipChildren(false);
        contentColumn.setClipToPadding(false);
        int sideInset = UiUtil.dp(this, 6);
        contentColumn.setPadding(sideInset, 0, sideInset, 0);

        TextView loading = UiUtil.makeText(this, getString(R.string.loading_apps), 15f, 0xFFCBD5E1, false);
        loading.setPadding(UiUtil.dp(this, 4), UiUtil.dp(this, 28), 0, 0);
        contentColumn.addView(loading);

        mainScroll.addView(contentColumn);
        LinearLayout.LayoutParams msLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        );
        msLp.topMargin = UiUtil.dp(this, 6);
        mainCol.addView(mainScroll, msLp);

        rootFrame.addView(mainCol, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        // 3. Lớp Overlay kính nổi (Menu / Thời tiết / Chọn tỉnh / Hướng dẫn / Cài đặt)
        overlayHost = new FrameLayout(this);
        overlayHost.setVisibility(View.GONE);
        rootFrame.addView(overlayHost, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        setContentView(rootFrame);
    }

    private LinearLayout buildA11yBanner() {
        float d = getResources().getDisplayMetrics().density;
        LiquidGlassDrawable bg = new LiquidGlassDrawable(UiUtil.dpf(this, 14), d);
        bg.setQualityMode(prefs.getGlassQuality());
        bg.setAccentColor(0xFF0EA5E9);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(bg);
        row.setPadding(UiUtil.dp(this, 14), UiUtil.dp(this, 8), UiUtil.dp(this, 10), UiUtil.dp(this, 8));

        GlassIconView shield = new GlassIconView(this, GlassIconView.Icon.SHIELD);
        shield.setIconColor(0xFFFDE047);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(UiUtil.dp(this, 20), UiUtil.dp(this, 20));
        sLp.rightMargin = UiUtil.dp(this, 10);
        row.addView(shield, sLp);

        TextView msg = UiUtil.makeText(this, getString(R.string.a11y_banner_text), 13f, 0xFFF8FAFC, false);
        row.addView(msg, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView enableBtn = UiUtil.makeGlassButton(this, getString(R.string.a11y_banner_action),
            prefs.getGlassQuality(), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showA11yGuide();
                }
            });
        row.addView(enableBtn);
        return row;
    }

    private void refreshA11yBannerVisibility() {
        boolean enabled = HomeKeyAccessibilityService.isEnabledInSystem(this);
        boolean show = !enabled && prefs.isHomeOverrideEnabled() && !prefs.isA11yBannerDismissed();
        a11yBanner.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void registerReceivers() {
        if (receiversRegistered) return;
        IntentFilter sysFilter = new IntentFilter();
        sysFilter.addAction(Intent.ACTION_TIME_TICK);
        sysFilter.addAction(Intent.ACTION_TIME_CHANGED);
        sysFilter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        sysFilter.addAction(ConnectivityManager.CONNECTIVITY_ACTION);

        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        pkgFilter.addDataScheme("package");

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(systemReceiver, sysFilter, Context.RECEIVER_EXPORTED);
            registerReceiver(packageReceiver, pkgFilter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(systemReceiver, sysFilter);
            registerReceiver(packageReceiver, pkgFilter);
        }
        receiversRegistered = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        HomeKeyAccessibilityService.clearBypass();
        updateClockAndBackdrop();
        updateNetworkStatus();
        refreshA11yBannerVisibility();
        refreshWeatherIfStale(false);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        reorderingPkg = null;
        reorderHintBanner.setVisibility(View.GONE);
        dismissOverlay();
        handleHomeIntentAction(intent);
        if (mainScroll != null) {
            mainScroll.smoothScrollTo(0, 0);
        }
    }

    private void handleHomeIntentAction(Intent intent) {
        if (intent == null) return;
        int action = intent.getIntExtra(
            HomeKeyAccessibilityService.EXTRA_HOME_ACTION, HomeKeyAccessibilityService.ACTION_NONE);
        if (action == HomeKeyAccessibilityService.ACTION_OPEN_LAUNCHER_SETTINGS) {
            showSettingsDrawer();
        } else if (action == HomeKeyAccessibilityService.ACTION_OPEN_TV_SETTINGS) {
            openSystemSettingsSafe(Settings.ACTION_SETTINGS);
        }
    }

    @Override
    protected void onDestroy() {
        if (receiversRegistered) {
            try {
                unregisterReceiver(systemReceiver);
                unregisterReceiver(packageReceiver);
            } catch (Exception ignored) {
            }
            receiversRegistered = false;
        }
        appRepo.shutdown();
        weatherClient.shutdown();
        backdropView.shutdown();
        super.onDestroy();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (overlayHost.getVisibility() == View.VISIBLE) {
                dismissOverlay();
                return true;
            }
            if (reorderingPkg != null) {
                reorderingPkg = null;
                reorderHintBanner.setVisibility(View.GONE);
                renderApps(null);
                return true;
            }
            // Không thoát Launcher khi nhấn Back ở màn hình chính
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_WALLPAPER && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                if (flags != 0 && Build.VERSION.SDK_INT >= 19) {
                    getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                }
            } catch (Exception ignored) {
            }
            prefs.setCustomWallpaperUri(uri.toString());
            updateClockAndBackdrop();
            Toast.makeText(this, R.string.toast_wallpaper_updated, Toast.LENGTH_SHORT).show();
            if (overlayHost.getVisibility() == View.VISIBLE) {
                if (activeSettingsDrawer != null) {
                    activeSettingsDrawer.refreshValues(prefs, HomeKeyAccessibilityService.isEnabledInSystem(this));
                } else {
                    showSettingsDrawer();
                }
            }
        }
    }

    private void updateClockAndBackdrop() {
        topBar.updateClock(prefs.isClock24h(), prefs.isShowLunar());
        topBar.setQualityMode(prefs.getGlassQuality());
        int code = weatherData != null ? weatherData.weatherCode : 0;
        backdropView.configure(prefs.getWallpaperPreset(), prefs.getCustomWallpaperUri(), code, prefs.getGlassQuality());
    }

    private void updateWeatherBar() {
        topBar.updateWeather(weatherData, prefs.isUseFahrenheit(), prefs.getSelectedCity().name);
    }

    @SuppressWarnings("deprecation")
    private void updateNetworkStatus() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                topBar.updateNetwork(GlassIconView.Icon.OFFLINE, getString(R.string.net_offline), 0x99CBD5E1);
                return;
            }
            if (Build.VERSION.SDK_INT >= 23) {
                Network net = cm.getActiveNetwork();
                NetworkCapabilities caps = net != null ? cm.getNetworkCapabilities(net) : null;
                if (caps == null) {
                    topBar.updateNetwork(GlassIconView.Icon.OFFLINE, getString(R.string.net_offline), 0x99CBD5E1);
                } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                    topBar.updateNetwork(GlassIconView.Icon.ETHERNET, getString(R.string.net_ethernet), 0xFFE2E8F0);
                } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    topBar.updateNetwork(GlassIconView.Icon.WIFI, getString(R.string.net_wifi), 0xFFE2E8F0);
                } else {
                    topBar.updateNetwork(GlassIconView.Icon.WIFI, getString(R.string.net_mobile), 0xFFE2E8F0);
                }
            } else {
                NetworkInfo info = cm.getActiveNetworkInfo();
                if (info == null || !info.isConnected()) {
                    topBar.updateNetwork(GlassIconView.Icon.OFFLINE, getString(R.string.net_offline), 0x99CBD5E1);
                } else if (info.getType() == ConnectivityManager.TYPE_ETHERNET) {
                    topBar.updateNetwork(GlassIconView.Icon.ETHERNET, getString(R.string.net_ethernet), 0xFFE2E8F0);
                } else if (info.getType() == ConnectivityManager.TYPE_WIFI) {
                    topBar.updateNetwork(GlassIconView.Icon.WIFI, getString(R.string.net_wifi), 0xFFE2E8F0);
                } else {
                    topBar.updateNetwork(GlassIconView.Icon.WIFI, getString(R.string.net_mobile), 0xFFE2E8F0);
                }
            }
        } catch (Exception e) {
            topBar.updateNetwork(GlassIconView.Icon.OFFLINE, getString(R.string.net_offline), 0x99CBD5E1);
        }
    }

    private void refreshWeatherIfStale(boolean force) {
        VietnamProvinces.Province city = prefs.getSelectedCity();
        long age = weatherData == null ? Long.MAX_VALUE : (System.currentTimeMillis() - weatherData.updatedAtMs);
        boolean cityChanged = weatherData == null || !city.name.equals(weatherData.locationName);
        if (!force && !cityChanged && age < WEATHER_REFRESH_INTERVAL_MS) {
            return;
        }
        weatherClient.fetchWeather(city.name, city.lat, city.lon,
            new WeatherClient.Callback<WeatherModels.WeatherData>() {
                @Override
                public void onSuccess(WeatherModels.WeatherData data) {
                    weatherData = data;
                    prefs.setWeatherCacheJson(WeatherParser.toCacheJson(data));
                    updateWeatherBar();
                    updateClockAndBackdrop();
                    if (force) {
                        Toast.makeText(MainActivity.this, R.string.toast_weather_updated, Toast.LENGTH_SHORT).show();
                        if (overlayHost.getVisibility() == View.VISIBLE) {
                            showWeatherOverlay();
                        }
                    }
                }

                @Override
                public void onError(Exception error) {
                    if (force) {
                        Toast.makeText(MainActivity.this, R.string.weather_error_network, Toast.LENGTH_SHORT).show();
                    }
                }
            });
    }

    private void reloadApps() {
        appRepo.loadAppsAsync(new AppRepository.LoadCallback() {
            @Override
            public void onAppsLoaded(List<AppInfo> apps) {
                allApps = apps;
                appMap.clear();
                for (AppInfo info : apps) {
                    appMap.put(info.packageName, info);
                }
                if (!defaultsSeeded && prefs.getFavorites().isEmpty()) {
                    defaultsSeeded = true;
                    List<String> seeded = new ArrayList<String>();
                    for (String pkg : PrefsStore.defaultSuggestedFavorites()) {
                        if (appMap.containsKey(pkg)) {
                            seeded.add(pkg);
                        }
                    }
                    if (!seeded.isEmpty()) {
                        prefs.setFavorites(seeded);
                    }
                }
                renderApps(null);
            }
        });
    }

    private void renderApps(String focusPkg) {
        contentColumn.removeAllViews();

        Set<String> hidden = prefs.getHidden();
        List<String> favOrder = prefs.getFavorites();
        boolean showLabels = prefs.isShowLabels();
        boolean showSideload = prefs.isShowSideload();
        boolean mergeSideload = prefs.isMergeSideload();
        int cols = prefs.getGridColumns();
        int qMode = prefs.getGlassQuality();

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int usableW = dm.widthPixels - UiUtil.dp(this, 76);
        int gap = UiUtil.dp(this, 16);
        int cardW = Math.max(UiUtil.dp(this, 120), (usableW - gap * (cols - 1)) / cols);

        List<AppInfo> favorites = new ArrayList<AppInfo>();
        for (String pkg : favOrder) {
            AppInfo a = appMap.get(pkg);
            if (a != null && !hidden.contains(pkg)) {
                favorites.add(a);
            }
        }

        List<AppInfo> tvApps = new ArrayList<AppInfo>();
        List<AppInfo> sideloadApps = new ArrayList<AppInfo>();
        for (AppInfo a : allApps) {
            if (hidden.contains(a.packageName)) continue;
            if (a.isTvApp) {
                tvApps.add(a);
            } else if (showSideload) {
                if (mergeSideload) {
                    tvApps.add(a);
                } else {
                    sideloadApps.add(a);
                }
            }
        }

        View viewToFocus = null;
        View firstAvailable = null;

        // 1. Hàng Yêu thích (Dock ngang)
        addSectionTitle(getString(R.string.section_favorites), false);
        if (favorites.isEmpty()) {
            TextView hint = UiUtil.makeText(this, getString(R.string.empty_favorites_hint), 13.5f, 0xFF94A3B8, false);
            hint.setPadding(UiUtil.dp(this, 4), UiUtil.dp(this, 4), 0, UiUtil.dp(this, 14));
            contentColumn.addView(hint);
        } else {
            HorizontalScrollView hsv = new HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(false);
            hsv.setClipChildren(false);
            hsv.setClipToPadding(false);
            int hPad = UiUtil.dp(this, 6);
            hsv.setPadding(hPad, UiUtil.dp(this, 6), hPad, UiUtil.dp(this, 10));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);

            for (int i = 0; i < favorites.size(); i++) {
                AppInfo app = favorites.get(i);
                AppCardView card = buildCard(app, cardW, showLabels, true, qMode);
                if (app.packageName.equals(reorderingPkg)) {
                    card.setReorderActive(true);
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                );
                if (i > 0) lp.leftMargin = gap;
                row.addView(card, lp);
                if (firstAvailable == null) firstAvailable = card.getFocusableView();
                if (focusPkg != null && focusPkg.equals(app.packageName)) {
                    viewToFocus = card.getFocusableView();
                }
            }
            hsv.addView(row);
            contentColumn.addView(hsv);
        }

        // 2. Lưới Ứng dụng TV (hoặc gộp tất cả)
        if (!tvApps.isEmpty()) {
            addSectionTitle(getString(mergeSideload ? R.string.section_all_apps : R.string.section_tv_apps), true);
            View[] focusRefs = addAppGrid(tvApps, favOrder, cardW, gap, cols, showLabels, qMode, focusPkg);
            if (firstAvailable == null) firstAvailable = focusRefs[0];
            if (viewToFocus == null) viewToFocus = focusRefs[1];
        }

        // 3. Lưới Ứng dụng cài ngoài (Sideload)
        if (!mergeSideload && showSideload && !sideloadApps.isEmpty()) {
            addSectionTitle(getString(R.string.section_sideload_apps), true);
            View[] focusRefs = addAppGrid(sideloadApps, favOrder, cardW, gap, cols, showLabels, qMode, focusPkg);
            if (firstAvailable == null) firstAvailable = focusRefs[0];
            if (viewToFocus == null) viewToFocus = focusRefs[1];
        }

        if (overlayHost.getVisibility() != View.VISIBLE) {
            if (viewToFocus != null) {
                viewToFocus.requestFocus();
            } else if (getCurrentFocus() == null && firstAvailable != null) {
                firstAvailable.requestFocus();
            }
        }
    }

    private void addSectionTitle(String title, boolean topSpace) {
        TextView tv = UiUtil.makeText(this, title, 15.5f, 0xFFE0F2FE, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = UiUtil.dp(this, topSpace ? 18 : 6);
        lp.bottomMargin = UiUtil.dp(this, 10);
        lp.leftMargin = UiUtil.dp(this, 4);
        contentColumn.addView(tv, lp);
    }

    private View[] addAppGrid(
            List<AppInfo> apps,
            List<String> favOrder,
            int cardW,
            int gap,
            int cols,
            boolean showLabels,
            int qMode,
            String focusPkg) {
        View first = null;
        View target = null;
        int total = apps.size();
        for (int i = 0; i < total; i += cols) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);

            for (int c = 0; c < cols; c++) {
                int idx = i + c;
                if (idx >= total) break;
                AppInfo app = apps.get(idx);
                AppCardView card = buildCard(app, cardW, showLabels, favOrder.contains(app.packageName), qMode);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                );
                if (c > 0) lp.leftMargin = gap;
                row.addView(card, lp);
                if (first == null) first = card.getFocusableView();
                if (focusPkg != null && focusPkg.equals(app.packageName)) {
                    target = card.getFocusableView();
                }
            }
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rLp.bottomMargin = gap;
            contentColumn.addView(row, rLp);
        }
        return new View[]{first, target};
    }

    private AppCardView buildCard(AppInfo app, int cardW, boolean showLabels, boolean isFav, int qMode) {
        final AppCardView card = new AppCardView(this, app, cardW, showLabels, isFav, qMode,
            new AppCardView.Listener() {
                @Override
                public void onAppClicked(AppInfo info) {
                    if (!appRepo.launchApp(info.packageName)) {
                        Toast.makeText(MainActivity.this, R.string.toast_cannot_open_app, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onAppLongPressed(AppInfo info, AppCardView c) {
                    showAppContextMenu(info);
                }

                @Override
                public boolean onReorderKey(AppInfo info, int keyCode) {
                    if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                        reorderingPkg = null;
                        reorderHintBanner.setVisibility(View.GONE);
                        renderApps(info.packageName);
                        return true;
                    }
                    List<String> favs = prefs.getFavorites();
                    int idx = favs.indexOf(info.packageName);
                    if (idx < 0) return false;
                    int newIdx = idx;
                    if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && idx > 0) {
                        newIdx = idx - 1;
                    } else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && idx < favs.size() - 1) {
                        newIdx = idx + 1;
                    }
                    if (newIdx != idx) {
                        Collections.swap(favs, idx, newIdx);
                        prefs.setFavorites(favs);
                        renderApps(info.packageName);
                    }
                    return true;
                }
            });

        appRepo.loadArtworkAsync(app, new AppRepository.ArtworkCallback() {
            @Override
            public void onArtworkReady(Bitmap artwork, boolean isBanner, int accentColor) {
                card.setArtwork(artwork, isBanner, accentColor);
            }
        });
        return card;
    }

    private void showOverlay(final View view, final View initialFocus) {
        if (overlayHost.getVisibility() != View.VISIBLE) {
            lastFocusedBeforeOverlay = getCurrentFocus();
        }
        activeSettingsDrawer = (view instanceof SettingsDrawerOverlay) ? (SettingsDrawerOverlay) view : null;
        mainCol.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        overlayHost.removeAllViews();
        overlayHost.addView(view, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));
        overlayHost.setVisibility(View.VISIBLE);
        overlayHost.post(new Runnable() {
            @Override
            public void run() {
                if (initialFocus != null) {
                    initialFocus.requestFocus();
                } else {
                    view.requestFocus();
                }
            }
        });
    }

    private void dismissOverlay() {
        activeSettingsDrawer = null;
        overlayHost.removeAllViews();
        overlayHost.setVisibility(View.GONE);
        mainCol.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        final View prev = lastFocusedBeforeOverlay;
        lastFocusedBeforeOverlay = null;
        if (prev != null) {
            mainCol.post(new Runnable() {
                @Override
                public void run() {
                    if (overlayHost.getVisibility() != View.VISIBLE && prev.isAttachedToWindow() && prev.isFocusable()) {
                        prev.requestFocus();
                    }
                }
            });
        }
    }

    private void showAppContextMenu(final AppInfo app) {
        boolean isFav = prefs.getFavorites().contains(app.packageName);
        AppContextMenuOverlay overlay = new AppContextMenuOverlay(this, app, isFav, prefs.getGlassQuality(),
            new AppContextMenuOverlay.Listener() {
                @Override
                public void onOpen(AppInfo a) {
                    dismissOverlay();
                    if (!appRepo.launchApp(a.packageName)) {
                        Toast.makeText(MainActivity.this, R.string.toast_cannot_open_app, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onToggleFavorite(AppInfo a) {
                    dismissOverlay();
                    List<String> favs = prefs.getFavorites();
                    if (favs.contains(a.packageName)) {
                        favs.remove(a.packageName);
                        Toast.makeText(MainActivity.this, R.string.toast_unpinned, Toast.LENGTH_SHORT).show();
                    } else {
                        favs.add(a.packageName);
                        Toast.makeText(MainActivity.this, R.string.toast_pinned, Toast.LENGTH_SHORT).show();
                    }
                    prefs.setFavorites(favs);
                    renderApps(a.packageName);
                }

                @Override
                public void onStartMove(AppInfo a) {
                    dismissOverlay();
                    reorderingPkg = a.packageName;
                    reorderHintBanner.setVisibility(View.VISIBLE);
                    renderApps(a.packageName);
                }

                @Override
                public void onHide(AppInfo a) {
                    dismissOverlay();
                    Set<String> hidden = prefs.getHidden();
                    hidden.add(a.packageName);
                    prefs.setHidden(hidden);
                    Toast.makeText(MainActivity.this, R.string.toast_hidden, Toast.LENGTH_SHORT).show();
                    renderApps(null);
                }

                @Override
                public void onAppInfo(AppInfo a) {
                    dismissOverlay();
                    try {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.parse("package:" + a.packageName));
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, R.string.toast_cannot_open_settings, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onUninstall(AppInfo a) {
                    dismissOverlay();
                    try {
                        Intent intent = new Intent(Intent.ACTION_DELETE);
                        intent.setData(Uri.parse("package:" + a.packageName));
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, R.string.toast_cannot_open_settings, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onDismiss() {
                    dismissOverlay();
                }
            });
        showOverlay(overlay, overlay.getInitialFocusView());
    }

    private void showWeatherOverlay() {
        WeatherOverlay overlay = new WeatherOverlay(
            this, weatherData, prefs.getSelectedCity().name, prefs.isUseFahrenheit(), prefs.getGlassQuality(),
            new WeatherOverlay.Listener() {
                @Override
                public void onChangeCity() {
                    showCityPicker();
                }

                @Override
                public void onRefresh() {
                    refreshWeatherIfStale(true);
                }

                @Override
                public void onDismiss() {
                    dismissOverlay();
                    topBar.getWeatherButton().requestFocus();
                }
            });
        showOverlay(overlay, overlay.getInitialFocusView());
    }

    private void showCityPicker() {
        CityPickerOverlay overlay = new CityPickerOverlay(this, weatherClient, prefs.getGlassQuality(),
            new CityPickerOverlay.Listener() {
                @Override
                public void onCitySelected(VietnamProvinces.Province province) {
                    prefs.setSelectedCity(province);
                    weatherData = null;
                    updateWeatherBar();
                    dismissOverlay();
                    refreshWeatherIfStale(true);
                }

                @Override
                public void onDismiss() {
                    showWeatherOverlay();
                }
            });
        showOverlay(overlay, overlay.getInitialFocusView());
    }

    private void showA11yGuide() {
        boolean enabled = HomeKeyAccessibilityService.isEnabledInSystem(this);
        AccessibilityGuideOverlay overlay = new AccessibilityGuideOverlay(this, enabled, prefs.getGlassQuality(),
            new AccessibilityGuideOverlay.Listener() {
                @Override
                public void onOpenAccessibilitySettings() {
                    dismissOverlay();
                    if (!openSystemSettingsSafe(Settings.ACTION_ACCESSIBILITY_SETTINGS)) {
                        openSystemSettingsSafe(Settings.ACTION_SETTINGS);
                    }
                }

                @Override
                public void onDismissLater() {
                    prefs.setA11yBannerDismissed(true);
                    refreshA11yBannerVisibility();
                    dismissOverlay();
                }
            });
        showOverlay(overlay, overlay.getInitialFocusView());
    }

    private void refreshDrawerInPlace() {
        if (activeSettingsDrawer != null) {
            activeSettingsDrawer.refreshValues(prefs, HomeKeyAccessibilityService.isEnabledInSystem(this));
        }
    }

    private void showSettingsDrawer() {
        Set<String> hiddenSet = prefs.getHidden();
        List<AppInfo> hiddenList = new ArrayList<AppInfo>();
        for (AppInfo a : allApps) {
            if (hiddenSet.contains(a.packageName)) {
                hiddenList.add(a);
            }
        }
        boolean a11yEnabled = HomeKeyAccessibilityService.isEnabledInSystem(this);

        SettingsDrawerOverlay drawer = new SettingsDrawerOverlay(this, prefs, a11yEnabled, hiddenList,
            new SettingsDrawerOverlay.Listener() {
                @Override
                public void onOpenA11yGuide() {
                    showA11yGuide();
                }

                @Override
                public void onToggleHomeOverride() {
                    prefs.setHomeOverrideEnabled(!prefs.isHomeOverrideEnabled());
                    refreshA11yBannerVisibility();
                    refreshDrawerInPlace();
                }

                @Override
                public void onCycleHomeDouble() {
                    int next = (prefs.getHomeDoubleAction() + 1) % 3;
                    prefs.setHomeDoubleAction(next);
                    refreshDrawerInPlace();
                }

                @Override
                public void onOpenStockLauncher() {
                    dismissOverlay();
                    if (HomeKeyAccessibilityService.openStockLauncher(MainActivity.this)) {
                        Toast.makeText(MainActivity.this, R.string.toast_stock_bypass, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(MainActivity.this, R.string.toast_cannot_open_stock, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onCycleWallpaper() {
                    int next = (prefs.getWallpaperPreset() + 1) % 5; // Xoay qua 5 nền động có sẵn
                    prefs.setWallpaperPreset(next);
                    updateClockAndBackdrop();
                    refreshDrawerInPlace();
                }

                @Override
                public void onPickCustomWallpaper() {
                    try {
                        Intent intent = new Intent(
                            Build.VERSION.SDK_INT >= 19 ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_GET_CONTENT
                        );
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("image/*");
                        startActivityForResult(intent, REQ_PICK_WALLPAPER);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, R.string.toast_wallpaper_failed, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onCycleGlassQuality() {
                    prefs.setGlassQuality((prefs.getGlassQuality() + 1) % 3);
                    updateClockAndBackdrop();
                    renderApps(null);
                    refreshDrawerInPlace();
                }

                @Override
                public void onCycleColumns() {
                    int cols = prefs.getGridColumns();
                    int next = (cols >= 6) ? 4 : (cols + 1);
                    prefs.setGridColumns(next);
                    renderApps(null);
                    refreshDrawerInPlace();
                }

                @Override
                public void onToggleLabels() {
                    prefs.setShowLabels(!prefs.isShowLabels());
                    renderApps(null);
                    refreshDrawerInPlace();
                }

                @Override
                public void onToggleMergeSideload() {
                    prefs.setMergeSideload(!prefs.isMergeSideload());
                    renderApps(null);
                    refreshDrawerInPlace();
                }

                @Override
                public void onOpenCityPicker() {
                    showCityPicker();
                }

                @Override
                public void onToggleTempUnit() {
                    prefs.setUseFahrenheit(!prefs.isUseFahrenheit());
                    updateWeatherBar();
                    refreshDrawerInPlace();
                }

                @Override
                public void onToggleClock24h() {
                    prefs.setClock24h(!prefs.isClock24h());
                    updateClockAndBackdrop();
                    refreshDrawerInPlace();
                }

                @Override
                public void onToggleLunar() {
                    prefs.setShowLunar(!prefs.isShowLunar());
                    updateClockAndBackdrop();
                    refreshDrawerInPlace();
                }

                @Override
                public void onToggleShowSideload() {
                    prefs.setShowSideload(!prefs.isShowSideload());
                    renderApps(null);
                    refreshDrawerInPlace();
                }

                @Override
                public void onUnhideApp(AppInfo app) {
                    Set<String> hidden = prefs.getHidden();
                    hidden.remove(app.packageName);
                    prefs.setHidden(hidden);
                    Toast.makeText(MainActivity.this, R.string.toast_unhidden, Toast.LENGTH_SHORT).show();
                    renderApps(null);
                    if (activeSettingsDrawer != null) {
                        activeSettingsDrawer.removeHiddenApp(app.packageName);
                    }
                }

                @Override
                public void onReloadApps() {
                    appRepo.clearCache();
                    reloadApps();
                    Toast.makeText(MainActivity.this, R.string.toast_reloaded_apps, Toast.LENGTH_SHORT).show();
                    refreshDrawerInPlace();
                }

                @Override
                public void onOpenTvSettings() {
                    dismissOverlay();
                    openSystemSettingsSafe(Settings.ACTION_SETTINGS);
                }

                @Override
                public void onDismiss() {
                    dismissOverlay();
                }
            });
        showOverlay(drawer, drawer.getInitialFocusView());
    }

    private boolean openSystemSettingsSafe(String action) {
        try {
            Intent intent = new Intent(action);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return true;
        } catch (Exception e) {
            Toast.makeText(this, R.string.toast_cannot_open_settings, Toast.LENGTH_SHORT).show();
            return false;
        }
    }
}
