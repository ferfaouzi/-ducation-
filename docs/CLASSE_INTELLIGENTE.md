# Ma classe intelligente 2027 (version 1.3.0)

Extension de la même application. Rien n'a été retiré de la 1.2.1.

## Traduction et compréhension

- **Glossaire** : `tools/content/glossaire.tsv` (formes et sens), `expressions.tsv`, `relations.tsv` (contraires, synonymes, familles), `verbes.tsv`. Écrit à la main, sans traduction automatique. `Glossary.read(texte)` donne le sens de chaque mot **dans sa phrase** (« son livre » et « le son OU » n'ont pas le même sens), et les groupes passent avant les mots (« il y a », « j'ai faim »).
- **Accord** : le glossaire donne l'impératif et la forme « il ». `Glossary.inSentence` accorde ensuite le verbe arabe et tunisien avec son sujet (« je parle » أتكلم, « elle parle » تتكلم, « Ferme… » أغلق). Les pluriels sont écrits à la main (« chats » قطط).
- **Contrôle** : un test échoue si un seul mot affiché par les contenus n'a pas de sens, ou si une consigne écrite dans un écran n'a pas de traduction complète.
- **Ajouter un mot** : une ligne dans `glossaire.tsv`, puis `tools/build_content.py --only json,audio`, puis `:domain:test`. Le numéro de version du glossaire est en tête du fichier : l'augmenter après chaque relecture, et noter qui a relu.
- **Trois modes**, choisis par le parent : sens sous chaque mot, phrase traduite avec mots à la demande, français d'abord. Le bouton « Je comprends » (أفهم) existe dans les trois. L'application propose au parent le mode suivant après au moins 30 exercices en deux semaines, 80 % réussis et peu de mots cherchés. Elle ne change jamais de mode seule.
- Un mot cherché revient dans la révision dès le lendemain.

## Mon cahier

- **Gestes** : `gestes.json` contient le chemin du stylo pour les 52 lettres, minuscules et majuscules, en script et en cursive. Produit par `tools/build_strokes.py` à partir des polices.
- **Photo** : prise par l'appareil photo du système, sans permission caméra dans l'application. L'image est analysée sur l'appareil, puis effacée.
- **Qualité d'abord** (`PageReader`) : photo sombre, floue, coupée, trop loin ou page vide : l'application demande une nouvelle photo et ne dit rien de l'écriture.
- **Lecture** : modèle PP-OCRv6 réduit à 107 caractères français (6 Mo), appelé par `liblecture.so`. Il lit du texte, **il ne juge pas la calligraphie**. Les conseils sur la ligne, la taille et les espaces viennent de mesures sur l'encre.
- **Vitesse** : une ligne a pris 139 s sur un émulateur Android 9 sans accélération. Ce temps ne dit rien d'un appareil réel, qui reste à mesurer.
- Une lecture incertaine ne compte jamais comme une faute et n'entre pas dans les progrès.
- **TV** : la TV demande, le téléphone relié photographie et analyse. Il renvoie le résultat et une image réduite par la liaison chiffrée.

## Histoires, réflexion, professeur

- 10 histoires bilingues et 12 leçons de réflexion, avec les deux voix.
- « Je demande au professeur » : 9 demandes, par la voix ou au clavier, avec les contenus de l'application. Ce n'est pas une IA : si un mot est inconnu, le professeur le dit.

## Ajouter une matière (mathématiques, culture générale)

Les leçons sont des données : un module est une valeur `module` dans `base.json` et une ligne dans `Modules` (`Learn.kt`). Les exercices, la révision, le glossaire et la voix fonctionnent alors sans nouveau code. Une compétence nouvelle demande un préfixe dans `Recommender.exercisesFor`. Aucune leçon de mathématiques n'est écrite : il faut d'abord le programme et ses prérequis.

## Limites

- La lecture du cahier a été mesurée sur des images fabriquées à partir de polices. **Aucune vraie écriture d'enfant n'a été essayée.**
- Le glossaire, les histoires et le tunisien ne sont pas relus par un enseignant.
- La voix arabe dépend de celle installée sur l'appareil.
- Histoires : les 15 thèmes demandés ne sont pas tous couverts (métiers et vie quotidienne, par exemple). Pas de dialogue ni de résumé séparés pour chaque histoire.
- Pas d'encyclopédie, de laboratoire ni d'histoires qui se parlent (idées de la section 4 de la demande).
- Une webcam USB sur la TV n'est pas prise en charge.
