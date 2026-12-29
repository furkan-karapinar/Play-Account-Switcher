package tr.playhesap;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Insets;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.icu.util.Currency;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tr.playhesap.Wallet.Account;
import tr.playhesap.Wallet.Result;

/** The screen is a wallet: the active account is the card outside, the others sit in the pocket. Swipe one up to swap. */
public class MainActivity extends Activity {
    private final List<Account> accounts = new ArrayList<>();
    private final List<CardView> cards = new ArrayList<>();
    private SharedPreferences prefs;
    private FrameLayout wallet;
    private ScrollView scroll;
    private PocketView pocket;
    private TextView title, hint, retry, slot, count, countLabel, rootState;
    private String active, working, front, top;
    private boolean busy;
    private int insetTop, insetBottom, pocketTop, slotTop;
    private ImageView gear, help;
    private String look;
    /** The Quick Settings tile switched the account while this screen was open. */
    private final SharedPreferences.OnSharedPreferenceChangeListener outside = (p, key) -> {
        if (Prefs.ACTIVE.equals(key) && !busy) load(null);
    };

    @Override
    protected void attachBaseContext(Context base) { super.attachBaseContext(Prefs.localized(base)); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = Prefs.of(this);
        look = look();
        getWindow().setBackgroundDrawable(new ColorDrawable(Skin.color(this)));
        wallet = new FrameLayout(this);
        wallet.setBackground(Skin.background(this));

        title = text(26, R.font.rubik_medium);
        title.setAccessibilityHeading(true);
        title.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        wallet.addView(title, new FrameLayout.LayoutParams(-1, -2));

        slot = text(16, R.font.rubik_regular);
        slot.setGravity(Gravity.CENTER);
        slot.setText(R.string.slot);
        GradientDrawable outline = new GradientDrawable();
        outline.setCornerRadius(dp(18));
        outline.setStroke(dp(2), getColor(R.color.stitch), dp(9), dp(7));
        slot.setBackground(outline);
        slot.setAlpha(0);
        wallet.addView(slot);

        pocket = new PocketView(this);
        pocket.setGravity(Gravity.CENTER_HORIZONTAL);
        pocket.setOnTouchListener(this::drag);
        count = text(56, R.font.rubik_bold);
        count.setGravity(Gravity.CENTER);
        count.setIncludeFontPadding(false);
        count.setVisibility(View.GONE);
        android.widget.LinearLayout.LayoutParams cp = new android.widget.LinearLayout.LayoutParams(-2, -2);
        pocket.addView(count, cp);
        countLabel = text(16, R.font.rubik_regular);
        countLabel.setText(R.string.applied);
        countLabel.setVisibility(View.GONE);
        pocket.addView(countLabel, new android.widget.LinearLayout.LayoutParams(-2, -2));
        hint = text(13, R.font.rubik_regular);
        hint.setGravity(Gravity.CENTER);
        hint.setLineSpacing(0, 1.2f);
        android.widget.LinearLayout.LayoutParams hp = new android.widget.LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(12);
        pocket.addView(hint, hp);
        retry = text(17, R.font.rubik_medium);
        retry.setText(R.string.retry);
        retry.setGravity(Gravity.CENTER);
        retry.setTextColor(getColor(R.color.ink));
        retry.setMinHeight(dp(52));
        retry.setPadding(dp(28), 0, dp(28), 0);
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(getColor(R.color.thread));
        fill.setCornerRadius(dp(10));
        retry.setBackground(fill);
        retry.setOnClickListener(v -> load(null));
        retry.setVisibility(View.GONE);
        android.widget.LinearLayout.LayoutParams rp = new android.widget.LinearLayout.LayoutParams(-2, -2);
        rp.topMargin = dp(18);
        pocket.addView(retry, rp);
        rootState = text(14, R.font.rubik_medium);
        rootState.setGravity(Gravity.CENTER_VERTICAL);
        rootState.setCompoundDrawablePadding(dp(8));
        rootState.setVisibility(View.GONE);
        android.widget.LinearLayout.LayoutParams sp = new android.widget.LinearLayout.LayoutParams(-2, -2);
        sp.topMargin = dp(18);
        pocket.addView(rootState, sp);
        wallet.addView(pocket);

        gear = corner(R.drawable.gear, R.string.settings, SettingsActivity.class);
        help = corner(R.drawable.help, R.string.help, GuideActivity.class);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.addView(wallet);
        scroll.setOnApplyWindowInsetsListener((v, i) -> {
            Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            insetTop = s.top;
            insetBottom = s.bottom;
            scroll.setPadding(s.left, 0, s.right, 0);
            scroll.post(() -> arrange(false));
            return WindowInsets.CONSUMED;
        });
        scroll.addOnLayoutChangeListener((v, l, t, r, bt, ol, ot, or, ob) -> {
            if (r - l != or - ol || bt - t != ob - ot) scroll.post(() -> arrange(false));
        });
        setContentView(scroll);
    }

    /** A small button in a bottom corner. */
    private ImageView corner(int icon, int name, Class<?> screen) {
        ImageView v = new ImageView(this);
        v.setImageResource(icon);
        v.setScaleType(ImageView.ScaleType.CENTER);
        v.setContentDescription(getString(name));
        v.setElevation(dp(15)); // above the pocket
        v.setOutlineProvider(null);
        v.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, null));
        v.setOnClickListener(x -> startActivity(new Intent(this, screen)));
        wallet.addView(v);
        return v;
    }

    @Override
    protected void onStart() {
        super.onStart();
        // The guide comes first, so that the root prompt does not appear unexplained.
        if (!prefs.getBoolean(Prefs.GUIDE, false)) startActivity(new Intent(this, GuideActivity.class));
        else if (!look.equals(look())) recreate(); // language, leather or masking changed in the settings
        else if (!busy) load(null);
        prefs.registerOnSharedPreferenceChangeListener(outside);
    }

    @Override
    protected void onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(outside);
        super.onStop();
    }

    private String look() {
        return Prefs.language(this) + "/" + Skin.index(this) + "/" + Prefs.hide(this);
    }

    private void load(String message) {
        busy = true;
        retry.setVisibility(View.GONE);
        if (accounts.isEmpty()) {
            title.setText(R.string.reading);
            hint.setText("");
        }
        Wallet.QUEUE.execute(() -> {
            Result r = Wallet.core(this, "list");
            List<Account> found = Wallet.parse(this, r.lines);
            runOnUiThread(() -> show(r, found, message));
            for (Account a : found) sharpen(a);
        });
    }

    /** The photo on the phone is small; a larger one is fetched from Google once and kept. If that fails, the small one stays. */
    private void sharpen(Account a) {
        if (!a.url.startsWith("https://lh3.googleusercontent.com/")) return;
        File file = new File(getFilesDir(), "photo-" + Integer.toHexString(a.url.hashCode()));
        try {
            if (!file.exists()) {
                HttpURLConnection c = (HttpURLConnection) new URL(a.url.replaceAll("=[^/=]*$", "") + "=s1024")
                        .openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                File tmp = new File(file + ".tmp");
                try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(tmp)) {
                    in.transferTo(out);
                } finally {
                    c.disconnect();
                }
                if (BitmapFactory.decodeFile(tmp.getPath()) == null || !tmp.renameTo(file)) return;
            }
            Bitmap b = BitmapFactory.decodeFile(file.getPath());
            runOnUiThread(() -> {
                for (CardView c : cards) if (c.account.equals(a.name)) c.photo(b);
            });
        } catch (java.io.IOException e) {
            android.util.Log.i("PlayHesap", "No large photo: " + e.getClass().getSimpleName());
        }
    }

    private void show(Result r, List<Account> found, String message) {
        if (isDestroyed()) return;
        busy = false;
        working = null;
        boolean same = found.size() == cards.size();
        for (int i = 0; same && i < cards.size(); i++) same = cards.get(i).account.equals(found.get(i).name);
        accounts.clear();
        accounts.addAll(found);

        active = Wallet.active(this, accounts);
        if (active != null && !active.equals(prefs.getString(Prefs.ACTIVE, null))) {
            busy = true; // our own write; the listener must not reload
            prefs.edit().putString(Prefs.ACTIVE, active).apply();
            busy = false;
        }

        root(r.root);
        if (!r.ok) {
            title.setText(R.string.unreadable);
            hint.setText(r.error);
            retry.setVisibility(View.VISIBLE);
        } else if (accounts.isEmpty()) {
            title.setText(R.string.none_title);
            hint.setText(R.string.none_hint);
            retry.setVisibility(View.VISIBLE);
        } else {
            title.setText(active == null ? R.string.mixed_title : R.string.paying);
            int waiting = accounts.size() - (active == null ? 0 : 1);
            hint.setText(message != null ? message : getString(waiting == 0 ? R.string.only_one
                    : waiting == 1 ? R.string.swipe_up : R.string.swipe_both));
        }

        if (!same) {
            for (CardView c : cards) wallet.removeView(c);
            cards.clear();
            for (int i = 0; i < accounts.size(); i++) {
                CardView c = new CardView(this, accounts.get(i).name);
                Account a = accounts.get(i);
                // A finger tap does not switch accounts; this is for screen readers and keyboards.
                c.setOnClickListener(v -> choose(a.name));
                c.setOnTouchListener(this::drag);
                cards.add(c);
                wallet.addView(c, wallet.indexOfChild(pocket));
            }
            arrange(false);
            for (CardView c : cards) c.setTranslationY(pocketTop + dp(8));
        }
        Set<Integer> used = new HashSet<>();
        for (int i = 0; i < cards.size(); i++) {
            Account a = accounts.get(i);
            boolean on = a.name.equals(active);
            String place = a.country.isEmpty() ? "" : new Locale("", a.country).getDisplayCountry(Prefs.locale(this));
            String note = a.usable == 0 ? getString(R.string.unusable) : "";
            if (on) count.setText(a.using + "/" + a.usable);
            CardView c = cards.get(i);
            String sign = sign(a.country);
            c.set(CardView.paper(sign, used), sign, Prefs.holder(this, a.holder), note,
                    Prefs.label(this, a.name) + ", " + Prefs.holder(this, a.holder) + ", " + place
                            + (note.isEmpty() ? "" : ", " + note)
                            + (on ? ", " + getString(R.string.spoken_active) : ""));
            c.photo(a.photo);
            c.setSelected(on);
            c.lock(a.usable == 0);
        }
        count.setAlpha(1);
        count.setVisibility(active == null ? View.GONE : View.VISIBLE);
        countLabel.setVisibility(count.getVisibility());
        arrange(true);
    }

    private void root(boolean granted) {
        rootState.setText(granted ? R.string.root_yes : R.string.root_no);
        rootState.setCompoundDrawablesWithIntrinsicBounds(granted ? R.drawable.root_ok : R.drawable.root_no, 0, 0, 0);
        rootState.setVisibility(View.VISIBLE);
    }

    private String sign(String country) {
        if (country.isEmpty()) return "";
        try {
            Currency c = Currency.getInstance(new Locale("", country));
            return c == null ? "" : c.getName(Prefs.locale(this), Currency.NARROW_SYMBOL_NAME, null);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private void choose(String name) {
        CardView card = null;
        for (CardView c : cards) if (c.account.equals(name)) card = c;
        if (busy || card == null || card.locked() || name.equals(active)) return;
        busy = true;
        working = top = name;
        front = active;
        title.setText(R.string.switching);
        count.setAlpha(0.35f);
        card.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        arrange(true);
        Wallet.QUEUE.execute(() -> {
            Result r = Wallet.core(this, "setall", name);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (!r.ok) {
                    busy = false;
                    working = null;
                    front = name;
                    count.setAlpha(1);
                    root(r.root);
                    title.setText(R.string.not_switched);
                    hint.setText(r.error);
                    arrange(true);
                    return;
                }
                prefs.edit().putString(Prefs.ACTIVE, name).apply();
                load(getString(R.string.reopen));
            });
        });
    }

    // ---- swiping ----

    private static final int NONE = 0, SIDE = 1, UP = 2;
    private int mode, slop, pitch, pocketY;
    private float downX, downY;
    private boolean ignore, past;
    private VelocityTracker speed;

    /** Cards in the pocket, in account order, without the one outside. */
    private List<CardView> inPocket() {
        String out = working != null ? working : active;
        List<CardView> list = new ArrayList<>();
        for (CardView c : cards) if (!c.account.equals(out)) list.add(c);
        return list;
    }

    private int frontIndex(List<CardView> list) {
        for (int i = 0; i < list.size(); i++) if (list.get(i).account.equals(front)) return i;
        return 0;
    }

    /** Shared by the cards and the pocket face: sideways browses, upwards picks. */
    private boolean drag(View v, MotionEvent e) {
        List<CardView> list = inPocket();
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            ignore = busy || list.isEmpty() || v instanceof CardView && !list.contains(v);
            mode = NONE;
            past = false;
            downX = e.getRawX();
            downY = e.getRawY();
            slop = ViewConfiguration.get(this).getScaledTouchSlop();
            if (speed != null) speed.recycle();
            speed = VelocityTracker.obtain();
        }
        if (ignore || speed == null) return true;
        // The upward swipe belongs to the card; keep the ScrollView from stealing it.
        if (action == MotionEvent.ACTION_DOWN) v.getParent().requestDisallowInterceptTouchEvent(true);
        MotionEvent raw = MotionEvent.obtain(e);
        raw.setLocation(e.getRawX(), e.getRawY()); // the card moves with the finger, so measure speed against the screen
        speed.addMovement(raw);
        raw.recycle();

        int at = frontIndex(list);
        CardView card = list.get(at);
        float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
        if (action == MotionEvent.ACTION_MOVE) {
            if (mode == NONE && Math.hypot(dx, dy) > slop) {
                mode = Math.abs(dx) > Math.abs(dy) ? SIDE : UP;
                for (CardView c : list) c.animate().cancel();
                if (mode == UP) {
                    top = card.account;
                    stack();
                }
            }
            if (mode == SIDE) {
                boolean end = dx > 0 ? at == 0 : at == list.size() - 1;
                spread(list, at, (end ? dx * 0.25f : dx) / pitch);
            } else if (mode == UP) {
                float move = dy > 0 || card.locked() ? dy * 0.2f : dy;
                card.setTranslationX(0);
                card.setTranslationY(Math.max(slotTop, pocketY + move));
                boolean now = !card.locked() && dy < -dp(110);
                if (now && !past) card.performHapticFeedback(HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE);
                past = now;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            speed.computeCurrentVelocity(1000);
            float vx = speed.getXVelocity(), vy = speed.getYVelocity(), fling = dp(500);
            speed.recycle();
            speed = null;
            boolean up = action == MotionEvent.ACTION_UP;
            if (up && mode == UP && !card.locked() && dy < 0 && vy < fling && (past || vy < -fling)) {
                choose(card.account);
                return true;
            }
            if (up && mode == SIDE) {
                int step = Math.abs(vx) > fling ? (vx < 0 ? 1 : -1) : Math.abs(dx) > pitch * 0.3f ? (dx < 0 ? 1 : -1) : 0;
                front = list.get(Math.max(0, Math.min(list.size() - 1, at + step))).account;
            } else if (up && mode == NONE && v instanceof CardView && v != card) {
                front = ((CardView) v).account; // a card peeking in from the side comes to the front
            } else if (up && mode == NONE && v == card) {
                // A tap does not pick; the card hops to show which way to swipe.
                card.animate().translationY(pocketY - dp(20)).setStartDelay(0).setDuration(140)
                        .withEndAction(() -> arrange(true));
                return true;
            }
            arrange(true);
        }
        return true;
    }

    /** Lines up the pocket cards; the front one is centred and a little higher. */
    private void spread(List<CardView> list, int at, float shift) {
        for (int i = 0; i < list.size(); i++) {
            float rel = i - at + shift;
            list.get(i).setTranslationX(rel * pitch);
            list.get(i).setTranslationY(pocketY + Math.min(1, Math.abs(rel)) * dp(12));
        }
    }

    /** The card held last passes in front of the others. */
    private void stack() {
        for (CardView c : cards) c.setTranslationZ(c.account.equals(top) ? dp(4) : 0);
    }

    // ---- layout ----

    /** Puts every card in place: the active one in the slot, the rest side by side in the pocket. */
    private void arrange(boolean animate) {
        int w = scroll.getWidth() - scroll.getPaddingLeft() - scroll.getPaddingRight(), h = scroll.getHeight();
        if (w <= 0 || h <= 0) return;
        int cardW = Math.min(w - dp(40), dp(420)), cardH = Math.round(cardW / 1.586f), side = (w - cardW) / 2;
        List<CardView> list = inPocket();
        String out = working != null ? working : active;

        title.setPadding(side + dp(2), insetTop + dp(28), side, 0);
        title.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), 0);
        slotTop = Math.max(title.getMeasuredHeight(), insetTop + dp(60)) + dp(20);
        pocketTop = Math.max(slotTop + cardH + dp(28 + CardView.STRIP), Math.round(h * 0.70f));
        // If there is room, the cards stick out further.
        pocketY = pocketTop - Math.min(dp(124), pocketTop - slotTop - cardH - dp(28));
        pitch = cardW + dp(8);
        int total = Math.max(h, pocketTop + dp(250) + insetBottom);
        wallet.setMinimumHeight(total);

        size(slot, cardW, cardH, side);
        slot.setTranslationY(slotTop);
        pocket.setPadding(side + dp(2), dp(58), side + dp(2), insetBottom + dp(16));
        size(pocket, w, total - pocketTop, 0);
        pocket.setTranslationY(pocketTop);
        size(gear, dp(48), dp(48), w - dp(48) - dp(8));
        gear.setTranslationY(total - insetBottom - dp(48) - dp(8));
        size(help, dp(48), dp(48), dp(8));
        help.setTranslationY(gear.getTranslationY());

        float slotAlpha = out == null && !cards.isEmpty() ? 1f : 0f;
        if (animate) slot.animate().alpha(slotAlpha).setDuration(250); else slot.setAlpha(slotAlpha);

        stack();
        int at = frontIndex(list);
        for (CardView c : cards) {
            size(c, cardW, cardH, side);
            int k = list.indexOf(c);
            float x = k < 0 ? 0 : (k - at) * pitch;
            float y = k < 0 ? slotTop : pocketY + (k == at ? 0 : dp(12));
            if (animate) c.animate().translationX(x).translationY(y).setStartDelay(0).setDuration(k < 0 ? 380 : 420)
                    .setInterpolator(new PathInterpolator(0.2f, 0.9f, 0.25f, 1f)).withEndAction(null);
            else {
                c.animate().cancel();
                c.setTranslationX(x);
                c.setTranslationY(y);
            }
        }
    }

    private void size(View v, int w, int h, int left) {
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) v.getLayoutParams();
        if (p.width == w && p.height == h && p.leftMargin == left && p.gravity == (Gravity.TOP | Gravity.LEFT)) return;
        p.width = w;
        p.height = h;
        p.leftMargin = left;
        p.gravity = Gravity.TOP | Gravity.LEFT;
        v.setLayoutParams(p);
    }

    private TextView text(int sp, int font) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(getColor(R.color.thread));
        t.setTypeface(getResources().getFont(font));
        return t;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
