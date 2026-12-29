![Play Account Switcher: una carta estratta da un portafoglio in pelle](docs/banner-it.jpg)

# Play Account Switcher

**Scegli quale account Google paga gli acquisti in-app su un telefono Android con root. Senza disinstallare app, senza uscire dall’account, senza cancellare dati.**

[English](README.md) | [Türkçe](README.tr.md) | [Deutsch](README.de.md) | [Français](README.fr.md) | [Español](README.es.md) | **Italiano** | [Português](README.pt.md) | [Русский](README.ru.md)

> [!IMPORTANT]
> Serve il **root**. L’app modifica un database interno del Play Store; un aggiornamento del Play Store può impedirle di funzionare.
> Per ora provata su un solo telefono: vedi [Provato con](#provato-con). Nessun legame con Google.

| Guida | Account | Impostazioni | Colori |
|---|---|---|---|
| ![Guida animata: una mano tira una carta fuori dalla tasca, poi scorre di lato](docs/guide-it.gif) | ![Schermata principale: l’account che paga fuori dal portafoglio, gli altri nella tasca](docs/main-it.jpg) | ![Impostazioni: lingua, colore della pelle, privacy, riquadro, ripristino](docs/settings-it.jpg) | ![La stessa schermata in pelle blu navy](docs/color-it.jpg) |

*Account e foto nelle immagini sono dati di esempio, ripresi in una copia dell’app creata apposta.*

## Perché esiste

Ho due account Google sul telefono e il saldo è sul secondo. Tutte le app installate continuavano però ad addebitare sul primo. Di solito si reinstalla l’app dall’altro account, si esce dal primo o si cancellano i dati del Play Store. Non volevo fare nulla di tutto questo.

Il Play Store conserva un account per ogni app installata. Play Account Switcher cambia questo dato per tutte le app in una volta.

## Cosa fa

- Mostra ogni account Google del telefono come una carta. Scorri una carta verso l’alto e quell’account diventa quello che paga.
- Cambia tutte le app **già presenti nella raccolta Play di quell’account** e lascia stare le altre. Il contatore mostra quante sono: `64/64 app cambiate`.
- Conserva l’account originale di ogni app e può ripristinarli tutti.
- Riquadro nelle Impostazioni rapide: un tocco passa all’account successivo.
- Può nascondere gli indirizzi email e i nomi sulle carte.
- Inglese, turco, tedesco, francese, spagnolo, italiano, portoghese e russo. Segue la lingua del sistema finché non ne scegli una.
- Sei colori della pelle.

### Cosa non fa

- Non compra nulla, non cambia i prezzi, non sposta il saldo tra account e non aggira il pagamento.
- Non può usare un account che non ha mai ottenuto l’app. Apri la pagina dell’app sul Play Store con quell’account e installala una volta; comparirà così nella sua raccolta.
- Non cambia l’account che usi **dentro** un gioco o un’app, ma solo quello su cui addebita Google Play.
- Funziona solo con l’utente principale del telefono, non con i profili di lavoro o altri utenti.

## Requisiti

- Android 12 (API 31) o successivo
- Root con il comando `su`. Provato con KernelSU; Magisk dovrebbe funzionare ma non è stato provato
- Google Play Store e almeno due account Google connessi

### Provato con

| | |
|---|---|
| Telefono | POCO F7 (25053PC47G) |
| Sistema | Android 16 (API 36), HyperOS OS3.0.11.0.WOLCNXM, patch di sicurezza 2026-01-01 |
| Root | KernelSU 3.0.1 (32967) |
| Google Play Store | 48.1.28-31 (84812830) |
| Google Play Services | 26.49.34 (264934035) |
| Google Services Framework | 16-13928101 |

Se funziona o non funziona su un altro telefono o un’altra versione del Play Store, apri una issue con questi dati.

## Installazione e uso

1. Scarica l’APK da [Releases](https://github.com/furkan-karapinar/Play-Account-Switcher/releases) e installalo.
2. Apri l’app e consenti il root. In KernelSU, attiva il superutente per Play Account Switcher nell’app di gestione.
3. Scorri di lato per trovare l’account, poi scorri la sua carta verso l’alto. Al primo avvio lo mostra una breve guida animata; il punto interrogativo in basso a sinistra la riapre.
4. Se un gioco o un’app era aperto, chiudilo e riaprilo.
5. Prima di confermare un acquisto, controlla l’account indicato nella finestra di pagamento di Google Play.

**Per annullare:** Impostazioni → Ripristina gli account originali. Fallo prima di disinstallare Play Account Switcher; la disinstallazione non riporta gli account com’erano.

## Come funziona

```mermaid
flowchart TD
    A["Si scorre una carta verso l’alto"] --> B["su, poi app_process esegue Core come root"]
    B --> C["Arresto forzato del Play Store"]
    C --> D["Si salva l’account originale di ogni app"]
    D --> E["Si scrive il nuovo account in localappstate.db,<br/>in un’unica transazione"]
    E --> F["Proprietario del file ed etichetta SELinux tornano al Play Store"]
    F --> G["Il Play Store legge il nuovo dato al successivo avvio"]
```

Qui contano due database del Play Store:

- `localappstate.db` ha una riga per ogni app, con una colonna `account`.
- `library.db` indica quale account possiede quale app.

Dalle prove: il Play Store addebita sull’account in `localappstate.db` **se** quell’account possiede l’app. Altrimenti usa il primo account che la possiede. Per questo Play Account Switcher modifica solo le app possedute dall’account scelto, e il contatore segue la stessa regola.

Il Play Store tiene questi dati in memoria, quindi viene arrestato prima della modifica. I suoi dati non vengono cancellati.

Non c’è alcun servizio in background né modulo Xposed. [`Core.java`](src/tr/playhesap/Core.java) è l’unica parte eseguita come root. Si avvia, svolge un solo compito e termina.

## Autorizzazioni

| Autorizzazione | Perché |
|---|---|
| Root | Leggere e modificare i dati del Play Store, leggere l’elenco degli account |
| `QUERY_ALL_PACKAGES` | Contare solo le app ancora installate |
| `INTERNET` | Scaricare la foto del profilo a dimensione piena dal server immagini di Google, una volta per foto |

A parte questo download, l’app non fa richieste di rete. Non ha server, analisi o pubblicità.

## File letti e modificati

**Letti**

| File | Cosa viene letto |
|---|---|
| `/data/system_de/0/accounts_de.db` | Nomi degli account Google. Password e token di accesso sono in un altro file, che non viene mai aperto |
| `…/com.android.vending/databases/library.db` | Quale account possiede quale app |
| `…/com.android.vending/databases/localappstate.db` | L’account registrato per ogni app |
| `…/com.android.vending/shared_prefs/finsky.xml` | Paese Play di ogni account, per il simbolo della valuta |
| `…/com.google.android.gms/files/images/people/` | Foto del profilo piccola |
| `…/com.google.android.gms/files/managed/mdisync/` | Nome e indirizzo della foto del profilo |

**Modificati**

| File | Cosa cambia |
|---|---|
| `…/com.android.vending/databases/localappstate.db` | Solo la colonna `account` della tabella `appstate` |
| `/data/adb/playhesap/ilk-yedek.tsv` | Creato dall’app: l’account originale di ogni app. Eliminato dopo un ripristino |
| Dati propri di Play Account Switcher | Lingua, colore, dati nascosti, ultimo account scelto, foto del profilo scaricate |

`…` sta per `/data/data`.

## Compilazione

Servono Bash (Git Bash su Windows), JDK 17 o successivo e l’SDK Android con platform 36 e build-tools 36.0.0. Niente Gradle, nessuna libreria.

```bash
git clone https://github.com/furkan-karapinar/Play-Account-Switcher.git
cd Play-Account-Switcher
./build.sh
```

Si ottiene `PlayAccountSwitcher.apk`, firmato con la tua chiave di debug Android (`~/.android/debug.keystore`). Imposta `ANDROID_HOME` se l’SDK non è nella cartella predefinita. Un APK compilato da te non può aggiornare quello di Releases, perché le chiavi di firma sono diverse.

| File | Ruolo |
|---|---|
| `Core.java` | Parte root: legge e scrive i database, backup, ripristino |
| `Wallet.java` | Esegue `Core` e ne trasforma l’output in account |
| `MainActivity.java` | Schermata del portafoglio e scorrimento |
| `GuideActivity.java` | Guida animata |
| `CardView.java`, `PocketView.java`, `Skin.java` | Disegno: carte, tasca, pelle |
| `SettingsActivity.java`, `Prefs.java` | Impostazioni e lingue |
| `SwitchTile.java` | Riquadro Impostazioni rapide |

Per aggiungere una lingua, copia `res/values/strings.xml` in `res/values-xx/`, traducilo e aggiungi `xx` a `LANGUAGES` in `Prefs.java`.

## Stato

Scritta per il mio telefono, dove la uso. Issue e pull request sono benvenute; non posso promettere supporto per ogni telefono o versione del Play Store. L’uso è a tuo rischio.

## Licenza

[MIT](LICENSE), © Furkan Karapınar. Puoi usare, modificare e condividere il codice purché conservi la nota di copyright e il testo della licenza. Il font Rubik è sotto [SIL Open Font License](licenses/Rubik-OFL.txt).

Google Play e Android sono marchi di Google LLC. Questo progetto non è realizzato né approvato da Google.
