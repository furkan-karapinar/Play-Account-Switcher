![Play Account Switcher: eine Karte wird aus einer Lederbrieftasche gezogen](docs/banner-de.jpg)

# Play Account Switcher

**Wähle auf einem gerooteten Android-Handy, welches Google-Konto In-App-Käufe bezahlt. Ohne Apps zu deinstallieren, ohne dich abzumelden, ohne Daten zu löschen.**

[English](README.md) | [Türkçe](README.tr.md) | **Deutsch** | [Français](README.fr.md) | [Español](README.es.md) | [Italiano](README.it.md) | [Português](README.pt.md) | [Русский](README.ru.md)

> [!IMPORTANT]
> **Root** ist erforderlich. Die App ändert eine interne Datenbank des Play Store; ein Play-Store-Update kann sie unbrauchbar machen.
> Bisher auf einem einzigen Handy getestet: siehe [Getestet mit](#getestet-mit). Keine Verbindung zu Google.

| Anleitung | Konten | Einstellungen | Farben |
|---|---|---|---|
| ![Animierte Anleitung: Eine Hand zieht eine Karte aus der Tasche und blättert dann seitlich](docs/guide-de.gif) | ![Hauptbildschirm: das zahlende Konto außerhalb der Brieftasche, die anderen in der Tasche](docs/main-de.jpg) | ![Einstellungen: Sprache, Lederfarbe, Datenschutz, Kachel, Wiederherstellung](docs/settings-de.jpg) | ![Derselbe Bildschirm mit weinrotem Leder](docs/color-de.jpg) |

*Konten und Fotos in den Bildern sind Beispieldaten. Sie stammen aus einer eigens dafür erstellten Kopie der App.*

## Warum es die App gibt

Ich habe zwei Google-Konten auf dem Handy, und das Guthaben liegt auf dem zweiten. Alle installierten Apps buchten aber weiter vom ersten ab. Üblicherweise installiert man die App dann mit dem anderen Konto neu, meldet das erste Konto ab oder löscht die Daten des Play Store. Nichts davon wollte ich tun.

Der Play Store merkt sich für jede installierte App ein Konto. Play Account Switcher ändert diesen Eintrag für alle Apps auf einmal.

## Was die App macht

- Zeigt jedes Google-Konto auf dem Handy als Karte. Wische eine Karte nach oben, und dieses Konto bezahlt.
- Stellt alle Apps um, **die schon in der Play-Bibliothek dieses Kontos sind**, und lässt die übrigen in Ruhe. Der Zähler zeigt, wie viele es sind: `64/64 Apps umgestellt`.
- Merkt sich das ursprüngliche Konto jeder App und kann alle wiederherstellen.
- Kachel in den Schnelleinstellungen: Ein Tippen wechselt zum nächsten Konto.
- Kann E-Mail-Adressen und Namen auf den Karten verbergen.
- Englisch, Türkisch, Deutsch, Französisch, Spanisch, Italienisch, Portugiesisch und Russisch. Bis du eine Sprache wählst, gilt die Systemsprache.
- Sechs Lederfarben.

### Was die App nicht macht

- Sie kauft nichts, ändert keine Preise, verschiebt kein Guthaben zwischen Konten und umgeht keine Bezahlung.
- Sie kann kein Konto verwenden, das die App nie bezogen hat. Öffne mit diesem Konto die Play-Store-Seite der App und installiere sie einmal; danach steht sie in der Bibliothek des Kontos.
- Sie ändert nicht das Konto, mit dem du **in** einem Spiel oder einer App angemeldet bist, sondern nur das, von dem Google Play abbucht.
- Sie gilt nur für den Hauptnutzer des Handys, nicht für Arbeitsprofile oder weitere Nutzer.

## Voraussetzungen

- Android 12 (API 31) oder neuer
- Root mit dem Befehl `su`. Getestet mit KernelSU; Magisk sollte funktionieren, wurde aber nicht ausprobiert
- Google Play Store und mindestens zwei angemeldete Google-Konten

### Getestet mit

| | |
|---|---|
| Handy | POCO F7 (25053PC47G) |
| System | Android 16 (API 36), HyperOS OS3.0.11.0.WOLCNXM, Sicherheitspatch 2026-01-01 |
| Root | KernelSU 3.0.1 (32967) |
| Google Play Store | 48.1.28-31 (84812830) |
| Google Play-Dienste | 26.49.34 (264934035) |
| Google Services Framework | 16-13928101 |

Funktioniert es auf einem anderen Handy oder mit einer anderen Play-Store-Version, oder eben nicht? Dann eröffne bitte ein Issue mit diesen Angaben.

## Installieren und benutzen

1. Lade die APK unter [Releases](https://github.com/furkan-karapinar/Play-Account-Switcher/releases) herunter und installiere sie.
2. Öffne die App und erlaube Root. Bei KernelSU schaltest du den Superuser-Zugriff für Play Account Switcher in der Manager-App ein.
3. Wische seitlich, bis du das Konto findest, und wische seine Karte dann nach oben. Beim ersten Start zeigt das eine kurze animierte Anleitung; das Fragezeichen unten links öffnet sie erneut.
4. War ein Spiel oder eine App offen, schließe sie und öffne sie neu.
5. Prüfe vor jedem Kauf, welches Konto im Bezahlfenster von Google Play steht.

**Rückgängig machen:** Einstellungen → Ursprüngliche Konten wiederherstellen. Mach das, bevor du Play Account Switcher deinstallierst; das Deinstallieren allein stellt die Konten nicht zurück.

## So funktioniert es

```mermaid
flowchart TD
    A["Karte nach oben wischen"] --> B["su, dann führt app_process Core als Root aus"]
    B --> C["Play Store wird beendet"]
    C --> D["Ursprüngliches Konto jeder App wird gesichert"]
    D --> E["Neues Konto wird in localappstate.db geschrieben,<br/>in einer Transaktion"]
    E --> F["Dateibesitzer und SELinux-Label gehen an den Play Store zurück"]
    F --> G["Der Play Store liest den neuen Eintrag beim nächsten Start"]
```

Zwei Datenbanken des Play Store sind hier wichtig:

- `localappstate.db` hat eine Zeile pro App, mit einer Spalte `account`.
- `library.db` hält fest, welchem Konto welche App gehört.

Aus Tests: Der Play Store bucht von dem Konto in `localappstate.db` ab, **wenn** diesem Konto die App gehört. Sonst nimmt er das erste Konto, dem sie gehört. Deshalb ändert Play Account Switcher nur Apps, die dem gewählten Konto gehören, und der Zähler folgt derselben Regel.

Der Play Store hält diese Einträge im Arbeitsspeicher, deshalb wird er vor der Änderung beendet. Seine Daten werden nicht gelöscht.

Es gibt keinen Hintergrunddienst und kein Xposed-Modul. Nur [`Core.java`](src/tr/playhesap/Core.java) läuft als Root. Es startet, erledigt eine Aufgabe und beendet sich.

## Berechtigungen

| Berechtigung | Wozu |
|---|---|
| Root | Einträge des Play Store lesen und ändern, Kontenliste lesen |
| `QUERY_ALL_PACKAGES` | Nur Apps zählen, die noch installiert sind |
| `INTERNET` | Profilfoto in voller Größe von Googles Bildserver laden, einmal pro Foto |

Außer diesem Foto-Download stellt die App keine Netzwerkanfragen. Es gibt keinen Server, keine Analyse und keine Werbung.

## Dateien, die gelesen und geändert werden

**Gelesen**

| Datei | Was daraus gelesen wird |
|---|---|
| `/data/system_de/0/accounts_de.db` | Namen der Google-Konten. Passwörter und Anmelde-Tokens liegen in einer anderen Datei, die nie geöffnet wird |
| `…/com.android.vending/databases/library.db` | Welchem Konto welche App gehört |
| `…/com.android.vending/databases/localappstate.db` | Das für jede App eingetragene Konto |
| `…/com.android.vending/shared_prefs/finsky.xml` | Play-Land jedes Kontos, für das Währungszeichen |
| `…/com.google.android.gms/files/images/people/` | Kleines Profilfoto |
| `…/com.google.android.gms/files/managed/mdisync/` | Name und Adresse des Profilfotos |

**Geändert**

| Datei | Was sich ändert |
|---|---|
| `…/com.android.vending/databases/localappstate.db` | Nur die Spalte `account` der Tabelle `appstate` |
| `/data/adb/playhesap/ilk-yedek.tsv` | Von der App angelegt: das ursprüngliche Konto jeder App. Wird nach dem Wiederherstellen gelöscht |
| Eigene Daten von Play Account Switcher | Sprache, Farbe, Verbergen, zuletzt gewähltes Konto, geladene Profilfotos |

`…` steht für `/data/data`.

## Selbst bauen

Du brauchst Bash (unter Windows Git Bash), JDK 17 oder neuer und das Android SDK mit Platform 36 und Build-Tools 36.0.0. Kein Gradle, keine Bibliotheken.

```bash
git clone https://github.com/furkan-karapinar/Play-Account-Switcher.git
cd Play-Account-Switcher
./build.sh
```

Das erzeugt `PlayAccountSwitcher.apk`, signiert mit deinem Android-Debug-Schlüssel (`~/.android/debug.keystore`). Setze `ANDROID_HOME`, falls das SDK nicht im Standardordner liegt. Eine selbst gebaute APK kann eine aus den Releases nicht aktualisieren, weil die Signaturschlüssel verschieden sind.

| Datei | Aufgabe |
|---|---|
| `Core.java` | Root-Teil: Datenbanken lesen und schreiben, Sicherung, Wiederherstellung |
| `Wallet.java` | Startet `Core` und macht aus der Ausgabe Konten |
| `MainActivity.java` | Brieftaschen-Bildschirm und Wischen |
| `GuideActivity.java` | Animierte Anleitung |
| `CardView.java`, `PocketView.java`, `Skin.java` | Zeichnen: Karten, Tasche, Leder |
| `SettingsActivity.java`, `Prefs.java` | Einstellungen und Sprachen |
| `SwitchTile.java` | Kachel für die Schnelleinstellungen |

Für eine neue Sprache kopierst du `res/values/strings.xml` nach `res/values-xx/`, übersetzt die Datei und trägst `xx` in `LANGUAGES` in `Prefs.java` ein.

## Stand

Für mein eigenes Handy geschrieben und dort im Einsatz. Issues und Pull Requests sind willkommen; Unterstützung für jedes Handy und jede Play-Store-Version kann ich nicht versprechen. Benutzung auf eigene Gefahr.

## Lizenz

[MIT](LICENSE), © Furkan Karapınar. Du darfst den Code nutzen, ändern und weitergeben, solange der Urheberrechtsvermerk und der Lizenztext erhalten bleiben. Die Schrift Rubik steht unter der [SIL Open Font License](licenses/Rubik-OFL.txt).

Google Play und Android sind Marken von Google LLC. Dieses Projekt stammt nicht von Google und wird von Google nicht unterstützt.
