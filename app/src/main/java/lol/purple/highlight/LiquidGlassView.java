package lol.purple.highlight;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * LIQUID GLASS — мягкое стекло (стиль HyperOS 4):
 * полупрозрачный градиент, верхний блик-«шёлк», внутренний штрих, лёгкая тень.
 * Реальное размытие фона включается на уровне окна (setBlurBehindRadius, API 31+),
 * здесь — визуальный слой стекла.
 */
public class LiquidGlassView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint spec = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private float radiusDp = 18f;

    public LiquidGlassView(Context c) {
        super(c);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(dp(1));
        stroke.setColor(Color.argb(46, 255, 255, 255));
        setElevation(dp(8));
    }

    public void setRadiusDp(float r) { radiusDp = r; invalidate(); }

    @Override
    protected void onDraw(Canvas canvas) {
        float r = dp(radiusDp);
        rect.set(dp(1), dp(1), getWidth() - dp(1), getHeight() - dp(1));
        path.reset();
        path.addRoundRect(rect, r, r, Path.Direction.CW);

        // базовый градиент стекла: сверху чуть светлее
        fill.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                Color.argb(64, 255, 255, 255), Color.argb(26, 255, 255, 255), Shader.TileMode.CLAMP));
        canvas.drawPath(path, fill);

        // верхний блик (шёлковая полоса)
        spec.setShader(new LinearGradient(0, rect.top, 0, rect.top + rect.height() * 0.45f,
                Color.argb(56, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP));
        canvas.drawPath(path, spec);

        // внутренний штрих контура
        canvas.drawPath(path, stroke);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
}
