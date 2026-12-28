"""Contenu original (phonétique, alphabet, phrases). Statut : à relire par un enseignant tunisien."""

# lettre | nom à prononcer | type | mots exemples | conseil fr | conseil ar
LETTERS = """
a|a|v|avion,arbre,ami|Ouvre grand la bouche.|افتح فمك جيدا.
b|bé|c|ballon,bateau,bébé|Ferme les lèvres et fais vibrer ta voix.|أغلق شفتيك واجعل صوتك يهتز، مثل الباء.
c|cé|c|cartable,citron,camion|C fait « k » dans cartable et « s » dans citron.|حرف C ينطق ك في cartable وس في citron.
d|dé|c|douche,dent,drapeau|La langue touche derrière les dents.|اللسان يلمس خلف الأسنان، مثل الدال.
e|e|v|cheval,chemise,fenêtre|Avance un peu les lèvres.|قدّم شفتيك قليلا.
f|effe|c|fille,fleur,feu|Les dents touchent la lèvre du bas. On souffle.|الأسنان تلمس الشفة السفلى وننفخ، مثل الفاء.
g|gé|c|garçon,gâteau,girafe|G fait « g » dans garçon et « j » dans girafe.|حرف G ينطق ڤ في garçon وج في girafe.
h|hache|c|hiver,hôpital,huit|En français, on n'entend pas le H.|حرف H لا ينطق في الفرنسية.
i|i|v|lit,livre,souris|Souris pour dire i.|ابتسم لتقول i.
j|ji|c|jambe,jaune,jeu|Les lèvres avancent et la voix vibre.|الشفتان إلى الأمام والصوت يهتز.
k|ka|c|kiwi,koala,kangourou|K fait le même son que dans cartable.|K ينطق مثل الكاف.
l|elle|c|lune,lion,lapin|La langue monte derrière les dents.|اللسان يصعد خلف الأسنان، مثل اللام.
m|emme|c|maman,maison,main|Ferme les lèvres, le son passe par le nez.|أغلق شفتيك، الصوت يمر من الأنف.
n|enne|c|nez,nuage,nuit|La langue touche derrière les dents, le son passe par le nez.|اللسان خلف الأسنان والصوت من الأنف، مثل النون.
o|o|v|orange,olive,ordinateur|Fais un petit rond avec les lèvres.|اجعل شفتيك دائرة صغيرة.
p|pé|c|papa,pomme,poule|Ferme les lèvres puis souffle. La voix ne vibre pas.|أغلق شفتيك ثم انفخ. الصوت لا يهتز، ليس باء.
q|ku|c|quatre,mosquée,pastèque|Q est presque toujours avec U.|حرف Q يأتي دائما تقريبا مع U.
r|erre|c|roue,robe,rouge|Le son vient du fond de la gorge, tout doucement.|الصوت يأتي من الحلق بلطف، يشبه الغين.
s|esse|c|soleil,savon,sac|Souffle comme un serpent.|انفخ مثل الثعبان، مثل السين.
t|té|c|table,tomate,tortue|La langue tape derrière les dents.|اللسان يضرب خلف الأسنان، مثل التاء.
u|u|v|lune,tortue,bus|Fais la bouche de « ou » et dis « i ».|ضع شفتيك كأنك تقول ou وقل i.
v|vé|c|vache,vélo,voiture|Les dents touchent la lèvre et la voix vibre.|الأسنان تلمس الشفة والصوت يهتز، ليس فاء.
w|double vé|c|wagon,kiwi|W est une lettre rare.|حرف W نادر.
x|ixe|c|taxi,deux,dix|X fait « ks » dans taxi. On ne l'entend pas dans deux.|X ينطق كس في taxi ولا ينطق في deux.
y|i grec|v|stylo,yeux|Y fait souvent « i ».|Y ينطق غالبا i.
z|zède|c|zèbre,riz,nez|Fais vibrer ta voix comme une abeille.|اجعل صوتك يهتز مثل النحلة، مثل الزاي.
"""

# son id | texte à dire | API | graphies | bouche (ouverture 0-1, arrondi 0-1, langue avant 0-1, hauteur langue 0-1, nasal 0/1) | mots | contraste | conseil fr | conseil ar | conseil tn
SOUNDS = """
a|a|a|a, à, â|0.9,0,0.5,0.1,0|chat,papa,lapin|é|Ouvre grand la bouche.|افتح فمك جيدا.|حلّ فمك مليح.
i|i|i|i, î, y|0.15,0,0.95,0.95,0|lit,livre,souris|é|Souris, la langue est en haut.|ابتسم واللسان إلى الأعلى.|اضحك وقول i.
o|o|o|o, au, eau|0.35,0.85,0.2,0.6,0|vélo,moto,bateau|ou|Fais un petit rond avec les lèvres.|اجعل شفتيك دائرة صغيرة.|اعمل دائرة صغيرة بشفايفك.
u|u|y|u, û|0.15,0.95,0.95,0.95,0|lune,bus,tortue|ou|Dis « i », puis avance les lèvres sans bouger la langue.|قل i ثم قدّم شفتيك دون تحريك اللسان.|قول i، ومن بعد قدّم شفايفك.
ou|ou|u|ou, où, oû|0.2,1,0.1,0.95,0|roue,poule,loup,bouche,rouge|u|Avance les lèvres en rond et dis ou, comme dans la roue.|قدّم شفتيك في شكل دائرة وقل ou كما في la roue.|شفايفك لقدّام كي الدائرة، وقول ou.
é|é|e|é, er, ez|0.35,0,0.9,0.7,0|bébé,école,vélo,clé|è|Souris un peu, la bouche presque fermée.|ابتسم قليلا والفم شبه مغلق.|اضحك شوية وفمك مسكّر شوية.
è|ê|ɛ|è, ê, ai, ei|0.6,0,0.8,0.4,0|tête,fête,lait,fenêtre|é|Ouvre un peu plus la bouche que pour é.|افتح فمك أكثر من é.|حلّ فمك أكثر من é.
eu|eux|ø|eu, œu|0.3,0.8,0.8,0.7,0|feu,bleu,deux,jeu|o|Dis é, puis arrondis les lèvres.|قل é ثم اجعل شفتيك دائرة.|قول é ودوّر شفايفك.
on|on|ɔ̃|on, om|0.4,0.9,0.2,0.5,1|maison,ballon,mouton,savon|an|Fais un petit rond et laisse passer l'air par le nez.|اجعل شفتيك دائرة صغيرة واترك الهواء يمر من الأنف.|دائرة صغيرة والهواء يخرج من خشمك.
an|an|ɑ̃|an, am, en, em|0.85,0.3,0.3,0.1,1|maman,dent,orange,manger|on|Ouvre grand la bouche et laisse passer l'air par le nez.|افتح فمك واترك الهواء يمر من الأنف.|حلّ فمك والهواء من خشمك.
in|hein|ɛ̃|in, ain, ein, im|0.6,0,0.8,0.3,1|lapin,main,pain,matin|an|Souris et laisse passer l'air par le nez.|ابتسم واترك الهواء يمر من الأنف.|اضحك والهواء من خشمك.
oi|oi|wa|oi|0.7,0.6,0.4,0.3,0|oiseau,poisson,trois,noir|ou|Commence par ou, puis ouvre vite vers a.|ابدأ بـ ou ثم افتح بسرعة نحو a.|ابدا بـ ou وحلّ فمك فيسع.
ch|che|ʃ|ch|0.2,0.7,0.6,0.7,0|chat,chien,vache,cheval|j|Mets les lèvres en avant et dis : chut !|قدّم شفتيك وقل: شت! مثل الشين.|كي تقول لصاحبك: شت!
j|je|ʒ|j, ge, gi|0.2,0.7,0.6,0.7,0|jaune,jambe,jeu,rouge|ch|Comme « ch », mais la voix vibre.|مثل ch لكن الصوت يهتز.|كي الـ ch أما الصوت يرعش.
gn|gne|ɲ|gn|0.3,0,0.6,0.95,1|montagne,champignon|n|Colle le milieu de la langue en haut.|ألصق وسط اللسان بأعلى الفم.|لصّق وسط لسانك الفوق.
p|pe|p|p, pp|0,0.1,0.5,0.4,0|papa,pomme,pain,poule|b|Ferme les lèvres et souffle fort. Mets ta main devant : tu sens l'air ?|أغلق شفتيك وانفخ بقوة. ضع يدك أمام فمك: هل تحس بالهواء؟|حط يدك قدّام فمك، تحسّ بالهواء؟
v|ve|v|v|0.1,0,0.5,0.4,0|vache,vélo,voiture,livre|f|Comme « f », mais la voix vibre.|مثل f لكن الصوت يهتز.|كي الفاء أما الصوت يرعش.
r|re|ʁ|r, rr|0.4,0.1,0.1,0.5,0|roue,robe,rouge,riz|l|Le son vient du fond de la gorge, comme un petit غ tout doux.|الصوت من الحلق، يشبه حرف الغين بلطف.|كي الغين أما بالشوية.
f|feu|f|f, ff, ph|0.1,0,0.5,0.4,0|feu,fleur,photo,téléphone|v|Les dents sur la lèvre, on souffle. « ph » fait aussi « f ».|الأسنان على الشفة وننفخ. ph تنطق أيضا f.|ph زادة تتقرا f.
ill|ille|j|ill, il, y|0.3,0,0.8,0.9,0|fille,famille,oreille,soleil|l|Écoute : fille, famille, soleil. Mais dans ville, on entend « l ».|اسمع: fille، famille، soleil. لكن في ville ننطق l.|في ville تتقرا l موش ill.
"""

# paires minimales pour la discrimination : contraste, mot A, mot B
PAIRS = {
 "u/ou": [("la rue","la roue"),("tu","tout"),("pull","poule"),("bu","boue"),("vu","vous")],
 "p/b": [("pain","bain"),("poule","boule"),("pas","bas"),("poisson","boisson")],
 "f/v": [("faux","veau"),("fille","ville"),("feu","vœu"),("neuf","neuve")],
 "é/è": [("les","lait"),("fée","fait"),("dé","dais")],
 "on/an": [("mon","ment"),("bon","banc"),("long","lent"),("son","sang")],
 "in/an": [("vin","vent"),("bain","banc"),("pain","paon")],
 "ch/j": [("chou","joue"),("bouche","bouge"),("chant","gens")],
}

SYLL = [("m","ma me mi mo mu"),("l","la le li lo lu"),("p","pa pe pi po pu"),("t","ta te ti to tu"),
        ("r","ra re ri ro ru"),("s","sa se si so su"),("b","ba be bi bo bu"),("v","va ve vi vo vu"),
        ("f","fa fe fi fo fu"),("ch","cha che chi cho chu")]

# Phrases : fr | ar | thème | emoji
PHRASES = """
Bonjour !|صباح الخير!|saluer|1f44b
Bonsoir !|مساء الخير!|saluer|1f306
Au revoir !|إلى اللقاء!|saluer|1f44b
À demain !|إلى الغد!|saluer|1f31e
Ça va ?|كيف الحال؟|saluer|1f642
Oui, ça va bien, merci.|نعم، أنا بخير، شكرا.|saluer|1f60a
Bonne nuit !|تصبح على خير!|saluer|1f319
Je m'appelle Sami.|اسمي سامي.|presenter|1f466
Comment tu t'appelles ?|ما اسمك؟|presenter|2753
J'ai huit ans.|عمري ثماني سنوات.|presenter|1f382
Quel âge as-tu ?|كم عمرك؟|presenter|2753
Je suis tunisien.|أنا تونسي.|presenter|flag_tn
J'habite en Tunisie.|أسكن في تونس.|presenter|flag_tn
Je suis un élève.|أنا تلميذ.|presenter|1f9d1-200d-1f393
S'il te plaît.|من فضلك.|politesse|1f64f
Merci beaucoup.|شكرا جزيلا.|politesse|1f60a
De rien.|لا شكر على واجب.|politesse|1f44c
Pardon.|عفوا.|politesse|1f615
Excuse-moi.|اعذرني.|politesse|1f614
Je voudrais de l'eau.|أريد ماء.|demander|1f4a7
Est-ce que je peux boire ?|هل يمكنني أن أشرب؟|demander|1f964
J'ai besoin d'aide.|أحتاج إلى مساعدة.|demander|1f198
Je ne comprends pas.|لا أفهم.|demander|1f914
Tu peux répéter ?|هل يمكنك أن تعيد؟|demander|1f501
Où est mon cartable ?|أين محفظتي؟|ecole|1f392
Je vais à l'école.|أذهب إلى المدرسة.|ecole|1f3eb
J'ai un livre.|عندي كتاب.|ecole|1f4d5
J'ouvre mon cahier.|أفتح كراسي.|ecole|1f4d3
Je lis une histoire.|أقرأ قصة.|ecole|1f4d6
J'écris mon nom.|أكتب اسمي.|ecole|270d
La maîtresse est gentille.|المعلمة لطيفة.|ecole|1f469-200d-1f3eb
C'est la récréation.|إنها فترة الراحة.|ecole|1f3c3
J'aime ma famille.|أحب عائلتي.|famille|1f46a
Voici ma maman.|هذه أمي.|famille|1f469
Mon papa travaille.|أبي يعمل.|famille|1f468
J'ai un frère et une sœur.|عندي أخ وأخت.|famille|1f46b
Ma grand-mère raconte une histoire.|جدتي تحكي قصة.|famille|1f475
Le chat est petit.|القط صغير.|animaux|1f408
Le chien court vite.|الكلب يجري بسرعة.|animaux|1f415
L'oiseau chante.|العصفور يغرد.|animaux|1f426
La poule est dans la cour.|الدجاجة في الساحة.|animaux|1f414
La fille mange une pomme.|البنت تأكل تفاحة.|manger|1f34e
J'ai faim.|أنا جائع.|manger|1f37d
J'ai soif.|أنا عطشان.|manger|1f964
Je mange du couscous.|آكل الكسكسي.|manger|1f372
C'est très bon !|هذا لذيذ جدا!|manger|1f60b
Je me lave les mains.|أغسل يدي.|quotidien|1f9fc
Je me réveille à sept heures.|أستيقظ على الساعة السابعة.|quotidien|23f0
Je mets mes chaussures.|ألبس حذائي.|quotidien|1f45f
Je brosse mes dents.|أفرش أسناني.|quotidien|1faa5
Je vais au lit.|أذهب إلى الفراش.|quotidien|1f6cf
Je joue avec mes amis.|ألعب مع أصدقائي.|loisirs|26bd
J'aime dessiner.|أحب الرسم.|loisirs|1f58d
Je sais nager.|أعرف السباحة.|loisirs|1f3ca
Je n'aime pas le citron.|لا أحب الليمون.|gouts|1f34b
J'adore les fraises.|أعشق الفراولة.|gouts|1f353
Je suis content.|أنا سعيد.|emotions|1f60a
Je suis triste.|أنا حزين.|emotions|1f622
J'ai peur.|أنا خائف.|emotions|1f628
Je suis fatigué.|أنا متعب.|emotions|1f634
Il fait beau.|الطقس جميل.|meteo|2600
Il pleut.|الجو ممطر.|meteo|1f327
Il fait froid.|الطقس بارد.|meteo|1f976
Où est la gare ?|أين المحطة؟|rue|1f689
Tourne à gauche.|انعطف يسارا.|rue|2b05
Tourne à droite.|انعطف يمينا.|rue|27a1
C'est loin ?|هل هو بعيد؟|rue|1f5fa
Combien ça coûte ?|كم الثمن؟|achats|1f4b0
Je voudrais deux pommes.|أريد تفاحتين.|achats|1f34e
Allô ? C'est Lina.|ألو؟ أنا لينا.|telephone|1f4de
"""
