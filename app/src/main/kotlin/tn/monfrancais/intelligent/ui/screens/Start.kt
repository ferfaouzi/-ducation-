package tn.monfrancais.intelligent.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.data.*
import tn.monfrancais.intelligent.ui.*

val Avatars = listOf("1f98a", "1f43c", "1f42f", "1f438", "1f984", "1f989", "1f981", "1f422", "1f466", "1f467", "1f680", "1f333")
data class Teacher(val id: String, val image: String, val fr: String, val ar: String, val hello: String, val voice: String = "f")
val Teachers = listOf(Teacher("lina", "1f469-200d-1f3eb", "Madame Lina", "الأستاذة لينا", "Bonjour, je m'appelle Lina."), Teacher("alex", "1f468-200d-1f3eb", "Professeur Alex", "الأستاذ أليكس", "Bonjour ! Je suis ton professeur.", "m"), Teacher("ami", "1f466", "Mon ami Sami", "صديقي سامي", "Bonjour ! Je suis ton professeur.", "m"), Teacher("prof", "1f989", "Mon professeur", "أستاذي", "Bonjour ! Je suis ton professeur."), Teacher("smart", "1f916", "Mon ami robot", "أستاذي الذكي", "Bonjour ! Je suis ton professeur."))
@Composable fun teacher(): Teacher? { val id = LocalSettings.current.teacher; return Teachers.find { it.id == id } }

/** Premier lancement : langue, puis enfant. Aucun compte, un prénom ou un surnom suffit. */
@Composable fun StartScreen() { val app = LocalApp.current; val nav = LocalNav.current; val s = LocalSettings.current; val scope = rememberCoroutineScope(); var page by rememberSaveable { mutableIntStateOf(0) }
    when (page) {
        0 -> Screen("Mon Français Intelligent", null) { Text("Choisis ta langue  ·  اختر لغتك", style = MaterialTheme.typography.headlineMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) { listOf(Lang.FR to "Français", Lang.AR to "العربية").forEachIndexed { i, (l, n) -> Tile({ scope.launch { app.settings.update { it.copy(lang = l) }; page = 1 } }, Modifier.weight(1f).height(120.dp).then(if (i == 0) Modifier.startFocus() else Modifier), color = LocalPalette.current.tints[i]) { Text(n, style = MaterialTheme.typography.headlineLarge) } } }
            Text("Les leçons sont en français. Les menus et l'aide changent de langue.\nالدروس بالفرنسية، أما القوائم والمساعدة فتتغير لغتها.") }
        1 -> Screen(tr("Aide pendant les leçons", "المساعدة أثناء الدروس"), { page = 0 }) { Text(tr("En quelle langue expliquer les mots difficiles ?", "بأي لغة نشرح الكلمات الصعبة؟")); listOf(Triple(Help.AR, "العربية", tr("Arabe standard simple", "عربية فصحى بسيطة")), Triple(Help.TN, "تونسي", tr("Tunisien, avec l'arabe quand il manque", "التونسية، مع العربية عند الحاجة")), Triple(Help.NONE, tr("Sans aide", "بدون مساعدة"), tr("Tout en français", "كل شيء بالفرنسية"))).forEachIndexed { i, (h, n, d) -> Tile({ scope.launch { app.settings.update { it.copy(help = h) }; page = 2 } }, Modifier.fillMaxWidth().then(if (i == 0) Modifier.startFocus() else Modifier), align = Alignment.CenterStart) { Column { Text(n, style = MaterialTheme.typography.titleLarge); Text(d, style = MaterialTheme.typography.bodyMedium) } } } }
        else -> ProfileForm({ page = 1 }) { name, av -> scope.launch { val id = app.dao.save(Profile(name = name, avatar = av)); app.settings.update { it.copy(profileId = id) }; nav.go("level") } }
    }
}
@Composable fun ProfileForm(back: () -> Unit, save: (String, String) -> Unit) { var name by rememberSaveable { mutableStateOf("") }; var av by rememberSaveable { mutableStateOf(Avatars[0]) }; val p = LocalPalette.current
    Screen(tr("Qui apprend ?", "من يتعلم؟"), back) { Text(tr("Un prénom ou un surnom suffit. Il reste sur cet appareil.", "يكفي اسم أو لقب. يبقى على هذا الجهاز فقط."))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { Avatars.forEachIndexed { i, a -> Tile({ av = a }, Modifier.size(84.dp).then(if (i == 0) Modifier.startFocus() else Modifier), color = if (a == av) p.accent else p.surface, padding = PaddingValues(8.dp), label = tr("Image ${i + 1}", "صورة ${i + 1}") + if (a == av) tr(", choisie", "، مختارة") else "") { Pic(a, null, Modifier.size(60.dp)) } } }
        Field(name, { name = it.take(20) }, tr("Prénom ou surnom", "الاسم أو اللقب"), Modifier.widthIn(max = 420.dp).fillMaxWidth())
        val fallback = tr("Mon profil", "ملفي"); Btn(tr("Continuer", "متابعة"), { save(name.trim().ifBlank { fallback }, av) }, icon = Ic.NEXT, primary = true) } }

@Composable fun LevelScreen() { val app = LocalApp.current; val nav = LocalNav.current; val scope = rememberCoroutineScope(); val s = LocalSettings.current
    fun start(l: Int) = scope.launch { app.dao.profilesNow().find { it.id == s.profileId }?.let { app.dao.save(it.copy(startLevel = l)) }; app.settings.update { it.copy(onboarded = true) }; nav.home() }
    Screen(tr("Par où commencer ?", "من أين نبدأ؟"), { nav.back() }) {
        listOf(Triple(tr("Je commence depuis le début", "أبدأ من الصفر"), "1f331", 0), Triple(tr("Je connais les lettres", "أعرف الحروف"), "1f524", 2), Triple(tr("Je lis des mots et des phrases simples", "أقرأ كلمات وجملا بسيطة"), "1f4d6", 4)).forEachIndexed { i, (t, im, l) -> Tile({ start(l) }, Modifier.fillMaxWidth().then(if (i == 0) Modifier.startFocus() else Modifier), align = Alignment.CenterStart) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Pic(im, null, Modifier.size(56.dp)); Text(t, style = MaterialTheme.typography.titleLarge) } } }
        Tile({ nav.go("placement") }, Modifier.fillMaxWidth(), color = LocalPalette.current.tints[1], align = Alignment.CenterStart) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Pic("1f3af", null, Modifier.size(56.dp)); Column { Text(tr("Petit jeu pour trouver mon niveau", "لعبة قصيرة لمعرفة مستواي"), style = MaterialTheme.typography.titleLarge); Text(tr("12 questions au plus. Il n'y a pas de note.", "12 سؤالا على الأكثر، بدون عدد."), style = MaterialTheme.typography.bodyMedium) } } }
        Text(tr("Toutes les leçons restent ouvertes, quel que soit le choix.", "كل الدروس تبقى مفتوحة مهما كان الاختيار."), color = LocalPalette.current.soft) }
}

@Composable fun PlacementScreen() { val app = LocalApp.current; val nav = LocalNav.current; val scope = rememberCoroutineScope(); val s = LocalSettings.current; val p = LocalPalette.current; val lib by app.content.library.collectAsState(); val test = remember { PlacementTest(lib!!) }; var n by remember { mutableIntStateOf(0) }; var picked by remember { mutableStateOf<Int?>(null) }
    val names = mapOf(1 to tr("reconnaître les lettres", "التعرف على الحروف"), 2 to tr("comprendre des mots", "فهم الكلمات"), 3 to tr("lire des syllabes", "قراءة المقاطع"), 4 to tr("lire des mots", "قراءة الكلمات"), 5 to tr("choisir le bon mot", "اختيار الكلمة المناسبة"), 6 to tr("comprendre un texte", "فهم نص"))
    if (n >= 0 && test.finished) Screen(tr("Ton point de départ", "نقطة انطلاقك"), null) { Pic("1f3af", null, Modifier.size(120.dp)); val ok = test.acquired
        if (ok.isNotEmpty()) Text(tr("Tu sais déjà : ", "تعرف مسبقا: ") + ok.mapNotNull { names[it] }.joinToString("، ".takeIf { s.lang == Lang.AR } ?: ", "), style = MaterialTheme.typography.titleLarge)
        test.toWork.sorted().let { w -> if (w.isNotEmpty()) Text(tr("On va travailler : ", "سنعمل على: ") + w.mapNotNull { names[it] }.joinToString(", ")) }; Text(tr("Ce petit jeu donne une idée, pas une note. Tu peux changer de niveau quand tu veux.", "هذه اللعبة تعطي فكرة لا عددا. يمكنك تغيير المستوى متى شئت."))
        Btn(tr("Commencer", "لنبدأ"), { scope.launch { app.dao.profilesNow().find { it.id == s.profileId }?.let { app.dao.save(it.copy(startLevel = test.level)) }; app.settings.update { it.copy(onboarded = true) }; nav.home() } }, Modifier.startFocus(), Ic.NEXT, primary = true) }
    else { val q = test.steps[test.index].second; LaunchedEffect(n) { q.say?.let { app.speaker.play(it) } }
        Screen(tr("Question ${n + 1}", "السؤال ${n + 1}"), { nav.back() }) { TwoPane({ q.image?.let { Pic(it, null, Modifier.size(150.dp)) }; Fr(q.promptFr, style = if (q.promptFr.length > 80) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium); Ar(aid(q.promptAr)); q.say?.let { Listen(it) } }) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { q.options.forEachIndexed { i, o -> Tile({ if (picked == null) { picked = i; scope.launch { kotlinx.coroutines.delay(350); test.answer(i == q.correct); picked = null; n++ } } }, Modifier.widthIn(min = 120.dp).then(if (i == 0) Modifier.startFocus(n) else Modifier), color = if (picked == i) p.tints[1] else p.surface, border = p.soft.copy(alpha = .4f), label = o.text ?: tr("Image ${i + 1}", "الصورة ${i + 1}")) { Column(horizontalAlignment = Alignment.CenterHorizontally) { o.image?.let { Pic(it, null, Modifier.size(100.dp)) }; o.text?.let { Fr(it, style = MaterialTheme.typography.headlineMedium) } } } } }
            Btn(tr("Je ne sais pas", "لا أعرف"), { test.answer(false); n++ }) } } }
}
