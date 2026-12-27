package com.visionprojector.os;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

public class BlackoutActivity extends Activity {

    private long lastTapTime = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(0, 0);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        View black = new View(this);
        black.setBackgroundColor(Color.BLACK);
        black.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );

        // Double-click anywhere to wake back up (keeps audio muted so nothing blasts out)
        black.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long now = System.currentTimeMillis();
                if (now - lastTapTime < 450L) {
                    PanicController.releaseAudioFocus(BlackoutActivity.this);
                    finish();
                    overridePendingTransition(0, 0);
                } else {
                    lastTapTime = now;
                }
            }
        });

        setContentView(black);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS
                && event.getActionButton() == MotionEvent.BUTTON_TERTIARY) {
            PanicController.releaseAudioFocus(this);
            finish();
            overridePendingTransition(0, 0);
            return true;
        }
        return super.onGenericMotionEvent(event);
    }

    @Override
    public void onBackPressed() {
        // Ignore single accidental back press while blacked out; double-click wakes
    }
}
