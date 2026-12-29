package tr.playhesap;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shows how the wallet is used, with sample cards and a moving hand. Opens on the first start and from "?". */
public class GuideActivity extends Activity {
    private static final int ROOT = 0, UP = 1, SIDE = 2;
    private static final int[] TITLES = {R.string.guide_root_title, R.string.guide_up_title, R.string.guide_side_title};
    private static final int[] TEXTS = {R.string.guide_root, R.string.guide_up, R.string.guide_side};
    private static final PathInterpolator EASE = new PathInterpolator(0.35f, 0f, 0.2f, 1f);

    private FrameLayout stage;
    private PocketView pocket;
    private TextView title, body, step, skip, next;
    private final CardView[] cards = new CardView[3];
    private Hand hand;
    private ValueAnimator clock;
    private int page, insetTop, insetBottom, slotTop, pocketTop, pocketY, pitch, cardH;
    /** The movement plays there and back; true on the way back. */
    private boolean back;

    @Override
    protected void attachBaseContext(Context base) { super.attachBaseContext(Prefs.localized(base)); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle(R.string.help);
        Prefs.of(this).edit().putBoolean(Prefs.GUIDE, true).apply();
        getWindow().setBackgroundDrawable(new ColorDrawable(Skin.color(this)));
        stage = new FrameLayout(this);
        stage.setBackground(Skin.background(this));

        title = text(26, R.font.rubik_medium);
        title.setAccessibilityHeading(true);
        title.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        stage.addView(title, new FrameLayout.LayoutParams(-1, -2));

        String[] signs = {"₺", "$", "€"};
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (int i = 0; i < 3; i++) {
            CardView c = cards[i] = new CardView(this, getString(R.string.guide_card, i + 1));
            c.set(CardView.paper(signs[i], used), signs[i], "", "", null);
            c.setClickable(false);
            c.setFocusable(false);
            c.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            stage.addView(c);
        }

        pocket = new PocketView(this);
        pocket.setClickable(false);
        body = text(16, R.font.rubik_regular);
        body.setGravity(Gravity.CENTER);
        body.setLineSpacing(0, 1.25f);
        pocket.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        skip = text(16, R.font.rubik_medium);
        skip.setText(R.string.guide_skip);
        skip.setGravity(Gravity.CENTER_VERTICAL);
        skip.setMinHeight(dp(52));
        skip.setPadding(dp(4), 0, dp(16), 0);
        skip.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, new ColorDrawable(-1)));
        skip.setOnClickListener(v -> finish());
        row.addView(skip, new LinearLayout.LayoutParams(-2, -2));
        step = text(14, R.font.rubik_regular);
        step.setGravity(Gravity.CENTER);
        step.setSingleLine();
        row.addView(step, new LinearLayout.LayoutParams(0, -2, 1));
        next = text(17, R.font.rubik_medium);
        next.setGravity(Gravity.CENTER);
        next.setTextColor(getColor(R.color.ink));
        next.setMinHeight(dp(52));
        next.setPadding(dp(28), 0, dp(28), 0);
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(getColor(R.color.thread));
        fill.setCornerRadius(dp(10));
        next.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), fill, null));
        next.setOnClickListener(v -> forward());
        row.addView(next, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = dp(14);
        pocket.addView(row, rp);
        stage.addView(pocket);

        hand = new Hand(this);
        stage.addView(hand, new FrameLayout.LayoutParams(dp(Hand.SIZE), dp(Hand.SIZE)));

        // Doing the movement that is being shown goes on to the next page.
        GestureDetector gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onFling(MotionEvent a, MotionEvent e, float vx, float vy) {
                if (page == UP && -vy > Math.abs(vx) || page == SIDE && Math.abs(vx) > Math.abs(vy)) forward();
                return true;
            }
        });
        stage.setOnTouchListener((v, e) -> gestures.onTouchEvent(e));
        stage.setOnApplyWindowInsetsListener((v, i) -> {
            Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            insetTop = s.top;
            insetBottom = s.bottom;
            stage.post(this::arrange);
            return WindowInsets.CONSUMED;
        });
        stage.addOnLayoutChangeListener((v, l, t, r, bt, ol, ot, or, ob) -> {
            if (r - l != or - ol || bt - t != ob - ot) stage.post(this::arrange);
        });

        clock = ValueAnimator.ofFloat(0, 1);
        clock.setDuration(2600);
        clock.setInterpolator(new LinearInterpolator());
        clock.setRepeatCount(ValueAnimator.INFINITE);
        clock.addUpdateListener(a -> pose((float) a.getAnimatedValue()));
        clock.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationRepeat(Animator a) { back = !back; }
        });
        setContentView(stage);
        page(b == null ? ROOT : b.getInt("page"));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page);
    }

    @Override
    protected void onStop() {
        clock.cancel();
        super.onStop();
    }

    @Override
    protected void onStart() {
        super.onStart();
        play();
    }

    private void forward() {
        if (page == SIDE) finish(); else page(page + 1);
    }

    private void page(int p) {
        page = p;
        title.setText(TITLES[p]);
        body.setText(TEXTS[p]);
        step.setText((p + 1) + "/" + TITLES.length);
        next.setText(p == SIDE ? R.string.guide_start : R.string.guide_next);
        // Without root nothing can be picked, so the cards are dimmed on that page.
        for (CardView c : cards) c.lock(p == ROOT);
        arrange();
        play();
    }

    private void play() {
        clock.cancel();
        back = false;
        // With animations turned off in the system settings, a still picture halfway through has to do.
        if (page == ROOT) pose(0);
        else if (ValueAnimator.areAnimatorsEnabled()) clock.start();
        else pose(0.42f);
    }

    /** 0 before "from", 1 after "to", eased in between. */
    private static float part(float t, float from, float to) {
        return EASE.getInterpolation(Math.max(0, Math.min(1, (t - from) / (to - from))));
    }

    /** Draws the scene at moment t (0..1): the hand appears, presses, drags the card and lifts off. */
    private void pose(float t) {
        if (pitch == 0) return;
        float drag = part(t, 0.22f, 0.58f), x = 0, y = 0;
        CardView out = cards[0], held = cards[1], other = cards[2];
        if (page == UP) {
            if (back) {
                out = cards[1];
                held = cards[0];
            }
            float down = part(t, 0.34f, 0.7f);
            put(out, 0, slotTop + (pocketY - slotTop) * down, 0);
            put(held, 0, pocketY + (slotTop - pocketY) * drag, 4);
            put(other, pitch, pocketY + dp(12), 0);
            y = (slotTop - pocketY) * drag;
        } else {
            float shift = page == SIDE ? back ? 1 - drag : drag : 0;
            put(out, 0, slotTop, 0);
            put(held, -shift * pitch, pocketY + shift * dp(12), 0);
            put(other, (1 - shift) * pitch, pocketY + (1 - shift) * dp(12), 0);
            x = (back ? 0.28f : -0.28f) * pitch * (2 * drag - 1);
        }
        float press = part(t, 0.12f, 0.2f) - part(t, 0.6f, 0.68f);
        hand.press(press);
        hand.setAlpha(page == ROOT ? 0 : part(t, 0.02f, 0.12f) - part(t, 0.72f, 0.84f));
        hand.setTranslationX(stage.getWidth() / 2f - hand.tipX() + x);
        hand.setTranslationY(pocketY + dp(64) - hand.tipY() + y);
    }

    private void put(View v, float x, float y, int z) {
        v.setTranslationX(x);
        v.setTranslationY(y);
        v.setTranslationZ(dp(z));
    }

    private void arrange() {
        int w = stage.getWidth(), h = stage.getHeight();
        if (w <= 0 || h <= 0) return;
        int cardW = Math.min(w - dp(40), dp(420)), side = (w - cardW) / 2;
        title.setPadding(side + dp(2), insetTop + dp(28), side, 0);
        title.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), 0);
        slotTop = Math.max(title.getMeasuredHeight(), insetTop + dp(60)) + dp(20);
        pocket.setPadding(side + dp(2), dp(52), side + dp(2), insetBottom + dp(20));
        // With large text and a narrow screen there may be no room for the page number between the buttons.
        skip.measure(0, 0);
        next.measure(0, 0);
        step.measure(0, 0);
        boolean room = skip.getMeasuredWidth() + step.getMeasuredWidth() + next.getMeasuredWidth() < cardW - dp(4);
        step.setAlpha(room ? 1 : 0);
        skip.setVisibility(page != SIDE ? View.VISIBLE : room ? View.INVISIBLE : View.GONE);
        // The text decides how high the pocket has to be; the cards shrink if little room is left.
        int need = 0;
        for (int text : TEXTS) {
            body.setText(text);
            body.measure(View.MeasureSpec.makeMeasureSpec(cardW - dp(4), View.MeasureSpec.EXACTLY), 0);
            need = Math.max(need, body.getMeasuredHeight());
        }
        body.setText(TEXTS[page]);
        need += pocket.getPaddingTop() + pocket.getPaddingBottom() + dp(14) + next.getMeasuredHeight();
        pocketTop = Math.min(Math.round(h * 0.70f), h - need);
        cardH = Math.max(dp(90), Math.min(Math.round(cardW / 1.586f), pocketTop - slotTop - dp(28 + CardView.STRIP)));
        float scale = Math.min(1, cardH * 1.586f / cardW); // scaled as a whole, so that the print on the card fits
        pocketY = pocketTop - Math.min(dp(124), Math.max(dp(40), pocketTop - slotTop - cardH - dp(28)));
        pitch = Math.round(cardW * scale) + dp(8);
        for (CardView c : cards) {
            size(c, cardW, Math.round(cardW / 1.586f), side);
            c.setPivotX(cardW / 2f);
            c.setPivotY(0);
            c.setScaleX(scale);
            c.setScaleY(scale);
        }
        size(pocket, w, h - pocketTop, 0);
        pocket.setTranslationY(pocketTop);
        if (!clock.isRunning()) pose(page == ROOT ? 0 : 0.42f);
    }

    private void size(View v, int w, int h, int left) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h, Gravity.TOP | Gravity.LEFT);
        p.leftMargin = left;
        v.setLayoutParams(p);
    }

    /** A pointing hand; while it presses, a ring shows where the finger touches. */
    private static final class Hand extends View {
        static final int SIZE = 120;
        private final float dp = getResources().getDisplayMetrics().density;
        private final Drawable shape;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float press;

        Hand(Context c) {
            super(c);
            shape = c.getDrawable(R.drawable.hand);
            setElevation(20 * dp); // above the pocket
            setOutlineProvider(null);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        float tipX() { return 40 * dp; }

        float tipY() { return 32 * dp; }

        void press(float p) {
            press = p;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float x = tipX(), y = tipY();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFF | Math.round(0x66 * press) << 24);
            c.drawCircle(x, y, (14 + 10 * press) * dp, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2 * dp);
            paint.setColor(0xFFFFFF | Math.round(0xE6 * press) << 24);
            c.drawCircle(x, y, (14 + 10 * press) * dp, paint);
            c.save();
            float s = 1.1f - 0.1f * press;
            c.scale(s, s, x, y);
            // The drawing's fingertip is at (20, 4) of 48 x 60, shown at 1.25 dp per unit.
            int left = Math.round(x - 25 * dp), top = Math.round(y - 5 * dp);
            shape.setBounds(left, top, left + Math.round(60 * dp), top + Math.round(75 * dp));
            shape.draw(c);
            c.restore();
        }
    }

    private TextView text(int sp, int font) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(getColor(R.color.thread));
        t.setTypeface(getResources().getFont(font));
        return t;
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
