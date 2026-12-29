package tr.playhesap;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Runs as ROOT through app_process. Reads and changes the account the Play Store keeps for each app.
 * Commands: list | set ACCOUNT PACKAGE... | setall ACCOUNT | restore
 * Output is tab separated; the last line is OK or ERR.
 */
public final class Core {
    static final String PLAY = "com.android.vending";
    static final String DIR = "/data/data/" + PLAY + "/databases/";
    static final String STATE = DIR + "localappstate.db";
    static final String LIBRARY = DIR + "library.db";
    static final String ACCOUNTS = "/data/system_de/0/accounts_de.db";
    static final String BACKUP_DIR = "/data/adb/playhesap";
    static final String BACKUP = BACKUP_DIR + "/ilk-yedek.tsv";

    public static void main(String[] args) {
        int code = 0;
        try {
            if (args.length == 1 && args[0].equals("list")) list();
            else if (args.length >= 3 && args[0].equals("set")) set(args);
            else if (args.length == 2 && args[0].equals("setall")) setAll(args[1]);
            else if (args.length == 1 && args[0].equals("restore")) restore();
            else throw new IllegalArgumentException("unknown command");
            System.out.println("OK");
        } catch (Throwable t) {
            System.out.println("ERR\t" + String.valueOf(t.getMessage()).replace('\n', ' '));
            code = 1;
        }
        System.out.flush();
        System.exit(code);
    }

    static SQLiteDatabase open(String path, boolean write) {
        if (!new File(path).exists()) throw new IllegalStateException("file not found: " + path);
        int flags = SQLiteDatabase.NO_LOCALIZED_COLLATORS
                | (write ? SQLiteDatabase.OPEN_READWRITE : SQLiteDatabase.OPEN_READONLY);
        // The default error handler deletes a file it thinks is corrupt. Never do that to the Play Store.
        return SQLiteDatabase.openDatabase(path, null, flags, db -> {
            throw new IllegalStateException("cannot read database: " + path);
        });
    }

    static List<String> accounts() {
        List<String> out = new ArrayList<>();
        try (SQLiteDatabase db = open(ACCOUNTS, false);
             Cursor c = db.rawQuery("SELECT name FROM accounts WHERE type='com.google' ORDER BY _id", null)) {
            while (c.moveToNext()) out.add(c.getString(0));
        }
        return out;
    }

    static Set<String> owned() {
        Set<String> out = new LinkedHashSet<>();
        try (SQLiteDatabase db = open(LIBRARY, false);
             Cursor c = db.rawQuery("SELECT DISTINCT account, doc_id FROM ownership"
                     + " WHERE library_id='3' AND doc_type=1", null)) {
            while (c.moveToNext()) out.add(c.getString(0) + "\t" + c.getString(1));
        }
        return out;
    }

    static void list() {
        for (String a : accounts()) System.out.println("ACC\t" + a);
        try (SQLiteDatabase db = open(STATE, false);
             Cursor c = db.rawQuery("SELECT package_name, account FROM appstate", null)) {
            while (c.moveToNext())
                System.out.println("APP\t" + c.getString(0) + "\t" + (c.isNull(1) ? "" : c.getString(1)));
        }
        for (String o : owned()) System.out.println("OWN\t" + o);
        countries();
        for (String a : accounts()) photo(a);
        profiles();
        System.out.println("BAK\t" + new File(BACKUP).exists());
    }

    /** The country Play knows for each account; without it only the currency sign is missing. */
    static void countries() {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("name=\"account-play-country([^\"]+)\">([A-Z]{2})<")
                    .matcher(read("/data/data/" + PLAY + "/shared_prefs/finsky.xml"));
            while (m.find()) System.out.println("CC\t" + m.group(1) + "\t" + m.group(2));
        } catch (Exception e) {
            System.out.println("NOCC");
        }
    }

    static final String GMS = "/data/data/com.google.android.gms/files/";

    /** The small profile photo Google keeps on the phone. Without it the card is a plain colour. */
    static void photo(String account) {
        try {
            byte[] b = bytes(GMS + "images/people/" + account + "/0");
            System.out.println("PIC\t" + account + "\t"
                    + android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP));
        } catch (Exception e) {
            System.out.println("NOPIC");
        }
    }

    /** Account holder name and the address of the profile photo. */
    static void profiles() {
        File[] dirs = new File(GMS + "managed/mdisync").listFiles();
        if (dirs == null) return;
        for (File d : dirs) {
            try {
                byte[] b = bytes(d + "/profilesync/public/profile_info.pb");
                String mail = field(b, 1, 1, 3, 10, 2);
                if (mail == null) continue;
                String name = field(b, 1, 1, 3, 3, 2), url = field(b, 1, 1, 3, 4, 2);
                if (name != null) System.out.println("WHO\t" + mail + "\t" + name.replaceAll("\\s+", " "));
                if (url != null) System.out.println("URL\t" + mail + "\t" + url);
            } catch (Exception e) {
                System.out.println("NOWHO");
            }
        }
    }

    /** First string at the given field path inside a protobuf message. */
    static String field(byte[] b, int... path) throws Exception {
        int from = 0, to = b.length;
        for (int want : path) {
            int[] pos = {from};
            boolean found = false;
            while (!found && pos[0] < to) {
                long tag = varint(b, pos);
                int type = (int) (tag & 7);
                if (type == 0) varint(b, pos);
                else if (type == 1) pos[0] += 8;
                else if (type == 5) pos[0] += 4;
                else if (type == 2) {
                    int n = (int) varint(b, pos);
                    if (n < 0 || n > to - pos[0]) return null;
                    if (tag >>> 3 == want) {
                        from = pos[0];
                        to = from + n;
                        found = true;
                    } else pos[0] += n;
                } else return null;
            }
            if (!found) return null;
        }
        return new String(b, from, to - from, "UTF-8");
    }

    static long varint(byte[] b, int[] pos) {
        long v = 0;
        for (int s = 0; s < 64; s += 7) {
            byte x = b[pos[0]++];
            v |= (long) (x & 127) << s;
            if (x >= 0) break;
        }
        return v;
    }

    /** Points every app in the account's library at that account and leaves the rest alone. */
    static void setAll(String account) throws Exception {
        Set<String> owned = owned();
        List<String> args = new ArrayList<>();
        args.add("set");
        args.add(account);
        try (SQLiteDatabase db = open(STATE, false);
             Cursor c = db.rawQuery("SELECT package_name FROM appstate", null)) {
            while (c.moveToNext())
                if (owned.contains(account + "\t" + c.getString(0))) args.add(c.getString(0));
        }
        set(args.toArray(new String[0]));
    }

    static void set(String[] args) throws Exception {
        String account = args[1];
        if (!accounts().contains(account)) throw new IllegalArgumentException("account is not on this phone");
        Set<String> owned = owned();
        stopPlay();
        backup();
        int changed = 0;
        try (SQLiteDatabase db = open(STATE, true)) {
            db.beginTransaction();
            try {
                for (int i = 2; i < args.length; i++) {
                    if (!owned.contains(account + "\t" + args[i])) {
                        System.out.println("SKIP\t" + args[i]);
                        continue;
                    }
                    changed += update(db, args[i], account);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } finally {
            fixPermissions();
        }
        System.out.println("CHANGED\t" + changed);
    }

    static int update(SQLiteDatabase db, String pkg, String account) {
        android.content.ContentValues v = new android.content.ContentValues();
        if (account.isEmpty()) v.putNull("account"); else v.put("account", account);
        return db.update("appstate", v, "package_name=?", new String[]{pkg});
    }

    /** Keeps the account each app was first seen with; adds apps installed later, never overwrites. */
    static void backup() throws Exception {
        File dir = new File(BACKUP_DIR);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IllegalStateException("cannot create the backup folder");
        run("chmod", "700", BACKUP_DIR);
        Set<String> have = new LinkedHashSet<>();
        String old = new File(BACKUP).exists() ? read(BACKUP) : "";
        for (String l : old.split("\n")) if (!l.isEmpty()) have.add(l.split("\t", -1)[0]);
        StringBuilder sb = new StringBuilder(old);
        try (SQLiteDatabase db = open(STATE, false);
             Cursor c = db.rawQuery("SELECT package_name, account FROM appstate", null)) {
            while (c.moveToNext())
                if (have.add(c.getString(0)))
                    sb.append(c.getString(0)).append('\t').append(c.isNull(1) ? "" : c.getString(1)).append('\n');
        }
        File tmp = new File(BACKUP + ".tmp");
        try (FileOutputStream o = new FileOutputStream(tmp)) {
            o.write(sb.toString().getBytes("UTF-8"));
            o.getFD().sync();
        }
        if (!tmp.renameTo(new File(BACKUP))) throw new IllegalStateException("cannot write the backup");
    }

    static void restore() throws Exception {
        if (!new File(BACKUP).exists()) throw new IllegalStateException("no backup found");
        stopPlay();
        int changed = 0;
        try (SQLiteDatabase db = open(STATE, true)) {
            db.beginTransaction();
            try {
                for (String l : read(BACKUP).split("\n")) {
                    String[] p = l.split("\t", -1);
                    if (p.length == 2) changed += update(db, p[0], p[1]);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } finally {
            fixPermissions();
        }
        if (!new File(BACKUP).delete()) throw new IllegalStateException("cannot delete the backup");
        System.out.println("CHANGED\t" + changed);
    }

    static String read(String path) throws Exception {
        return new String(bytes(path), "UTF-8");
    }

    static byte[] bytes(String path) throws Exception {
        try (InputStream in = new FileInputStream(path)) {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            return b.toByteArray();
        }
    }

    /** Play also caches the account in memory; stopping it makes it read again (no data is cleared). */
    static void stopPlay() throws Exception {
        run("am", "force-stop", "--user", "0", PLAY);
    }

    /** Hands journal files that root may have created back to the Play Store's user. */
    static void fixPermissions() throws Exception {
        android.system.StructStat s = android.system.Os.stat("/data/data/" + PLAY);
        for (String suffix : new String[]{"", "-journal", "-wal", "-shm"}) {
            File f = new File(STATE + suffix);
            if (!f.exists()) continue;
            android.system.Os.chown(f.getPath(), s.st_uid, s.st_gid);
            run("restorecon", f.getPath());
        }
    }

    static void run(String... cmd) throws Exception {
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        p.getOutputStream().close();
        try (InputStream in = p.getInputStream()) { while (in.read() >= 0) { } }
        if (p.waitFor() != 0) throw new IllegalStateException("command failed: " + cmd[0]);
    }
}
