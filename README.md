![Play Account Switcher: a card being pulled out of a leather wallet](docs/banner-en.jpg)

# Play Account Switcher

**Choose which Google account pays for in-app purchases on a rooted Android phone. No app is uninstalled, no account is signed out, no data is cleared.**

**English** | [Türkçe](README.tr.md) | [Deutsch](README.de.md) | [Français](README.fr.md) | [Español](README.es.md) | [Italiano](README.it.md) | [Português](README.pt.md) | [Русский](README.ru.md)

> [!IMPORTANT]
> Requires **root**. It edits a private Play Store database, so a Play Store update can break it.
> Tested on one phone so far: see [Tested on](#tested-on). Not affiliated with Google.

| Guide | Accounts | Settings | Colours |
|---|---|---|---|
| ![Animated guide: a hand drags a card up out of the pocket, then browses sideways](docs/guide-en.gif) | ![Main screen: the paying account outside the wallet, the others in the pocket](docs/main-en.jpg) | ![Settings: language, leather colour, privacy, tile, restore](docs/settings-en.jpg) | ![The same screen in burgundy leather](docs/color-en.jpg) |

*Accounts and photos in the screenshots are sample data, taken in a copy of the app made for this.*

## Why it exists

I have two Google accounts on my phone, and the balance is in the second one. Every app I had installed
kept charging the first. The usual answers are to install the app again from the other account, sign the
first account out, or clear the Play Store's data. I wanted to do none of these.

The Play Store keeps one account per installed app. Play Account Switcher changes that record for all of your apps at once.

## What it does

- Shows every Google account on the phone as a card. Swipe a card up and it becomes the paying account.
- Switches every app **that is already in that account's Play library** and leaves the rest alone. The
  counter shows how many: `64/64 apps switched`.
- Keeps the original account of each app and can put them all back.
- Quick Settings tile: one tap moves to the next account.
- Can mask email addresses and names on the cards.
- English, Turkish, German, French, Spanish, Italian, Portuguese and Russian. It follows the system
  language until you pick one.
- Six leather colours.

### What it does not do

- It does not buy anything, change prices, move balance between accounts or bypass payment.
- It cannot use an account that never got the app. Open the app's Play Store page with that account and
  install it once; it then appears in that account's library.
- It does not change the account you use **inside** a game or app, only the one Google Play charges.
- It only handles the main user of the phone, not work profiles or second users.

## Requirements

- Android 12 (API 31) or later
- Root with an `su` command. Tested with KernelSU; Magisk should work but has not been tried
- Google Play Store, and at least two Google accounts signed in

### Tested on

| | |
|---|---|
| Phone | POCO F7 (25053PC47G) |
| System | Android 16 (API 36), HyperOS OS3.0.11.0.WOLCNXM, security patch 2026-01-01 |
| Root | KernelSU 3.0.1 (32967) |
| Google Play Store | 48.1.28-31 (84812830) |
| Google Play services | 26.49.34 (264934035) |
| Google Services Framework | 16-13928101 |

If it works or fails on another phone or Play Store version, please open an issue with these values.

## Install and use

1. Download the APK from [Releases](https://github.com/furkan-karapinar/Play-Account-Switcher/releases) and install it.
2. Open it and allow root. In KernelSU, turn on superuser for Play Account Switcher in the manager app.
3. Swipe sideways to find the account, then swipe its card up. A short animated guide shows this on the
   first start; the question mark at the bottom left opens it again.
4. If a game or app was open, close it and open it again.
5. Before you confirm a purchase, check the account shown on Google Play's own payment sheet.

**To undo:** Settings → Restore original accounts. Do this before you uninstall Play Account Switcher; uninstalling
it does not change the accounts back.

## How it works

```mermaid
flowchart TD
    A[Swipe a card up] --> B["su, then app_process runs Core as root"]
    B --> C[Force-stop the Play Store]
    C --> D[Save each app's original account]
    D --> E["Write the new account to localappstate.db<br/>in one transaction"]
    E --> F[Give file ownership and SELinux label back to the Play Store]
    F --> G[The Play Store reads the new record on its next start]
```

The Play Store has two databases that matter here:

- `localappstate.db` has a row for each app, with an `account` column.
- `library.db` lists which account owns which app.

From testing: the Play Store charges the account in `localappstate.db` **if** that account owns the app. If
not, it falls back to the first account that does. This is why Play Account Switcher only touches apps the chosen
account owns, and why the counter follows the same rule.

The Play Store caches these records in memory, so it is force-stopped before the change. Its data is not cleared.

There is no background service and no Xposed module. [`Core.java`](src/tr/playhesap/Core.java) is the only
part that runs as root. It starts, does one job and exits.

## Permissions

| Permission | Why |
|---|---|
| Root | Read and change the Play Store's records, read the account list |
| `QUERY_ALL_PACKAGES` | Count only the apps that are still installed |
| `INTERNET` | Download the full-size profile photo from Google's image server, once per photo |

Apart from that photo download, the app makes no network requests. It has no server, analytics or ads.

## Files it reads and changes

**Reads**

| File | What it takes |
|---|---|
| `/data/system_de/0/accounts_de.db` | Names of the Google accounts. Passwords and sign-in tokens are in another file, which is never opened |
| `…/com.android.vending/databases/library.db` | Which account owns which app |
| `…/com.android.vending/databases/localappstate.db` | The account recorded for each app |
| `…/com.android.vending/shared_prefs/finsky.xml` | Play country of each account, for the currency sign |
| `…/com.google.android.gms/files/images/people/` | Small profile photo |
| `…/com.google.android.gms/files/managed/mdisync/` | Name and profile photo address |

**Changes**

| File | What changes |
|---|---|
| `…/com.android.vending/databases/localappstate.db` | Only the `account` column of the `appstate` table |
| `/data/adb/playhesap/ilk-yedek.tsv` | Created by the app: the original account of each app. Deleted after a restore |
| Play Account Switcher's own data | Language, colour, masking, last chosen account, downloaded profile photos |

`…` stands for `/data/data`.

## Build

You need Bash (Git Bash on Windows), JDK 17 or later, and the Android SDK with platform 36 and build-tools
36.0.0. There is no Gradle and there are no libraries.

```bash
git clone https://github.com/furkan-karapinar/Play-Account-Switcher.git
cd Play-Account-Switcher
./build.sh
```

This writes `PlayAccountSwitcher.apk`, signed with your Android debug key (`~/.android/debug.keystore`). Set
`ANDROID_HOME` if the SDK is not in its default folder. An APK you build cannot update one from Releases,
because the signing keys differ.

| File | Role |
|---|---|
| `Core.java` | Root side: reads and writes the databases, backup, restore |
| `Wallet.java` | Runs `Core` and turns its output into accounts |
| `MainActivity.java` | Wallet screen and swiping |
| `GuideActivity.java` | Animated guide |
| `CardView.java`, `PocketView.java`, `Skin.java` | Drawing: cards, pocket, leather |
| `SettingsActivity.java`, `Prefs.java` | Settings and languages |
| `SwitchTile.java` | Quick Settings tile |

To add a language, copy `res/values/strings.xml` to `res/values-xx/`, translate it, and add `xx` to
`LANGUAGES` in `Prefs.java`.

## Status

Written for my own phone and used there. Issues and pull requests are welcome; I cannot promise support for
every phone or Play Store version. Use it at your own risk.

## Licence

[MIT](LICENSE), © Furkan Karapınar. You may use, change and share the code as long as you keep the copyright
notice and the licence text. The Rubik font is under the [SIL Open Font License](licenses/Rubik-OFL.txt).

Google Play and Android are trademarks of Google LLC. This project is not made or endorsed by Google.
