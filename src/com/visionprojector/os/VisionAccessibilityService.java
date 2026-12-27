package com.visionprojector.os;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Global 1-mouse VisionOS control pill + global middle-mouse shortcut listener
 * + instant TYPE_ACCESSIBILITY_OVERLAY pitch-black screen.
 */
public class VisionAccessibilityService extends AccessibilityService {

    private static VisionAccessibilityService instance;

    private WindowManager wm;
    private View floatingPill;
    private View blackoutOverlay;
    private long lastBlackoutTap = 0L;

    private final MiddleClickDetector middleDetector = new MiddleClickDetector(new MiddleClickDetector.Listener() {
        @Override
        public void onDoublePress() {
            hideBlackoutOverlay();
            Toast.makeText(VisionAccessibilityService.this, "Spotify", Toast.LENGTH_SHORT).show();
            AppHelper.launchSpotify(VisionAccessibilityService.this);
        }

        @Override
        public void onTriplePress() {
            PanicController.silenceAndStopMedia(VisionAccessibilityService.this);
            showBlackoutOverlay();
        }
    });

    public static boolean isRunning() {
        return instance != null;
    }

    public static boolean showBlackoutIfRunning() {
        if (instance != null) {
            instance.showBlackoutOverlay();
            return true;
        }
        return false;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        addFloatingControlPill();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        removeViewSafe(floatingPill);
        removeViewSafe(blackoutOverlay);
        floatingPill = null;
        blackoutOverlay = null;
        instance = null;
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        // Catch hardware middle-mouse keycodes globally across all apps
        if (code == KeyEvent.KEYCODE_BUTTON_3 || code == KeyEvent.KEYCODE_BUTTON_THUMBL) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                middleDetector.registerPress();
            }
            return true;
        }
        return super.onKeyEvent(event);
    }

    private void addFloatingControlPill() {
        if (wm == null || floatingPill != null) return;

        final LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        int padH = dp(10);
        int padV = dp(4);
        pill.setPadding(padH, padV, padH, padV);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x99121826);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), 0x44FFFFFF);
        pill.setBackground(bg);
        pill.setAlpha(0.28f);

        pill.setOnHoverListener(new View.OnHoverListener() {
            @Override
            public boolean onHover(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) {
                    v.animate().alpha(0.96f).setDuration(120).start();
                } else if (event.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) {
                    v.animate().alpha(0.28f).setDuration(200).start();
                }
                return false;
            }
        });

        pill.setOnGenericMotionListener(new View.OnGenericMotionListener() {
            @Override
            public boolean onGenericMotion(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS
                        && event.getActionButton() == MotionEvent.BUTTON_TERTIARY) {
                    middleDetector.registerPress();
                    return true;
                }
                return false;
            }
        });

        pill.addView(makePillBtn("◀", 0xFFE5E7EB, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performGlobalAction(GLOBAL_ACTION_BACK);
            }
        }));

        pill.addView(makePillBtn("◁", 0xFF93C5FD, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Scroll row left (swipe finger left->right)
                swipeHorizontal(true);
            }
        }));

        pill.addView(makePillBtn("▷", 0xFF93C5FD, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Scroll row right (swipe finger right->left)
                swipeHorizontal(false);
            }
        }));

        pill.addView(makePillBtn("●", 0xFFFFFFFF, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performGlobalAction(GLOBAL_ACTION_HOME);
            }
        }));

        pill.addView(makePillBtn("♫", 0xFF1DB954, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AppHelper.launchSpotify(VisionAccessibilityService.this);
            }
        }));

        pill.addView(makePillBtn("■", 0xFFFF453A, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PanicController.silenceAndStopMedia(VisionAccessibilityService.this);
                showBlackoutOverlay();
            }
        }));

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        lp.y = dp(6);

        try {
            wm.addView(pill, lp);
            floatingPill = pill;
        } catch (Exception ignored) {
        }
    }

    private TextView makePillBtn(String text, int color, View.OnClickListener listener) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(13f);
        tv.setPadding(dp(10), dp(3), dp(10), dp(3));
        tv.setOnClickListener(listener);
        return tv;
    }

    public void showBlackoutOverlay() {
        if (wm == null || blackoutOverlay != null) return;

        View black = new View(this);
        black.setBackgroundColor(Color.BLACK);
        black.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        );

        black.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long now = System.currentTimeMillis();
                if (now - lastBlackoutTap < 450L) {
                    hideBlackoutOverlay();
                } else {
                    lastBlackoutTap = now;
                }
            }
        });

        black.setOnGenericMotionListener(new View.OnGenericMotionListener() {
            @Override
            public boolean onGenericMotion(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS
                        && event.getActionButton() == MotionEvent.BUTTON_TERTIARY) {
                    hideBlackoutOverlay();
                    return true;
                }
                return false;
            }
        });

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.OPAQUE
        );

        try {
            wm.addView(black, lp);
            blackoutOverlay = black;
        } catch (Exception ignored) {
        }
    }

    public void hideBlackoutOverlay() {
        removeViewSafe(blackoutOverlay);
        blackoutOverlay = null;
        PanicController.releaseAudioFocus(this);
    }

    private void removeViewSafe(View v) {
        if (wm != null && v != null) {
            try {
                wm.removeView(v);
            } catch (Exception ignored) {
            }
        }
    }

    private void swipeHorizontal(boolean swipeToShowLeft) {
        try {
            DisplayMetrics dm = getResources().getDisplayMetrics();
            float w = dm.widthPixels;
            float h = dm.heightPixels;
            float y = h * 0.50f;
            float startX = swipeToShowLeft ? w * 0.25f : w * 0.78f;
            float endX = swipeToShowLeft ? w * 0.78f : w * 0.25f;

            Path path = new Path();
            path.moveTo(startX, y);
            path.lineTo(endX, y);

            GestureDescription.StrokeDescription stroke =
                    new GestureDescription.StrokeDescription(path, 0, 220);
            GestureDescription gesture = new GestureDescription.Builder()
                    .addStroke(stroke)
                    .build();
            dispatchGesture(gesture, null, null);
        } catch (Exception ignored) {
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
