# Ma classe virtuelle

Module ajouté à l'application existante, dans le même APK (version 1.1.0). Rien n'a été retiré. Les 167 leçons sont restées identiques, vérifié par comparaison du fichier de contenu avant et après.

## Les 13 séances, dans l'ordre

| | Séance | Ce que l'enfant apprend |
|---|---|---|
| 1 | Le son OU | loup, roue, poule, boule |
| 2 | Je me présente | nom, âge, ville |
| 3 | Le son ON | « Le mouton est dans la maison. » |
| 4 | Le son AN | an ou en, « L'éléphant mange une orange. » |
| 5 | Le son IN | in ou ain, « Le lapin mange du pain. » |
| 6 | Le son OI | « L'oiseau regarde le poisson. » |
| 7 | Le son CH | « Le chat est sur la chaise. » |
| 8 | Ma famille | mon, ma, « Voici ma famille. » |
| 9 | Mon cartable et ma classe | il y a, demander avec « s'il te plaît » |
| 10 | Au marché | je voudrais, c'est combien ? |
| 11 | Je lis : Lina et son chat | lire quatre phrases et répondre |
| 12 | Ma première dictée | quatre mots, deux phrases, majuscule et point |
| 13 | J'écris mon premier texte | trois phrases, puis copie au cahier |

Dans « Ma famille », l'enfant peut inventer une famille ; rien de ce qu'il dit n'est gardé.

## 1. Audit de l'existant

| Besoin du cahier des charges | Avant | Décision |
|---|---|---|
| Voix française, vitesse, hors ligne | présent, une voix de femme | réutilisé ; voix d'homme ajoutée |
| Micro, reconnaissance hors ligne, silence, annulation, téléphone comme micro | présent | réutilisé tel quel |
| Comparaison des mots dits, doute jamais compté comme faute | présent | réutilisé |
| Mots, images, arabe et tunisien, sons, dialogues, textes | présent | réutilisé |
| Répétition espacée, profils, sauvegarde, code parental, export | présent | réutilisé |
| Navigation à la télécommande, 10 thèmes dont « Tableau vert » | présent | réutilisé |
| Professeur | une image fixe et une recherche de mot | **manquait** : personnage animé qui mène une séance |
| Séance guidée avec états, aides graduées, reprise | des exercices l'un après l'autre | **manquait** |
| Réponses partielles, fautes connues, réponses dites autrement | non | **manquait** |
| Demandes de l'enfant (« Je n'ai pas compris ») | non | **manquait** |
| Carnet par domaine, compétences à 4 états | rapport pour le parent seulement | **manquait** |

Côté pédagogie : les leçons vérifient et entraînent, mais personne n'expliquait. La classe ajoute l'explication, le modèle, la reformulation et le dialogue avant l'exercice.

## 2. Architecture

```
contenu JSON (classes, classPhrases)
        │
ClassroomEngine (domain, sans Android)  ←  AnswerJudge, ChildRequest, QuizGenerator
        │ états, phrase à dire, tableau, activité
ClassroomViewModel (app)  ─ Speaker (voix) ─ SpeechCoach (micro) ─ ProgressRepository
        │
ClassroomScreen : TeacherFigure, tableau, sous-titres, commandes
```

- **Machine à états** : les 19 états demandés (`IDLE` à `COMPLETED`). Chaque phrase porte un numéro : une fin de lecture en retard ou un double appui est ignoré. « Continuer » fait avancer depuis n'importe quel état.
- **Correction** : `AnswerJudge` distingue réponse juste, juste autrement, partielle, compréhension, vocabulaire, grammaire, lecture, prononciation possible, doute, bruit, silence, micro indisponible. Les quatre derniers ne comptent jamais comme une erreur.
- **Cinq niveaux** : indice, modèle, autre explication, exercice simplifié, puis la même compétence avec un autre exemple avant le résumé.
- **Quiz** : `QuizGenerator` fabrique les 24 types d'activités avec les mots, sons, textes et dialogues existants.
- **Moteurs remplaçables** : la voix est derrière `TextToSpeechEngine` et la reconnaissance derrière `SpeechCoach` (moteur local, service du système, téléphone compagnon). Il n'y a pas d'IA en ligne ; ces interfaces permettraient d'en ajouter une sans toucher au moteur de séance.
- **Progrès** : même base de données, sans migration. Une séance partage la table des leçons, une activité la table des essais (`kind = "class"`).

## 3. Fichiers

Créés : `domain/…/Classroom.kt`, `QuizGenerator.kt`, `Notebook.kt`, `ClassroomTest.kt` ; `app/…/ui/ClassroomViewModel.kt`, `ui/TeacherFigure.kt`, `ui/screens/Classroom.kt`, `ui/screens/Notebook.kt`, `ClassTest.kt` ; `tools/content/classe.py`, `tools/class_voice.py`, `tools/improve_voice.py` ; `assets/audio_m/`, `assets/content/voice.json` ; `docs/CLASSE_VIRTUELLE.md`, `AJOUTER_UNE_SEANCE.md`, `MANUEL_FR.md`, `MANUEL_AR.md`.

Modifiés : `Content.kt` (champs et validateur), `Speaker.kt` (choix de la voix), `Settings.kt`, `Db.kt` (requêtes d'effacement, même schéma), `Repositories.kt`, `Root.kt`, `Home.kt`, `Parent.kt`, `Start.kt`, `Components.kt`, `tools/build_content.py`, `tools/word_timings.py`.

## 4. Compétences

Une compétence est **acquise** après au moins 3 réussites presque sans aide, dans 2 types d'activités et 2 jours différents. Une seule bonne réponse ne suffit jamais. Le carnet affiche « Réussi dans 4 activités sur 5 », sans note.

## 5. Vie privée

Pas de compte, pas d'Internet, pas de service d'IA distant. La voix reste en mémoire le temps de la correction. Le prénom, l'âge et la ville dits dans « Je me présente » ne sont ni jugés ni enregistrés, et ne figurent pas dans la sauvegarde. L'enfant peut inventer un prénom, et le professeur demande de ne pas donner son adresse.

## 6. Limites réelles

- Le professeur suit une séance écrite à l'avance. Il répond aux 12 demandes prévues et aux questions sur les mots du dictionnaire, pas à une question libre quelconque.
- L'application compare des mots reconnus. Elle ne mesure pas l'articulation et ne donne pas de note de prononciation. Un mot très court ou le son « ou » seul est souvent mal reconnu : après deux doutes, l'enfant peut toucher sa réponse ou appuyer sur « J'ai répété », ce qui n'est pas compté comme une réussite.
- Treize séances sont écrites en entier. Aucune n'a été relue par un enseignant : elles suivent un ordre pédagogique courant, pas un texte officiel vérifié. Les séances de vocabulaire sont assemblées automatiquement et signalées comme telles.
- L'explication arabe et tunisienne est écrite. Elle n'est pas dite à voix haute : aucune voix arabe n'est fournie.
- Les voix sont des voix de synthèse. La voix d'homme est moins nette sur les mots isolés.
- Contenu non relu par un enseignant tunisien, et aucun essai avec un enfant.
