# Dara (kevdara)

Le dara, le jeu d'alignement du Sahel joué depuis des siècles dans le sable ou sur une planche de
trous : chacun pose ses douze pions sans jamais en aligner trois, puis on les fait glisser d'un trou ;
aligner exactement trois prend un pion d'en face, et qui tombe à deux pions a perdu. Kalo, un petit
calao, accompagne la partie.

« Dara » est un nom de travail : le nom public reste à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevdara/releases/latest/download/kevdara.apk)

## Le parti pris

- aucune publicité, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- revenir sur son coup, l'indice et recommencer sont gratuits et sans limite ; l'indice montre un trou
  et dit pourquoi (prendre, parer une menace, préparer deux lignes…), sans jouer à ta place ;
- un échec s'explique en une phrase (la règle à retenir) et la même partie se rejoue d'un toucher ;
- la couleur n'est jamais seule : nos pions sont des galets ronds cerclés, ceux d'en face des pions
  carrés marqués d'une croix, et la palette est vérifiée pour les trois daltonismes ;
- l'adversaire calcule hors du fil de l'écran, avec une limite de temps : l'écran ne se fige jamais.

Contenu :

- un tutoriel en trois leçons jouées (aligner trois en un glissé, exactement trois, la pose) ;
- une campagne de 60 défis en 6 étapes : problèmes « prends un pion » ou « gagne la partie » en 1, 2
  ou 3 coups (solution unique vérifiée par le solveur), et deux parties complètes par étape contre un
  adversaire, toutes vérifiées gagnables en jouant bien ; puis des défis sans fin ;
- quatre adversaires à caractère : Issa (débutant, il pousse un peu au hasard), Awa (elle prend dès
  qu'elle peut), Tonton Seydou (deux coups d'avance), Mama Mariama (la championne) ;
- la partie à deux sur le même téléphone ;
- un coffre et un nouveau plateau toutes les 10 victoires, les nouveautés annoncées à l'avance, un
  problème du jour qui fait grandir une série ;
- un hasard vérifiable : chaque partie a son numéro, affiché à la fin, qui la rejoue à l'identique.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, adversaires alpha-bêta, solveur, générateur, campagne, sauvegarde, scène animée, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Tous les problèmes sont vérifiés par le solveur (solution unique) et toutes les parties complètes de
la campagne sont gagnées dans les tests par un joueur qui voit six demi-coups.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, adversaires, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes et écrans de démarrage
```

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
