# PatternCast — design

Application Android qui envoie des mires vidéo sur la sortie HDMI d’un AYN Thor, et sur d’autres appareils Android. L’interface est en français. Le tactile suffit. La v1 ne contient pas de logo.

## Plateforme

L’app est en Kotlin. L’interface utilise Jetpack Compose. `minSdk` est 26, `targetSdk` est 34. Le package est `com.patterncast.app`. Aucune permission réseau. Les données restent dans le stockage privé de l’app, dans le fichier `patterncast-state.json`.

La Thor sous Android 13 expose trois écrans distincts quand le bureau étendu est actif : l’écran principal (1080×1920), l’écran du bas (1080×1240) et le HDMI, avec son propre mode (observé en 3840×2160 à 60 Hz). L’app ne modifie pas `force_desktop_mode_on_external_displays` toute seule. Elle ne l’écrit que si l’utilisateur actionne l’interrupteur décrit plus bas.

Chaque écran interne garde l’orientation qu’Android lui donne. Le tampon de la mire prend la taille du mode réellement obtenu sur la sortie.

## Architecture

Trois rôles.

La **sortie** est un tampon à la taille exacte du mode actif, en pixels physiques. Il est copié pixel pour pixel sur la surface cible, sans lissage. L’origine est en haut à gauche. Une mire fixe n’est redessinée que lorsqu’un paramètre change. Une mire animée l’est à la cadence de la sortie. Tant que l’app est au premier plan, la sortie et le panneau restent allumés. En quittant l’app, le dernier état est enregistré et la sortie s’arrête.

L’**aperçu** est ce même tampon, réduit au plus proche voisin, sur l’écran principal. Il n’existe qu’en mode HDMI, et seulement si l’utilisateur le laisse actif. Quand l’aperçu est coupé et que l’écran du bas porte les contrôles, l’écran principal n’affiche pas la mire. Il indique le nom de la mire et le mode obtenu.

Les **contrôles** sont au tactile. Sur la Thor, ils occupent l’écran du bas. Si cet écran est coupé ou absent, ils passent sur l’écran principal : à côté de l’aperçu en mode HDMI, en surimpression au tap en mode local.

L’écran principal est le display par défaut. L’écran du bas est l’autre écran interne, quand il existe. La sortie HDMI est un écran externe qu’Android expose. L’app y ouvre une fenêtre dédiée et demande le mode choisi. Elle affiche le mode réellement obtenu. Sans écran externe, la sortie est l’écran principal en plein écran. Si plusieurs sorties externes sont branchées, l’app les liste et n’envoie la mire que sur celle que l’utilisateur désigne.

## Composants

Le **routeur d’écrans** surveille les écrans, les classe, et expose le routage. S’il y a plusieurs sorties, il garde celle qui a été désignée.

Le **contrôleur de mode** lit les modes de la sortie retenue, demande celui qui est choisi, et publie la largeur, la hauteur et la fréquence réellement obtenues.

Le **tampon** est une image 8 bits à cette taille. Les mires y écrivent. Rien ne le redimensionne avant la copie vers la sortie.

Une **mire** est une fonction pure : tampon, paramètres et instant produisent les pixels. Les treize mires de la v1 sont isolées les unes des autres.

Le **lecteur** tient la mire active. Il redessine le tampon quand un paramètre change, ou à chaque frame si la mire est animée. Il copie le tampon vers la surface de sortie et fournit l’aperçu. Il affiche la cadence réelle à côté de la cadence de la sortie.

La **surface de sortie** est la fenêtre de l’écran externe, ou le plein écran de l’écran principal en mode local.

L’**aperçu** montre l’image réduite sur l’écran principal quand le HDMI est là et que l’aperçu est actif. En mode local, cet écran est la sortie.

Le **panneau** liste les mires, leurs paramètres, le mode HDMI, la plage de couleur, l’aperçu, l’écran du bas, le bureau étendu et les préréglages.

La **mémoire** garde le dernier état et les préréglages nommés.

Le **bureau étendu** lit et écrit le réglage global Android `force_desktop_mode_on_external_displays`.

## Flux

À l’ouverture, la mémoire restaure la mire, ses paramètres, la plage de couleur, le mode HDMI demandé, l’aperçu et l’écran du bas. Le routeur classe les écrans. Le contrôleur redemande le mode enregistré, puis lit le mode réel. Le lecteur alloue le tampon à cette taille et dessine.

Un changement de paramètre redessine le tampon, le copie sur la sortie et met à jour l’aperçu s’il est actif. Une mire animée refait ce cycle à chaque frame. La position animée dépend du temps écoulé, en pixels de sortie par seconde. Une frame en retard ne décale pas le motif par rapport à l’instant attendu.

Un mode HDMI obtenu recrée le tampon et redessine la mire. Un mode refusé laisse le mode réel inchangé, et le panneau l’indique. Si Android change le mode de lui-même, le tampon suit la nouvelle taille.

Enregistrer un préréglage garde le nom, la mire, tous ses paramètres, la configuration LED, le mode HDMI demandé et la plage de couleur. Rappeler réapplique ces valeurs, puis suit le chemin d’un changement de mode. Supprimer retire l’entrée. Le bureau étendu, l’aperçu et l’écran du bas n’entrent pas dans un préréglage. Fermer l’app réécrit le dernier état.

## Plage de couleur

La plage est globale. La valeur par défaut est la plage complète : le noir vaut 0 et le blanc vaut 255.

En plage limitée, une valeur `v` entre 0 et 255 devient `16 + arrondi(v / 255 × 219)`. L’arrondi est au plus proche, et à la valeur supérieure en cas d’égalité.

Les barres, le gris, la couleur unie (préréglages et RVB libre) et la netteté passent par cette conversion au moment du dessin. Changer la plage les redessine. Les couleurs choisies à la main pour la grille, la ligne, le texte, le damier et la géométrie sont écrites telles quelles. Le damier démarre sur le noir et le blanc de la plage en cours. Tant que ces deux couleurs n’ont pas été modifiées à la main, un changement de plage les met à jour.

Les pixels de sortie non couverts par le mur LED restent à 0, 0, 0, quelle que soit la plage.

## Mires

Les défauts ci-dessous sont ceux de la première ouverture.

| Mire | Paramètres | Défaut |
|---|---|---|
| Grille | Pas, épaisseur, couleur des traits, fond, défilement, vitesse, coins | Pas 32 px, trait 1 px, blanc 255 sur noir 0, défilement aucun, 120 px/s, coins masqués |
| Ligne mobile | Sens, épaisseur, vitesse, couleur, fond | Verticale, trait 4 px, 240 px/s, blanc 255 sur noir 0 |
| Couleur unie | Préréglage ou RVB libre | Blanc |
| Texte | Chaîne, taille, couleur, plaque, ancre 3×3, marge | Résolution active, 48 px, blanc 255, plaque noire 0, centre, marge 32 px |
| Barres | Niveau 100 % ou 75 % | 100 % |
| Gris | Rampe ou 8, 16, 32 marches | Rampe |
| Damier | Taille de case, deux couleurs | 32 px, noir et blanc de la plage active |
| Géométrie | Cercle, croix, cadre, L des coins, couleur, fond | Les quatre actifs, trait 1 px, L de 64 px, blanc 255 sur noir 0 |
| LED | Taille d’un panneau, colonnes, lignes, joint, numéros, placement, offset | 128×128, 4 colonnes, 3 lignes, joint blanc 255, numéros masqués, 1:1, offset 0, 0 |
| Overscan | Marge en pourcentage, couleur du cadre, fond | 5 %, trait 1 px, blanc 255 sur noir 0 |
| Netteté | Vertical, horizontal, ou écran coupé en deux | Coupé en deux |
| Boîte | Côté, vitesse, couleur, fond | 160 px, 400 px/s sur chaque axe, blanc 255 sur noir 0 |
| Ratios | Cadre centré 4:3, 16:9, 21:9 ou 1:1 | 4:3, trait 1 px, blanc 255 sur noir 0 |

**Grille.** Le défilement est aucun, horizontal, vertical ou diagonal vers le bas à droite. Le motif revient de l’autre côté. Les coins sont masqués, un L de 64 px dans chaque coin, ou des repères de 32 px aux quatre coins et au milieu de chaque bord. L’épaisseur de ces marques est celle des traits.

**Ligne mobile.** Le sens est vertical, horizontal, diagonal `\`, ou diagonal `/`. La ligne revient de l’autre côté.

**Barres.** Huit barres verticales de largeur égale, dans l’ordre blanc, jaune, cyan, vert, magenta, rouge, bleu, noir. En 100 %, chaque canal actif vaut 255 et chaque canal inactif vaut 0, avant conversion de plage. En 75 %, le blanc vaut 191, 191, 191, chaque canal actif vaut 191, chaque canal inactif vaut 0, et le noir vaut 0, avant conversion.

**Gris.** La rampe va du noir à gauche au blanc à droite. Si la largeur vaut 1, le pixel vaut 0 avant conversion. Sinon, le pixel de colonne `x` vaut `arrondi(x / (largeur - 1) × 255)` avant conversion. Les marches sont des bandes verticales égales. La marche `i` sur `n` vaut `arrondi(i / (n - 1) × 255)` avant conversion, avec `i` de 0 à `n - 1`. L’arrondi est au plus proche, et à la valeur supérieure en cas d’égalité.

**Texte.** Une police sans empattement est incluse dans l’app. Le raster ne lisse pas. Le texte qui dépasse du tampon est coupé. La plaque, si elle est demandée, couvre seulement le rectangle du texte.

**Géométrie.** Le cercle est le plus grand cercle centré dont le trait d’un pixel reste dans le tampon. Son rayon est `plancher(min(largeur, hauteur) / 2) - 1`. La croix passe par la colonne `largeur / 2` et la rangée `hauteur / 2`, division entière. Le cadre occupe les pixels du bord. Le L des coins fait 64 px.

**Netteté.** Les lignes font un pixel et alternent noir et blanc après conversion de plage. En écran coupé, la colonne `x` est verticale quand `x < largeur / 2`, et horizontale sinon.

**Boîte.** Le carré part du coin haut gauche. Sa vitesse est appliquée indépendamment sur X et sur Y. Il rebondit sur les bords.

**Ratios.** Le cadre est centré. Un trait d’un pixel dessine le plus grand rectangle de ce ratio qui tient dans la sortie.

**LED.** La taille du mur est `largeur de panneau × colonnes` par `hauteur de panneau × lignes`. Le joint fait un pixel, dans l’espace du mur, sur le bord droit et le bord bas de chaque panneau. Les numéros commencent à 1, de gauche à droite puis de haut en bas. Un numéro qui ne tient pas dans son panneau avec une marge de 2 px n’est pas dessiné. Le côté d’un panneau va de 1 à 4096. Les colonnes et les lignes vont de 1 à 256.

En 1:1, le pixel du mur `(wx, wy)` est écrit en `(wx + offsetX, wy + offsetY)` s’il est dans le tampon. Le reste du tampon vaut 0, 0, 0.

En échelle entière, chaque pixel du mur devient un bloc de N×N pixels de sortie. N est le plus grand entier, au moins 1, tel que le mur entier tienne dans la sortie. L’offset s’applique au bloc déjà agrandi. Si aucun N ne convient, ce placement est indisponible et le panneau le dit.

En remplissage, les quatre coins du mur tombent sur les quatre coins de la sortie. Si la sortie fait plus d’un pixel, le pixel `(x, y)` copie le pixel du mur `(arrondi(x × (largeurMur - 1) / (largeurSortie - 1)), arrondi(y × (hauteurMur - 1) / (hauteurSortie - 1)))`. L’arrondi est au plus proche, et à la valeur supérieure en cas d’égalité. Une sortie d’un seul pixel copie le pixel 0, 0 du mur. Les curseurs d’offset sont ignorés.

L’offset peut être négatif. Ses curseurs vont de l’opposé de la dimension de sortie jusqu’à cette dimension.

## Bureau étendu

L’interrupteur du panneau écrit `0` ou `1` dans `force_desktop_mode_on_external_displays`. L’écriture exige `WRITE_SECURE_SETTINGS`, accordée une fois :

```
adb shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS
```

Sans cette autorisation, le panneau affiche cette commande et n’écrit rien. Après une écriture réussie, le routeur relit les écrans. Si la sortie ne change pas, le panneau demande de débrancher puis rebrancher le HDMI.

## Erreurs

Sans écran externe, la mire passe en plein écran sur l’écran principal. Le sélecteur de mode indique qu’aucune sortie n’est branchée. Si l’écran externe disparaît, ou si sa fenêtre ne s’ouvre pas, le repli est le même : les paramètres restent, et le panneau le dit. Tant qu’aucune des plusieurs sorties n’est désignée, aucune mire n’est envoyée.

Un mode refusé laisse le mode réel inchangé. Le panneau affiche le mode obtenu.

Une couleur saisie est ramenée entre 0 et 255. Une taille de panneau, un nombre de colonnes ou un nombre de lignes hors limites est refusé, et la valeur précédente reste.

Un préréglage sans nom est refusé. Le même nom remplace le préréglage existant. Si l’enregistrement échoue, le panneau le dit et la mire en cours continue.

Si le tampon du nouveau mode ne peut pas être alloué, l’app garde la dernière image valide et le signale.

## Tests

Les mires sont testées sans Android. Chaque test donne une taille, des paramètres et un instant, puis lit les pixels. Ils couvrent le blanc à 255 et à 235, le noir limité à 16, les huit barres, la rampe, les marches, l’alternance d’un pixel, le cadre sur les pixels du bord, et le texte coupé. La position d’une ligne ou de la boîte à un instant donné est fixe.

Les tests LED vérifient l’origine en 0, 0, un offset de 10 pixels, le rognage, les pixels non couverts à 0, 0, 0, le plus grand N, le refus de l’échelle entière quand le mur ne tient pas, le remplissage jusqu’aux quatre bords, et le refus des dimensions hors limites.

Avec de faux écrans, les tests couvrent l’absence de sortie, une sortie, deux sorties sans choix, le débranchement, le mode refusé, le mode obtenu différent du mode demandé, l’aperçu coupé et l’écran du bas coupé. Le bureau étendu est testé sur un faux stockage : sans autorisation rien n’est écrit et la commande ADB est produite ; avec autorisation la valeur passe de 0 à 1 et de 1 à 0.

La mémoire est testée pour créer, rappeler, remplacer, refuser un nom vide et supprimer. Un préréglage relu ne contient pas le bureau étendu. Rouvrir restaure le dernier état.

Une passe manuelle sur la Thor vérifie la mire sur le HDMI, l’aperçu sur l’écran du haut, les contrôles sur l’écran du bas, la coupure de l’aperçu, la coupure de l’écran du bas, le mode local, une demande de mode annoncé, le débranchement du HDMI, et un tampon 3840×2160 de 3840×2160 pixels.

## Hors v1

Le logo, la navigation à la manette, l’export des préréglages et le dessin pendant que l’app est en arrière-plan sont hors de cette version.
