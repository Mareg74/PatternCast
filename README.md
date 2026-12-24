# PatternCast

Application Android de mires vidéo pour régler et contrôler un écran, un projecteur ou un mur LED. Elle est conçue pour l'**AYN Thor** (deux écrans et sortie HDMI) et fonctionne sur les autres appareils Android 8.0 et plus.

![La mire LED sur l'écran du haut de la Thor, les réglages sur l'écran du bas](docs/images/thor-mur-led.png)

## Fonctions

- **Mires :** grille fixe ou animée, ligne mobile, couleur unie, barres, gris, damier, géométrie, overscan, netteté, boîte et ratios.
- **Mur LED :** taille des panneaux, colonnes et lignes, numérotation, contours, lignes défilantes et placement (1:1, échelle entière ou remplissage).
- **Texte :** superposé à n'importe quelle mire, avec taille, couleurs, position et marge.
- **Sortie au pixel près :** l'image est calculée à la taille exacte du mode vidéo, puis copiée sans lissage.
- **HDMI :** choix du mode et de la plage de couleur, complète ou limitée.
- **Préréglages :** une mire et tous ses réglages, enregistrés sous un nom.
- **Thème :** clair, sombre ou celui du système.

L'interface est en français. L'app n'utilise pas le réseau ; les réglages restent sur l'appareil.

## Installation

Télécharger l'APK depuis les [releases](https://github.com/Mareg74/PatternCast/releases), puis l'ouvrir sur l'appareil, ou l'installer depuis un ordinateur :

```bash
adb install -r PatternCast-1.0.1.apk
```

L'interrupteur « Bureau étendu » modifie un réglage protégé d'Android. Il demande une autorisation, à donner une seule fois :

```bash
adb shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS
```

## Utilisation

| Configuration | Mire | Réglages |
|---|---|---|
| Thor avec HDMI | Sortie HDMI, aperçu sur l'écran du haut | Écran du bas |
| Thor sans HDMI | Écran du haut | Écran du bas |
| Un seul écran | Plein écran | Panneau à gauche |

Avec un seul écran, toucher la mire replie le panneau. La toucher de nouveau affiche un bouton pour le rouvrir.

## Développement

Il faut le SDK Android 34 et **Java 17**. Le contrôle lint de la version de publication échoue avec Java 27.

```bash
./gradlew :core:test            # tests des mires, du routage et de la session
./gradlew :app:assembleDebug    # APK de développement
./gradlew :app:assembleRelease  # APK de publication
./scripts/essai-thor.sh         # installe l'app sur la Thor et capture ses deux écrans
```

Pour signer l'APK de publication, créer d'abord une clé avec `./scripts/creer-cle.sh`. Elle est rangée dans `~/.patterncast`, hors du dépôt. Sans clé, l'APK de publication n'est pas signé.

- `core` : module Kotlin sans Android, avec les mires, le tampon d'image, le choix des écrans et la session.
- `app` : application Android en Jetpack Compose.
- `docs` : [spécification](docs/superpowers/specs/2026-11-19-patterncast-design.md) et plan d'implémentation.

Le travail se fait sur `dev`, et `main` porte les versions publiées. GitHub lance les tests et la compilation à chaque envoi sur `dev`.

## Droits

© 2026 Mareg74. Tous droits réservés. L'application peut être installée et utilisée librement. Le code est visible à titre d'information : sa réutilisation, sa modification et sa redistribution demandent un accord écrit.
