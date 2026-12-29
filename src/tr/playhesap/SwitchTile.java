package tr.playhesap;

import android.content.Context;
import android.graphics.drawable.Icon;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import java.util.ArrayList;
import java.util.List;

/** Quick Settings tile: one tap moves on to the next account that can pay. */
public class SwitchTile extends TileService {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean busy;

    @Override
    protected void attachBaseContext(Context base) { super.attachBaseContext(Prefs.localized(base)); }

    @Override
    public void onStartListening() { if (!busy) idle(); }

    @Override
    public void onClick() {
        if (busy) return;
        // Changes who pays, so a locked phone has to be unlocked first.
        if (isLocked()) unlockAndRun(this::next); else next();
    }

    private void next() {
        if (busy) return;
        busy = true;
        show(getString(R.string.tile_switching), Tile.STATE_UNAVAILABLE);
        Wallet.QUEUE.execute(() -> {
            String message = change();
            MAIN.post(() -> {
                busy = false;
                if (message == null) idle(); else show(message, Tile.STATE_INACTIVE);
            });
        });
    }

    /** Returns null when the account changed, otherwise what to say on the tile. */
    private String change() {
        Wallet.Result r = Wallet.core(this, "list");
        if (!r.ok) return getString(r.root ? R.string.unreadable : R.string.root_no);
        List<Wallet.Account> all = Wallet.parse(this, r.lines);
        String active = Wallet.active(this, all);
        List<String> names = new ArrayList<>();
        for (Wallet.Account a : all) if (a.usable > 0) names.add(a.name);
        int at = names.indexOf(active);
        if (names.isEmpty() || names.size() == 1 && at == 0) return getString(R.string.tile_single);
        String name = names.get((at + 1) % names.size());
        if (!Wallet.core(this, "setall", name).ok) return getString(R.string.not_switched);
        Prefs.of(this).edit().putString(Prefs.ACTIVE, name).putBoolean(Prefs.BACKUP, true).apply();
        return null;
    }

    private void idle() {
        String active = Prefs.of(this).getString(Prefs.ACTIVE, null);
        show(active == null ? getString(R.string.account_kind) : Prefs.label(this, active),
                active == null ? Tile.STATE_INACTIVE : Tile.STATE_ACTIVE);
    }

    private void show(String text, int state) {
        Tile t = getQsTile();
        if (t == null) return; // the panel closed in the meantime
        t.setIcon(Icon.createWithResource(this, R.drawable.mark));
        t.setLabel(getString(R.string.account_kind));
        t.setSubtitle(text);
        t.setState(state);
        t.updateTile();
    }
}
