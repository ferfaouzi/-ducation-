# Ajouter une séance de classe

Une séance est une donnée. Aucune ligne de Kotlin n'est nécessaire.

## Deux façons

1. **Dans le projet** : écrire la séance dans `tools/content/classe.py`, l'ajouter à `CLASSES`, puis lancer les commandes plus bas. Les deux voix sont fabriquées automatiquement.
2. **Dans l'application** : Espace parent, Espace pédagogique, importer un fichier JSON avec un champ `classes`. Le contenu est vérifié avant publication. Les phrases sans enregistrement sont dites par la voix du système, si elle existe.

## Structure

```json
{ "schema": 1, "id": "mon_pack", "version": 1, "titleFr": "Mes séances", "titleAr": "حصصي",
  "classes": [ {
    "id": "classe_exemple", "version": 1, "titleFr": "Le son AN", "titleAr": "الصوت AN",
    "level": 2, "minutes": 12, "image": "1f9c1",
    "objectiveFr": "Entendre et dire le son « an »", "objectiveAr": "أسمع الصوت an وأنطقه",
    "prerequisites": ["classe_ou"],
    "source": { "status": "original_pending_curriculum_review", "reference": "Séance écrite par …" },
    "skills": [ { "id": "sound:an", "fr": "Entendre et dire « an »", "ar": "أسمع an وأنطقه" } ],
    "beats": [
      { "id": "accueil", "phase": "WELCOME", "lines": [ { "fr": "Bonjour !", "ar": "مرحبا!", "gesture": "WAVE" } ] },
      { "id": "rappel", "phase": "WELCOME", "slot": "recall" },
      { "id": "montrer", "phase": "UNDERSTAND", "activity": {
          "id": "montrer", "type": "LISTEN_SHOW", "skill": "sound:an", "domain": "LISTEN",
          "ask": { "fr": "Montre-moi le loup.", "ar": "أرني الذئب." },
          "options": [ { "image": "1f43a" }, { "image": "1f414" } ], "correct": 0,
          "hints": [ { "fr": "Écoute encore une fois.", "ar": "اسمع مرة أخرى." } ] } },
      { "id": "revoir", "phase": "REMEDIATION", "slot": "remediation" },
      { "id": "resume", "phase": "SUMMARY", "lines": [ { "fr": "Très bien !", "ar": "جيد جدا!" } ] }
    ] } ] }
```

- **beats** : les étapes, dans l'ordre. `phase` parmi `WELCOME, DISCOVER, LISTEN, REPEAT, UNDERSTAND, GUIDED, ALONE, EVALUATION, REMEDIATION, SUMMARY`. `optional: true` retire l'étape d'une séance courte. `again` donne une autre explication pour « Je n'ai pas compris ».
- **slot** : `recall` insère les questions `recall` de la séance précédente ; `remediation` marque l'endroit où reviennent les points difficiles.
- **lines** : ce que dit le professeur. `ar` arabe, `tn` tunisien, `gesture` (`WAVE, POINT, EAR, CLAP, OPEN`), `mood` (`SMILE, CHEER, THINK, CARE, NEUTRAL`), `slow`, `say` pour une voix différente du texte (`"sound:ou"`).
- **board** : le tableau. `text` avec les lettres en couleur entre crochets (`"l[ou]p"`), `images`, `ar`, `mouth` (dessin de la bouche pour un son).

## Activités

Le mode dépend des champs :

| Champs | Mode |
|---|---|
| `accept`, `frames` ou `open` | l'enfant parle |
| `pieces` et `answer` | remettre dans l'ordre |
| `options` et `correct` | choisir |

- `accept` : réponses justes, la première est le modèle. `partial` : début de réponse accepté, avec une phrase d'encouragement. `errors` : fautes connues, comparées au mot près (`"un pomme"`).
- `frames` : réponse personnelle, par exemple `{ "start": "Je m'appelle" }`. Elle n'est jamais enregistrée.
- Une activité orale doit avoir des `options` : elles servent quand le micro ne marche pas.
- `hints`, `model`, `explain`, `simple` alimentent les niveaux d'aide. `review` est la même compétence avec un autre exemple.
- `skill` doit figurer dans `skills`. `domain` parmi `LISTEN, UNDERSTAND, PRONOUNCE, READ, SPEAK, WRITE, VOCABULARY, COMMUNICATE`.

## Commandes

```bash
python3 tools/build_content.py --dl SOURCES --only json,img,audio   # contenu, images, deux voix
python3 tools/improve_voice.py --dl SOURCES --model SOURCES/zfr     # refait les mots mal prononcés
python3 tools/class_voice.py --model SOURCES/zfr                    # bouche et surlignage des mots
./gradlew :domain:test                                              # validation
```

Le validateur refuse : phrase sans traduction, image ou audio absent, choix invalide, morceaux qui ne forment pas la réponse, modèle non accepté, activité orale sans secours, compétence non déclarée, prérequis ou séance suivante inconnus, version invalide.

Ne marquez jamais une séance `official` sans la référence exacte du programme tunisien.
