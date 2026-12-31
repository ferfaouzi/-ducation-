# Schéma des packs de contenu (version 1)

Un pack est un fichier JSON UTF-8. Le code de référence est `domain/.../Content.kt`. Les champs inconnus sont ignorés.

```json
{
  "schema": 1, "id": "classe-3b", "version": 1,
  "titleFr": "Ma classe", "titleAr": "قسمي",
  "words": [{ "id": "cartable2", "fr": "cartable", "display": "le cartable", "ar": "محفظة", "tn": null,
              "syllables": ["car", "ta", "ble"], "theme": "ecole", "image": "1f392",
              "exampleFr": "Mon cartable est bleu.", "exampleAr": "محفظتي زرقاء.", "level": 1, "gender": "m" }],
  "lessons": [{ "id": "lecon-1", "titleFr": "Mon cartable", "titleAr": "محفظتي", "level": 3,
                "module": "vocabulaire", "theme": "ecole", "trimester": 1,
                "objectiveFr": "Dire le mot cartable", "objectiveAr": "أقول كلمة cartable", "image": "1f392",
                "source": { "status": "user_import", "reference": "Fiche de la classe", "year": "2026" },
                "steps": [{ "type": "word", "wordId": "cartable2" }, { "type": "repeat", "expected": "le cartable" }] }]
}
```

Listes possibles : `words`, `phrases`, `letters`, `sounds`, `themes`, `texts`, `dialogues`, `riddles`, `lessons`, `classes` (séances du professeur, voir [AJOUTER_UNE_SEANCE](AJOUTER_UNE_SEANCE.md)). Un identifiant déjà présent remplace l'élément d'origine tant que le pack est actif.

## Types d'étapes

| `type` | Champs |
|---|---|
| `explain` | `textFr`, `textAr`, `textTn`, `image`, `say`, `sound`, `example` |
| `word`, `letter` | `wordId` ; `letter` |
| `syllables` | `consonant`, `items` |
| `conjugation` | `verb`, `ar`, `forms` |
| `repeat` | `expected`, `ar`, `image`, `target` (son travaillé) |
| `compare` | `a`, `b`, `soundA`, `soundB`, `textFr`, `textAr` |
| `choice` | `promptFr`, `promptAr`, `options` (`text`, `image`, `say`), `correct`, `say`, `image`, `explainFr`, `skill` |
| `order` | `promptFr`, `promptAr`, `pieces`, `answer`, `sep`, `image`, `hintAr`, `skill` |
| `spell` | `answer`, `say`, `hintAr`, `image`, `skill` |
| `copy` | `text`, `ar` |
| `answer` | `questionFr`, `questionAr`, `expected`, `skill` |
| `trace` | `letter` |
| `read`, `dialogue` | `textId` ; `dialogueId` |
| `memory`, `bingo` | `wordIds` |
| `puzzle` | `wordId`, `size` |

`source.status` : `official_verified`, `aligned`, ou autre valeur (complémentaire).

## Vérifications

Version, identifiants en double, traductions, images et audios absents, mots, textes et dialogues inconnus, choix invalides, phrases à remettre en ordre incohérentes, source vide. Audio, image ou traduction manquants sont des avertissements ; le reste bloque la publication. Taille maximale : 8 Mo.
