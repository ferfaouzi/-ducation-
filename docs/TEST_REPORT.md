# Rapport de test

Version 1.5.0, 2 janvier 2027. Les lignes marquées d'un autre numéro de version n'ont pas été refaites. Tout ce qui suit a été réellement exécuté dans l'environnement de développement. **Aucun appareil réel et aucun enfant n'ont participé aux essais de la 1.5.0.**

## Résultats

| Série | Commande | Résultat |
|---|---|---|
| Moteur pédagogique, contenus, protocole | `:domain:test` | 99 réussis |
| Données, liaison TV-téléphone | `:app:testDebugUnitTest` (DataTest) | 16 réussis |
| « Mon école » | SchoolMathsTest, SchoolArabeTest, SchoolLanguesTest, SchoolEveilTest, SchoolPhoneTest | 11 réussis : les 138 chapitres faits en entier sur TV, un sur sept sur petit téléphone, avec des erreurs volontaires ; test d'une matière et rapport des parents |
| « Mon livre de lecture » | BookTest | 4 réussis : les 11 pages sur TV, 4 sur petit téléphone, chaque élément touché, bonnes et mauvaises réponses, progression sauvée |
| Classe virtuelle dans l'application | ClassTest | 4 réussis |
| Compréhension, professeur, cahier, photo entre téléphone et TV | ExtensionTest | 9 réussis, dont la frappe lettre par lettre dans le dictionnaire |
| Écrans TV 720p, 1080p, 4K | ScreensTvTest | 12 réussis |
| Écrans téléphone et tablette | ScreensTouchTest | 6 réussis, 6 sans objet (télécommande) |
| Parler, être corrigé | SpeakingTest | 1 réussi |
| Analyse statique | `:app:lintDebug` | 0 erreur, 23 avertissements |
| Sur Android TV 9 émulé, lecture du cahier | InkTest, 1.3.0 | 2 réussis |
| Sur Android TV 9 émulé, ouverture de tous les écrans | EveryScreenTest | réussi le 2 janvier 2027 avec la 1.5.0, 0 échec, écrans de « Mon école » compris. Ils ont répondu en 0,5 à 2,7 s sur cet émulateur lent, premier accueil en 29,5 s. Vitesse non mesurable : l'émulateur met plusieurs secondes par image, avec la 1.3.1 comme avec la 1.4.0 |
| Enregistrements ajoutés en 1.5.0 | relus par reconnaissance vocale | 303 contrôlés, ressemblance moyenne 0,94 ; mots très courts (« mis », « formes », « partis ») non vérifiables ainsi, à écouter |
| Enregistrements ajoutés en 1.4.0 | relus par reconnaissance vocale | 432 contrôlés, ressemblance moyenne 0,93 ; syllabes et lettres isolées non vérifiables ainsi, à écouter |
| Version optimisée 1.3.0 sur Android TV 9 émulé | installation par-dessus la version de développement, lancement, accueil | réussi |
| Version optimisée 1.3.1 sur Android TV 9 émulé | dictionnaire ouvert à la télécommande, « a », « s » tapés au clavier TV, recherche validée | réussi ; plus long arrêt de l'affichage pendant la frappe : moins d'une seconde, sur un émulateur lent |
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

## Classe intelligente (1.3.0)

- **Sens des mots** : chaque mot des contenus et chaque consigne écrite dans un écran a son sens ; les sens changent avec la phrase ; la question à trou ne cache que le mot demandé. Contrôle de présence, pas de justesse : un enseignant doit relire.
- **Écrans** : ouvrir « Je comprends », une fiche, revenir à la leçon ; mot cherché remis en révision le lendemain ; les trois modes.
- **Cahier** : photos fabriquées avec angle, ombre, flou, lignes. Les photos sombres, floues, coupées, trop loin ou vides sont refusées. 13 lettres isolées sur 13 lues. Avec de la cursive très déformée et des lignes, 6 phrases sur 12 : l'application dit alors qu'elle n'est pas sûre et ne compte pas de faute.
- **Vrai moteur sur Android TV 9 émulé** : « Je mange une pomme. » lu correctement, page vide refusée. 139 s par ligne sans accélération matérielle, sans rapport avec un appareil réel.
- **Téléphone et TV** : demande, refus d'une photo floue, nouvelle photo, résultat et image de plus de 64 Ko reçus. Une seule machine, photo remplacée par une image connue.
- **Voix** : 2 487 enregistrements de la classe relus par le moteur vocal, 10 à réécouter.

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

Deuxième panne, 1er janvier 2027, version 1.3.0, signalée par Faouzi avec deux photos : l'application se ferme pendant la frappe dans le dictionnaire parlant. Sur Android TV 9 émulé, la même version a cessé de répondre dans cet écran dès les premières lettres ; la pile du fil de l'affichage montrait la recherche du dictionnaire. Android ferme une application qui ne répond plus pendant cinq secondes. La fermeture elle-même sur la TV de Faouzi n'a pas laissé de journal que nous ayons lu : la cause est donc déduite de cette reproduction. `EveryScreenTest` mesure maintenant aussi le plus long arrêt de l'affichage sur chaque écran.

## Défauts trouvés par ces tests et corrigés

- 1.3.1 : la recherche du dictionnaire, les réponses du professeur et la préparation des séances se faisaient sur le fil de l'affichage. Le champ de recherche sortait aussi de l'écran quand une fiche s'ouvrait.

- 1.3.0 : trouvé en regardant la version optimisée sur Android 9 : « lettre » voulait dire رسالة (courrier) même dans « la lettre A », et « je parle » était traduit à la 3e personne. Les verbes de tous les textes ont ensuite été relus dans leur phrase par Claude, pas par un enseignant.
- 1.3.0 : chercher « قط » dans le dictionnaire donnait « chats » avant « le chat ». Les pluriels sont maintenant signalés.
- 1.3.0 : les consignes du cahier étaient expliquées mot à mot, sans traduction de la phrase entière.
- 1.3.0 : le modèle de lecture était exclu du dépôt ; la version construite par GitHub ne l'aurait pas contenu.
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

- une vraie photo de cahier, une vraie écriture d'enfant, l'appareil photo lui-même, deux vrais appareils reliés ;
- la classe virtuelle avec un enfant, et la durée réelle d'une séance ;
- micro réel, casque Bluetooth, micro de télécommande, micro USB ;
- vitesse et mémoire sur un appareil réel ;
- voix d'enfants ;
- voix arabe et service vocal du système ;
- lecture d'écran TalkBack avec une personne.

## Validation pédagogique

| Élément | Créé | Contrôle automatique | Relecture humaine |
|---|---|---|---|
| 189 leçons, 221 mots, 70 phrases | oui | cohérence, traductions et audios présents | **à faire par un enseignant tunisien** |
| 13 séances de classe, et les séances de vocabulaire assemblées | oui | validateur, séances jouées en entier | **à faire par un enseignant tunisien** |
| Traductions arabes et aide en tunisien | oui | présence | **à faire** |
| 4 708 enregistrements | oui | 2 487 relus par le moteur, 10 à réécouter | **à faire, surtout les sons isolés** |
| Statut du programme | 5 leçons alignées, 184 complémentaires, 0 officielle | affiché dans l'application | **à faire** |
