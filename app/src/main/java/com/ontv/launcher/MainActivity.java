package com.ontv.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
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
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private final List<AppEntry> apps = new ArrayList<>();
    private GridView grid;
    private TextView clock;
    private AppAdapter adapter;

    private static class AppEntry {
        String label;
        String packageName;
        android.graphics.drawable.Drawable icon;
        AppEntry(String label, String packageName, android.graphics.drawable.Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.icon = icon;
        }
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10, 13, 20));
        getWindow().setNavigationBarColor(Color.rgb(10, 13, 20));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        buildUi();
        loadApps();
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

    private TextView text(String value, float size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(42), dp(28), dp(42), dp(24));
        root.setBackgroundColor(Color.rgb(10, 13, 20));
        setContentView(root);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(top, new LinearLayout.LayoutParams(-1, dp(62)));

        TextView brand = text("OnTV", 29, Color.WHITE, true);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        clock = text("", 17, Color.rgb(180, 190, 207), false);
        top.addView(clock);
        updateClock();

        TextView heading = text("Приложения", 21, Color.WHITE, true);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(28);
        hp.bottomMargin = dp(16);
        root.addView(heading, hp);

        grid = new GridView(this);
        grid.setNumColumns(5);
        grid.setHorizontalSpacing(dp(16));
        grid.setVerticalSpacing(dp(16));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(android.R.color.transparent);
        grid.setFocusable(true);
        grid.setFocusableInTouchMode(true);
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView footer = text("OK — открыть    •    BACK — выход из меню", 12,
                Color.rgb(105, 117, 137), false);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, dp(28));
        fp.topMargin = dp(10);
        root.addView(footer, fp);
    }

    private void updateClock() {
        if (clock != null) {
            clock.setText(new SimpleDateFormat("EEE, d MMM  •  HH:mm", Locale.getDefault()).format(new Date()));
            clock.postDelayed(this::updateClock, 30000);
        }
    }

    private void loadApps() {
        apps.clear();
        PackageManager pm = getPackageManager();
        Intent leanback = new Intent(Intent.ACTION_MAIN);
        leanback.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        collect(pm.queryIntentActivities(leanback, 0), pm);

        if (apps.isEmpty()) {
            Intent launcher = new Intent(Intent.ACTION_MAIN);
            launcher.addCategory(Intent.CATEGORY_LAUNCHER);
            collect(pm.queryIntentActivities(launcher, 0), pm);
        }

        Collections.sort(apps, Comparator.comparing(a -> a.label.toLowerCase(Locale.getDefault())));
        adapter = new AppAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> launch(apps.get(position)));
        if (!apps.isEmpty()) grid.requestFocus();
    }

    private void collect(List<ResolveInfo> results, PackageManager pm) {
        for (ResolveInfo info : results) {
            String pkg = info.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean duplicate = false;
            for (AppEntry app : apps) if (app.packageName.equals(pkg)) { duplicate = true; break; }
            if (duplicate) continue;
            CharSequence label = info.loadLabel(pm);
            apps.add(new AppEntry(label == null ? pkg : label.toString(), pkg, info.loadIcon(pm)));
        }
    }

    private void launch(AppEntry app) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(app.packageName);
        if (intent == null) {
            intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
            intent.setPackage(app.packageName);
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть приложение", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (grid != null && adapter != null) {
            loadApps();
        }
    }

    private class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return apps.size(); }
        @Override public Object getItem(int position) { return apps.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            AppEntry app = apps.get(position);
            LinearLayout tile = new LinearLayout(MainActivity.this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(8), dp(12), dp(8), dp(10));
            tile.setBackground(rounded(Color.rgb(24, 30, 42), 16));
            tile.setFocusable(true);
            tile.setFocusableInTouchMode(false);
            tile.setClickable(true);
            tile.setClipToOutline(true);

            android.widget.ImageView icon = new android.widget.ImageView(MainActivity.this);
            icon.setImageDrawable(app.icon);
            icon.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            tile.addView(icon, new LinearLayout.LayoutParams(dp(54), dp(54)));

            TextView name = text(app.label, 13, Color.WHITE, true);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, dp(38));
            np.topMargin = dp(9);
            tile.addView(name, np);

            tile.setOnFocusChangeListener((v, focused) -> {
                v.animate().scaleX(focused ? 1.06f : 1f).scaleY(focused ? 1.06f : 1f).setDuration(110).start();
                v.setBackground(rounded(focused ? Color.rgb(39, 87, 112) : Color.rgb(24, 30, 42), 16));
            });
            return tile;
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            Toast.makeText(this, "Настройки OnTV появятся в следующей версии", Toast.LENGTH_SHORT).show();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
