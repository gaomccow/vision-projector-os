package com.visionprojector.os;

import android.os.Handler;
import android.os.Looper;

/**
 * Detects consecutive middle-mouse button presses:
 * - 2 presses -> onDoublePress() (after brief settle window so 3rd press can win)
 * - 3+ presses -> onTriplePress() IMMEDIATELY (0ms delay for panic blackout)
 */
public class MiddleClickDetector {

    public interface Listener {
        void onDoublePress();
        void onTriplePress();
    }

    private static final long DOUBLE_SETTLE_MS = 420L;
    private static final long MAX_GAP_MS = 600L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Listener listener;
    private int count = 0;
    private long lastPressTime = 0L;

    private final Runnable pendingDouble = new Runnable() {
        @Override
        public void run() {
            if (count == 2) {
                count = 0;
                listener.onDoublePress();
            } else {
                count = 0;
            }
        }
    };

    public MiddleClickDetector(Listener listener) {
        this.listener = listener;
    }

    public void registerPress() {
        long now = System.currentTimeMillis();
        if (now - lastPressTime > MAX_GAP_MS) {
            count = 0;
        }
        lastPressTime = now;
        count++;
        handler.removeCallbacks(pendingDouble);

        if (count >= 3) {
            count = 0;
            listener.onTriplePress();
        } else if (count == 2) {
            handler.postDelayed(pendingDouble, DOUBLE_SETTLE_MS);
        } else {
            handler.postDelayed(pendingDouble, MAX_GAP_MS);
        }
    }

    public void reset() {
        handler.removeCallbacks(pendingDouble);
        count = 0;
    }
}
