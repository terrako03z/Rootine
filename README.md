# Rootine

**Rootine** est une application Android native (Kotlin, Jetpack Compose, Material Design 3) conçue pour créer, planifier et suivre vos routines quotidiennes **hors ligne**, sans compte ni serveur externe.

- **Version actuelle** : `1.4.5`
- **Compatibilité** : Android 15+ (`minSdk 35`, `targetSdk 37`)
- **Identifiant** : `com.aistudio.rootine.vnkqzx`
- **Langues** : 14 langues intégrées (français par défaut, support RTL pour l’arabe)

---

## Fonctionnalités

### 1. Accueil & aperçu rapide
- En-tête animé personnalisable affichant la **prochaine routine** et son compte à rebours ou le statut du jour (y compris les jours de repos).
- Bandeau de **reprise rapide** lorsqu’une routine est en cours d’exécution.
- Listes des routines actives, en pause ou désactivées.

### 2. Gestion complète des routines
- Création, modification, **duplication**, suppression et réorganisation de l’ordre des routines.
- Recherche instantanée et filtres (*Toutes*, *Actives*, *En pause*, *Désactivées*).
- Activation, désactivation et mise en pause individuelle.
- Identité visuelle personnalisable (icône, couleur, description).

### 3. Planification flexible & récurrences
- **Modes d’horaire** :
  - **Séquentiel** : chaque tâche s’enchaîne automatiquement selon sa durée et sa pause.
  - **Horaire fixe** : heures de début définies manuellement pour chaque tâche.
- **Attente initiale** avant la première tâche, **pause entre tâches** et mode **Temps libre**.
- **Récurrences** : tous les jours, jours de semaine, tous les *X* jours, hebdomadaire ou personnalisée.
- **Jours de repos globaux** configurables dans les paramètres.

### 4. Modules intégrés par tâche
Chaque tâche peut embarquer un ou plusieurs modules interactifs accessibles pendant la routine (et depuis les actions des notifications) :
- **Mémo** : notes avec mise en forme simple et cases à cocher.
- **Chronomètre** : suivi du temps écoulé avec démarrage, pause et réinitialisation.
- **Timer préparé** : compte à rebours configurable (démarrage auto optionnel et alerte dédiée en fin de minuterie).
- **Média** : lecture locale de fichiers audio ou vidéo via **Media3 ExoPlayer**.

### 5. Exécution guidée en temps réel
- Actions directes sur la tâche en cours : **Terminer**, **Passer**, **Précédente**, **Pause / Reprendre**, **Arrêter** (confirmation configurable).
- **Détection de retard** avec choix entre conserver les horaires initiaux ou décaler les tâches suivantes.
- Avance automatique optionnelle à la fin de la durée prévue.

### 6. Historique & statistiques
- Compteurs de routines terminées, tâches validées et taux de réalisation.
- Graphique **prévu vs réel** (en minutes).
- Journal quotidien des exécutions avec possibilité d’effacer l’historique.

### 7. Notifications, widget & raccourcis
- Notifications locales pour le début de routine, chaque tâche, la fin de routine et les timers terminés.
- Actions rapides directement depuis les notifications (terminer une tâche, ouvrir un mémo, lancer un chrono/timer/média).
- Support des **alarmes exactes** et reprogrammation automatique après redémarrage ou mise à jour du téléphone.
- **Widget d’écran d’accueil** affichant la prochaine routine.
- **Raccourcis d’application** (appui long sur l’icône) : *Nouvelle routine* et *Routine en cours*.

### 8. Personnalisation & langues
- **Thème** : Système, Clair ou Sombre.
- **Couleurs dynamiques** (Material You) et **6 palettes d’accent** (*Sauge*, *Océan*, *Forêt*, *Ardoise*, *Ambre*, *Prune*).
- **5 surfaces animées d’en-tête** : *Neige*, *Labyrinthe*, *Circuit*, *Pluie de code*, *Immobile*.
- **Format d’heure** : `24h` ou `12h`.
- **14 langues** avec sélecteur grand format et barre de recherche (badges ISO sans drapeaux) : `FR`, `EN`, `ES`, `DE`, `IT`, `PT`, `NL`, `PL`, `RU`, `TR`, `AR` (RTL), `ZH`, `JA`, `KO`.

### 9. Sauvegarde locale (JSON)
- **Export / Import JSON** via le sélecteur de fichiers système Android (routines, tâches, modules, planifications, historique et préférences), sans permissions de stockage larges.

### 10. Mises à jour OTA via GitHub Releases
- Vérification **automatique au lancement** (désactivable) ou **manuelle** dans **Paramètres → Mises à jour**.
- Affiche la version installée (`versionName` + `versionCode`), la dernière release GitHub détectée, les notes de version et un lien direct vers les Releases GitHub.
- Téléchargement intégré avec barre de progression, gestion des redirections GitHub et vérification de la taille de l’APK.
- **Vérification de compatibilité avant installation** : contrôle du package, du `versionCode` et de la **signature** de l’APK téléchargé par rapport à l’app installée (message clair en cas de conflit).

---

## Installation & mise à jour

1. Rendez-vous dans l’onglet **Releases** du dépôt GitHub et téléchargez **`Rootine.apk`** (dernière release).
2. Ouvrez l’APK sur votre téléphone Android (autorisez l’installation depuis cette source si demandé).
3. Les mises à jour suivantes pourront être vérifiées, téléchargées et installées directement depuis **Paramètres → Mises à jour**.

> **Note sur les signatures** : pour que les mises à jour s’installent par-dessus la version existante sans désinstaller, tous les APK doivent être signés avec la même clé persistante (voir ci-dessous). En cas de changement unique de signature depuis une très ancienne build, exportez d’abord vos routines en JSON, désinstallez l’ancienne version une seule fois, puis installez la nouvelle.

---

## Compilation automatique & releases (GitHub Actions)

Le dépôt inclut deux workflows dans `.github/workflows/` :

### `build-apk.yml` — Build Rootine APK
- Se déclenche à chaque push sur `main` / `master`, sur un tag `v*`, ou manuellement via **Actions → Build Rootine APK → Run workflow**.
- Au lancement manuel, l’option **`bump`** (`patch` par défaut, `major`, `none`) permet d’incrémenter automatiquement `versionName` et `versionCode` avant la compilation, avec possibilité de préciser un `release_tag` et des `release_notes`.
- Garantit un `versionCode` strictement croissant à chaque build (`GITHUB_RUN_NUMBER`).
- Compile **`Rootine.apk`**, vérifie son empreinte SHA-256 via `apksigner`, l’uploade comme *artifact* et publie/met à jour la **GitHub Release** `Latest`.

### Signature persistante (`DEBUG_KEYSTORE_BASE64`)
1. Lancez une seule fois le workflow manuel **Actions → Generate Signing Key (One-Time) → Run workflow**.
2. Téléchargez l’artifact **`debug-keystore-base64`** et copiez le contenu du fichier `.txt`.
3. Ajoutez-le dans **Settings → Secrets and variables → Actions → New repository secret** sous le nom **`DEBUG_KEYSTORE_BASE64`**.

*(Pour signer en mode release avec votre propre clé d’upload, vous pouvez aussi définir les secrets `KEYSTORE_BASE64`, `STORE_PASSWORD` et `KEY_PASSWORD`.)*

---

## Stack technique

- **Langage & UI** : Kotlin, Jetpack Compose, Material Design 3
- **Architecture** : MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`)
- **Stockage local** : Room (routines, tâches, modules, exécutions) & DataStore Preferences (paramètres)
- **Navigation** : Navigation Compose typée (`@Serializable`)
- **Planification** : `AlarmManager`, `BroadcastReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`), `WorkManager`
- **Médias & images** : Media3 ExoPlayer, Coil
- **Sérialisation & réseau OTA** : `kotlinx.serialization.json`, `HttpURLConnection` (aucun SDK réseau externe pour la vérification GitHub Releases)
- **Build** : Gradle Kotlin DSL, AGP `9.1.1`, Kotlin `2.4.21`, JDK 21

---

## Confidentialité

Toutes vos routines, tâches, notes, médias et statistiques restent **stockés localement sur votre appareil**. La seule requête réseau effectuée par Rootine sert à vérifier et télécharger les mises à jour depuis l’API publique des **GitHub Releases** (désactivable dans **Paramètres → Mises à jour**).
