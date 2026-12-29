![Play Account Switcher: une carte sortie d’un portefeuille en cuir](docs/banner-fr.jpg)

# Play Account Switcher

**Choisissez quel compte Google paie les achats intégrés sur un téléphone Android rooté. Sans désinstaller d’appli, sans se déconnecter, sans effacer de données.**

[English](README.md) | [Türkçe](README.tr.md) | [Deutsch](README.de.md) | **Français** | [Español](README.es.md) | [Italiano](README.it.md) | [Português](README.pt.md) | [Русский](README.ru.md)

> [!IMPORTANT]
> **Root** obligatoire. L’appli modifie une base de données interne du Play Store ; une mise à jour du Play Store peut l’empêcher de fonctionner.
> Testée sur un seul téléphone pour l’instant : voir [Testé avec](#testé-avec). Aucun lien avec Google.

| Mode d’emploi | Comptes | Paramètres | Couleurs |
|---|---|---|---|
| ![Mode d’emploi animé : une main tire une carte hors de la poche, puis fait défiler sur le côté](docs/guide-fr.gif) | ![Écran principal : le compte qui paie hors du portefeuille, les autres dans la poche](docs/main-fr.jpg) | ![Paramètres : langue, couleur du cuir, confidentialité, tuile, rétablissement](docs/settings-fr.jpg) | ![Le même écran en cuir bleu marine](docs/color-fr.jpg) |

*Les comptes et photos des captures sont des exemples, pris dans une copie de l’appli créée pour cela.*

## Pourquoi cette appli

J’ai deux comptes Google sur mon téléphone, et le solde est sur le second. Toutes les applis installées continuaient pourtant à débiter le premier. Les solutions habituelles sont de réinstaller l’appli depuis l’autre compte, de déconnecter le premier ou d’effacer les données du Play Store. Je ne voulais rien de tout cela.

Le Play Store retient un compte pour chaque appli installée. Play Account Switcher modifie cet enregistrement pour toutes les applis d’un coup.

## Ce qu’elle fait

- Affiche chaque compte Google du téléphone sous forme de carte. Balayez une carte vers le haut et ce compte devient celui qui paie.
- Bascule toutes les applis **déjà présentes dans la bibliothèque Play de ce compte** et ne touche pas aux autres. Le compteur indique combien : `64/64 applis basculées`.
- Garde le compte d’origine de chaque appli et peut tous les rétablir.
- Tuile Réglages rapides : un appui passe au compte suivant.
- Peut masquer les adresses e-mail et les noms sur les cartes.
- Anglais, turc, allemand, français, espagnol, italien, portugais et russe. L’appli suit la langue du système tant que vous n’en choisissez pas une.
- Six couleurs de cuir.

### Ce qu’elle ne fait pas

- Elle n’achète rien, ne change pas les prix, ne déplace pas de solde entre comptes et ne contourne pas le paiement.
- Elle ne peut pas utiliser un compte qui n’a jamais obtenu l’appli. Ouvrez la page Play Store de l’appli avec ce compte et installez-la une fois ; elle apparaît alors dans la bibliothèque du compte.
- Elle ne change pas le compte utilisé **à l’intérieur** d’un jeu ou d’une appli, seulement celui que Google Play débite.
- Elle ne gère que l’utilisateur principal du téléphone, pas les profils professionnels ni les autres utilisateurs.

## Prérequis

- Android 12 (API 31) ou plus récent
- Root avec la commande `su`. Testé avec KernelSU ; Magisk devrait fonctionner mais n’a pas été essayé
- Google Play Store et au moins deux comptes Google connectés

### Testé avec

| | |
|---|---|
| Téléphone | POCO F7 (25053PC47G) |
| Système | Android 16 (API 36), HyperOS OS3.0.11.0.WOLCNXM, correctif de sécurité 2026-01-01 |
| Root | KernelSU 3.0.1 (32967) |
| Google Play Store | 48.1.28-31 (84812830) |
| Services Google Play | 26.49.34 (264934035) |
| Google Services Framework | 16-13928101 |

Si l’appli fonctionne ou échoue sur un autre téléphone ou une autre version du Play Store, ouvrez une issue avec ces informations.

## Installation et utilisation

1. Téléchargez l’APK depuis [Releases](https://github.com/furkan-karapinar/Play-Account-Switcher/releases) et installez-le.
2. Ouvrez l’appli et autorisez le root. Avec KernelSU, activez l’accès superutilisateur pour Play Account Switcher dans l’appli de gestion.
3. Balayez sur le côté pour trouver le compte, puis balayez sa carte vers le haut. Au premier lancement, un court mode d’emploi animé le montre ; le point d’interrogation en bas à gauche le rouvre.
4. Si un jeu ou une appli était ouvert, fermez-le et rouvrez-le.
5. Avant de confirmer un achat, vérifiez le compte affiché dans la fenêtre de paiement de Google Play.

**Pour annuler :** Paramètres → Rétablir les comptes d’origine. Faites-le avant de désinstaller Play Account Switcher ; la désinstallation ne rétablit pas les comptes.

## Comment ça marche

```mermaid
flowchart TD
    A["Carte balayée vers le haut"] --> B["su, puis app_process lance Core en root"]
    B --> C["Arrêt forcé du Play Store"]
    C --> D["Sauvegarde du compte d’origine de chaque appli"]
    D --> E["Écriture du nouveau compte dans localappstate.db,<br/>en une seule transaction"]
    E --> F["Propriétaire du fichier et label SELinux rendus au Play Store"]
    F --> G["Le Play Store lit le nouvel enregistrement au démarrage suivant"]
```

Deux bases de données du Play Store comptent ici :

- `localappstate.db` contient une ligne par appli, avec une colonne `account`.
- `library.db` indique quel compte possède quelle appli.

D’après les tests, le Play Store débite le compte inscrit dans `localappstate.db` **si** ce compte possède l’appli. Sinon, il prend le premier compte qui la possède. C’est pourquoi Play Account Switcher ne touche qu’aux applis du compte choisi, et le compteur suit la même règle.

Le Play Store garde ces enregistrements en mémoire ; il est donc arrêté avant la modification. Ses données ne sont pas effacées.

Il n’y a ni service en arrière-plan ni module Xposed. Seul [`Core.java`](src/tr/playhesap/Core.java) s’exécute en root. Il démarre, fait une seule tâche et s’arrête.

## Autorisations

| Autorisation | Pourquoi |
|---|---|
| Root | Lire et modifier les enregistrements du Play Store, lire la liste des comptes |
| `QUERY_ALL_PACKAGES` | Compter uniquement les applis encore installées |
| `INTERNET` | Télécharger la photo de profil en grand depuis le serveur d’images de Google, une fois par photo |

En dehors de ce téléchargement, l’appli n’envoie aucune requête réseau. Elle n’a ni serveur, ni outil d’analyse, ni publicité.

## Fichiers lus et modifiés

**Lus**

| Fichier | Ce qui est lu |
|---|---|
| `/data/system_de/0/accounts_de.db` | Noms des comptes Google. Les mots de passe et jetons de connexion sont dans un autre fichier, jamais ouvert |
| `…/com.android.vending/databases/library.db` | Quel compte possède quelle appli |
| `…/com.android.vending/databases/localappstate.db` | Le compte enregistré pour chaque appli |
| `…/com.android.vending/shared_prefs/finsky.xml` | Pays Play de chaque compte, pour le symbole monétaire |
| `…/com.google.android.gms/files/images/people/` | Petite photo de profil |
| `…/com.google.android.gms/files/managed/mdisync/` | Nom et adresse de la photo de profil |

**Modifiés**

| Fichier | Ce qui change |
|---|---|
| `…/com.android.vending/databases/localappstate.db` | Uniquement la colonne `account` de la table `appstate` |
| `/data/adb/playhesap/ilk-yedek.tsv` | Créé par l’appli : le compte d’origine de chaque appli. Supprimé après un rétablissement |
| Données propres à Play Account Switcher | Langue, couleur, masquage, dernier compte choisi, photos de profil téléchargées |

`…` remplace `/data/data`.

## Compilation

Il faut Bash (Git Bash sous Windows), JDK 17 ou plus récent et le SDK Android avec platform 36 et build-tools 36.0.0. Pas de Gradle, pas de bibliothèque.

```bash
git clone https://github.com/furkan-karapinar/Play-Account-Switcher.git
cd Play-Account-Switcher
./build.sh
```

Le résultat est `PlayAccountSwitcher.apk`, signé avec votre clé de débogage Android (`~/.android/debug.keystore`). Définissez `ANDROID_HOME` si le SDK n’est pas dans son dossier par défaut. Un APK compilé par vous ne peut pas mettre à jour celui des Releases, car les clés de signature diffèrent.

| Fichier | Rôle |
|---|---|
| `Core.java` | Partie root : lecture et écriture des bases, sauvegarde, rétablissement |
| `Wallet.java` | Lance `Core` et transforme sa sortie en comptes |
| `MainActivity.java` | Écran du portefeuille et balayages |
| `GuideActivity.java` | Mode d’emploi animé |
| `CardView.java`, `PocketView.java`, `Skin.java` | Dessin : cartes, poche, cuir |
| `SettingsActivity.java`, `Prefs.java` | Paramètres et langues |
| `SwitchTile.java` | Tuile Réglages rapides |

Pour ajouter une langue, copiez `res/values/strings.xml` dans `res/values-xx/`, traduisez-le et ajoutez `xx` à `LANGUAGES` dans `Prefs.java`.

## État du projet

Écrite pour mon propre téléphone, où je l’utilise. Les issues et pull requests sont bienvenues ; je ne peux pas promettre une prise en charge de tous les téléphones ni de toutes les versions du Play Store. Utilisation à vos risques.

## Licence

[MIT](LICENSE), © Furkan Karapınar. Vous pouvez utiliser, modifier et partager le code tant que vous conservez la mention de copyright et le texte de la licence. La police Rubik est sous [SIL Open Font License](licenses/Rubik-OFL.txt).

Google Play et Android sont des marques de Google LLC. Ce projet n’est ni réalisé ni approuvé par Google.
