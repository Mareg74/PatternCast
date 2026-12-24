# PatternCast

App Android de mires vidéo (test patterns) envoyées sur la sortie HDMI d'un **AYN Thor** (Android 13), et sur d'autres appareils Android. Interface en français, tactile. Pas de permission réseau. État et préréglages dans le stockage privé (`patterncast-state.json`).

Spec de référence : `docs/superpowers/specs/2026-11-19-patterncast-design.md` (formules exactes des mires, plage de couleur, routage). Plan : `docs/superpowers/plans/2026-11-19-patterncast.md`.

## Stack
- Kotlin, Gradle Kotlin DSL, JVM 17
- `:core` : module Kotlin/JVM pur (mires, tampon, routage, session) — tests JUnit 5
- `:app` : Android, Jetpack Compose + Material 3, kotlinx-serialization ; package `com.patterncast.app`, minSdk 26, target/compileSdk 34
- Permission `WRITE_SECURE_SETTINGS` (à accorder via adb) pour basculer `force_desktop_mode_on_external_displays` — uniquement quand l'utilisateur actionne l'interrupteur « bureau étendu »

## Architecture
- Sortie = tampon 8 bits à la taille exacte du mode HDMI obtenu, copié pixel pour pixel (pas de lissage, origine en haut à gauche). Mire fixe redessinée seulement sur changement de paramètre ; mire animée à la cadence de la sortie, position fonction du temps écoulé.
- Une mire = fonction pure (tampon, paramètres, instant → pixels). Mires dans `core/.../pattern/` : unie, grille, ligne mobile, barres, gris, texte, géométrie, netteté, boîte, ratios, LED (carte de mur LED avec numéros de panneaux), damier, overscan.
- Écrans Thor avec bureau étendu : principal 1080×1920, bas 1080×1240 (contrôles), HDMI externe (vu en 3840×2160@60). Aperçu réduit au plus proche voisin sur l'écran principal.
- Plage limitée : `16 + arrondi(v/255×219)` pour barres, gris, unie, netteté ; couleurs choisies à la main écrites telles quelles.

## Build, tests, appareil
```
./gradlew :core:test
./gradlew :app:assembleDebug
./gradlew :app:installDebug        # cibler la Thor : vérifier le serial avec `adb devices` + `adb -s <serial> shell getprop ro.product.model`
adb -s <serial> shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS
```
Le contrôle visuel de la sortie HDMI se fait sur l'écran du haut du Mac ou via Resolume (capture de l'entrée HDMI).

## Décisions et pièges connus
- **Décalage HDMI de 12 px** : un recadrage logiciel avait été ajouté pour compenser un ancien signal HDMI en retard ; il décalait ensuite toute l'image. Il a été retiré — ne pas le réintroduire. Vérifier que le bord gauche du mur LED est sur x = 0.
- Texte par défaut : « PATTERNCAST » / « DEV BY MAREG74 », taille 48, magenta sur fond noir. Option « Fond sur les espaces » sous la couleur du fond. En mode LED, le texte se centre selon l'échelle du mur.
- Le mode Texte est un onglet du menu du haut, entre « Mire » et « Réglages », activable par bouton.
- En mode un seul écran, le panneau de réglages se replie à gauche ; un tap n'importe où fait apparaître un bouton pour le rouvrir.
- Garde API 31 pour `DeviceProductInfo`.
- Sur l'écran intégré, Android annonce le mode en portrait (1080×1920) même en paysage : passer par `orientedMode`, sinon la mire est étirée. Les barres système y sont masquées.
- `scripts/essai-thor.sh` installe l'app et capture les deux écrans (`SANS_COMPILER=1` pour sauter la compilation).

## Git
- Branche de travail `dev` ; `main` porte les versions publiées (tag `vX.Y` + release GitHub avec l'APK). Augmenter `versionCode` et `versionName` dans `app/build.gradle.kts` à chaque version.
- L'APK de publication (`JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :app:assembleRelease` ; le contrôle lint échoue avec Java 27) est signé avec la clé de `~/.patterncast`, créée par `scripts/creer-cle.sh`. Ne jamais lire ni afficher `signature.properties` (mot de passe en clair). Debug et publication partagent cette clé, donc s'installent l'un sur l'autre. La v1.0 portait la clé debug : passer de la 1.0 à une version suivante oblige à désinstaller.
- Messages de commit en français, phrase courte au présent (« Ajoute… », « Corrige… ») ; certains commits récents en `fix:`.
- Dépôt distant **public** : `Mareg74/PatternCast` (depuis le 2026-12-24). Ne rien y écrire de privé ; les commits utilisent l'adresse anonyme de GitHub (`user.email` réglé dans ce dépôt). L'ancien historique est dans `Mareg74/PatternCast-archive-privee`, à ne jamais rendre public ni fusionner ici.
- État au 2026-12-23 : le travail en attente depuis novembre est commité ; il compile et les tests de `:core` passent sur GitHub. **Testé sur la Thor** : épaisseur en géométrie, affichage du texte, panneau repliable, thème clair. Retrait du recadrage 12 px validé par Greg. Pas essayés : taille, ancre et « Fond sur les espaces » du texte, thème sombre forcé.
- `.github/workflows/compilation.yml` : tests de `:core` et compilation de l'app à chaque envoi sur `dev` ou une branche `verification-*`.

## Méthode de travail (héritée de Cursor + plugin superpowers)
Brainstorming avec questions → spec dans `docs/superpowers/specs/` → plan dans `docs/superpowers/plans/` → implémentation tâche par tâche en TDD. Quand Greg écrit « Pose-moi des questions », poser les questions avant de coder.
Historique Cursor : `../_ARCHIVE_CURSOR/PatternCast/conversations/`.
