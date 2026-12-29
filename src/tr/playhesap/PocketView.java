package tr.playhesap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.widget.LinearLayout;

/** Front of the wallet: in front of the cards, with a thumb notch and stitching. */
final class PocketView extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint skin;
    private final float dp = getResources().getDisplayMetrics().density;

    PocketView(Context c) {
        super(c);
        setOrientation(VERTICAL);
        setWillNotDraw(false);
        skin = Skin.paint(c, Skin.index(c), 0.66f); // same leather, a shade darker, so it stands out from the back
        setElevation(14 * dp);
        setClickable(true);
        setSoundEffectsEnabled(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private Path edge(float drop) {
        float w = getWidth(), m = w / 2, r = 46 * dp, d = 30 * dp;
        Path p = new Path();
        p.moveTo(0, drop);
        p.lineTo(m - r - 18 * dp, drop);
        p.cubicTo(m - r, drop, m - r + 6 * dp, drop + d, m, drop + d);
        p.cubicTo(m + r - 6 * dp, drop + d, m + r, drop, m + r + 18 * dp, drop);
        p.lineTo(w, drop);
        return p;
    }

    @Override
    protected void onDraw(Canvas c) {
        Path face = edge(0);
        face.lineTo(getWidth(), getHeight());
        face.lineTo(0, getHeight());
        face.close();
        c.drawPath(face, skin);
        paint.setStyle(Paint.Style.STROKE);
        // The cut edge catches light.
        paint.setPathEffect(null);
        paint.setStrokeWidth(1.5f * dp);
        paint.setColor(0x4DFFFFFF);
        c.drawPath(edge(0.75f * dp), paint);
        paint.setStrokeWidth(2 * dp);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setPathEffect(new DashPathEffect(new float[]{9 * dp, 7 * dp}, 0));
        paint.setColor(getContext().getColor(R.color.stitch));
        c.drawPath(edge(11 * dp), paint);
    }
}
