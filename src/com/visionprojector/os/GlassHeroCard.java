package com.visionprojector.os;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.widget.LinearLayout;

/**
 * Custom frosted-glass visionOS / macOS hero card with specular sheen,
 * delicate glass rim border, and soft colored ambient inner glow on hover.
 */
public class GlassHeroCard extends LinearLayout {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final int glowColor;
    private final float radius;
    private boolean hovered = false;

    public GlassHeroCard(Context ctx, int glowColorRgb) {
        super(ctx);
        this.glowColor = glowColorRgb & 0x00FFFFFF;
        this.radius = dp(24);
        setWillNotDraw(false);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1.2f));
    }

    public void setHoveredState(boolean isHovered) {
        if (this.hovered == isHovered) return;
        this.hovered = isHovered;
        animate()
                .scaleX(isHovered ? 1.055f : 1.0f)
                .scaleY(isHovered ? 1.055f : 1.0f)
                .translationY(isHovered ? -dp(4) : 0f)
                .setDuration(150)
                .start();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float inset = dp(1);
        rect.set(inset, inset, w - inset, h - inset);

        // 1. Frosted smoked glass body gradient
        int topFill = hovered ? 0x3EFFFFFF : 0x22FFFFFF;
        int botFill = hovered ? 0x1DFFFFFF : 0x10FFFFFF;
        fillPaint.setShader(new LinearGradient(0, 0, w * 0.4f, h, topFill, botFill, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, radius, radius, fillPaint);

        // 2. Soft colored ambient glow centered behind icon
        int centerAlpha = hovered ? 0x62 : 0x26;
        int centerColor = (centerAlpha << 24) | glowColor;
        glowPaint.setShader(new RadialGradient(
                w * 0.5f, h * 0.46f, Math.max(w, h) * 0.56f,
                centerColor, 0x00000000, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, radius, radius, glowPaint);

        // 3. Top-left specular glass sheen (stronger when hovered like visionOS parallax)
        if (hovered) {
            sheenPaint.setShader(new LinearGradient(
                    0, 0, w * 0.65f, h * 0.55f,
                    0x3CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, radius, radius, sheenPaint);
        }

        // 4. Crisp luminous glass rim border
        int borderTop = hovered ? 0xCCFFFFFF : 0x52FFFFFF;
        int borderBot = hovered ? 0x66FFFFFF : 0x20FFFFFF;
        borderPaint.setShader(new LinearGradient(0, 0, w, h, borderTop, borderBot, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, radius, radius, borderPaint);

        super.onDraw(canvas);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
