"""Textes, grammaire, dialogues, devinettes : créations originales."""

# TEXTES : (id, niveau, titre fr, titre ar, emoji, [(phrase fr, phrase ar)], [mots], [questions])
# question : ("qcm", fr, ar, [options], index, explication) | ("vf", affirmation, ar, bool, explication) | ("ordre", fr, ar, [phrases dans l'ordre]) | ("rep", fr, ar, phrase complète)
TEXTS = [
("chat_mimi",1,"Le chat Mimi","القط ميمي","1f408",
 [("Voici Mimi.","هذا ميمي."),("Mimi est un petit chat.","ميمي قط صغير."),("Il boit du lait.","هو يشرب الحليب.")],
 ["chat","lait"],
 [("qcm","Qui est Mimi ?","من هو ميمي؟",["un chat","un chien","une poule"],0,"Le texte dit : Mimi est un petit chat."),
  ("vf","Mimi boit du lait.","ميمي يشرب الحليب.",True,"Oui : il boit du lait."),
  ("rep","Que boit Mimi ?","ماذا يشرب ميمي؟","Il boit du lait.")]),
("ma_famille",1,"Ma famille","عائلتي","1f46a",
 [("Voici ma famille.","هذه عائلتي."),("Papa lit un livre.","أبي يقرأ كتابا."),("Maman chante.","أمي تغني."),("Le bébé dort.","الرضيع نائم.")],
 ["papa","maman","bébé"],
 [("qcm","Que fait papa ?","ماذا يفعل الأب؟",["Il lit.","Il dort.","Il chante."],0,"Papa lit un livre."),
  ("qcm","Qui dort ?","من ينام؟",["le bébé","papa","maman"],0,"Le bébé dort."),
  ("vf","Maman mange.","أمي تأكل.",False,"Non : maman chante.")]),
("le_ballon",1,"Le ballon rouge","الكرة الحمراء","26bd",
 [("J'ai un ballon.","عندي كرة."),("Il est rouge.","هي حمراء."),("Je joue avec Lina.","ألعب مع لينا.")],
 ["ballon","rouge","jouer"],
 [("qcm","De quelle couleur est le ballon ?","ما لون الكرة؟",["rouge","bleu","vert"],0,"Le texte dit : il est rouge."),
  ("rep","Avec qui je joue ?","مع من ألعب؟","Je joue avec Lina.")]),
("la_pomme",1,"La pomme de Sami","تفاحة سامي","1f34e",
 [("Sami a faim.","سامي جائع."),("Il lave une pomme.","يغسل تفاحة."),("Il mange la pomme.","يأكل التفاحة."),("Miam ! C'est bon !","لذيذ!")],
 ["pomme","manger"],
 [("ordre","Remets l'histoire en ordre.","رتّب القصة.",["Sami a faim.","Il lave une pomme.","Il mange la pomme."]),
  ("vf","Sami mange une banane.","سامي يأكل موزة.",False,"Non : il mange une pomme.")]),
("il_pleut",1,"Il pleut","الجو ممطر","1f327",
 [("Il pleut.","الجو ممطر."),("Lina ouvre son parapluie.","لينا تفتح مظلتها."),("Le parapluie est jaune.","المظلة صفراء.")],
 ["pluie","parapluie","jaune"],
 [("qcm","Qu'est-ce que Lina ouvre ?","ماذا تفتح لينا؟",["son parapluie","son livre","la porte"],0,"Elle ouvre son parapluie."),
  ("vf","Il fait beau.","الطقس جميل.",False,"Non : il pleut.")]),
("sami_ecole",2,"Sami va à l'école","سامي يذهب إلى المدرسة","1f3eb",
 [("Sami est un petit garçon.","سامي ولد صغير."),("Il va à l'école avec son cartable.","يذهب إلى المدرسة بمحفظته."),("Il aime lire et jouer avec ses amis.","يحب القراءة واللعب مع أصدقائه.")],
 ["école","cartable","garçon"],
 [("qcm","Comment s'appelle le garçon ?","ما اسم الولد؟",["Sami","Ali","Mimi"],0,"Le garçon s'appelle Sami."),
  ("qcm","Où va Sami ?","أين يذهب سامي؟",["à l'école","à la mer","au magasin"],0,"Il va à l'école."),
  ("qcm","Que porte-t-il ?","ماذا يحمل؟",["son cartable","un ballon","un chat"],0,"Il va à l'école avec son cartable."),
  ("rep","Qu'aime-t-il faire ?","ماذا يحب أن يفعل؟","Il aime lire et jouer avec ses amis.")]),
("la_ferme",2,"À la ferme","في المزرعة","1f414",
 [("Mon grand-père a une ferme.","لجدي مزرعة."),("Il y a une vache, un mouton et des poules.","فيها بقرة وخروف ودجاجات."),("Le matin, je donne à manger aux poules.","في الصباح أطعم الدجاجات."),("La vache dit : meuh !","البقرة تقول: موو!")],
 ["vache","mouton","poule","grand-père"],
 [("qcm","Qui a une ferme ?","من يملك مزرعة؟",["mon grand-père","mon papa","mon ami"],0,"Mon grand-père a une ferme."),
  ("vf","Il y a un lion à la ferme.","يوجد أسد في المزرعة.",False,"Non : une vache, un mouton et des poules."),
  ("qcm","Quand je donne à manger aux poules ?","متى أطعم الدجاجات؟",["le matin","le soir","la nuit"],0,"Le texte dit : le matin.")]),
("a_la_plage",2,"À la plage","على الشاطئ","1f3d6",
 [("C'est l'été.","إنه الصيف."),("Lina va à la plage avec sa famille.","لينا تذهب إلى الشاطئ مع عائلتها."),("Elle nage dans la mer.","تسبح في البحر."),("Puis elle mange de la pastèque.","ثم تأكل البطيخ.")],
 ["été","mer","pastèque"],
 [("qcm","Où est Lina ?","أين لينا؟",["à la plage","à l'école","à la maison"],0,"Elle va à la plage."),
  ("ordre","Remets l'histoire en ordre.","رتّب القصة.",["Lina va à la plage.","Elle nage dans la mer.","Elle mange de la pastèque."]),
  ("rep","Que mange Lina ?","ماذا تأكل لينا؟","Elle mange de la pastèque.")]),
("anniversaire",2,"L'anniversaire","عيد الميلاد","1f381",
 [("Aujourd'hui, c'est la fête.","اليوم يوم الحفلة."),("Ali a neuf ans.","عمر علي تسع سنوات."),("Maman prépare un gâteau au chocolat.","أمي تحضر كعكة بالشوكولاتة."),("Ses amis arrivent avec des cadeaux.","يصل أصدقاؤه ومعهم هدايا.")],
 ["fête","gâteau","cadeau"],
 [("qcm","Quel âge a Ali ?","كم عمر علي؟",["neuf ans","six ans","dix ans"],0,"Ali a neuf ans."),
  ("qcm","Qui prépare le gâteau ?","من يحضر الكعكة؟",["maman","Ali","les amis"],0,"Maman prépare un gâteau."),
  ("vf","Les amis arrivent avec des cadeaux.","يصل الأصدقاء ومعهم هدايا.",True,"Oui, c'est écrit dans la dernière phrase.")]),
("au_marche",2,"Au marché","في السوق","1f345",
 [("Papa et moi, nous allons au marché.","أنا وأبي نذهب إلى السوق."),("Il y a des tomates rouges et des citrons jaunes.","توجد طماطم حمراء وليمون أصفر."),("Papa achète aussi des olives.","أبي يشتري أيضا الزيتون."),("Je porte le panier.","أنا أحمل السلة.")],
 ["tomate","citron","olive","panier"],
 [("qcm","De quelle couleur sont les citrons ?","ما لون الليمون؟",["jaunes","rouges","verts"],0,"Des citrons jaunes."),
  ("rep","Qui porte le panier ?","من يحمل السلة؟","Je porte le panier."),
  ("vf","Papa achète des olives.","أبي يشتري الزيتون.",True,"Oui : papa achète aussi des olives.")]),
("chien_perdu",3,"Le chien perdu","الكلب الضائع","1f415",
 [("Un soir, Sami entend un petit bruit derrière la porte.","ذات مساء، يسمع سامي صوتا خفيفا خلف الباب."),("Il ouvre et voit un chien tout mouillé.","يفتح فيرى كلبا مبللا."),("Le chien a froid et il a peur.","الكلب يشعر بالبرد والخوف."),("Sami lui donne de l'eau et une couverture.","يعطيه سامي ماء وغطاء."),("Le lendemain, une dame arrive : « C'est mon chien, merci ! »","في الغد تأتي سيدة: «إنه كلبي، شكرا!»"),("Sami est triste, mais il est fier.","سامي حزين لكنه فخور.")],
 ["chien","porte","peur","triste"],
 [("qcm","Quand Sami entend-il le bruit ?","متى يسمع سامي الصوت؟",["le soir","le matin","à midi"],0,"Le texte commence par : un soir."),
  ("qcm","Pourquoi le chien a-t-il froid ?","لماذا يشعر الكلب بالبرد؟",["Il est tout mouillé.","Il a mangé.","Il est grand."],0,"Le chien est tout mouillé."),
  ("ordre","Remets l'histoire en ordre.","رتّب القصة.",["Sami entend un bruit.","Il voit un chien.","Il lui donne de l'eau.","Une dame arrive."]),
  ("qcm","Quelle est l'idée principale ?","ما هي الفكرة الرئيسية؟",["Sami aide un chien perdu.","Sami achète un chien.","Sami a peur des chiens."],0,"Toute l'histoire raconte comment Sami aide le chien.")]),
("olivier",3,"L'olivier de grand-père","زيتونة جدي","1fad2",
 [("Dans le jardin de grand-père, il y a un vieil olivier.","في حديقة جدي توجد شجرة زيتون قديمة."),("En novembre, toute la famille cueille les olives.","في نوفمبر تجني كل العائلة الزيتون."),("Les enfants ramassent les olives sur le sol.","يجمع الأطفال الزيتون من الأرض."),("Ensuite, on fait de l'huile.","بعد ذلك نصنع الزيت."),("Grand-père dit : « Cet arbre est plus vieux que moi ! »","يقول جدي: «هذه الشجرة أكبر مني سنا!»")],
 ["arbre","olive","famille","novembre"],
 [("qcm","Quand cueille-t-on les olives ?","متى نجني الزيتون؟",["en novembre","en juillet","en mars"],0,"En novembre, toute la famille cueille les olives."),
  ("vf","L'olivier est jeune.","شجرة الزيتون صغيرة السن.",False,"Non : c'est un vieil olivier."),
  ("rep","Que fait-on avec les olives ?","ماذا نصنع بالزيتون؟","On fait de l'huile."),
  ("qcm","Qui ramasse les olives sur le sol ?","من يجمع الزيتون من الأرض؟",["les enfants","grand-père","les oiseaux"],0,"Les enfants ramassent les olives.")]),
("classe_propre",3,"La classe propre","القسم النظيف","267b",
 [("La classe de Lina est sale.","قسم لينا متسخ."),("Il y a des papiers par terre.","توجد أوراق على الأرض."),("Lina a une idée : elle fabrique deux boîtes.","عند لينا فكرة: تصنع صندوقين."),("La boîte bleue est pour le papier et la boîte jaune est pour le plastique.","الصندوق الأزرق للورق والصندوق الأصفر للبلاستيك."),("Maintenant, la classe est propre et la maîtresse est contente.","الآن القسم نظيف والمعلمة سعيدة.")],
 ["maîtresse","bleu","jaune","recycler"],
 [("qcm","Combien de boîtes fabrique Lina ?","كم صندوقا تصنع لينا؟",["deux","trois","une"],0,"Elle fabrique deux boîtes."),
  ("qcm","La boîte bleue est pour...","الصندوق الأزرق لـ...",["le papier","le plastique","le pain"],0,"La boîte bleue est pour le papier."),
  ("ordre","Remets l'histoire en ordre.","رتّب القصة.",["La classe est sale.","Lina a une idée.","Elle fabrique deux boîtes.","La classe est propre."])]),
("train_sud",3,"Le train du sud","قطار الجنوب","1f682",
 [("Pendant les vacances, Ali prend le train pour Tozeur.","في العطلة يركب علي القطار إلى توزر."),("Par la fenêtre, il voit des oliviers, puis des montagnes.","من النافذة يرى أشجار الزيتون ثم الجبال."),("Enfin, il voit le désert et les palmiers.","أخيرا يرى الصحراء والنخيل."),("Son oncle l'attend à la gare avec des dattes.","عمه ينتظره في المحطة ومعه تمر."),("Quel beau voyage !","يا لها من رحلة جميلة!")],
 ["train","désert","palmier","montagne"],
 [("qcm","Où va Ali ?","أين يذهب علي؟",["à Tozeur","à Bizerte","à Paris"],0,"Il prend le train pour Tozeur."),
  ("qcm","Qui l'attend à la gare ?","من ينتظره في المحطة؟",["son oncle","sa maman","son ami"],0,"Son oncle l'attend à la gare."),
  ("ordre","Que voit Ali ? Mets dans l'ordre.","ماذا يرى علي؟ رتّب.",["Il voit des oliviers.","Il voit des montagnes.","Il voit le désert."]),
  ("vf","L'oncle a des dattes.","العم معه تمر.",True,"Oui : il l'attend avec des dattes.")]),
("petit_pompier",3,"Un métier pour demain","مهنة للمستقبل","1f9d1-200d-1f692",
 [("La maîtresse demande : « Quel métier voulez-vous faire ? »","تسأل المعلمة: «أي مهنة تريدون؟»"),("Lina veut être médecin pour soigner les malades.","لينا تريد أن تكون طبيبة لتعالج المرضى."),("Ali veut être cuisinier, car il aime les gâteaux.","علي يريد أن يكون طباخا لأنه يحب الكعك."),("Sami réfléchit longtemps.","سامي يفكر طويلا."),("Il répond : « Moi, je veux être pompier pour aider les gens. »","يجيب: «أنا أريد أن أكون رجل إطفاء لأساعد الناس.»")],
 ["médecin","cuisinier","pompier"],
 [("qcm","Pourquoi Ali veut-il être cuisinier ?","لماذا يريد علي أن يكون طباخا؟",["Il aime les gâteaux.","Il aime les malades.","Il aime l'eau."],0,"Car il aime les gâteaux."),
  ("rep","Que veut faire Sami ?","ماذا يريد سامي أن يكون؟","Il veut être pompier."),
  ("vf","Lina veut soigner les malades.","لينا تريد معالجة المرضى.",True,"Oui : elle veut être médecin."),
  ("qcm","Où se passe l'histoire ?","أين تدور القصة؟",["en classe","à la plage","dans un train"],0,"La maîtresse parle aux élèves : c'est en classe.")]),
]

# GRAMMAIRE : (id, titre fr, titre ar, objectif fr, objectif ar, [(explication fr, ar, exemple)], [exercices])
# exercices : ("c", consigne fr, ar, [options], index, explication) | ("o", ar de la phrase, phrase)
GRAMMAR = [
("un_une","Un ou une ?","un أم une؟","Choisir un ou une","اختيار un أو une",
 [("Avec un nom masculin, on dit un.","مع الاسم المذكر نقول un.","un livre"),("Avec un nom féminin, on dit une.","مع الاسم المؤنث نقول une.","une pomme"),("Attention : le genre change parfois entre l'arabe et le français.","انتبه: قد يختلف المذكر والمؤنث بين العربية والفرنسية.","une table")],
 [("c","... chat","أكمل",["un","une"],0,"Chat est masculin : un chat."),("c","... maison","أكمل",["une","un"],0,"Maison est féminin : une maison."),("c","... stylo","أكمل",["un","une"],0,"Stylo est masculin : un stylo."),("o","عندي كتاب","J'ai un livre.")]),
("le_la","Le, la, l'","أداة التعريف","Choisir le, la ou l'","اختيار le أو la أو l'",
 [("Devant un nom masculin : le.","أمام المذكر: le.","le chien"),("Devant un nom féminin : la.","أمام المؤنث: la.","la fleur"),("Devant une voyelle : l'.","أمام حرف صائت: l'.","l'école")],
 [("c","... soleil","أكمل",["le","la","l'"],0,"Soleil est masculin : le soleil."),("c","... avion","أكمل",["l'","le","la"],0,"Avion commence par une voyelle : l'avion."),("c","... voiture","أكمل",["la","le","l'"],0,"Voiture est féminin : la voiture."),("o","القط صغير","Le chat est petit.")]),
("pluriel","Un chat, des chats","المفرد والجمع","Former le pluriel","تكوين الجمع",
 [("Quand il y en a plusieurs, on dit des ou les.","عندما يكون العدد أكثر من واحد نقول des أو les.","des chats"),("On ajoute souvent un s à la fin. On ne l'entend pas !","نضيف غالبا s في الآخر ولا ننطقها!","les livres"),("Certains noms prennent un x.","بعض الأسماء تأخذ x.","des bateaux")],
 [("c","Un chien, des ...","أكمل",["chiens","chien"],0,"Au pluriel, on ajoute un s : des chiens."),("c","Un gâteau, des ...","أكمل",["gâteaux","gâteau"],0,"Gâteau prend un x : des gâteaux."),("c","... fleurs sont belles.","أكمل",["Les","La","Le"],0,"Il y a plusieurs fleurs : les fleurs."),("o","عندي قطتان","J'ai deux chats.")]),
("nom_verbe","Le nom et le verbe","الاسم والفعل","Reconnaître le nom et le verbe","التعرف على الاسم والفعل",
 [("Le nom désigne une personne, un animal ou une chose.","الاسم يدل على شخص أو حيوان أو شيء.","le garçon"),("Le verbe dit ce que l'on fait.","الفعل يدل على ما نفعله.","Il mange.")],
 [("c","Le chien court. Quel est le verbe ?","ما هو الفعل؟",["court","chien","le"],0,"Court dit ce que fait le chien."),("c","La fille chante. Quel est le nom ?","ما هو الاسم؟",["fille","chante"],0,"Fille désigne une personne."),("c","Papa lit. Quel est le verbe ?","ما هو الفعل؟",["lit","papa"],0,"Lit dit ce que fait papa."),("o","البنت تغني","La fille chante.")]),
("sujet","Qui fait l'action ?","من يقوم بالفعل؟","Trouver le sujet","إيجاد الفاعل",
 [("Le sujet fait l'action. En français, il est presque toujours avant le verbe.","الفاعل يقوم بالفعل. في الفرنسية يأتي غالبا قبل الفعل.","Sami mange."),("Ensuite, on peut ajouter un complément.","بعد ذلك يمكن إضافة مفعول.","Sami mange une pomme.")],
 [("c","Le bébé dort. Qui dort ?","من ينام؟",["le bébé","dort"],0,"Le sujet est : le bébé."),("c","Maman lit un livre. Qui lit ?","من يقرأ؟",["maman","un livre"],0,"Le sujet est : maman."),("o","سامي يأكل تفاحة","Sami mange une pomme."),("o","الكلب يشرب الماء","Le chien boit de l'eau.")]),
("pronoms","Je, tu, il, elle","الضمائر","Utiliser les pronoms","استعمال الضمائر",
 [("Je parle de moi : je.","أتكلم عن نفسي: je.","Je joue."),("Je parle à mon ami : tu.","أكلم صديقي: tu.","Tu joues."),("Je parle d'un garçon : il. D'une fille : elle.","أتكلم عن ولد: il، وعن بنت: elle.","Elle joue."),("Plusieurs personnes : nous, vous, ils, elles.","عدة أشخاص: nous, vous, ils, elles.","Nous jouons.")],
 [("c","Lina chante. ... chante.","عوّض الاسم",["Elle","Il","Tu"],0,"Lina est une fille : elle chante."),("c","Sami court. ... court.","عوّض الاسم",["Il","Elle","Nous"],0,"Sami est un garçon : il court."),("c","... suis un élève.","أكمل",["Je","Tu","Il"],0,"On dit : je suis."),("o","هي تلعب","Elle joue.")]),
("adjectif","Petit ou petite ?","الصفة","Accorder un adjectif simple","مطابقة الصفة",
 [("L'adjectif dit comment est la personne ou la chose.","الصفة تصف الشخص أو الشيء.","Le chat est petit."),("Au féminin, on ajoute souvent un e.","في المؤنث نضيف غالبا e.","La souris est petite.")],
 [("c","La fille est ...","أكمل",["grande","grand"],0,"Fille est féminin : grande."),("c","Le ballon est ...","أكمل",["rond","ronde"],0,"Ballon est masculin : rond."),("c","La robe est ...","أكمل",["verte","vert"],0,"Robe est féminin : verte."),("o","المنزل كبير","La maison est grande.")]),
("negation","Dire non : ne ... pas","النفي","Construire une phrase négative","تكوين جملة منفية",
 [("On met ne avant le verbe et pas après.","نضع ne قبل الفعل وpas بعده.","Je ne dors pas."),("Devant une voyelle, ne devient n'.","أمام حرف صائت تصبح ne: n'.","Je n'aime pas le citron.")],
 [("c","Je ... mange pas.","أكمل",["ne","pas"],0,"Ne se place avant le verbe."),("c","Il ne pleut ...","أكمل",["pas","ne"],0,"Pas se place après le verbe."),("o","لا أفهم","Je ne comprends pas."),("o","القط لا ينام","Le chat ne dort pas.")]),
("question","Poser une question","السؤال","Poser une question simple","طرح سؤال بسيط",
 [("La voix monte à la fin.","يرتفع الصوت في النهاية.","Tu viens ?"),("On peut commencer par : est-ce que.","يمكن أن نبدأ بـ est-ce que.","Est-ce que tu viens ?"),("Où, qui, quand, comment, combien, pourquoi.","أين، من، متى، كيف، كم، لماذا.","Où est le chat ?")],
 [("c","... est mon cartable ? Sur la chaise.","أكمل",["Où","Qui","Quand"],0,"La réponse donne un lieu : où."),("c","... chante ? Lina.","أكمل",["Qui","Où","Combien"],0,"La réponse donne une personne : qui."),("c","Quelle phrase est une question ?","أي جملة سؤال؟",["Tu as faim ?","Tu as faim."],0,"Une question finit par un point d'interrogation."),("o","أين القط؟","Où est le chat ?")]),
("ponctuation","La majuscule et le point","الحرف الكبير والنقطة","Commencer et finir une phrase","بداية الجملة ونهايتها",
 [("Une phrase commence par une majuscule et finit par un point.","تبدأ الجملة بحرف كبير وتنتهي بنقطة.","Le chat dort."),("Les prénoms prennent aussi une majuscule.","أسماء الأشخاص تكتب أيضا بحرف كبير.","Sami joue.")],
 [("c","Quelle phrase est bien écrite ?","أي جملة مكتوبة جيدا؟",["Le chien court.","le chien court","le chien court."],0,"Majuscule au début, point à la fin."),("c","Comment écrit-on ce prénom ?","كيف نكتب هذا الاسم؟",["Lina","lina"],0,"Un prénom prend une majuscule."),("c","Quel signe pour une question ?","أي علامة للسؤال؟",["?",".","!"],0,"On met un point d'interrogation.")]),
("mon_ma","Mon, ma, mes","ضمائر الملكية","Dire à qui c'est","التعبير عن الملكية",
 [("Masculin : mon.","المذكر: mon.","mon livre"),("Féminin : ma.","المؤنث: ma.","ma chaise"),("Plusieurs : mes.","الجمع: mes.","mes amis"),("Devant une voyelle, on dit mon, même au féminin.","أمام حرف صائت نقول mon حتى في المؤنث.","mon école")],
 [("c","C'est ... maman.","أكمل",["ma","mon","mes"],0,"Maman est féminin : ma maman."),("c","Voici ... cahier.","أكمل",["mon","ma","mes"],0,"Cahier est masculin : mon cahier."),("c","J'aime ... parents.","أكمل",["mes","mon","ma"],0,"Il y a plusieurs personnes : mes parents."),("o","هذه محفظتي","C'est mon cartable.")]),
("prepositions","Sur, sous, dans","حروف المكان","Dire où est un objet","تحديد مكان الشيء",
 [("Sur : au-dessus.","فوق","Le chat est sur la table."),("Sous : en dessous.","تحت","Le chat est sous la table."),("Dans : à l'intérieur.","داخل","Le livre est dans le cartable.")],
 [("c","Le poisson nage ... l'eau.","أكمل",["dans","sur","sous"],0,"Le poisson est à l'intérieur de l'eau."),("c","Je dors ... mon lit.","أكمل",["dans","sous"],0,"On dit : dans mon lit."),("c","Le bateau est ... la mer.","أكمل",["sur","dans","sous"],0,"Le bateau flotte : sur la mer."),("o","الكتاب على الطاولة","Le livre est sur la table.")]),
]

VERBS = [
("être","1f642","كان / يكون",["je suis","tu es","il est","elle est","nous sommes","vous êtes","ils sont"],[("Je ... content.",["suis","es","est"]),("Tu ... mon ami.",["es","suis","sont"]),("Nous ... en classe.",["sommes","êtes","est"])],"Je suis en classe."),
("avoir","1f392","عند / يملك",["j'ai","tu as","il a","elle a","nous avons","vous avez","ils ont"],[("J'... un livre.",["ai","as","a"]),("Il ... faim.",["a","ai","ont"]),("Nous ... un chat.",["avons","avez","ont"])],"Il a un chien."),
("aller","1f3eb","يذهب",["je vais","tu vas","il va","elle va","nous allons","vous allez","ils vont"],[("Je ... à l'école.",["vais","vas","va"]),("Tu ... à la mer.",["vas","vais","vont"]),("Ils ... au marché.",["vont","va","allons"])],"Je vais à la maison."),
("faire","1f370","يفعل / يصنع",["je fais","tu fais","il fait","elle fait","nous faisons","vous faites","ils font"],[("Maman ... un gâteau.",["fait","fais","font"]),("Je ... mes devoirs.",["fais","fait","font"]),("Ils ... du sport.",["font","fait","faites"])],"Je fais un dessin."),
("aimer","2764","يحب",["j'aime","tu aimes","il aime","elle aime","nous aimons","vous aimez","ils aiment"],[("J'... les fraises.",["aime","aimes","aiment"]),("Tu ... le chocolat.",["aimes","aime","aimez"]),("Nous ... lire.",["aimons","aiment","aime"])],"J'aime ma maman."),
("manger","1f37d","يأكل",["je mange","tu manges","il mange","elle mange","nous mangeons","vous mangez","ils mangent"],[("Le lapin ... une carotte.",["mange","manges","mangent"]),("Tu ... du pain.",["manges","mange","mangez"]),("Nous ... ensemble.",["mangeons","mangent","mange"])],"Je mange une banane."),
("jouer","26bd","يلعب",["je joue","tu joues","il joue","elle joue","nous jouons","vous jouez","ils jouent"],[("Les enfants ... au ballon.",["jouent","joue","joues"]),("Je ... avec Sami.",["joue","joues","jouent"]),("Vous ... dehors.",["jouez","jouons","joue"])],"Nous jouons au ballon."),
("parler","1f5e3","يتكلم",["je parle","tu parles","il parle","elle parle","nous parlons","vous parlez","ils parlent"],[("Je ... français.",["parle","parles","parlent"]),("Tu ... arabe.",["parles","parle","parlez"]),("Ils ... au téléphone.",["parlent","parle","parlons"])],"Je parle avec papa."),
]

# DIALOGUES : (id, titre fr, ar, emoji, [ (professeur fr, ar, [réponses possibles : la 1re est attendue, puis des réponses inadaptées], [variantes acceptées à l'oral]) ])
DIALOGUES = [
("bonjour","Dire bonjour","قول صباح الخير","1f44b",[("Bonjour ! Ça va ?","صباح الخير! كيف الحال؟",["Oui, ça va bien, merci.","J'ai un livre."]),("Tu es content aujourd'hui ?","هل أنت سعيد اليوم؟",["Oui, je suis content.","Bonne nuit !"]),("Au revoir, à demain !","إلى اللقاء، إلى الغد!",["Au revoir !","J'ai faim."])]),
("presentation","Je me présente","أقدّم نفسي","1f642",[("Bonjour ! Comment tu t'appelles ?","ما اسمك؟",["Je m'appelle Sami.","Je m'appelle Lina.","Il fait beau."]),("Très bien ! Quel âge as-tu ?","كم عمرك؟",["J'ai huit ans.","J'ai neuf ans.","Je suis un chat."]),("Où habites-tu ?","أين تسكن؟",["J'habite en Tunisie.","J'ai deux mains."]),("Qu'est-ce que tu aimes faire ?","ماذا تحب أن تفعل؟",["J'aime jouer au ballon.","J'aime lire.","Il est sept heures."])]),
("ma_classe","À l'école","في المدرسة","1f3eb",[("Ouvre ton cahier, s'il te plaît.","افتح كراسك من فضلك.",["Oui, maîtresse.","Bonne nuit !"]),("Tu as un crayon ?","هل عندك قلم رصاص؟",["Oui, j'ai un crayon.","Non, je n'ai pas de crayon.","J'ai huit ans."]),("Tu as compris ?","هل فهمت؟",["Oui, j'ai compris.","Non, tu peux répéter ?","Le chat est noir."])]),
("famille","Ma famille","عائلتي","1f46a",[("Tu as des frères et sœurs ?","هل لديك إخوة وأخوات؟",["J'ai un frère et une sœur.","Il pleut."]),("Comment s'appelle ta maman ?","ما اسم أمك؟",["Elle s'appelle Salma.","Elle est rouge."]),("Que fait ton papa ?","ماذا يعمل أبوك؟",["Il est médecin.","Il travaille dans un magasin.","Il est neuf heures."])]),
("magasin","Au magasin","في المتجر","1f3ea",[("Bonjour ! Que veux-tu ?","ماذا تريد؟",["Je voudrais du pain, s'il vous plaît.","Je suis fatigué."]),("Voilà. Et avec ça ?","تفضل. وماذا أيضا؟",["Deux pommes, s'il vous plaît.","J'habite ici."]),("Ça fait un dinar.","الثمن دينار.",["Voilà, merci.","À la plage."]),("Merci, bonne journée !","شكرا، يومك سعيد!",["Merci, au revoir !","J'ai peur."])]),
("aide","Demander de l'aide","طلب المساعدة","1f198",[("Qu'est-ce qui se passe ?","ماذا يحدث؟",["J'ai perdu mon cartable.","J'aime le gâteau."]),("De quelle couleur est-il ?","ما لونه؟",["Il est bleu.","Il est huit heures."]),("Regarde, il est ici !","انظر، إنه هنا!",["Merci beaucoup !","Pardon, je dors."])]),
("chemin","Demander son chemin","السؤال عن الطريق","1f5fa",[("Bonjour, je peux t'aider ?","هل يمكنني مساعدتك؟",["Oui, où est la gare ?","J'ai un chat."]),("Tourne à droite, puis à gauche.","انعطف يمينا ثم يسارا.",["À droite, puis à gauche. Merci !","J'ai soif."]),("Ce n'est pas loin.","ليس بعيدا.",["Super, au revoir !","Il est vert."])]),
("restaurant","Au restaurant","في المطعم","1f37d",[("Bonjour ! Tu as faim ?","هل أنت جائع؟",["Oui, j'ai très faim.","Je vais à l'école."]),("Tu veux du couscous ou du poisson ?","هل تريد كسكسي أم سمك؟",["Je voudrais du couscous.","Je voudrais du poisson.","Je suis un élève."]),("Et pour boire ?","وماذا تشرب؟",["De l'eau, s'il vous plaît.","Un cahier, s'il vous plaît."]),("C'est bon ?","هل هو لذيذ؟",["Oui, c'est délicieux !","Oui, il est grand."])]),
("telephone","Au téléphone","على الهاتف","1f4de",[("Allô ? Qui est là ?","ألو؟ من معي؟",["Bonjour, c'est Sami.","Le ciel est bleu."]),("Tu veux parler à Ali ?","هل تريد التحدث مع علي؟",["Oui, s'il vous plaît.","Je mange une pomme."]),("Il n'est pas là. Tu peux rappeler ce soir ?","ليس هنا. هل يمكنك الاتصال مساء؟",["D'accord, à ce soir !","Il a froid."])]),
("ma_journee","Ma journée","يومي","1f305",[("À quelle heure tu te réveilles ?","متى تستيقظ؟",["Je me réveille à sept heures.","Je suis tunisien."]),("Qu'est-ce que tu manges le matin ?","ماذا تأكل صباحا؟",["Je mange du pain et je bois du lait.","Je mange une chaise."]),("Que fais-tu après l'école ?","ماذا تفعل بعد المدرسة؟",["Je fais mes devoirs et je joue.","C'est un éléphant."])]),
("emotions","Comment tu te sens ?","كيف تشعر؟","1f60a",[("Tu es triste ?","هل أنت حزين؟",["Oui, je suis un peu triste.","Non, je suis content.","Oui, il est rond."]),("Pourquoi ?","لماذا؟",["Mon ami est malade.","J'ai un nouveau jeu.","À gauche."]),("On va jouer ensemble ?","هل نلعب معا؟",["Oui, avec plaisir !","Il est midi."])]),
("decrire","Je décris une image","أصف صورة","1f3d6",[("Regarde l'image. Où sommes-nous ?","أين نحن؟",["Nous sommes à la plage.","Nous sommes en classe."]),("Que vois-tu ?","ماذا ترى؟",["Je vois la mer et un parasol.","Je vois un lion."]),("Quel temps fait-il ?","كيف الطقس؟",["Il fait beau.","Il neige."])]),
]

RIDDLES = [
("J'ai deux roues et tu pédales pour avancer.","لي عجلتان وتحركني بقدميك.","vélo",["voiture","avion","bateau"]),
("Je suis jaune et le singe m'adore.","أنا أصفر والقرد يعشقني.","banane",["pomme","tomate","raisin"]),
("Je brille le jour et je donne de la chaleur.","أضيء في النهار وأعطي الحرارة.","soleil",["lune","nuage","étoile"]),
("Je dis miaou.","أقول مياو.","chat",["chien","vache","lion"]),
("Tu mets tes livres dans moi.","تضع كتبك بداخلي.","cartable",["chapeau","lit","chaussure"]),
("Je suis très grand et j'ai une longue trompe.","أنا كبير جدا ولي خرطوم طويل.","éléphant",["souris","lapin","canard"]),
("Je porte une maison sur mon dos.","أحمل بيتي على ظهري.","tortue",["oiseau","cheval","poisson"]),
("Tu m'ouvres quand il pleut.","تفتحني عندما تمطر.","parapluie",["ballon","fenêtre","livre"]),
("Je soigne les malades.","أعالج المرضى.","médecin",["pompier","cuisinier","peintre"]),
("Je suis blanc et la vache me donne.","أنا أبيض وتعطيني البقرة.","lait",["eau","miel","pain"]),
("Je tombe du ciel et je mouille tout.","أنزل من السماء وأبلل كل شيء.","pluie",["soleil","feu","fleur"]),
("Je vole et je fais du miel.","أطير وأصنع العسل.","abeille",["papillon","poule","canard"]),
]

# Thèmes : id | fr | ar | emoji | trimestre
THEMES = """
ecole|L'école|المدرسة|1f3eb|1
famille|La famille et les amis|العائلة والأصدقاء|1f46a|1
couleurs|Les couleurs|الألوان|1f3a8|1
nombres|Les nombres|الأعداد|1f522|1
corps|Le corps humain|جسم الإنسان|1f9b6|1
maison|La maison|المنزل|1f3e0|1
animaux|Les animaux|الحيوانات|1f408|2
aliments|Les aliments|الأطعمة|1f34e|2
vetements|Les vêtements|الملابس|1f455|2
temps|Les jours et les saisons|الأيام والفصول|1f4c5|2
mois|Les mois|الأشهر|1f5d3|2
hygiene|La santé et l'hygiène|الصحة والنظافة|1f9fc|2
actions|Les activités|الأنشطة|1f3c3|2
emotions|Les émotions|المشاعر|1f60a|2
transports|Les moyens de transport|وسائل النقل|1f697|3
metiers|Les métiers|المهن|1f9d1-200d-1f692|3
nature|La nature|الطبيعة|1f333|3
environnement|L'environnement|البيئة|267b|3
loisirs|Les loisirs|الهوايات|26bd|3
fetes|Les fêtes|الأعياد والحفلات|1f389|3
communication|La communication|التواصل|2709|3
vie|La vie quotidienne|الحياة اليومية|1f6cd|3
"""

# Consignes et encouragements lus par la voix de l'application
UI_SPEECH = """
Bravo, tu progresses !
Très bien !
Super !
Écoute encore une fois.
Essayons plus lentement.
Répète après moi.
Le micro n'a pas bien entendu, réessaie.
Je ne suis pas certain de ce son, écoutons-le ensemble.
Concentre-toi sur ce son.
Presque ! Regarde bien.
Ce n'est pas grave, on essaie encore.
Voici la réponse.
Écoute et choisis.
Bonjour ! Je suis ton professeur.
Écoute, regarde, puis parle.
Appuie sur le micro et parle.
La séance est terminée. Bravo !
Choisis la bonne réponse.
Mets dans le bon ordre.
Écris ce que tu entends.
Écoute la différence.
Trouve les paires.
Très bien, continuons !
On révise ensemble.
Bonjour, je m'appelle Lina.
"""
