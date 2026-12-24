# PatternCast — design

À jour de la version 1.0.1 (24 décembre 2026).

Application Android qui envoie des mires vidéo sur la sortie HDMI d’un AYN Thor, et sur d’autres appareils Android. L’interface est en français. Le tactile suffit.

## Plateforme

L’app est en Kotlin. L’interface utilise Jetpack Compose. `minSdk` est 26, `targetSdk` est 34. Le package est `com.patterncast.app`. Aucune permission réseau. Les données restent dans le stockage privé de l’app, dans le fichier `patterncast-state.json`.

La Thor sous Android 13 expose trois écrans distincts quand le bureau étendu est actif : l’écran principal (1080×1920), l’écran du bas (1080×1240) et le HDMI, avec son propre mode (observé en 3840×2160 à 60 Hz). L’app ne modifie pas `force_desktop_mode_on_external_displays` toute seule. Elle ne l’écrit que si l’utilisateur actionne l’interrupteur décrit plus bas.

Chaque écran interne garde l’orientation qu’Android lui donne. Le tampon de la mire prend la taille du mode réellement obtenu sur la sortie. Sur l’écran principal, Android annonce le mode dans l’orientation native de la dalle (1080×1920 sur la Thor) : largeur et hauteur sont échangées quand l’écran est tourné d’un quart de tour. Une fenêtre plus petite que ce mode coupe l’image, elle ne l’étire pas. L’app masque les barres système sur l’écran principal ; un glissement depuis le bord les montre un instant.

## Architecture

Trois rôles.

La **sortie** est un tampon à la taille exacte du mode actif, en pixels physiques. Il est copié pixel pour pixel sur la surface cible, sans lissage. L’origine est en haut à gauche. Une mire fixe n’est redessinée que lorsqu’un paramètre change. Une mire animée l’est à la cadence de la sortie. Tant que l’app est au premier plan, la sortie et le panneau restent allumés. En quittant l’app, le dernier état est enregistré et la sortie s’arrête.

L’**aperçu** est ce même tampon, réduit au plus proche voisin, sur l’écran principal. Il n’existe qu’en mode HDMI, et seulement si l’utilisateur le laisse actif. Quand l’aperçu est coupé et que l’écran du bas porte les contrôles, l’écran principal n’affiche pas la mire. Il indique le nom de la mire et le mode obtenu.

Les **contrôles** sont au tactile. Sur la Thor, ils occupent l’écran du bas. Si cet écran est coupé ou absent, ils passent sur l’écran principal : dans un panneau posé sur la moitié gauche de l’aperçu ou de la mire. Toucher la moitié droite replie ce panneau. Toucher l’écran replié affiche pendant 3 secondes un bouton qui le rouvre.

L’écran principal est le display par défaut. L’écran du bas est l’autre écran interne, quand il existe. La sortie HDMI est un écran externe qu’Android expose. L’app y ouvre une fenêtre dédiée et demande le mode choisi. Elle affiche le mode réellement obtenu. Sans écran externe, la sortie est l’écran principal en plein écran. Si plusieurs sorties externes sont branchées, l’app les liste et n’envoie la mire que sur celle que l’utilisateur désigne.

## Composants

Le **routeur d’écrans** surveille les écrans, les classe, et expose le routage. S’il y a plusieurs sorties, il garde celle qui a été désignée.

Le **contrôleur de mode** lit les modes de la sortie retenue, demande celui qui est choisi, et publie la largeur, la hauteur et la fréquence réellement obtenues.

Le **tampon** est une image 8 bits à cette taille. Les mires y écrivent. Rien ne le redimensionne avant la copie vers la sortie.

Une **mire** est une fonction pure : tampon, paramètres et instant produisent les pixels. Les douze mires sont isolées les unes des autres. Le texte n’est pas une mire : il se dessine par-dessus la mire active.

Le **lecteur** tient la mire active. Il redessine le tampon quand un paramètre change, ou à chaque frame si la mire est animée. Il copie le tampon vers la surface de sortie et fournit l’aperçu. Il affiche la cadence réelle à côté de la cadence de la sortie.

La **surface de sortie** est la fenêtre de l’écran externe, ou le plein écran de l’écran principal en mode local.

L’**aperçu** montre l’image réduite sur l’écran principal quand le HDMI est là et que l’aperçu est actif. En mode local, cet écran est la sortie.

Le **panneau** affiche le nom de la mire, le mode obtenu, puis cinq onglets. Chaque onglet s’ouvre en haut de sa page.

| Onglet | Contenu |
|---|---|
| Mire | Catalogue des mires et paramètres de la mire active |
| Texte | Affichage et réglages du texte superposé |
| Réglages | Thème, aperçu, écran du bas, bureau étendu |
| Sortie | Choix de la sortie s’il y en a plusieurs, plage de couleur, modes HDMI |
| Préréglages | Enregistrer, rappeler, supprimer |

Le catalogue range les mires en quatre groupes : géométrie, couleur, animation et LED. La grille y figure deux fois, fixe et animée. Quand le panneau est étroit, les champs du mur LED passent l’un sous l’autre.

Le **thème** du panneau suit le système par défaut. L’utilisateur peut imposer le clair ou le sombre.

La **mémoire** garde le dernier état et les préréglages nommés.

Le **bureau étendu** lit et écrit le réglage global Android `force_desktop_mode_on_external_displays`.

## Flux

À l’ouverture, la mémoire restaure la mire, ses paramètres, le texte, la plage de couleur, le mode HDMI demandé, l’aperçu, l’écran du bas et le thème. À la première ouverture, la mire est la couleur unie blanche, avec le texte par défaut affiché. Un ancien enregistrement où le texte était la mire active devient un fond noir avec ce texte superposé.

Choisir une mire dans le catalogue la remet à ses défauts, sauf le mur LED, qui retrouve sa dernière configuration.

Le routeur classe les écrans. Le contrôleur redemande le mode enregistré, puis lit le mode réel. Le lecteur alloue le tampon à cette taille et dessine.

Un changement de paramètre redessine le tampon, le copie sur la sortie et met à jour l’aperçu s’il est actif. Une mire animée refait ce cycle à chaque frame. La position animée dépend du temps écoulé, en pixels de sortie par seconde. Une frame en retard ne décale pas le motif par rapport à l’instant attendu.

Un mode HDMI obtenu recrée le tampon et redessine la mire. Un mode refusé laisse le mode réel inchangé, et le panneau l’indique. Si Android change le mode de lui-même, le tampon suit la nouvelle taille.

Enregistrer un préréglage garde le nom, la mire, tous ses paramètres, la configuration LED, le texte et son affichage, le mode HDMI demandé et la plage de couleur. Rappeler réapplique ces valeurs, puis suit le chemin d’un changement de mode. Supprimer retire l’entrée. Le bureau étendu, l’aperçu, l’écran du bas et le thème n’entrent pas dans un préréglage. L’état et les préréglages sont écrits quand l’app quitte le premier plan.

## Plage de couleur

La plage est globale. La valeur par défaut est la plage complète : le noir vaut 0 et le blanc vaut 255.

En plage limitée, une valeur `v` entre 0 et 255 devient `16 + arrondi(v / 255 × 219)`. L’arrondi est au plus proche, et à la valeur supérieure en cas d’égalité.

Les barres, le gris, la couleur unie (préréglages et RVB libre) et la netteté passent par cette conversion au moment du dessin. Changer la plage les redessine. Toutes les autres couleurs sont écrites telles quelles. Le damier démarre sur le noir et le blanc de la plage en cours. Tant que ces deux couleurs n’ont pas été modifiées à la main, un changement de plage les met à jour.

Les pixels de sortie non couverts par le mur LED restent à 0, 0, 0, quelle que soit la plage.

## Mires

Les défauts ci-dessous s’appliquent quand la mire est choisie dans le catalogue.

| Mire | Paramètres | Défaut |
|---|---|---|
| Grille, fixe ou animée | Pas, épaisseur, couleur des traits, fond, coins ; animée : sens, direction, vitesse | Pas 32 px, trait 1 px, blanc 255 sur noir 0, coins masqués ; animée : horizontal, 120 px/s |
| Ligne mobile | Sens, direction, épaisseur, vitesse, couleur, fond | Verticale, trait 4 px, 240 px/s, blanc 255 sur noir 0 |
| Couleur unie | Préréglage ou RVB libre | Blanc |
| Barres | Niveau 100 % ou 75 % | 100 % |
| Gris | Rampe ou 8, 16, 32 marches | Rampe |
| Damier | Taille de case, deux couleurs | 32 px, noir et blanc de la plage active |
| Géométrie | Cercle, croix, cadre, L des coins, épaisseur, couleur, fond | Les quatre actifs, trait 1 px, L de 64 px, blanc 255 sur noir 0 |
| LED | Taille d’un panneau, colonnes, lignes, contours, numérotation, lignes défilantes, placement, offset | 192×192, 8 colonnes, 4 lignes, contour blanc 255 de 1 px, numérotation alphanumérique, défilement désactivé, échelle entière, offset 0, 0 |
| Overscan | Marge en pourcentage, couleur du cadre, fond | 5 %, trait 1 px, blanc 255 sur noir 0 |
| Netteté | Vertical, horizontal, ou écran coupé en deux | Coupé en deux |
| Boîte | Côté, vitesse, couleur, fond | 160 px, 400 px/s sur chaque axe, blanc 255 sur noir 0 |
| Ratios | Cadre centré 4:3, 16:9, 21:9 ou 1:1 | 4:3, trait 1 px, blanc 255 sur noir 0 |

Limites de saisie :

| Réglage | De | À |
|---|---|---|
| Épaisseur, quand elle se règle | 1 px | 128 px |
| Vitesse, quand elle se règle | 1 px/s | 4000 px/s |
| Pas de la grille | 1 px | 1024 px |
| Case du damier | 1 px | 512 px |
| Côté de la boîte | 1 px | Plus petit côté de la sortie |
| Marge d’overscan | 0 % | 100 % |

**Grille.** Animée, elle défile à l’horizontale, à la verticale, en diagonale ou en croix. La diagonale et la croix vont vers l’un des quatre coins. En croix, il ne reste qu’une ligne verticale et une ligne horizontale, sans pas. Le motif revient de l’autre côté. Les coins sont masqués, un L de 64 px dans chaque coin, ou des repères de 32 px aux quatre coins et au milieu de chaque bord. L’épaisseur de ces marques est celle des traits.

**Ligne mobile.** Le sens est vertical, horizontal ou diagonal. En diagonale, la ligne se déplace vers l’un des quatre coins. Elle revient de l’autre côté.

**Barres.** Huit barres verticales de largeur égale, dans l’ordre blanc, jaune, cyan, vert, magenta, rouge, bleu, noir. En 100 %, chaque canal actif vaut 255 et chaque canal inactif vaut 0, avant conversion de plage. En 75 %, le blanc vaut 191, 191, 191, chaque canal actif vaut 191, chaque canal inactif vaut 0, et le noir vaut 0, avant conversion.

**Gris.** La rampe va du noir à gauche au blanc à droite. Si la largeur vaut 1, le pixel vaut 0 avant conversion. Sinon, le pixel de colonne `x` vaut `arrondi(x / (largeur - 1) × 255)` avant conversion. Les marches sont des bandes verticales égales. La marche `i` sur `n` vaut `arrondi(i / (n - 1) × 255)` avant conversion, avec `i` de 0 à `n - 1`. L’arrondi est au plus proche, et à la valeur supérieure en cas d’égalité.

**Géométrie.** Le cercle est centré. Son rayon est `plancher(min(largeur, hauteur) / 2) - 1`. La croix passe par le centre : une rangée ou une colonne sur une dimension impaire, les deux du milieu sur une dimension paire. Le cadre occupe les pixels du bord. Les L des coins font 64 px de long.

L’épaisseur est commune aux quatre éléments. Chaque pixel ajouté élargit le cercle et la croix de chaque côté du trait, pour qu’ils restent centrés. Avec une épaisseur de 4 px sur une dimension paire, la croix fait donc 8 px. Le cadre et les L s’épaississent vers l’intérieur.

**Netteté.** Les lignes font un pixel et alternent noir et blanc après conversion de plage. En écran coupé, la colonne `x` est verticale quand `x < largeur / 2`, et horizontale sinon.

**Boîte.** Le carré part du coin haut gauche. Sa vitesse est appliquée indépendamment sur X et sur Y. Il rebondit sur les bords.

**Ratios.** Le cadre est centré. Un trait d’un pixel dessine le plus grand rectangle de ce ratio qui tient dans la sortie.

**LED.** La taille du mur est `largeur de panneau × colonnes` par `hauteur de panneau × lignes`. Le côté d’un panneau va de 1 à 4096. Les colonnes et les lignes vont de 1 à 256.

Le contour suit les quatre bords de chaque panneau, à l’intérieur du panneau. Entre deux panneaux voisins, les deux contours se touchent et le trait paraît deux fois plus épais.

La numérotation est en série (1, 2, 3…, de gauche à droite puis de haut en bas), alphanumérique ou désactivée. En alphanumérique, la lettre est la colonne et le chiffre la ligne : A1, B1, puis A2 à la ligne suivante. Après Z vient AA. Le numéro est en haut à gauche du panneau, à 3 px du contour, dans la police sans empattement d’Android, lissée, en 18 px au plus. Il rapetisse jusqu’à 8 px pour tenir, et n’est pas dessiné s’il ne tient toujours pas.

Les lignes défilantes sont désactivées, horizontales, verticales, en diagonale ou en croix. Il y en a de 1 à 128, réparties également sur le mur. Leur couleur, leur épaisseur et leur vitesse se règlent ; les défauts sont une ligne blanche de 1 px à 50 px/s. « Par-dessus » les dessine sur tout le mur. « Intérieur » les fait passer derrière les contours et les numéros.

En 1:1, le pixel du mur `(wx, wy)` est écrit en `(wx + offsetX, wy + offsetY)` s’il est dans le tampon. Le reste du tampon vaut 0, 0, 0.

En échelle entière, chaque pixel du mur devient un bloc de N×N pixels de sortie. N est le plus grand entier, au moins 1, tel que le mur entier tienne dans la sortie. L’offset s’applique au bloc déjà agrandi. Si aucun N ne convient, ce placement est indisponible : le mur n’est pas dessiné et le panneau le dit.

En remplissage, les quatre coins du mur tombent sur les quatre coins de la sortie. Si la sortie fait plus d’un pixel, le pixel `(x, y)` copie le pixel du mur `(arrondi(x × (largeurMur - 1) / (largeurSortie - 1)), arrondi(y × (hauteurMur - 1) / (hauteurSortie - 1)))`. L’arrondi est au plus proche, et à la valeur supérieure en cas d’égalité. Une sortie d’un seul pixel copie le pixel 0, 0 du mur. Les curseurs d’offset sont ignorés.

L’offset peut être négatif. Ses curseurs vont de l’opposé de la dimension de sortie jusqu’à cette dimension.

## Texte superposé

Le texte se dessine par-dessus n’importe quelle mire. Un interrupteur l’affiche ou le masque.

| Réglage | Défaut | Limites |
|---|---|---|
| Chaîne, sur plusieurs lignes | « PATTERNCAST » / « DEV BY MAREG74 » | — |
| Taille | 48 px | 1 à 512 px |
| Couleur | Magenta 255, 0, 255 | — |
| Plaque et sa couleur | Active, noire | — |
| Fond sur les espaces | Actif | — |
| Ancre | Centre | Grille 3×3 |
| Marge | 32 px | 0 à 512 px |

La police est une matrice de 8×8 points incluse dans l’app, sans lissage. Chaque point est un carré de `max(1, taille / 8)` pixels, division entière : la taille change donc par paliers de 8 px. La police contient tous les caractères du clavier (majuscules, minuscules, chiffres, ponctuation), les lettres accentuées du français et des signes courants : « » ° € … – — × · ©. Les accents occupent les deux rangées du haut ; une majuscule accentuée est donc redessinée sur cinq rangées. L’apostrophe et les guillemets courbes s’affichent droits, et l’espace insécable compte comme un espace. Tout autre caractère s’affiche comme un carré plein.

La plaque est le rectangle de fond de chaque caractère. « Fond sur les espaces » règle à part le fond des espaces, même quand la plaque est désactivée. Le texte qui dépasse du tampon est coupé.

L’ancre et la marge se mesurent sur la sortie. Avec la mire LED, elles se mesurent sur le mur tel qu’il est affiché, échelle et offset compris ; en remplissage, sur la sortie entière.

## Bureau étendu

L’interrupteur du panneau écrit `0` ou `1` dans `force_desktop_mode_on_external_displays`. L’écriture exige `WRITE_SECURE_SETTINGS`, accordée une fois :

```
adb shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS
```

Sans cette autorisation, le panneau n’écrit rien. Il indique où trouver le réglage dans les options pour les développeurs, puis, si l’utilisateur ne le trouve pas, la commande ADB à copier. Un bouton revérifie l’autorisation. Après une écriture réussie, le routeur relit les écrans. Si la sortie ne change pas, le panneau demande de débrancher puis rebrancher le HDMI.

## Erreurs

Sans écran externe, la mire passe en plein écran sur l’écran principal. Le sélecteur de mode indique qu’aucune sortie n’est branchée. Si l’écran externe disparaît, ou si sa fenêtre ne s’ouvre pas, le repli est le même : les paramètres restent, et le panneau le dit. Tant qu’aucune des plusieurs sorties n’est désignée, aucune mire n’est envoyée.

Un mode refusé laisse le mode réel inchangé. Si le mode demandé n’est pas obtenu après 0,7 seconde, le panneau l’indique avec le mode conservé.

Une couleur saisie est ramenée entre 0 et 255. Une taille de panneau, un nombre de colonnes ou un nombre de lignes hors limites est refusé, et la valeur précédente reste.

Un préréglage sans nom est refusé. Le même nom remplace le préréglage existant. Si l’enregistrement échoue, le panneau le dit et la mire en cours continue.

Si le tampon du nouveau mode ne peut pas être alloué, l’app garde la dernière image valide et le signale.

## Tests

Les mires sont testées sans Android. Chaque test donne une taille, des paramètres et un instant, puis lit les pixels. Ils couvrent le blanc à 255 et à 235, le noir limité à 16, les huit barres, la rampe, les marches, l’alternance d’un pixel, le cadre sur les pixels du bord, l’épaisseur en géométrie, et le texte coupé. La position d’une ligne ou de la boîte à un instant donné est fixe.

Les tests LED vérifient l’origine en 0, 0, un offset de 10 pixels, le rognage, les pixels non couverts à 0, 0, 0, le plus grand N, le refus de l’échelle entière quand le mur ne tient pas, le remplissage jusqu’aux quatre bords, et le refus des dimensions hors limites.

Avec de faux écrans, les tests couvrent l’absence de sortie, une sortie, deux sorties sans choix, le débranchement, le mode refusé, le mode obtenu différent du mode demandé, l’aperçu coupé, l’écran du bas coupé et l’échange de la largeur et de la hauteur sur un écran tourné. Le bureau étendu est testé sur un faux stockage : sans autorisation rien n’est écrit et la commande ADB est produite ; avec autorisation la valeur passe de 0 à 1 et de 1 à 0.

La mémoire est testée pour créer, rappeler, remplacer, refuser un nom vide et supprimer. Un préréglage relu ne contient pas le bureau étendu. Rouvrir restaure le dernier état.

Une passe manuelle sur la Thor vérifie la mire sur le HDMI, l’aperçu sur l’écran du haut, les contrôles sur l’écran du bas, la coupure de l’aperçu, la coupure de l’écran du bas, le mode local, une demande de mode annoncé, le débranchement du HDMI, et un tampon 3840×2160 de 3840×2160 pixels.

## Hors v1

La navigation à la manette, l’export des préréglages et le dessin pendant que l’app est en arrière-plan sont hors de cette version.
