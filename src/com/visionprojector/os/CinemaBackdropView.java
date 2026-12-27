package com.visionprojector.os;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/**
 * Hardware-accelerated Obsidian + Indigo-Teal Aurora + subtle warm cinema bokeh backdrop.
 * Zero heavy bitmaps -> instant load and <1 MB RAM on 1 GB projectors.
 */
public class CinemaBackdropView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RadialGradient gWarmLeft;
    private RadialGradient gCrimsonBottomLeft;
    private RadialGradient gAuroraBlueTopRight;
    private RadialGradient gTealCenter;
    private RadialGradient gVioletBottomRight;

    public CinemaBackdropView(Context ctx) {
        super(ctx);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;

        // Subtle warm amber cinema glow behind left/center-left
        gWarmLeft = new RadialGradient(
                w * 0.28f, h * 0.34f, w * 0.42f,
                new int[] { 0x486E3E22, 0x183A2216, 0x00000000 },
                new float[] { 0f, 0.55f, 1f },
                Shader.TileMode.CLAMP);

        // Soft deep crimson warmth bottom-left
        gCrimsonBottomLeft = new RadialGradient(
                w * 0.16f, h * 0.78f, w * 0.32f,
                new int[] { 0x3A5C1D24, 0x00000000 },
                null, Shader.TileMode.CLAMP);

        // macOS Aurora deep sapphire-indigo glow top-right
        gAuroraBlueTopRight = new RadialGradient(
                w * 0.78f, h * 0.26f, w * 0.46f,
                new int[] { 0x5819416B, 0x22122645, 0x00000000 },
                new float[] { 0f, 0.52f, 1f },
                Shader.TileMode.CLAMP);

        // Subtle emerald/teal liquid-glass aurora ribbon across center
        gTealCenter = new RadialGradient(
                w * 0.50f, h * 0.52f, w * 0.36f,
                new int[] { 0x2A14534B, 0x00000000 },
                null, Shader.TileMode.CLAMP);

        // Subtle silver-violet bottom-right
        gVioletBottomRight = new RadialGradient(
                w * 0.84f, h * 0.78f, w * 0.36f,
                new int[] { 0x36342654, 0x00000000 },
                null, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Deep obsidian base
        canvas.drawColor(0xFF0A0B10);

        if (gWarmLeft != null) {
            paint.setShader(gWarmLeft);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

            paint.setShader(gCrimsonBottomLeft);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

            paint.setShader(gAuroraBlueTopRight);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

            paint.setShader(gTealCenter);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

            paint.setShader(gVioletBottomRight);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

            paint.setShader(null);
        }
    }
}
