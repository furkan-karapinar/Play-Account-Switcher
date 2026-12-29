package tr.playhesap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** The leather. One dark tile is shipped; the other colours are the same grain, dyed. */
final class Skin {
    static final int[] COLORS = {0xFF222120, 0xFF4B2F1F, 0xFF471A24, 0xFF1B2A45, 0xFF1C3A2C, 0xFF36244A};
    static final int[] NAMES = {R.string.black, R.string.brown, R.string.burgundy, R.string.navy, R.string.green,
            R.string.purple};
    /** Average brightness of leather_tile.png. */
    private static final float TILE = 33;
    private static Bitmap tile;

    static int index(Context c) {
        int i = Prefs.of(c).getInt(Prefs.SKIN, 0);
        return i >= 0 && i < COLORS.length ? i : 0;
    }

    static int color(Context c) { return COLORS[index(c)]; }

    /** Leather paint; tone 1 is the back of the wallet, lower values are darker. */
    static Paint paint(Context c, int skin, float tone) {
        if (tile == null)
            tile = BitmapFactory.decodeResource(c.getApplicationContext().getResources(), R.drawable.leather_tile);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setShader(new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        int color = COLORS[skin];
        float r = Color.red(color) / TILE / 3 * tone, g = Color.green(color) / TILE / 3 * tone,
                b = Color.blue(color) / TILE / 3 * tone;
        p.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                r, r, r, 0, 0, g, g, g, 0, 0, b, b, b, 0, 0, 0, 0, 0, 1, 0})));
        return p;
    }

    static Drawable background(Context c) {
        Paint p = paint(c, index(c), 1);
        return new Drawable() {
            @Override public void draw(Canvas canvas) { canvas.drawRect(getBounds(), p); }
            @Override public void setAlpha(int a) { }
            @Override public void setColorFilter(ColorFilter f) { }
            @Override public int getOpacity() { return PixelFormat.OPAQUE; }
        };
    }

    private Skin() { }
}
