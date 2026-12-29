package tr.playhesap;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Runs {@link Core} as root and turns its output into accounts. The screens and the tile all go through here. */
final class Wallet {
    /** One queue for the whole app: the tile and the screen can never write at the same time. */
    static final ExecutorService QUEUE = Executors.newSingleThreadExecutor();

    static final class Account {
        String name, country = "", holder = "", url = "";
        Bitmap photo;
        /** Installed apps that charge this account now / that could. */
        int using, usable;
    }

    static final class Result {
        boolean ok, root;
        String error = "";
        final List<String> lines = new ArrayList<>();
    }

    private static String quote(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    static Result core(Context c, String... args) {
        Result r = new Result();
        // The app's su cannot see other apps' /data/data folders, so step into init's mount namespace.
        StringBuilder cmd = new StringBuilder("[ \"$(id -u)\" = 0 ] && echo ROOT\nexec nsenter -t 1 -m env CLASSPATH="
                + quote(c.getPackageCodePath()) + " app_process /system/bin " + Core.class.getName());
        for (String a : args) cmd.append(' ').append(quote(a));
        try {
            Process p = new ProcessBuilder("su").redirectErrorStream(true).start();
            try (OutputStream o = p.getOutputStream()) {
                o.write((cmd + "\n").getBytes("UTF-8"));
            }
            String err = null;
            try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"))) {
                for (String l; (l = in.readLine()) != null; ) {
                    if (l.equals("ROOT")) r.root = true;
                    else if (l.equals("OK")) r.ok = true;
                    else if (l.startsWith("ERR\t")) err = l.substring(4);
                    else r.lines.add(l);
                }
            }
            p.waitFor();
            if (!r.ok) r.error = err != null ? c.getString(R.string.error, err)
                    : c.getString(r.root ? R.string.play_unreadable : R.string.no_root);
        } catch (Exception e) {
            r.ok = false;
            r.error = c.getString(R.string.no_root);
        }
        if (!r.ok) r.lines.clear();
        return r;
    }

    static List<Account> parse(Context context, List<String> lines) {
        List<Account> out = new ArrayList<>();
        Map<String, String> stored = new HashMap<>(), countries = new HashMap<>();
        Set<String> owned = new HashSet<>();
        Map<String, String> pics = new HashMap<>(), names = new HashMap<>(), urls = new HashMap<>();
        for (String line : lines) {
            String[] p = line.split("\t", -1);
            if (p[0].equals("ACC")) {
                Account a = new Account();
                a.name = p[1];
                out.add(a);
            } else if (p[0].equals("APP") && installed(context, p[1])) stored.put(p[1], p[2]);
            else if (p[0].equals("OWN")) owned.add(p[1] + "\t" + p[2]);
            else if (p[0].equals("CC")) countries.put(p[1], p[2]);
            else if (p[0].equals("PIC")) pics.put(p[1], p[2]);
            else if (p[0].equals("WHO")) names.put(p[1], p[2]);
            else if (p[0].equals("URL")) urls.put(p[1], p[2]);
            else if (p[0].equals("BAK"))
                Prefs.of(context).edit().putBoolean(Prefs.BACKUP, p[1].equals("true")).apply();
        }
        Locale locale = Prefs.locale(context);
        for (Account a : out) {
            a.country = countries.getOrDefault(a.name, "");
            a.url = urls.getOrDefault(a.name, "");
            StringBuilder nice = new StringBuilder();
            for (String word : names.getOrDefault(a.name, "").trim().split(" "))
                if (!word.isEmpty()) nice.append(nice.length() > 0 ? " " : "")
                        .append(word.substring(0, 1).toUpperCase(locale)).append(word.substring(1));
            a.holder = nice.toString();
            if (pics.containsKey(a.name)) {
                byte[] b = android.util.Base64.decode(pics.get(a.name), android.util.Base64.DEFAULT);
                a.photo = BitmapFactory.decodeByteArray(b, 0, b.length);
            }
        }
        for (Map.Entry<String, String> app : stored.entrySet()) {
            // Play's own rule: the stored account if it owns the app, otherwise the first account that does.
            Account used = null;
            for (Account a : out) {
                if (!owned.contains(a.name + "\t" + app.getKey())) continue;
                a.usable++;
                if (used == null || a.name.equals(app.getValue())) used = a;
            }
            if (used != null) used.using++;
        }
        return out;
    }

    /** The account every usable app points at; if more than one qualifies, the one picked last. Null if mixed. */
    static String active(Context c, List<Account> accounts) {
        String last = Prefs.of(c).getString(Prefs.ACTIVE, null), active = null;
        for (Account a : accounts)
            if (a.usable > 0 && a.using == a.usable && (active == null || a.name.equals(last))) active = a.name;
        return active;
    }

    private static boolean installed(Context c, String pkg) {
        try {
            c.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private Wallet() { }
}
