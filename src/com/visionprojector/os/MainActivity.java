package com.visionprojector.os;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView timeView;
    private TextView dateView;
    private TextView serviceBadge;
    private FrameLayout appDrawerOverlay;
    private GridLayout appGrid;
    private boolean drawerOpen = false;

    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("EEE, MMM d", Locale.getDefault());

    private final MiddleClickDetector middleDetector = new MiddleClickDetector(new MiddleClickDetector.Listener() {
        @Override
        public void onDoublePress() {
            Toast.makeText(MainActivity.this, "Spotify", Toast.LENGTH_SHORT).show();
            AppHelper.launchSpotify(MainActivity.this);
        }

        @Override
        public void onTriplePress() {
            PanicController.triggerPitchBlack(MainActivity.this);
        }
    });

    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            updateClockAndBadges();
            handler.postDelayed(this, 5000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);

        FrameLayout root = new FrameLayout(this);

        // Obsidian + Aurora + Warm Cinema Bokeh Backdrop
        root.addView(new CinemaBackdropView(this), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Main vertical layout
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(dp(42), dp(26), dp(42), dp(22));
        main.setClipChildren(false);
        main.setClipToPadding(false);

        // 1. Minimal Top Row: Left Big Clock + Right Frosted Pill
        main.addView(buildTopHeader(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2. Center Stage: 4 Tall Frosted-Glass Hero Cards
        LinearLayout centerStage = new LinearLayout(this);
        centerStage.setOrientation(LinearLayout.HORIZONTAL);
        centerStage.setGravity(Gravity.CENTER);
        centerStage.setClipChildren(false);
        centerStage.setClipToPadding(false);
        centerStage.setPadding(0, dp(16), 0, dp(16));

        centerStage.addView(makeHeroCard(R.drawable.ic_youtube, "YouTube", 0xE53935, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.launchYouTube(MainActivity.this); }
        }));
        centerStage.addView(makeHeroCard(R.drawable.ic_spotify, "Spotify", 0x1DB954, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.launchSpotify(MainActivity.this); }
        }));
        centerStage.addView(makeHeroCard(R.drawable.ic_globe, "Private Web", 0x38BDF8, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.launchBrowser(MainActivity.this); }
        }));
        centerStage.addView(makeHeroCard(R.drawable.ic_apps, "Apps", 0x94A3B8, new View.OnClickListener() {
            @Override public void onClick(View v) { openAppDrawer(); }
        }));

        main.addView(centerStage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // 3. Bottom Floating macOS/visionOS Glass Dock
        LinearLayout dockWrap = new LinearLayout(this);
        dockWrap.setGravity(Gravity.CENTER);
        dockWrap.addView(buildFloatingDock());
        main.addView(dockWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(main, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 4. All Apps & Installer Frosted Glass Overlay
        appDrawerOverlay = buildAppDrawerOverlay();
        appDrawerOverlay.setVisibility(View.GONE);
        root.addView(appDrawerOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        applyImmersiveMode();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersiveMode();
        updateClockAndBadges();
        handler.removeCallbacks(clockTicker);
        handler.postDelayed(clockTicker, 5000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(clockTicker);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS
                && ev.getActionButton() == MotionEvent.BUTTON_TERTIARY) {
            middleDetector.registerPress();
            return true;
        }
        return super.dispatchGenericMotionEvent(ev);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BUTTON_3 || keyCode == KeyEvent.KEYCODE_BUTTON_THUMBL) {
            if (event.getRepeatCount() == 0) {
                middleDetector.registerPress();
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onBackPressed() {
        if (drawerOpen) {
            closeAppDrawer();
        }
    }

    private void applyImmersiveMode() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );
    }

    private View buildTopHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        // Left: Crisp Minimal Clock + Date
        LinearLayout clockBox = new LinearLayout(this);
        clockBox.setOrientation(LinearLayout.VERTICAL);

        timeView = new TextView(this);
        timeView.setText("23:30");
        timeView.setTextColor(0xFFF8FAFC);
        timeView.setTextSize(32f);
        timeView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        timeView.setIncludeFontPadding(false);
        clockBox.addView(timeView);

        dateView = new TextView(this);
        dateView.setText("Sun, Dec 27");
        dateView.setTextColor(0xA6CBD5E1);
        dateView.setTextSize(13f);
        dateView.setPadding(dp(2), dp(2), 0, 0);
        clockBox.addView(dateView);

        row.addView(clockBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Right: Optional Enable Global Mouse badge + Compact Frosted Pill (Volume, Settings, Blackout)
        LinearLayout rightGroup = new LinearLayout(this);
        rightGroup.setOrientation(LinearLayout.HORIZONTAL);
        rightGroup.setGravity(Gravity.CENTER_VERTICAL);

        serviceBadge = new TextView(this);
        serviceBadge.setText("Enable Global Mouse");
        serviceBadge.setTextColor(0xFFE0F2FE);
        serviceBadge.setTextSize(12f);
        serviceBadge.setPadding(dp(12), dp(7), dp(12), dp(7));
        serviceBadge.setBackground(makePillDrawable(0x2E38BDF8, 0x667DD3FC, dp(20)));
        serviceBadge.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(MainActivity.this, "Enable 'VisionOS Mouse & Panic Control'", Toast.LENGTH_LONG).show();
                AppHelper.openAccessibilitySettings(MainActivity.this);
            }
        });
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeLp.rightMargin = dp(10);
        rightGroup.addView(serviceBadge, badgeLp);

        // Frosted Glass Control Pill (Volume | Settings | Blackout)
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(10), dp(6), dp(10), dp(6));
        pill.setBackground(makePillDrawable(0x22FFFFFF, 0x45FFFFFF, dp(24)));

        pill.addView(makeTopIconBtn(R.drawable.ic_volume, new View.OnClickListener() {
            @Override public void onClick(View v) { showVolumeSlider(); }
        }, new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { toggleMute(); return true; }
        }));

        pill.addView(makeTopIconBtn(R.drawable.ic_update, new View.OnClickListener() {
            @Override public void onClick(View v) { UpdateManager.checkAndInstall(MainActivity.this); }
        }, null));

        pill.addView(makeTopIconBtn(R.drawable.ic_settings, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.openAndroidSettings(MainActivity.this); }
        }, null));

        pill.addView(makeTopIconBtn(R.drawable.ic_blackout, new View.OnClickListener() {
            @Override public void onClick(View v) { PanicController.triggerPitchBlack(MainActivity.this); }
        }, null));

        rightGroup.addView(pill);
        row.addView(rightGroup);
        return row;
    }

    private View makeTopIconBtn(int drawableRes, View.OnClickListener onClick, View.OnLongClickListener onLongClick) {
        final ImageView iv = new ImageView(this);
        iv.setImageResource(drawableRes);
        iv.setPadding(dp(9), dp(5), dp(9), dp(5));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(30)));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setAlpha(0.85f);
        iv.setOnClickListener(onClick);
        if (onLongClick != null) iv.setOnLongClickListener(onLongClick);
        iv.setOnHoverListener(new View.OnHoverListener() {
            @Override
            public boolean onHover(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) {
                    v.setAlpha(1.0f);
                    v.animate().scaleX(1.15f).scaleY(1.15f).setDuration(100).start();
                } else if (event.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) {
                    v.setAlpha(0.85f);
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();
                }
                return false;
            }
        });
        return iv;
    }

    private View makeHeroCard(int iconRes, String title, int glowRgb, View.OnClickListener onClick) {
        final GlassHeroCard card = new GlassHeroCard(this, glowRgb);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(16), dp(28), dp(16), dp(28));

        // Flexible spacer top
        card.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1.1f));

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setAlpha(0.92f);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(58), dp(58));
        card.addView(icon, iconLp);

        // Flexible spacer middle
        card.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 0.9f));

        TextView label = new TextView(this);
        label.setText(title);
        label.setTextColor(0xFFF1F5F9);
        label.setTextSize(17.5f);
        label.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        label.setGravity(Gravity.CENTER);
        card.addView(label);

        card.setOnClickListener(onClick);
        card.setOnHoverListener(new View.OnHoverListener() {
            @Override
            public boolean onHover(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) {
                    card.setHoveredState(true);
                } else if (event.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) {
                    card.setHoveredState(false);
                }
                return false;
            }
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.setMargins(dp(11), dp(8), dp(11), dp(8));
        card.setLayoutParams(lp);
        return card;
    }

    private View buildFloatingDock() {
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(dp(18), dp(8), dp(18), dp(8));
        dock.setBackground(makePillDrawable(0x22FFFFFF, 0x45FFFFFF, dp(32)));

        dock.addView(makeDockBtn(R.drawable.ic_back, "Back", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { onBackPressed(); }
        }));
        dock.addView(makeDockBtn(R.drawable.ic_home, "Home", true, false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeAppDrawer(); }
        }));
        dock.addView(makeDockBtn(R.drawable.ic_store, "Store", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.launchStore(MainActivity.this); }
        }));
        dock.addView(makeDockBtn(R.drawable.ic_files, "Files", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.launchFiles(MainActivity.this); }
        }));
        dock.addView(makeDockBtn(R.drawable.ic_settings, "Settings", false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.openAndroidSettings(MainActivity.this); }
        }));
        dock.addView(makeDockBtn(R.drawable.ic_blackout, "Blackout", false, true, new View.OnClickListener() {
            @Override public void onClick(View v) { PanicController.triggerPitchBlack(MainActivity.this); }
        }));

        return dock;
    }

    private View makeDockBtn(int iconRes, String labelText, boolean active, final boolean isPanic, View.OnClickListener onClick) {
        final LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(14), dp(5), dp(14), dp(5));

        ImageView iv = new ImageView(this);
        iv.setImageResource(iconRes);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setAlpha(active ? 1.0f : 0.72f);
        if (isPanic) {
            iv.setColorFilter(0xFFFF8A80);
        }
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        ivLp.bottomMargin = dp(3);
        item.addView(iv, ivLp);

        TextView tv = new TextView(this);
        tv.setText(labelText);
        tv.setTextColor(active ? Color.WHITE : (isPanic ? 0xFFFFB4AB : 0xB3CBD5E1));
        tv.setTextSize(10f);
        tv.setGravity(Gravity.CENTER);
        item.addView(tv);

        item.setOnClickListener(onClick);
        item.setOnHoverListener(new View.OnHoverListener() {
            @Override
            public boolean onHover(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) {
                    v.setBackground(makePillDrawable(isPanic ? 0x38FF453A : 0x26FFFFFF, 0x55FFFFFF, dp(16)));
                    v.animate().scaleX(1.1f).scaleY(1.1f).setDuration(100).start();
                } else if (event.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) {
                    v.setBackground(null);
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();
                }
                return false;
            }
        });
        return item;
    }

    private FrameLayout buildAppDrawerOverlay() {
        FrameLayout scrim = new FrameLayout(this);
        scrim.setBackgroundColor(0xD406080E);
        scrim.setPadding(dp(42), dp(28), dp(42), dp(28));
        scrim.setClickable(true);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(20), dp(24), dp(20));
        panel.setBackground(makePillDrawable(0xE810141F, 0x48FFFFFF, dp(28)));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(16));

        TextView title = new TextView(this);
        title.setText("All Apps");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        header.addView(makeActionChip("Update", 0x2E38BDF8, new View.OnClickListener() {
            @Override public void onClick(View v) { UpdateManager.checkAndInstall(MainActivity.this); }
        }));
        header.addView(makeActionChip("Play Store", 0x26FFFFFF, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.launchStore(MainActivity.this); }
        }));
        header.addView(makeActionChip("Files / APKs", 0x26FFFFFF, new View.OnClickListener() {
            @Override public void onClick(View v) { AppHelper.launchFiles(MainActivity.this); }
        }));
        header.addView(makeActionChip("Close", 0x36FFFFFF, new View.OnClickListener() {
            @Override public void onClick(View v) { closeAppDrawer(); }
        }));

        panel.addView(header);

        ScrollView scroll = new ScrollView(this);
        appGrid = new GridLayout(this);
        appGrid.setColumnCount(5);
        scroll.addView(appGrid);

        panel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        scrim.addView(panel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return scrim;
    }

    private TextView makeActionChip(String text, final int bg, View.OnClickListener onClick) {
        final TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(12.5f);
        tv.setPadding(dp(14), dp(7), dp(14), dp(7));
        final GradientDrawable normal = makePillDrawable(bg, 0x44FFFFFF, dp(18));
        final GradientDrawable hover = makePillDrawable(0x44FFFFFF, 0xAAFFFFFF, dp(18));
        tv.setBackground(normal);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(8);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(onClick);
        tv.setOnHoverListener(new View.OnHoverListener() {
            @Override
            public boolean onHover(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) v.setBackground(hover);
                else if (event.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) v.setBackground(normal);
                return false;
            }
        });
        return tv;
    }

    private void openAppDrawer() {
        drawerOpen = true;
        appDrawerOverlay.setVisibility(View.VISIBLE);
        populateAppGrid();
    }

    private void closeAppDrawer() {
        drawerOpen = false;
        appDrawerOverlay.setVisibility(View.GONE);
    }

    private void populateAppGrid() {
        appGrid.removeAllViews();
        List<AppHelper.AppItem> apps = AppHelper.getAllLaunchableApps(this);
        for (final AppHelper.AppItem app : apps) {
            final LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(10), dp(12), dp(10), dp(12));
            final GradientDrawable normal = makePillDrawable(0x16FFFFFF, 0x26FFFFFF, dp(18));
            final GradientDrawable hover = makePillDrawable(0x36FFFFFF, 0x80FFFFFF, dp(18));
            tile.setBackground(normal);

            ImageView iv = new ImageView(this);
            if (app.icon != null) iv.setImageDrawable(app.icon);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            ivLp.bottomMargin = dp(8);
            tile.addView(iv, ivLp);

            TextView tv = new TextView(this);
            tv.setText(app.label);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(12f);
            tv.setMaxLines(1);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setGravity(Gravity.CENTER);
            tile.addView(tv);

            tile.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    closeAppDrawer();
                    AppHelper.launchPackage(MainActivity.this, getPackageManager(), app.packageName);
                }
            });

            tile.setOnHoverListener(new View.OnHoverListener() {
                @Override
                public boolean onHover(View v, MotionEvent event) {
                    if (event.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) {
                        v.setBackground(hover);
                        v.animate().scaleX(1.06f).scaleY(1.06f).setDuration(90).start();
                    } else if (event.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) {
                        v.setBackground(normal);
                        v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(90).start();
                    }
                    return false;
                }
            });

            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.height = dp(104);
            glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            glp.setMargins(dp(7), dp(7), dp(7), dp(7));
            appGrid.addView(tile, glp);
        }
    }

    private void showVolumeSlider() {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI);
            }
        } catch (Exception ignored) {
        }
    }

    private void toggleMute() {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI);
            }
        } catch (Exception ignored) {
        }
    }

    private void updateClockAndBadges() {
        Date now = new Date();
        timeView.setText(timeFmt.format(now));
        dateView.setText(dateFmt.format(now));
        if (serviceBadge != null) {
            serviceBadge.setVisibility(VisionAccessibilityService.isRunning() ? View.GONE : View.VISIBLE);
        }
    }

    private GradientDrawable makePillDrawable(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        gd.setStroke(dp(1), strokeColor);
        return gd;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
