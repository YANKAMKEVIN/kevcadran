# Coffre à cadrans (kevcadran)

Casse-tête de serrurerie. Un coffre se ferme par des disques concentriques, découpés en secteurs qui
portent des symboles (soleil, lune, cauri, poisson, feuille, clé). On fait tourner un disque du doigt,
cran par cran ; des liens de laiton en entraînent d'autres, dans le même sens ou à l'envers. Le coffre
s'ouvre quand, sous chaque rayon doré, tous les disques montrent le symbole du rayon. Bako, le scarabée
serrurier, accompagne la partie.

« Coffre à cadrans » est un nom de travail : le nom public et l'icône restent à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevcadran/releases/latest/download/kevcadran.apk)

## Le jeu

- **Le geste** : on pose le doigt sur un disque et on tourne. Le disque avance par crans nets (un déclic
  à chaque cran) et les disques entraînés bougent avec lui pendant l'aperçu, surlignés en bleu avec leur
  sens ; les disques qui s'aligneraient s'allument en or. Rien n'est joué avant de lâcher ; revenir au
  point de départ annule. Un simple toucher avance d'un cran.
- **Le coup** : un disque tourné d'autant de crans qu'on veut. Tourner deux fois de suite le même disque
  ne compte qu'un coup.
- **Le ressort** : il permet un nombre de coups limité (l'idéal plus une marge). Le solveur en largeur
  donne le nombre idéal, qui fixe les étoiles : trois à l'idéal, deux à un coup près.
- **Les nouveautés**, annoncées à l'avance : liens croisés qui tournent à l'envers (niveau 11), disques
  grippés sans poignée, qu'on ne tourne que par un lien (niveau 21), deux rayons à aligner à la fois
  (niveau 31).

Les liens se lisent sans la couleur : tige pleine avec une pointe vers le disque entraîné, ou tige en
pointillé marquée d'un X quand elle tourne à l'envers. Chaque symbole a sa silhouette.

## Le parti pris

- aucune publicité, pas d'achat, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- annuler, l'indice et recommencer sont gratuits et sans limite ;
- une impasse (le ressort ne suffira plus) est signalée dès qu'elle se crée ;
- l'indice dit quel disque, de combien de crans, et pourquoi (il s'aligne, il en aligne plusieurs, il
  entraîne d'autres disques et se règle d'abord, ou il se retouche sans coûter de coup) ;
- un échec s'explique et s'annule d'un toucher.

Contenu : 60 coffres en 6 ateliers (l'échoppe du quartier, l'atelier de tissage, le comptoir du port,
la maison de la radio, la coopérative des pêcheurs, la salle des coffres). Les 4 premiers sont faits
main et apprennent une règle chacun ; les 56 suivants sont générés puis figés, tous revérifiés par le
solveur dans les tests. Ensuite, des coffres sans fin générés à la volée (hors du fil principal). Un
coffre-trésor et un sceau dans le carnet toutes les 10 victoires, et un coffre du jour, le même pour
tous, qui fait grandir une série.

## L'habillage : laiton gravé et velours

L'interface est faite de ce dont parle le jeu, la porte d'un coffre-fort doublée de velours :

- **Matière** : velours bordeaux au fond de tous les écrans (plus clair sous la lampe, lustre de fils
  couchés), plaques de laiton brossé découpées et rivetées, acier noirci où les chiffres sont frappés en
  ivoire, plaques d'ivoire gravé vissées pour les textes (réglages, carnet, fenêtres).
- **Lettrage** : Stardos Stencil (OFL, licence dans `composeResources/files/licences/`), le pochoir des
  plaques de coffre, pour le nom du jeu, les libellés, les titres et les chiffres ; Nunito pour le texte
  courant. Hors écriture latine, la police du système prend le relais (sauf le nom du jeu, en français).
- **Bouton** : une plaque de laiton avec une molette crantée à sa tête et son index ; les boutons à icône
  sont des molettes crantées ; les outils (annuler, indice, recommencer) sont des étiquettes de laiton
  pendues à une tringle, l'indice gravé d'un stéthoscope de perceur.
- **Verbe** : « Composer le code » lance le prochain niveau (traduit dans les 12 langues).
- **Mouvement** : à l'ouverture, les molettes de la combinaison roulent jusqu'au numéro du niveau ; au
  repos, la molette du bouton cranote d'un chiffre toutes les 4 secondes environ, rien ne se redessine
  entre deux crans, et tout est immobile quand les animations sont coupées (`LocalAnimated`).
- La barre « coffre dans N niveaux » est une barrette d'acier où chaque niveau gagné libère une goupille ;
  le compteur de coups est un compteur à rouleaux ; la consigne est gravée sur une plaque d'acier.

`ecrans/CapturesTest` (bureau) rend les écrans en PNG dans `composeApp/build/reports/captures/`
(portrait 360 x 800 dp, paysage 800 x 360, plusieurs langues).

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, solveur en largeur, générateur, campagne, sauvegarde, scène animée, géométrie du cadran, palette, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est en Kotlin pur : rotation
affichée de chaque disque (le cran « claque » avec un léger dépassement), entraînement décalé, ouverture
des pênes, géométrie du cadran et suivi du doigt (`DragTracker`) ; l'écran la lit à chaque image et ne
redessine que pendant une animation. La palette vit aussi dans `core`, où contrastes et daltonismes
sont testés. Les rotations d'un coffre tiennent en au plus 8⁵ positions : le solveur les parcourt en
largeur depuis la combinaison (chaque coup a son inverse) et chaque coffre n'a qu'une combinaison.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes (et variante de saison) et écrans de démarrage
```

Les 56 coffres générés de la route sont figés dans `core/.../campaign/FrozenLevels.kt` par l'outil de test
`FigerNiveaux` (`KEV_FIGER=1 ./gradlew :core:jvmTest --tests "*FigerNiveaux*"`).

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Fredoka et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
