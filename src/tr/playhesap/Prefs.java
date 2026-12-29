package tr.playhesap;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import java.util.Locale;

/** The app's own settings. Accounts and photos are never written here, except the name of the active account. */
final class Prefs {
    /** Folder names under res/values-*, in the order the language list shows them. "" follows the system. */
    static final String[] LANGUAGES = {"", "en", "tr", "de", "fr", "es", "it", "pt", "ru"};
    static final String LANGUAGE = "language", SKIN = "skin", HIDE = "hide", ACTIVE = "active", BACKUP = "backup",
            GUIDE = "guide";

    static SharedPreferences of(Context c) {
        return c.getSharedPreferences("app", Context.MODE_PRIVATE);
    }

    static String language(Context c) { return of(c).getString(LANGUAGE, ""); }

    static boolean hide(Context c) { return of(c).getBoolean(HIDE, false); }

    /** Base context in the chosen language; with "" Android picks the language and falls back to English. */
    static Context localized(Context base) {
        String lang = language(base);
        if (lang.isEmpty()) return base;
        Configuration conf = new Configuration();
        conf.setLocale(Locale.forLanguageTag(lang));
        return base.createConfigurationContext(conf);
    }

    static Locale locale(Context c) {
        return c.getResources().getConfiguration().getLocales().get(0);
    }

    /** "furkan.karapinar@gmail.com" is shown as "furkan.karapinar"; other domains stay, so equal names can be told apart. */
    static String label(Context c, String mail) {
        String id = mail.endsWith("@gmail.com") ? mail.substring(0, mail.length() - 10) : mail;
        return hide(c) ? id.substring(0, Math.min(3, id.length())) + "•••" : id;
    }

    static String holder(Context c, String name) {
        if (!hide(c) || name.isEmpty()) return name;
        StringBuilder s = new StringBuilder();
        for (String word : name.split(" "))
            s.append(s.length() > 0 ? " " : "").append(word, 0, word.offsetByCodePoints(0, 1)).append("•••");
        return s.toString();
    }

    private Prefs() { }
}
