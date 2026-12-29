package tr.playhesap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewOutlineProvider;

/** One account = one credit card. The profile photo sits on the right and its edge spreads over the whole card. */
final class CardView extends View {
    /** At least this much (dp) shows while in the pocket. */
    static final int STRIP = 82;
    private static final int[] PAPER = {0xFFF4A9C4, 0xFF9FD8B4, 0xFF9CC7F0, 0xFFF5C84B, 0xFFC9B6F2, 0xFFF29A7E};

    /** A card without a photo takes a banknote colour: pink for lira, green for dollar, blue for euro. */
    static int paper(String sign, java.util.Set<Integer> used) {
        int first = sign.equals("₺") ? 0 : sign.equals("$") ? 1 : sign.equals("€") ? 2 : 3;
        for (int i = 0; i < PAPER.length; i++) {
            int color = PAPER[(first + i) % PAPER.length];
            if (used.add(color)) return color;
        }
        return PAPER[first];
    }

    final String account;
    private String sign = "", holder = "", note = "";
    private int paper = PAPER[0], ink;
    private Bitmap photo, face;
    private boolean locked;
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path clip = new Path();
    private final android.graphics.drawable.Drawable mark;
    private final float dp, corner;

    CardView(Context c, String account) {
        super(c);
        this.account = account;
        dp = getResources().getDisplayMetrics().density;
        corner = 13 * dp; // as on a real card: 3.18 mm of 85.6 mm
        ink = c.getColor(R.color.ink);
        mark = c.getDrawable(R.drawable.mark).mutate();
        setFocusable(true);
        setClickable(true);
        setElevation(6 * dp);
        setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), corner); }
        });
        setDefaultFocusHighlightEnabled(false);
    }

    void set(int paper, String sign, String holder, String note, String spoken) {
        this.paper = paper;
        this.sign = sign;
        this.holder = holder;
        this.note = note;
        setContentDescription(spoken);
        invalidate();
    }

    /** An account no app can use: the card is dimmed and cannot be picked, but can still be browsed. */
    void lock(boolean on) {
        locked = on;
        invalidate();
    }

    boolean locked() { return locked; }

    void photo(Bitmap b) {
        if (b == null || photo != null && photo.getWidth() >= b.getWidth()) return;
        photo = b;
        face = null;
        invalidate();
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        clip.reset();
        clip.addRoundRect(0, 0, w, h, corner, corner, Path.Direction.CW);
        face = null;
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (photo != null && face == null) face = compose(w, h);
        c.save();
        c.clipPath(clip);
        if (face != null) c.drawBitmap(face, 0, 0, null); else c.drawColor(paper);
        ghost(c, w, h);

        float pad = 22 * dp;
        text.setColor(ink);
        text.setTextAlign(Paint.Align.LEFT);
        text.setTypeface(getResources().getFont(R.font.rubik_medium));
        line(c, Prefs.label(getContext(), account), pad, 35 * dp, 18, w * 0.6f);
        chip(c, pad, 56 * dp);
        waves(c, pad + 58 * dp, 56 * dp + 17 * dp);

        text.setTypeface(getResources().getFont(R.font.rubik_medium));
        // Embossing: about a pixel of light and shadow.
        boolean light = ink == Color.WHITE;
        text.setShadowLayer(0.6f * dp, 0, light ? dp : -dp, light ? 0x99000000 : 0x66FFFFFF);
        float base = h - (note.isEmpty() ? 24 : 42) * dp;
        line(c, holder, pad, base, 19, w * 0.62f);
        text.clearShadowLayer();
        text.setTypeface(getResources().getFont(R.font.rubik_regular));
        line(c, note, pad, h - 20 * dp, 14, w - 2 * pad);

        float icon = sp(19), above = base - sp(19) - 9 * dp;
        line(c, getContext().getString(R.string.account_kind), pad + icon + 3 * dp, above, 14, w * 0.5f);
        int top = Math.round(above - sp(5) - icon / 2), left = Math.round(pad - icon / 8); // the mark has inner padding
        mark.setBounds(left, top, Math.round(left + icon), Math.round(top + icon));
        mark.setTint(ink);
        mark.draw(c);

        if (locked) c.drawColor(0x80000000 | Skin.color(getContext()) & 0xFFFFFF);
        if (isPressed()) c.drawColor(0x26000000);
        // The cut edge of the plastic catches light from above.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * dp);
        paint.setShader(new LinearGradient(0, 0, 0, h, 0x59FFFFFF, 0x0DFFFFFF, Shader.TileMode.CLAMP));
        c.drawPath(clip, paint);
        paint.setShader(null);
        if (isFocused() && !isInTouchMode()) {
            paint.setStrokeWidth(6 * dp);
            paint.setColor(getContext().getColor(R.color.thread));
            c.drawPath(clip, paint);
        }
        c.restore();
    }

    /** Shrinks if it does not fit, then shortens in the middle. */
    private void line(Canvas c, String s, float x, float y, int size, float max) {
        text.setTextSize(sp(size));
        float wide = text.measureText(s);
        if (wide > max) text.setTextSize(Math.max(sp(13), text.getTextSize() * max / wide));
        c.drawText(TextUtils.ellipsize(s, text, max + 1, TextUtils.TruncateAt.MIDDLE).toString(), x, y, text);
    }

    // ---- card face ----

    /**
     * The left band of the photo is mirrored, blurred and spread over the card; the photo goes on top with its
     * left edge fading out. That way no border is left between the photo and the card.
     */
    private Bitmap compose(int w, int h) {
        int side = Math.min(photo.getWidth(), photo.getHeight());
        Matrix fit = new Matrix();
        fit.setTranslate(-(photo.getWidth() - side) / 2f, -(photo.getHeight() - side) / 2f);
        fit.postScale((float) h / side, (float) h / side);
        Bitmap square = Bitmap.createBitmap(h, h, Bitmap.Config.ARGB_8888);
        new Canvas(square).drawBitmap(photo, fit, paint(null));

        int sw = 96, sh = Math.max(1, sw * h / w);
        Bitmap band = Bitmap.createBitmap(square, 0, 0, Math.max(1, Math.round(h * 0.14f)), h);
        BitmapShader mirror = new BitmapShader(band, Shader.TileMode.MIRROR, Shader.TileMode.CLAMP);
        Matrix m = new Matrix();
        m.setTranslate(w - h, 0);
        m.postScale((float) sw / w, (float) sh / h);
        mirror.setLocalMatrix(m);
        Bitmap small = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
        new Canvas(small).drawPaint(paint(mirror));
        int[] px = new int[sw * sh];
        small.getPixels(px, 0, sw, 0, 0, sw, sh);
        int[] near = blur(blur(px, sw, sh, 1), sh, sw, 1);
        for (int i = 0; i < 3; i++) {
            px = blur(px, sw, sh, 6);  // two passes: the axis flips each time
            px = blur(px, sh, sw, 6);
        }
        small.setPixels(px, 0, sw, 0, 0, sw, sh);

        // A recognisable shape in the band (a drawing, a face) would visibly repeat; only plain texture is carried over.
        double shape = 0;
        for (int i = 0; i < px.length; i++)
            shape += Math.abs((near[i] >> 8 & 255) - (px[i] >> 8 & 255)) + Math.abs((near[i] & 255) - (px[i] & 255));
        shape /= px.length;

        double lum = 0;
        for (int y = 0; y < sh; y++)
            for (int x = 0; x < sw / 2; x++) lum += Color.luminance(px[y * sw + x]);
        boolean dark = lum / (sh * (sw / 2)) < 0.25;
        ink = dark ? Color.WHITE : getContext().getColor(R.color.ink);

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawBitmap(small, null, new Rect(0, 0, w, h), paint(null));
        // The grain of the photo (weave, paint, paper) is carried left too, fading towards the edge.
        m.setTranslate(w - h, 0);
        mirror.setLocalMatrix(m);
        if (shape < 9) {
            c.saveLayer(null, null);
            c.drawPaint(paint(mirror));
            Paint thin = paint(new LinearGradient(0, 0, w - h, 0, 0x66000000, 0xE6000000, Shader.TileMode.CLAMP));
            thin.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            c.drawPaint(thin);
            c.restore();
        }
        c.saveLayer(null, null);
        c.drawBitmap(square, w - h, 0, paint(null));
        Paint fade = paint(new LinearGradient(w - h, 0, w - h * 0.74f, 0,
                new int[]{0, 0x28000000, 0x80000000, 0xD8000000, 0xFF000000},
                new float[]{0, 0.25f, 0.5f, 0.75f, 1}, Shader.TileMode.CLAMP));
        fade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        c.drawPaint(fade);
        c.restore();
        int veil = dark ? 0 : 0xFFFFFF;
        c.drawPaint(paint(new LinearGradient(0, 0, w * 0.62f, 0, 0x59000000 | veil, veil, Shader.TileMode.CLAMP)));
        return out;
    }

    private static Paint paint(Shader s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        p.setShader(s);
        return p;
    }

    /** Box-blurs the rows and returns the result transposed (h x w). */
    private static int[] blur(int[] in, int w, int h, int r) {
        int[] out = new int[in.length];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int a = 0, b = 0, g = 0, n = 2 * r + 1;
                for (int k = -r; k <= r; k++) {
                    int p = in[y * w + Math.max(0, Math.min(w - 1, x + k))];
                    a += p >> 16 & 255;
                    g += p >> 8 & 255;
                    b += p & 255;
                }
                out[x * h + y] = 0xFF000000 | (a + r) / n << 16 | (g + r) / n << 8 | (b + r) / n;
            }
        return out;
    }

    // ---- parts on the card ----

    /** Currency sign: on the left, turned 315 degrees, barely visible. */
    private void ghost(Canvas c, int w, int h) {
        if (sign.isEmpty()) return;
        float size = h * 0.86f;
        c.saveLayerAlpha(0, 0, w, h, ink == Color.WHITE ? 24 : 20);
        c.translate(w * 0.27f, h * 0.53f);
        c.rotate(315);
        if (sign.equals("₺")) lira(c, size);
        else {
            text.setColor(ink);
            text.setTypeface(getResources().getFont(R.font.rubik_bold));
            text.setTextAlign(Paint.Align.LEFT);
            text.setTextSize(size);
            Rect b = new Rect();
            text.getTextBounds(sign, 0, sign.length(), b);
            text.setTextSize(size * Math.min(size / b.height(), h * 0.95f / b.width()));
            text.getTextBounds(sign, 0, sign.length(), b);
            c.drawText(sign, -b.exactCenterX(), -b.exactCenterY(), text);
        }
        c.restore();
    }

    /** Rubik has no lira sign; drawn at the same weight, centred on (0,0). */
    private void lira(Canvas c, float u) {
        c.translate(-0.43f * u, -0.5f * u);
        Path stem = new Path();
        stem.moveTo(0.32f * u, 0);
        stem.lineTo(0.32f * u, 0.89f * u);
        stem.cubicTo(0.60f * u, 0.89f * u, 0.755f * u, 0.72f * u, 0.755f * u, 0.48f * u);
        Path bars = new Path();
        bars.moveTo(0.04f * u, 0.47f * u);
        bars.lineTo(0.62f * u, 0.21f * u);
        bars.moveTo(0.04f * u, 0.70f * u);
        bars.lineTo(0.62f * u, 0.44f * u);
        Paint p = paint(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.MITER);
        p.setColor(ink);
        p.setStrokeWidth(0.21f * u);
        c.drawPath(stem, p);
        p.setStrokeWidth(0.13f * u);
        c.drawPath(bars, p);
    }

    private void chip(Canvas c, float x, float y) {
        float w = 45 * dp, h = 34 * dp;
        RectF r = new RectF(x, y, x + w, y + h);
        c.drawRoundRect(r, 6 * dp, 6 * dp, paint(new LinearGradient(x, y, x + w, y + h,
                new int[]{0xFFF3DFA6, 0xFFCFA956, 0xFFE9CF8C, 0xFFB98F3E}, new float[]{0, 0.4f, 0.65f, 1},
                Shader.TileMode.CLAMP)));
        Paint p = paint(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp);
        p.setColor(0xB35A3F12);
        float l = x + w * 0.33f, k = x + w * 0.67f, t = y + h * 0.33f, b = y + h * 0.67f;
        c.drawRoundRect(new RectF(l, y + h * 0.2f, k, y + h * 0.8f), 4 * dp, 4 * dp, p);
        c.drawLine(x, t, l, t, p);
        c.drawLine(x, b, l, b, p);
        c.drawLine(k, t, x + w, t, p);
        c.drawLine(k, b, x + w, b, p);
        c.drawLine(x + w / 2, y, x + w / 2, y + h * 0.2f, p);
        c.drawLine(x + w / 2, y + h * 0.8f, x + w / 2, y + h, p);
    }

    /** Contactless payment waves. */
    private void waves(Canvas c, float x, float cy) {
        Paint p = paint(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2 * dp);
        p.setColor(ink);
        for (int i = 0; i < 4; i++) {
            float r = (5 + 5.5f * i) * dp;
            c.drawArc(x - r, cy - r, x + r, cy + r, -32, 64, false, p);
        }
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
