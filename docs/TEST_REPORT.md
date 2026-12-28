# Rapport de test

Version 1.0.0, 28 décembre 2026. Tout ce qui suit a été réellement exécuté dans l'environnement de développement. **Aucun téléphone, aucune TV et aucun enfant réels n'ont participé.**

## Résultats

| Série | Commande | Résultat |
|---|---|---|
| Moteur pédagogique, contenus, protocole | `:domain:test` | 33 réussis |
| Données, liaison TV-téléphone | `:app:testDebugUnitTest` (DataTest) | 14 réussis |
| Écrans TV 720p, 1080p, 4K | ScreensTvTest | 12 réussis |
| Écrans téléphone et tablette | ScreensTouchTest | 6 réussis, 6 sans objet (télécommande) |
| Parler, être corrigé | SpeakingTest | 1 réussi |
| Analyse statique | `:app:lintDebug` | 0 erreur, 13 avertissements |
| Sur Android 11 émulé (téléphone) | `adb shell am instrument` | 4 réussis |
| Sur Android TV 11 émulé (1080p) | parcours manuel à la télécommande | réussi après correction |
| GitHub Actions | tests, lint et APK optimisé | réussi le 28 décembre 2026 (run 52371743000) ; partie « clé de signature » non testée |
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

## Précision vocale

Mesurée sur ordinateur avec des voix de synthèse adultes : 80 mots avec article sur 116 reconnus exactement. Ce n'est pas une mesure sur des enfants.

## Défauts trouvés par ces tests et corrigés

- **Sur Android TV émulé, la sélection restait prisonnière du champ « Prénom »** : un enfant n'aurait pas pu dépasser son profil. Corrigé dans tous les champs de saisie, avec un test pour chacun.
- Deux demandes simultanées au premier lancement créaient deux identifiants : le téléphone n'était plus reconnu par la TV.
- Reprise de la liaison : l'ancienne connexion fermait la nouvelle.
- Défilement TV qui cachait un contenu ; touches Espace et Effacer absentes du clavier TV.

## Non testé

- micro réel, casque Bluetooth, micro de télécommande, micro USB ;
- vitesse et mémoire sur un appareil réel ;
- voix d'enfants ;
- voix arabe et service vocal du système ;
- lecture d'écran TalkBack avec une personne.

## Validation pédagogique

| Élément | Créé | Contrôle automatique | Relecture humaine |
|---|---|---|---|
| 167 leçons, 220 mots, 70 phrases | oui | cohérence, traductions et audios présents | **à faire par un enseignant tunisien** |
| Traductions arabes et aide en tunisien | oui | présence | **à faire** |
| 1 837 enregistrements | oui | 622 phrases relues par le moteur, 12 à réécouter | **à faire, surtout les sons isolés** |
| Statut du programme | 5 leçons alignées, 162 complémentaires, 0 officielle | affiché dans l'application | **à faire** |
