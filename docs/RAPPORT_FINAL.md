# Rapport final, version 1.5.0

Les essais ont eu lieu sur ordinateur et sur émulateur. La 1.2.1 s'ouvre sur la TV de Faouzi (Android 9) ; la 1.3.0 s'y ouvre aussi, mais s'est fermée pendant la frappe dans le dictionnaire. **La correction (1.3.1), la 1.4.0 et la 1.5.0 n'ont été essayées que sur ordinateur et émulateur, jamais avec un enfant.** Détail des preuves : [TEST_REPORT](TEST_REPORT.md).

## A. Terminé et testé

Tests automatiques ou émulateur.

| Fonction | Statut |
|---|---|
| Démarrage sans compte, français, arabe, changement de sens de lecture | TERMINÉ ET TESTÉ |
| « Mon école » : 138 chapitres, 9 matières, 1re à 6e année, avec correction | TERMINÉ ET TESTÉ, non relu par un enseignant |
| 189 leçons, 22 jeux, exercices, progression, badges | TERMINÉ ET TESTÉ |
| « Mon livre de lecture » : 11 pages des unités 1, 3, 4 et 6 ([LIVRE](LIVRE.md)) | TERMINÉ ET TESTÉ ; relecture par un enseignant et écoute des syllabes : À FAIRE ; autres unités : ABSENTES |
| Feuille de cahier en plein écran, marge selon la langue | TERMINÉ ET TESTÉ (captures TV et téléphone) |
| Navigation à la télécommande, 720p à 4K | TERMINÉ ET TESTÉ (écrans simulés et émulateur Android TV) |
| Reconnaissance vocale hors ligne | TERMINÉ ET TESTÉ avec des enregistrements ; micro réel : IMPLÉMENTÉ, NON TESTÉ |
| Correction pédagogique sans score inventé | TERMINÉ ET TESTÉ |
| Répétition espacée, parcours adapté, petit test de niveau | TERMINÉ ET TESTÉ |
| Sauvegarde, restauration, import de packs, code parental | TERMINÉ ET TESTÉ |
| Liaison TV-téléphone chiffrée | TERMINÉ ET TESTÉ sur une seule machine ; deux appareils : IMPLÉMENTÉ, NON TESTÉ |
| Rapport PDF français et arabe | TERMINÉ ET TESTÉ (fichier produit) |

### Classe intelligente (1.3.0)

| Fonction | Statut |
|---|---|
| Sens de chaque mot en arabe, trois modes, fiche complète, question à trou avec réponse modèle | TERMINÉ ET TESTÉ (écrans simulés), glossaire non relu par un enseignant |
| Dictionnaire parlant | TERMINÉ ET TESTÉ ; recherche vocale en arabe NON DISPONIBLE |
| Gestes des lettres, copies, dictées, sujets d'écriture | TERMINÉ ET TESTÉ (écrans simulés) |
| Lecture de la photo du cahier | IMPLÉMENTÉ, testé sur des images fabriquées ; vraie photo et vraie écriture d'enfant : NON TESTÉ |
| Téléphone comme appareil photo de la TV | TERMINÉ ET TESTÉ sur une seule machine, photo simulée ; deux appareils : NON TESTÉ |
| « Je demande au professeur », 9 demandes | TERMINÉ ET TESTÉ avec des textes connus ; micro réel : NON TESTÉ |
| 10 histoires, 12 leçons de réflexion | TERMINÉ ET TESTÉ, contenu non relu |
| Dialogue et résumé séparés pour chaque histoire, 15 thèmes complets | PARTIEL |
| Mathématiques, encyclopédie, laboratoire, histoires qui se parlent, webcam USB sur TV | À FAIRE |

Détail : [CLASSE_INTELLIGENTE](CLASSE_INTELLIGENTE.md).

### Classe virtuelle (1.1.0, puis 13 séances en 1.2.0)

| Fonction | Statut |
|---|---|
| Treize séances complètes, 10 phases, 5 niveaux d'aide, 12 demandes de l'enfant | TERMINÉ ET TESTÉ (moteur et écrans simulés), contenu non relu par un enseignant |
| Professeur animé, tableau, sous-titres, arabe ou tunisien, voix de femme et d'homme | TERMINÉ ET TESTÉ |
| Mouvement de la bouche | PARTIEL : suit le volume de la voix, pas la forme de chaque son |
| Séances de vocabulaire assemblées depuis les leçons | IMPLÉMENTÉ, contenu non relu |
| Carnet de progrès, compétences à 4 états | TERMINÉ ET TESTÉ ; son PDF utilise le même générateur que le rapport du parent, le bouton lui-même n'a pas été essayé |
| Réglages parent, remise à zéro, import de séances | TERMINÉ ET TESTÉ |
| Parler au professeur avec un vrai micro | IMPLÉMENTÉ, NON TESTÉ sur un appareil réel |
| Autres sons, familles de textes, dictée, niveau 9 (écrire) avec le professeur | À FAIRE |
| Question libre à une IA | NON DISPONIBLE |

Détail : [CLASSE_VIRTUELLE](CLASSE_VIRTUELLE.md).

## B. Partiel ou non testé

| Fonction | Statut | Précision |
|---|---|---|
| Diagnostic du micro | IMPLÉMENTÉ, NON TESTÉ | écran testé, matériel non |
| Import de PDF | PARTIEL | texte lu à partir d'Android 15 ; avant, l'adulte recopie depuis la page affichée |
| Import d'image | PARTIEL | image affichée, texte à recopier |
| Tracé des lettres dans les leçons | PARTIEL | vérifie que la lettre est couverte ; l'ordre des traits est montré, pas contrôlé |
| Voix arabe | NÉCESSITE CONFIGURATION | voix arabe à installer dans Android |
| Service vocal du système | NÉCESSITE CONFIGURATION | accord du parent |
| GitHub Actions | TERMINÉ ET TESTÉ | la version signée avec votre clé reste à configurer |
| Publication | NÉCESSITE CONFIGURATION | l'APK livré est optimisé et signé avec une clé d'essai ; créer votre clé avant de publier |
| Leçons créées par l'adulte | PARTIEL | lues par la voix du système |

## C. Non réalisé

| Fonction | Statut |
|---|---|
| Conversation avec une IA en ligne, traduction libre | NON DISPONIBLE |
| Analyse phonétique des sons | NON DISPONIBLE |
| Recherche vocale en arabe | NON DISPONIBLE |
| Leçons propres aux niveaux 8 et 10 | À FAIRE |
| Lecture automatique d'une page de livre en photo | À FAIRE |
| Synchronisation entre appareils, téléchargement de modules | À FAIRE |

## D. Hors ligne
Tout ce qui figure en A, voix française et reconnaissance comprises.

## E. En ligne
Aucune fonction n'exige Internet et l'application ne contacte aucun serveur.

## F. Moteur vocal
sherpa-onnx 2.0.4 avec le modèle français Zipformer du 14 avril 2023, inclus dans l'APK.

## G. Limites de la reconnaissance
Sur des voix de synthèse adultes, 80 mots avec article sur 116 reconnus exactement. Moins sûr sur les mots très courts, inconnu sur les enfants. Désactivé sous 1,4 Go de mémoire. Depuis la 1.2.1, le moteur vocal tourne dans un processus séparé (`:voix`, `VoiceService`), chargé seulement pendant une écoute. S'il s'arrête, l'application reste ouverte. Après deux arrêts sur un appareil, il n'est plus relancé tout seul ; le diagnostic du microphone permet de réessayer. La reconnaissance d'une vraie voix à travers ce nouveau processus n'a pas encore été essayée.

## H. Limites de la correction
Elle compare des mots reconnus, elle ne mesure pas l'articulation. Le doute n'est jamais compté comme une faute. Voir [PRONUNCIATION_LIMITATIONS](PRONUNCIATION_LIMITATIONS.md).

## I et J. Micro et Android TV
Voir la matrice de [ANDROID_TV_COMPATIBILITY](ANDROID_TV_COMPATIBILITY.md). L'application a été parcourue à la télécommande sur un émulateur Android TV 11 en 1080p, du premier lancement à une leçon.

## K. Tests
Voir [TEST_REPORT](TEST_REPORT.md).

## L. Bugs connus
Aucun bug reproductible connu. À surveiller : 12 phrases dont la voix est à réécouter, sons isolés non contrôlés à l'oreille, vitesse de la reconnaissance sur une TV box lente.

## M. Contenus créés

| Demandé | Livré |
|---|---|
| 26 lettres | 26 |
| 10 leçons phonétiques | 20 sons, plus 10 leçons de syllabes |
| 150 mots | 221, et un glossaire de 1 253 formes et 159 expressions |
| 60 phrases | 70 |
| 15 textes | 25 |
| 10 leçons de grammaire | 12, plus 8 de conjugaison |
| 10 dialogues | 12 |
| 10 types de jeux | 22 jeux |
| Cartes, drapeaux, capitales | Tunisie, Afrique, Europe, monde, 195 pays, 24 gouvernorats |

## N. Programme tunisien
0 leçon officielle, 5 alignées sur un document du Ministère, 184 à relire par un enseignant. Le programme de 3e année n'a pas pu être récupéré. Les 138 chapitres de « Mon école » sont aussi à relire. Voir [TUNISIAN_CURRICULUM](TUNISIAN_CURRICULUM.md).

## O. Sécurité
Aucun compte, traceur, publicité ni clé. La voix reste sur les appareils. Conformité légale non vérifiée. Voir [SECURITY_PRIVACY](SECURITY_PRIVACY.md).

## P. Taille
APK optimisés (1.5.0) : 190 Mo (arm64), 189 Mo (armv7), 224 Mo (universel). Le modèle vocal en représente environ 130.

## Q, R et S. Compilation, fichiers, installation
Voir [BUILD_AND_INSTALL](BUILD_AND_INSTALL.md).

## T. Suite
Voir [ROADMAP](ROADMAP.md).

## Audit de départ

Aucun projet n'a été fourni : l'application a été créée entièrement.

| Élément | État de départ | Choix | Priorité restante |
|---|---|---|---|
| Interface | inexistante | Compose, 10 thèmes | faible |
| Android TV | inexistant | même APK, focus testé | essai réel, haute |
| Microphone | inexistant | 5 modes et diagnostic | essai réel, haute |
| ASR | inexistant | moteur local | voix d'enfants, haute |
| Prononciation | inexistante | comparaison de mots, doute assumé | moyenne |
| TTS | inexistant | 2 746 enregistrements, synthèse en secours | écoute humaine, moyenne |
| Hors ligne | inexistant | tout est inclus | faible |
| Contenu tunisien | aucun document fourni | contenu original étiqueté | relecture, haute |
| Sécurité | inexistante | aucun serveur | avis juridique avant diffusion |
| Tests | inexistants | 66 tests et 4 sur Android | moyenne |
| Build APK | inexistant | Gradle, workflow | clé de signature |

## Critères d'acceptation

| N° | Critère | État |
|---|---|---|
| 1 | L'APK s'installe | oui, sur émulateur |
| 2 | Android TV ou émulateur TV | oui, sur émulateur Android TV 11 ; vraie TV à essayer |
| 3 | Sans compte | oui |
| 4 | Arabe et français | oui |
| 5, 6 | Lettres, sons, images | oui |
| 7 | Audio | oui, lecture vérifiée sur émulateur ; écoute humaine à faire |
| 8, 9 | Leçons utilisables, progression sauvée | oui |
| 10 | Micro du téléphone | **à vérifier sur un vrai téléphone** |
| 11 | Diagnostic du micro | oui, à vérifier sur du matériel |
| 12 | Reconnaissance dans un mode testé | oui, avec des enregistrements |
| 13 | Correction sans résultat inventé | oui |
| 14, 15 | Exercices et textes | oui |
| 16 | Télécommande | oui, sur émulateur Android TV |
| 17 | Hors ligne | oui |
| 18 | Monde | oui |
| 19 | Traduction de base | oui, dictionnaire intégré |
| 20 | Espace parent | oui |
| 21 | Aucun bouton fictif | aucun connu |
| 22, 23, 24 | Documentation, code, compilation | oui |
| 25 | Données protégées | oui, sans audit juridique |
