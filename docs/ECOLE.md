# « Mon école », de la 1re à la 6e année

Demande de Faouzi du 2 janvier 2027 : tous les niveaux jusqu'à la 6e année primaire, leçons et correction, en arabe, français, mathématiques, physique et les autres matières. Version 1.5.0.

## Contenu

| Matière | Années | Chapitres |
|---|---|---|
| Mathématiques | 1 à 6 | 41 |
| Arabe | 1 à 6 | 30 |
| Français | 2 à 6 | 20 |
| Éveil scientifique (physique et vivant) | 1 à 6 | 18 |
| Éducation islamique | 1 à 6 | 6 |
| Histoire | 5 et 6 | 7 |
| Géographie | 5 et 6 | 6 |
| Éducation civique | 5 et 6 | 4 |
| Anglais | 4 à 6 | 6 |

138 chapitres, 555 questions écrites, et un fabricant d'exercices de mathématiques qui donne de nouveaux calculs à chaque série. Au primaire, la physique fait partie de l'éveil scientifique : ses chapitres sont signalés « فيزياء ».

## Un chapitre

1. **J'apprends** : 2 à 5 idées, avec une explication en arabe ou en tunisien.
2. **Exemple corrigé** : résolu pas à pas ; en mathématiques, un autre exemple à la demande.
3. **Je m'exerce** : jusqu'à 8 questions. Première erreur : un indice. Deuxième : la correction complète. Les questions ratées reviennent à la fin.
4. **Résumé** : bonnes réponses du premier coup, étoiles, « D'autres exercices ».

« Je me teste » donne 10 questions d'une matière, sans chronomètre, avec toute la correction à la fin. Ce n'est pas une note scolaire. Le rapport des parents compte les réponses par matière et les leçons à revoir ; ces réponses ne changent pas le suivi du français.

## Écrire un chapitre

Fichiers texte dans `app/src/main/assets/ecole/`, un par matière :

```
== identifiant | année | image | titre arabe | titre français
. idée || explication
> exemple || explication
? question ~ consigne arabe | bonne réponse | fausse | fausse || étape 1 ;; étape 2
= question ~ consigne arabe | réponse à écrire || étapes
@ add:99 sub:99        (exercices fabriqués, voir MathMaker)
```

Puis `python3 tools/build_content.py --dl SOURCES --only json,img,audio` : images et voix françaises. Un nouveau mot français doit entrer dans `tools/content/glossaire.tsv`, sinon `SchoolTest` échoue.

## Vérifications automatiques

`SchoolTest` (domaine) recalcule par un autre chemin chaque égalité écrite et plus de 20 000 égalités fabriquées, vérifie qu'un exercice n'a qu'une bonne réponse et que chaque texte français a un sens et une voix. `School*Test` (application) fait chaque chapitre en entier, avec des erreurs volontaires.

## Limites

- Aucun enseignant n'a relu ces leçons. Le choix et l'ordre des chapitres suivent des documents trouvés en ligne (voir TUNISIAN_CURRICULUM), pas un programme complet vérifié.
- Chapitres essentiels seulement : il manque des points du programme, l'expression écrite, l'éducation artistique, technologique, musicale et physique.
- Éducation islamique : aucune citation de texte sacré, à faire compléter et relire par un enseignant de la matière.
- L'arabe et l'anglais sont lus par la voix du système Android. Sans voix installée, l'écran l'indique.
