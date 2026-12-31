# Rapport de test

Version 1.1.0, 31 décembre 2026. Les lignes marquées 1.0.0 datent du 28 décembre et n'ont pas été refaites. Tout ce qui suit a été réellement exécuté dans l'environnement de développement. **Aucun téléphone, aucune TV et aucun enfant réels n'ont participé.**

## Résultats

| Série | Commande | Résultat |
|---|---|---|
| Moteur pédagogique, contenus, protocole | `:domain:test` | 53 réussis, dont 20 pour la classe virtuelle |
| Données, liaison TV-téléphone | `:app:testDebugUnitTest` (DataTest) | 15 réussis |
| Classe virtuelle dans l'application | ClassTest | 4 réussis |
| Écrans TV 720p, 1080p, 4K | ScreensTvTest | 12 réussis |
| Écrans téléphone et tablette | ScreensTouchTest | 6 réussis, 6 sans objet (télécommande) |
| Parler, être corrigé | SpeakingTest | 1 réussi |
| Analyse statique | `:app:lintDebug` | 0 erreur, 17 avertissements |
| Sur Android 11 émulé (téléphone), 1.0.0 | `adb shell am instrument` | 4 réussis |
| Sur Android TV 11 émulé (1080p), 1.0.0 | parcours manuel à la télécommande | réussi après correction |
| GitHub Actions | tests, lint et APK optimisé | réussi le 31 décembre 2026 (run 52993346640) ; partie « clé de signature » non testée |
| Compilation | `assembleDebug`, `assembleRelease` | réussies |

## Ce que ces tests vérifient

- **Écrans** (Robolectric, 6 configurations, français et arabe) : 55 écrans et étapes s'affichent, chaque bouton porte un nom, un élément est toujours sélectionné sur TV, 260 touches de télécommande au hasard sans blocage, une leçon entière du début à la fin avec progression sauvée.
- **Données** : progression, badges, sauvegarde et restauration, import de packs, code parental, suppression d'un enfant.
- **Liaison** : appairage par code et par QR, coupure et reprise répétées 40 fois, sur le réseau interne de la machine. Pas testée entre deux vrais appareils ni sur un vrai Wi-Fi.
- **Parole** : réussite, son confondu, doute, silence et absence de micro donnent chacun le bon écran. La voix y est remplacée par un texte connu.
- **Moteur vocal réel**, sur Android 11 émulé : « la pomme » et « Mimi est un petit chat. » reconnus exactement ; un autre mot attendu est refusé ; un silence n'est pas pris pour de la parole. L'émulateur, sans accélération matérielle, a mis environ 4 minutes par phrase : **ce temps ne dit rien de la vitesse sur un appareil réel, qui reste à mesurer.**
- **Version optimisée** (celle livrée), sur Android 11 émulé : installation, choix de la langue, profil, niveau, accueil, trois étapes de la première leçon, demande d'autorisation du micro, message de silence, moteur vocal chargé en mémoire (330 Mo pour l'application). La reconnaissance d'une phrase n'a été faite que dans la version de développement, qui a le même code non réduit.
- **Android TV émulé**, avec la version optimisée et les seules touches de télécommande : lancement depuis l'entrée TV, langue, profil, clavier TV, niveau, accueil, première leçon jusqu'à l'étape du micro, autorisation, écoute, message de silence. L'image TV disponible est en x86 : l'APK a été construit pour ce processeur avec le même code.
- **Contraste** : au moins 4,5:1 sur les 10 thèmes.

## Classe virtuelle

- **Moteur** : séances entières avec réussite, erreurs, doutes, silences ou micro absent ; 5 niveaux d'aide ; faute connue (« un poule »), réponse partielle, réponse dite autrement ; 12 demandes de l'enfant ; pause et reprise ; doubles appuis ; des milliers d'actions au hasard sans état bloqué. Chaque phrase du professeur a sa traduction et ses deux voix.
- **Les 13 séances** (1.2.0) : chacune est jouée en entier par le moteur ; chaque réponse prévue, réponse partielle et faute connue est soumise au correcteur, qui doit la juger comme prévu ; les séances forment une seule suite. Les écrans les plus chargés ont été regardés sur une TV 720p et un petit téléphone simulés. Les essais sur émulateur ci-dessous datent de la 1.1.0 et n'ont pas été refaits.
- **Dans l'application, écrans simulés** : la séance « Le son OU » du début au diplôme sur une TV 1080p, avec la seule touche OK et le micro refusé ; quitter puis reprendre au même endroit ; correction à voix haute avec silence, « je n'ai pas compris », « un poule », « poule », « c'est une poule » (la voix y est remplacée par un texte connu) ; le prénom dit par l'enfant n'est ni enregistré ni exporté ; remise à zéro.
- **Mise à jour**, sur Android 11 émulé (téléphone) : profil créé dans la version 1.0.0, version 1.1.0 installée par-dessus, profil et niveau gardés ; page de la classe, entrée en classe, passage en paysage sans plantage.
- **Android TV 11 émulée**, 1080p, avec les seules touches de télécommande et le son réellement lu par Android : installation par-dessus la 1.0.0, premier démarrage, profil, accueil, page de la classe, début de la séance « Le son OU », mise en veille puis réveil : la séance est en pause, et OK la reprend. L'APK livré diffère de celui essayé par deux retouches : une protection contre un appui trop rapide sur « Parler », et la taille des réponses au tableau.
- **Voix** : 2 347 enregistrements des deux voix relus par le moteur vocal, 10 à réécouter (`audio_check_classe.json`). 7 mots trop flous avec la voix d'homme sont dits par la voix de femme.

## Précision vocale

Mesurée sur ordinateur avec des voix de synthèse adultes : 80 mots avec article sur 116 reconnus exactement. Ce n'est pas une mesure sur des enfants.

## Premier essai sur une vraie TV

TV ECON M387_QL, Android 9, 31 décembre 2026, par Faouzi. L'accueil et « Parler » s'affichaient, puis l'application se fermait en ouvrant « Bonjour ! ». Reproduit sur Android TV 9 émulé : `\p{IsArabic}` est refusé par les expressions régulières d'Android 9 (`PatternSyntaxException`). Les tests sur ordinateur et l'émulateur Android 11 l'acceptaient. Un nouveau test, `EveryScreenTest`, ouvre tous les écrans sur le système Android lui-même.

## Défauts trouvés par ces tests et corrigés

- Classe (1.2.0) : « poisson » dit pour « un poisson » était compté comme une réponse entière. Trouvé en soumettant au correcteur toutes les réponses prévues ; l'enfant est maintenant félicité puis invité à ajouter le petit mot.
- Classe (1.2.0) : étiquettes du tableau coupées sur un petit téléphone, et touche d'effacement coupée sur une TV 720p.
- Classe : après une pause, OK remettait la séance en pause sans fin sur TV. Trouvé par GitHub Actions, reproduit, corrigé, puis 18 séances entières rejouées avec des tirages différents, toutes finies.
- Le professeur saluait sans s'arrêter et faisait travailler l'appareil en continu. Un geste dure maintenant moins de trois secondes.
- Classe : après une réponse, la sélection de la télécommande tombait sur « Pause » ; elle revient sur « Continuer ».
- Une image pouvait rester à l'écran quand la suivante la remplaçait (défaut déjà présent dans la version 1.0.0).
- **Sur Android TV émulé, la sélection restait prisonnière du champ « Prénom »** : un enfant n'aurait pas pu dépasser son profil. Corrigé dans tous les champs de saisie, avec un test pour chacun.
- Deux demandes simultanées au premier lancement créaient deux identifiants : le téléphone n'était plus reconnu par la TV.
- Reprise de la liaison : l'ancienne connexion fermait la nouvelle.
- Défilement TV qui cachait un contenu ; touches Espace et Effacer absentes du clavier TV.

## Non testé

- la classe virtuelle avec un enfant, et la durée réelle d'une séance ;
- micro réel, casque Bluetooth, micro de télécommande, micro USB ;
- vitesse et mémoire sur un appareil réel ;
- voix d'enfants ;
- voix arabe et service vocal du système ;
- lecture d'écran TalkBack avec une personne.

## Validation pédagogique

| Élément | Créé | Contrôle automatique | Relecture humaine |
|---|---|---|---|
| 167 leçons, 220 mots, 70 phrases | oui | cohérence, traductions et audios présents | **à faire par un enseignant tunisien** |
| 13 séances de classe, et les séances de vocabulaire assemblées | oui | validateur, séances jouées en entier | **à faire par un enseignant tunisien** |
| Traductions arabes et aide en tunisien | oui | présence | **à faire** |
| 2 746 enregistrements | oui | 622 phrases relues par le moteur, 12 à réécouter | **à faire, surtout les sons isolés** |
| Statut du programme | 5 leçons alignées, 162 complémentaires, 0 officielle | affiché dans l'application | **à faire** |
