package tr.playhesap;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.StatusBarManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Icon;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.Locale;

/** Language, leather colour, privacy, the Quick Settings tile and the way back to the original accounts. */
public class SettingsActivity extends Activity {
    static final String PROFILE = "https://github.com/furkan-karapinar", SOURCE = PROFILE + "/Play-Account-Switcher";
    private ScrollView scroll;
    private LinearLayout page;
    private TextView skinName, restoreNote;
    private boolean restoring;

    @Override
    protected void attachBaseContext(Context base) { super.attachBaseContext(Prefs.localized(base)); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle(R.string.settings);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.back);
        back.setScaleType(ImageView.ScaleType.CENTER);
        back.setContentDescription(getString(R.string.back));
        back.setBackground(ripple());
        back.setOnClickListener(v -> finish());
        bar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = text(R.string.settings, 26, R.font.rubik_medium);
        title.setAccessibilityHeading(true);
        title.setPadding(dp(6), 0, 0, 0);
        bar.addView(title);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(dp(8), 0, dp(20), dp(12));
        page.addView(bar, bp);

        String lang = Prefs.language(this);
        row(getString(R.string.language), lang.isEmpty() ? getString(R.string.system_language) : own(lang), null)
                .setOnClickListener(v -> chooseLanguage());

        View skins = row(getString(R.string.leather), getString(Skin.NAMES[Skin.index(this)]), null);
        skinName = skins.findViewById(android.R.id.text2);
        skins.setClickable(false);
        skins.setBackground(null);
        skins.setPadding(skins.getPaddingLeft(), skins.getPaddingTop(), skins.getPaddingRight(), dp(6));
        swatches();

        Switch hide = new Switch(this);
        hide.setChecked(Prefs.hide(this));
        hide.setClickable(false);
        hide.setFocusable(false);
        hide.setThumbTintList(ColorStateList.valueOf(getColor(R.color.thread)));
        hide.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{0xFF6FD98A, getColor(R.color.stitch)}));
        View hideRow = row(getString(R.string.hide), getString(R.string.hide_sub), hide);
        hideRow.setOnClickListener(v -> {
            hide.toggle();
            Prefs.of(this).edit().putBoolean(Prefs.HIDE, hide.isChecked()).apply();
        });
        hideRow.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(v, i);
                i.setClassName(Switch.class.getName());
                i.setCheckable(true);
                i.setChecked(hide.isChecked());
            }
        });

        row(getString(R.string.tile_add), getString(R.string.tile_add_sub), null).setOnClickListener(v -> addTile());

        View restore = row(getString(R.string.restore), "", null);
        restoreNote = restore.findViewById(android.R.id.text2);
        restoreNote.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        restoreNote.setText(Prefs.of(this).getBoolean(Prefs.BACKUP, false)
                ? R.string.restore_sub : R.string.restore_none);
        restore.setOnClickListener(v -> askRestore());

        row(getString(R.string.source), getString(R.string.about, version()), null).setOnClickListener(v -> open(SOURCE));
        row(getString(R.string.developer), "Furkan Karapınar\n" + PROFILE.substring(8), null)
                .setOnClickListener(v -> open(PROFILE));

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(page);
        scroll.setOnApplyWindowInsetsListener((v, i) -> {
            Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            page.setPadding(s.left, s.top + dp(16), s.right, s.bottom + dp(24));
            return WindowInsets.CONSUMED;
        });
        dress();
        setContentView(scroll);
    }

    private void dress() {
        getWindow().setBackgroundDrawable(new ColorDrawable(Skin.color(this)));
        page.setBackground(Skin.background(this));
    }

    // ---- rows ----

    /** Title and note on the left, an optional control on the right, a line of stitching above. */
    private LinearLayout row(String title, String note, View end) {
        page.addView(new Stitch(this), new LinearLayout.LayoutParams(-1, dp(3)));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(72));
        row.setPadding(dp(22), dp(14), dp(22), dp(14));
        row.setBackground(ripple());
        row.setClickable(true);
        row.setFocusable(true);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView a = text(0, 17, R.font.rubik_medium);
        a.setText(title);
        words.addView(a);
        TextView b = text(0, 14, R.font.rubik_regular);
        b.setText(note);
        b.setId(android.R.id.text2);
        b.setTextColor(0xFFDCD5CB);
        b.setPadding(0, dp(3), 0, 0);
        b.setLineSpacing(0, 1.15f);
        words.addView(b);
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        if (end != null) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.leftMargin = dp(16);
            row.addView(end, p);
        }
        page.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private static final class Stitch extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Stitch(Context c) {
            super(c);
            float dp = getResources().getDisplayMetrics().density;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(1.5f * dp);
            p.setColor(c.getColor(R.color.stitch));
            p.setAlpha(150);
            p.setPathEffect(new DashPathEffect(new float[]{9 * dp, 7 * dp}, 0));
        }

        @Override
        protected void onDraw(Canvas c) {
            float y = getHeight() / 2f, x = 22 * getResources().getDisplayMetrics().density;
            c.drawLine(x, y, getWidth() - x, y, p);
        }
    }

    // ---- language ----

    /** A language is always listed under its own name. */
    private static String own(String tag) {
        Locale l = Locale.forLanguageTag(tag);
        String s = l.getDisplayLanguage(l);
        return s.substring(0, 1).toUpperCase(l) + s.substring(1);
    }

    private void chooseLanguage() {
        String[] names = new String[Prefs.LANGUAGES.length];
        int at = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = i == 0 ? getString(R.string.system_language) : own(Prefs.LANGUAGES[i]);
            if (Prefs.LANGUAGES[i].equals(Prefs.language(this))) at = i;
        }
        new AlertDialog.Builder(this).setTitle(R.string.language).setSingleChoiceItems(names, at, (d, i) -> {
            d.dismiss();
            Prefs.of(this).edit().putString(Prefs.LANGUAGE, Prefs.LANGUAGES[i]).apply();
            recreate();
        }).setNegativeButton(R.string.cancel, null).show();
    }

    // ---- leather ----

    private void swatches() {
        LinearLayout line = new LinearLayout(this);
        line.setPadding(dp(16), 0, dp(16), dp(14));
        for (int i = 0; i < Skin.COLORS.length; i++) {
            int skin = i;
            View s = new Swatch(this, skin);
            s.setOnClickListener(v -> {
                Prefs.of(this).edit().putInt(Prefs.SKIN, skin).apply();
                skinName.setText(Skin.NAMES[skin]);
                dress();
                for (int k = 0; k < line.getChildCount(); k++) line.getChildAt(k).setSelected(k == skin);
            });
            s.setSelected(skin == Skin.index(this));
            line.addView(s, new LinearLayout.LayoutParams(0, dp(56), 1));
        }
        page.addView(line, new LinearLayout.LayoutParams(-1, -2));
    }

    private static final class Swatch extends View {
        private final Paint fill, ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp = getResources().getDisplayMetrics().density;

        Swatch(Context c, int skin) {
            super(c);
            fill = Skin.paint(c, skin, 1.35f);
            ring.setStyle(Paint.Style.STROKE);
            setContentDescription(c.getString(Skin.NAMES[skin]));
            setFocusable(true);
        }

        @Override
        protected void dispatchSetSelected(boolean on) { invalidate(); }

        @Override
        protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f, r = 18 * dp;
            c.drawCircle(x, y, r, fill);
            ring.setStrokeWidth(dp);
            ring.setColor(0x66FFFFFF);
            c.drawCircle(x, y, r, ring);
            if (isSelected() || isFocused() && !isInTouchMode()) {
                ring.setStrokeWidth(2.5f * dp);
                ring.setColor(getContext().getColor(R.color.thread));
                c.drawCircle(x, y, r + 5 * dp, ring);
            }
        }

        @Override
        protected void onFocusChanged(boolean f, int d, android.graphics.Rect r) {
            super.onFocusChanged(f, d, r);
            invalidate();
        }
    }

    // ---- tile ----

    private void addTile() {
        if (Build.VERSION.SDK_INT < 33) {
            say(getString(R.string.tile_manual));
            return;
        }
        getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this, SwitchTile.class),
                getString(R.string.account_kind), Icon.createWithResource(this, R.drawable.mark), getMainExecutor(),
                result -> {
                    // Codes from 1000 up are errors: this phone's panel does not take requests.
                    if (result >= 1000 && !isDestroyed()) say(getString(R.string.tile_manual));
                });
    }

    // ---- restore ----

    private void askRestore() {
        if (restoring || !Prefs.of(this).getBoolean(Prefs.BACKUP, false)) return;
        new AlertDialog.Builder(this).setTitle(R.string.restore_ask).setMessage(R.string.restore_ask_text)
                .setPositiveButton(R.string.restore, (d, i) -> restore())
                .setNegativeButton(R.string.cancel, null).show();
    }

    private void restore() {
        restoring = true;
        restoreNote.setText(R.string.switching);
        Wallet.QUEUE.execute(() -> {
            Wallet.Result r = Wallet.core(this, "restore");
            if (r.ok) Prefs.of(this).edit().remove(Prefs.ACTIVE).putBoolean(Prefs.BACKUP, false).apply();
            runOnUiThread(() -> {
                restoring = false;
                if (isDestroyed()) return;
                restoreNote.setText(r.ok ? getString(R.string.restore_done)
                        : getString(R.string.restore_failed) + ". " + r.error);
            });
        });
    }

    // ---- small things ----

    private void open(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            say(url);
        }
    }

    private void say(String s) {
        new AlertDialog.Builder(this).setMessage(s).setPositiveButton(android.R.string.ok, null).show();
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private RippleDrawable ripple() {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, new ColorDrawable(0xFFFFFFFF));
    }

    private TextView text(int res, int sp, int font) {
        TextView t = new TextView(this);
        if (res != 0) t.setText(res);
        t.setTextSize(sp);
        t.setTextColor(getColor(R.color.thread));
        t.setTypeface(getResources().getFont(font));
        return t;
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
