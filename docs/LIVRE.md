# Mon livre de lecture

- Textes : `tools/content/livre.py`. Une page a des parties (lire, répéter, retenir, phrase, texte, compter, nombres, chercher, chemin, besoin, fabriquer, écrire). Dans un quiz, la bonne réponse est toujours la première du fichier ; l'écran mélange.
- Après un changement : `python3 tools/build_content.py --dl DOSSIER --only json,img,audio`, puis `:domain:test` (vérifie sens arabe, enregistrement et image de chaque texte).
- Modèle : domaine `Book.kt`. Écran : `ui/screens/Book.kt`. Feuille : `Sheet` et `DrawScope.sheet` dans `ui/Paper.kt` ; `Modifier.onLine` pose l'écriture cursive sur une ligne violette.
- Dans `Root.kt`, une route déclarée avec `sheet(...)` s'affiche sur la feuille, avec `page(...)` sur le fond habituel (parents, réglages).
- Droits : seule l'organisation du manuel est suivie. Ne pas recopier ses phrases, personnages ou images.
- Manque : les unités 2, 5, 7 et suivantes, le reste des pages des unités 1, 3, 4 et 6, la relecture par un enseignant. Les enregistrements de syllabes isolées n'ont pas été contrôlés à l'oreille.
