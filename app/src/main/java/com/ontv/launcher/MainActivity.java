package com.ontv.launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.PopupMenu;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String PREFS = "ontv_preferences";
    private static final String KEY_FAVORITES = "favorite_packages";
    private static final int BG = Color.rgb(10, 13, 20);
    private static final int TILE = Color.rgb(24, 30, 42);
    private static final int TILE_FOCUSED = Color.rgb(39, 87, 112);

    private final List<AppEntry> apps = new ArrayList<>();
    private final LinkedHashSet<String> favoritePackages = new LinkedHashSet<>();
    private GridView appGrid;
    private TextView clock;
    private AppAdapter appAdapter;
    private boolean showingSettings = false;
    private boolean appsExpanded = true;

    private static class AppEntry {
        final String label;
        final String packageName;
        final String activityName;
        final android.graphics.drawable.Drawable icon;

        AppEntry(String label, String packageName, String activityName,
                 android.graphics.drawable.Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.activityName = activityName;
            this.icon = icon;
        }
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        loadFavorites();
        loadApps();
        buildHome();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private android.graphics.drawable.Drawable fixedIcon(
            android.graphics.drawable.Drawable source, int sizeDp) {
        android.graphics.drawable.Drawable icon = source.mutate();
        int size = dp(sizeDp);
        icon.setBounds(0, 0, size, size);
        return icon;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private void loadFavorites() {
        favoritePackages.clear();
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString(KEY_FAVORITES, "");
        if (saved == null || saved.trim().isEmpty()) return;
        for (String item : saved.split("\\n")) {
            String pkg = item.trim();
            if (!pkg.isEmpty()) favoritePackages.add(pkg);
        }
    }

    private void saveFavorites() {
        StringBuilder value = new StringBuilder();
        for (String pkg : favoritePackages) {
            if (value.length() > 0) value.append('\n');
            value.append(pkg);
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_FAVORITES, value.toString()).apply();
    }

    private void loadApps() {
        apps.clear();
        PackageManager pm = getPackageManager();

        Intent leanback = new Intent(Intent.ACTION_MAIN);
        leanback.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        collect(pm.queryIntentActivities(leanback, 0), pm);

        Intent launcher = new Intent(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        collect(pm.queryIntentActivities(launcher, 0), pm);

        Collections.sort(apps, Comparator.comparing(
                a -> a.label.toLowerCase(Locale.getDefault())));
    }

    private void collect(List<ResolveInfo> results, PackageManager pm) {
        for (ResolveInfo info : results) {
            if (info.activityInfo == null) continue;
            String pkg = info.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || findApp(pkg) != null) continue;
            CharSequence label = info.loadLabel(pm);
            apps.add(new AppEntry(
                    label == null ? pkg : label.toString(),
                    pkg,
                    info.activityInfo.name,
                    info.loadIcon(pm)));
        }
    }

    private AppEntry findApp(String packageName) {
        for (AppEntry app : apps) {
            if (app.packageName.equals(packageName)) return app;
        }
        return null;
    }

    private void buildHome() {
        showingSettings = false;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(38), dp(18), dp(38), dp(16));
        root.setBackgroundColor(BG);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        setContentView(root);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(top, new LinearLayout.LayoutParams(-1, dp(54)));

        TextView brand = text("OnTV", 29, Color.WHITE, true);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        clock = text("", 16, Color.rgb(180, 190, 207), false);
        top.addView(clock);
        updateClock();

        TextView favoritesTitle = text("Избранное", 19, Color.WHITE, true);
        LinearLayout.LayoutParams favTitleParams = new LinearLayout.LayoutParams(-1, -2);
        favTitleParams.topMargin = dp(10);
        favTitleParams.bottomMargin = dp(9);
        root.addView(favoritesTitle, favTitleParams);

        HorizontalScrollView favoriteScroll = new HorizontalScrollView(this);
        favoriteScroll.setHorizontalScrollBarEnabled(false);
        favoriteScroll.setClipChildren(false);
        favoriteScroll.setClipToPadding(false);
        LinearLayout favoritesRow = new LinearLayout(this);
        favoritesRow.setOrientation(LinearLayout.HORIZONTAL);
        favoritesRow.setGravity(Gravity.CENTER_VERTICAL);
        favoritesRow.setClipChildren(false);
        favoritesRow.setClipToPadding(false);
        favoriteScroll.addView(favoritesRow);
        root.addView(favoriteScroll, new LinearLayout.LayoutParams(-1, dp(126)));

        TextView settingsTile = createTile("Настройки", "Настройки OnTV",
                getDrawable(android.R.drawable.ic_menu_preferences), true);
        LinearLayout.LayoutParams settingsParams =
                new LinearLayout.LayoutParams(dp(142), dp(108));
        settingsParams.rightMargin = dp(13);
        favoritesRow.addView(settingsTile, settingsParams);

        for (String pkg : favoritePackages) {
            AppEntry app = findApp(pkg);
            if (app == null) continue;
            TextView tile = createTile(app.label, app.packageName, app.icon, false);
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(dp(142), dp(108));
            params.rightMargin = dp(13);
            favoritesRow.addView(tile, params);
        }

        TextView heading = text("Все приложения  ▾", 19, Color.WHITE, true);
        heading.setFocusable(true);
        heading.setClickable(true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.topMargin = dp(10);
        headingParams.bottomMargin = dp(8);
        root.addView(heading, headingParams);

        appGrid = new GridView(this);
        appGrid.setNumColumns(5);
        appGrid.setHorizontalSpacing(dp(18));
        appGrid.setVerticalSpacing(dp(18));
        appGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        appGrid.setSelector(android.R.color.transparent);
        appGrid.setFocusable(true);
        appGrid.setClipChildren(false);
        appGrid.setClipToPadding(false);
        root.addView(appGrid, new LinearLayout.LayoutParams(-1, 0, 1));
        appGrid.setVisibility(appsExpanded ? View.VISIBLE : View.GONE);
        heading.setText(appsExpanded ? "Все приложения  ▾" : "Все приложения  ▸");
        heading.setOnClickListener(v -> {
            appsExpanded = !appsExpanded;
            heading.setText(appsExpanded ? "Все приложения  ▾" : "Все приложения  ▸");
            appGrid.setVisibility(appsExpanded ? View.VISIBLE : View.GONE);
            if (appsExpanded && !apps.isEmpty()) appGrid.requestFocus();
        });
        heading.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(rounded(focused ? TILE_FOCUSED : BG, 8));
            v.setPadding(dp(7), dp(4), dp(7), dp(4));
        });

        TextView footer = text(
                "OK — открыть    •    Долгое нажатие OK — избранное    •    MENU — настройки",
                11, Color.rgb(105, 117, 137), false);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, dp(22));
        footerParams.topMargin = dp(7);
        root.addView(footer, footerParams);

        appAdapter = new AppAdapter();
        appGrid.setAdapter(appAdapter);
        appGrid.setOnItemClickListener((parent, view, position, id) -> launch(apps.get(position)));
        if (!favoritePackages.isEmpty() && favoritesRow.getChildCount() > 1) {
            favoritesRow.getChildAt(0).requestFocus();
        } else if (!apps.isEmpty()) {
            appGrid.requestFocus();
        } else {
            settingsTile.requestFocus();
        }
    }

    private TextView createTile(String title, String subtitle,
                                android.graphics.drawable.Drawable icon, boolean settingsTile) {
        TextView tile = text("", 13, Color.WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(7), dp(8), dp(7), dp(7));
        tile.setBackground(rounded(TILE, 16));
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setClipToOutline(true);

        tile.setText(title);
        tile.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);
        tile.setOnFocusChangeListener((v, focused) -> {
            v.animate().scaleX(focused ? 1.12f : 1f)
                    .scaleY(focused ? 1.12f : 1f).setDuration(100).start();
            v.setElevation(focused ? dp(12) : dp(1));
            v.setBackground(rounded(focused ? TILE_FOCUSED : TILE, 16));
        });

        if (settingsTile) {
            tile.setCompoundDrawables(null,
                    fixedIcon(getDrawable(android.R.drawable.ic_menu_preferences), 48),
                    null, null);
            tile.setCompoundDrawablePadding(dp(9));
            tile.setText("⚙\nНастройки");
            tile.setOnClickListener(v -> buildSettings());
        } else {
            AppEntry app = findApp(subtitle);
            if (app != null) {
                tile.setCompoundDrawables(null, fixedIcon(app.icon, 48), null, null);
                tile.setCompoundDrawablePadding(dp(7));
            }
            tile.setOnClickListener(v -> {
                AppEntry selected = findApp(subtitle);
                if (selected != null) launch(selected);
            });
            tile.setOnLongClickListener(v -> {
                toggleFavorite(subtitle);
                return true;
            });
        }
        return tile;
    }

    private TextView createGridTile(AppEntry app) {
        TextView tile = text(app.label, 13, Color.WHITE, true);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(5), dp(7), dp(5), dp(6));
        tile.setMaxLines(2);
        tile.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.setBackground(rounded(TILE, 15));
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setCompoundDrawables(null, fixedIcon(app.icon, 48), null, null);
        tile.setCompoundDrawablePadding(dp(7));
        tile.setClipToOutline(true);
        tile.setOnFocusChangeListener((v, focused) -> {
            v.animate().scaleX(focused ? 1.12f : 1f)
                    .scaleY(focused ? 1.12f : 1f).setDuration(100).start();
            v.setElevation(focused ? dp(12) : dp(1));
            GradientDrawable focusedBg = rounded(focused ? TILE_FOCUSED : TILE, 15);
            if (focused) focusedBg.setStroke(dp(2), Color.rgb(120, 205, 255));
            v.setBackground(focusedBg);
        });
        tile.setOnClickListener(v -> launch(app));
        tile.setOnLongClickListener(v -> {
            showAppActions(v, app);
            return true;
        });
        tile.setOnKeyListener((v, keyCode, event) -> {
            if ((keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)
                    && event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() >= 1) {
                if (event.getRepeatCount() == 1) showAppActions(v, app);
                return true;
            }
            if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
            int target = -1;
            int position = apps.indexOf(app);
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && position % 5 > 0) {
                target = position - 1;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                    && position % 5 < 4 && position + 1 < apps.size()) {
                target = position + 1;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_UP && position >= 5) {
                target = position - 5;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                    && position + 5 < apps.size()) {
                target = position + 5;
            }
            if (target < 0) return false;
            final int nextPosition = target;
            appGrid.smoothScrollToPosition(nextPosition);
            appGrid.post(() -> {
                int childIndex = nextPosition - appGrid.getFirstVisiblePosition();
                View child = appGrid.getChildAt(childIndex);
                if (child != null) child.requestFocus();
                else appGrid.setSelection(nextPosition);
            });
            return true;
        });
        return tile;
    }


    private void showAppActions(View anchor, AppEntry app) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Открыть").setOnMenuItemClickListener(item -> {
            launch(app);
            return true;
        });
        menu.getMenu().add(favoritePackages.contains(app.packageName)
                ? "Убрать из избранного" : "Добавить в избранное")
                .setOnMenuItemClickListener(item -> {
                    toggleFavorite(app.packageName);
                    return true;
                });
        menu.getMenu().add("Информация о приложении").setOnMenuItemClickListener(item -> {
            try {
                Intent info = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + app.packageName));
                startActivity(info);
            } catch (Exception e) {
                Toast.makeText(this, "Не удалось открыть информацию", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        menu.getMenu().add("Удалить").setOnMenuItemClickListener(item -> {
            try {
                Intent uninstall = new Intent(Intent.ACTION_DELETE,
                        Uri.parse("package:" + app.packageName));
                startActivity(uninstall);
            } catch (Exception e) {
                Toast.makeText(this, "Удаление недоступно", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        menu.show();
    }

    private void toggleFavorite(String packageName) {
        if (favoritePackages.contains(packageName)) {
            favoritePackages.remove(packageName);
            Toast.makeText(this, "Удалено из избранного", Toast.LENGTH_SHORT).show();
        } else {
            favoritePackages.add(packageName);
            Toast.makeText(this, "Добавлено в избранное", Toast.LENGTH_SHORT).show();
        }
        saveFavorites();
        buildHome();
    }

    private void buildSettings() {
        showingSettings = true;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(38), dp(22), dp(38), dp(20));
        root.setBackgroundColor(BG);
        setContentView(root);

        TextView title = text("Настройки OnTV", 28, Color.WHITE, true);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));

        TextView subtitle = text(
                "Избранное: выберите приложения, которые будут отображаться над общим списком.\n"
                        + "Настройки всегда остаются в избранном.",
                14, Color.rgb(165, 176, 194), false);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, dp(54));
        subtitleParams.bottomMargin = dp(10);
        root.addView(subtitle, subtitleParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView firstFavoriteAction = null;
        for (AppEntry app : apps) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(12), dp(6), dp(12), dp(6));
            row.setBackground(rounded(Color.rgb(18, 23, 33), 12));
            LinearLayout.LayoutParams rowParams =
                    new LinearLayout.LayoutParams(-1, dp(64));
            rowParams.bottomMargin = dp(7);
            list.addView(row, rowParams);

            ImageView icon = new ImageView(this);
            icon.setImageDrawable(app.icon);
            icon.setScaleType(ImageView.ScaleType.FIT_XY);
            row.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));

            TextView name = text(app.label, 15, Color.WHITE, true);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            name.setPadding(dp(14), 0, dp(10), 0);
            row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));

            boolean isFavorite = favoritePackages.contains(app.packageName);
            TextView action = text(isFavorite ? "Убрать" : "Добавить",
                    13, Color.WHITE, true);
            action.setGravity(Gravity.CENTER);
            action.setFocusable(true);
            action.setClickable(true);
            action.setPadding(dp(18), dp(9), dp(18), dp(9));
            action.setBackground(rounded(isFavorite
                    ? Color.rgb(90, 58, 65) : Color.rgb(39, 87, 112), 10));
            action.setOnFocusChangeListener((v, focused) -> {
                v.animate().scaleX(focused ? 1.12f : 1f)
                        .scaleY(focused ? 1.12f : 1f).setDuration(100).start();
            });
            action.setOnClickListener(v -> {
                if (favoritePackages.contains(app.packageName)) {
                    favoritePackages.remove(app.packageName);
                } else {
                    favoritePackages.add(app.packageName);
                }
                saveFavorites();
                buildSettings();
            });
            row.addView(action, new LinearLayout.LayoutParams(dp(116), dp(42)));
            if (firstFavoriteAction == null) firstFavoriteAction = action;
        }

        TextView done = text("Готово  ·  Назад на главный экран", 15, Color.WHITE, true);
        done.setGravity(Gravity.CENTER);
        done.setFocusable(true);
        done.setClickable(true);
        done.setBackground(rounded(TILE_FOCUSED, 12));
        LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(48));
        doneParams.topMargin = dp(12);
        root.addView(done, doneParams);
        done.setOnClickListener(v -> buildHome());
        done.setOnFocusChangeListener((v, focused) -> {
            v.animate().scaleX(focused ? 1.03f : 1f)
                    .scaleY(focused ? 1.03f : 1f).setDuration(100).start();
        });
        if (firstFavoriteAction != null) firstFavoriteAction.requestFocus();
        else done.requestFocus();
    }

    private void launch(AppEntry app) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(app.packageName);
        if (intent == null) {
            intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
            intent.setComponent(new ComponentName(app.packageName, app.activityName));
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть приложение", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateClock() {
        if (clock != null && !showingSettings) {
            clock.setText(new SimpleDateFormat("EEE, d MMM  •  HH:mm",
                    Locale.getDefault()).format(new Date()));
            clock.postDelayed(this::updateClock, 30000);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!showingSettings) {
            loadApps();
            if (appGrid != null) buildHome();
        }
    }

    @Override
    public void onBackPressed() {
        if (showingSettings) {
            buildHome();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            buildSettings();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return apps.size(); }
        @Override public Object getItem(int position) { return apps.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            return createGridTile(apps.get(position));
        }
    }
}
