package lol.purple.highlight;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.widget.TextView;

/** TextView с вертикальным текстом (для боковой пилюли). */
public class VerticalTextView extends TextView {
    public VerticalTextView(Context c) { super(c); }
    public VerticalTextView(Context c, AttributeSet a) { super(c, a); }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(heightSpec, widthSpec);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        canvas.rotate(-90);
        canvas.translate(-getHeight() / 2f, -getWidth() / 2f);
        super.onDraw(canvas);
    }
}
