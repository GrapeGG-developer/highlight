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
 * Стиль «Кромка» — вертикальная тёмная стеклянная плашка с акцентной светящейся гранью.
 * БЕЗ размытия (на MIUI/HyperOS blur-behind накрывает весь экран — НЕ использовать!).
 */
public class LiquidGlassView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private float radiusDp = 18f;
    private int accent = Color.parseColor("#6FC8FF");

    public LiquidGlassView(Context c) {
        super(c);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(dp(1.2f));
        edge.setColor(Color.argb(60, 255, 255, 255));
    }

    public void setRadiusDp(float r) { radiusDp = r; invalidate(); }
    public void setAccent(int color) { accent = color; invalidate(); }

    @Override
    protected void onDraw(Canvas canvas) {
        float r = dp(radiusDp);
        rect.set(dp(1), dp(1), getWidth() - dp(1), getHeight() - dp(1));
        path.reset();
        path.addRoundRect(rect, r, r, Path.Direction.CW);

        // тёмная основа: сверху чуть светлее
        fill.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                Color.argb(228, 22, 18, 32), Color.argb(236, 12, 10, 18), Shader.TileMode.CLAMP));
        canvas.drawPath(path, fill);

        // акцентная светящаяся грань (левая внутренняя)
        glow.setShader(new LinearGradient(rect.left, 0, rect.left + rect.width() * 0.42f, 0,
                Color.argb(150, Color.red(accent), Color.green(accent), Color.blue(accent)),
                Color.argb(0, Color.red(accent), Color.green(accent), Color.blue(accent)),
                Shader.TileMode.CLAMP));
        canvas.drawPath(path, glow);

        // тонкий контур
        canvas.drawPath(path, edge);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
}
