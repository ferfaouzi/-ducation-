package tn.monfrancais.intelligent.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.audio.SpeechOutcome
import tn.monfrancais.intelligent.data.Lookup
import tn.monfrancais.intelligent.ui.*

/** Traduction pédagogique limitée aux mots et phrases vérifiés de l'application. */
object Dictionary {
    data class Hit(val fr: String, val ar: String, val image: String?, val word: Word?, val exact: Boolean, val sense: Sense? = null)
    private val marks = Regex("[\u064B-\u065F\u0670\u0640]"); private val signs = Regex("[؟!،.?]"); private fun ar(s: String) = marks.replace(s, "").replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه').replace(signs, "").trim()
    fun isArabic(q: String) = q.any { it in '\u0600'..'\u06FF' }
    private fun frKey(s: String) = French.stripAccents(French.words(s).joinToString(" ")).trim()
    private class Entry(val hit: Hit, val fr: String, val word: String?, val ar: String)
    private class Index(val lib: Library) { val all = (lib.words.map { Hit(it.display, it.ar, it.image, it, false, lib.glossary.sense(it.fr)) } + lib.glossary.senses.filter { it.word?.fr != it.fr }.map { Hit(it.fr, it.ar, it.word?.image, null, false, it) } + lib.phrases.map { Hit(it.fr, it.ar, it.image, null, false) }).map { h -> Entry(h, frKey(h.fr), h.word?.let { frKey(it.fr) }, ar(h.ar)) } }
    @Volatile private var index: Index? = null
    /** Prépare la recherche une fois pour toutes. Long sur une TV : jamais sur le fil de l'affichage. */
    @Synchronized private fun index(lib: Library): Index = index?.takeIf { it.lib === lib } ?: Index(lib).also { index = it }
    fun search(lib: Library, q: String): List<Hit> { if (q.isBlank()) return emptyList(); val all = index(lib).all
        val scored = if (isArabic(q)) { val k = ar(q); all.mapNotNull { h -> val a = h.ar; val s = when { a == k || a == "ال$k" || k == "ال$a" -> 0; a.startsWith(k) -> 1; " $k" in a -> 2; k.length >= 3 && k in a -> 3; else -> return@mapNotNull null }; s to h.hit } }
        else { val k = frKey(q); if (k.isEmpty()) return emptyList(); all.mapNotNull { h -> val f = h.fr; val w = h.word; val s = when { f == k || w == k -> 0; w?.startsWith(k) == true || f.startsWith(k) -> 1; " $k" in " $f" -> 2; k.length >= 4 && WritingChecker.distance(w ?: f, k) == 1 -> 3; else -> return@mapNotNull null }; s to h.hit } }
        return scored.sortedWith(compareBy({ it.first }, { it.second.word == null }, { it.second.fr.length })).distinctBy { it.second.fr }.take(20).map { (s, h) -> h.copy(exact = s == 0) } }
    /** Phrase inconnue : on montre seulement les mots connus, en le disant. */
    fun byWord(lib: Library, q: String): List<Word> = if (isArabic(q)) emptyList() else { val ks = French.words(q).map { frKey(it) }; val by = lib.words.associateBy { frKey(it.fr) }; ks.mapNotNull { by[it] ?: by[it.removeSuffix("s")] }.distinct() }
}

private class Found(val q: String, val hits: List<Dictionary.Hit>, val words: List<Word>)

/** Pendant la frappe : une liste courte. La fiche complète s'ouvre seulement quand l'enfant choisit un mot ou valide. La recherche ne tourne jamais sur le fil de l'affichage. */
@Composable fun TranslateScreen() { val app = LocalApp.current; val nav = LocalNav.current; val s = LocalSettings.current; val p = LocalPalette.current; val lib = library(); val scope = rememberCoroutineScope(); var q by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableStateOf<String?>(null) }; var note by remember { mutableStateOf<String?>(null) }; val hist by remember { app.dao.lookups(s.profileId) }.collectAsState(emptyList()); val nope = tr("Je n'ai pas compris. Réessaie ou écris le mot.", "لم أفهم. أعد أو اكتب الكلمة.")
    val found by produceState(Found("", emptyList(), emptyList()), q, lib) { if (q.isNotBlank()) delay(180); value = withContext(Dispatchers.Default) { val h = Dictionary.search(lib, q); Found(q, h, if (h.none { it.exact }) Dictionary.byWord(lib, q) else emptyList()) } }
    val res = if (q.isBlank()) emptyList() else found.hits; val ready = found.q == q; val exact = res.firstOrNull { it.exact }
    fun keep(x: String, fav: Boolean? = null) = scope.launch { if (s.profileId != 0L && x.isNotBlank()) { val o = hist.find { it.query == x }; app.dao.save(Lookup(s.profileId, x, fav ?: o?.favorite ?: false, System.currentTimeMillis())) } }
    fun show(x: String) { q = x.trim(); open = q }
    val mic = rememberMic(null) { o -> note = null; if (o is SpeechOutcome.Heard) { val t = o.recognition.text; scope.launch { show(withContext(Dispatchers.Default) { if (Dictionary.search(lib, t).any { it.exact }) t else findWord(lib, t)?.fr ?: Tutor(lib).understand(t).takeIf { it.request != null }?.sense?.fr ?: t }) } } else note = nope }
    Screen(tr("Dictionnaire parlant", "القاموس الناطق"), { nav.back() }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Field(q, { q = it.take(80); open = null }, tr("Un mot en français ou en arabe", "كلمة بالفرنسية أو بالعربية"), Modifier.weight(1f), ime = ImeAction.Search, onSearch = { if (q.isNotBlank()) show(q) }); MicButton(mic, focus = true) }
        note?.takeIf { q.isBlank() }?.let { Text(it, color = p.review) }
        val pick = exact.takeIf { ready && open == q }; val sense = pick?.sense
        if (sense != null) Panel(Modifier.fillMaxWidth(), p.tints[0]) { WordCardBody(sense, null, lib, false) { o -> show(o.fr) } }
        else if (pick != null) Panel(Modifier.fillMaxWidth(), p.tints[0]) { LaunchedEffect(pick.fr) { app.speaker.play(pick.fr, s.speed) }; Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { Pic(pick.image, null, Modifier.size(100.dp)); Column(Modifier.weight(1f)) { Fr(pick.fr, style = MaterialTheme.typography.displayMedium, align = TextAlign.Start); Ar(pick.ar, style = MaterialTheme.typography.headlineMedium, color = p.ink) } }
            val fav = hist.any { it.query == pick.fr && it.favorite }; FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Btn(tr("Écouter", "اسمع"), { app.speaker.play(pick.fr, s.speed); keep(pick.fr) }, icon = Ic.SOUND, primary = true); Btn(tr("En arabe", "بالعربية"), { app.speaker.play(pick.ar, lang = "ar") }, icon = Ic.SOUND); Btn(tr("Répéter", "كرر"), { nav.go("say/${android.net.Uri.encode(pick.fr)}") }, icon = Ic.MIC); IconBtn(Ic.STAR, if (fav) tr("Retirer des favoris", "حذف من المفضلة") else tr("Ajouter aux favoris", "أضف إلى المفضلة"), { keep(pick.fr, !fav) }, color = if (fav) p.accent else p.surface) } }
        val more = res.filter { it !== pick }.take(8); if (more.isNotEmpty()) { Text(if (pick != null) tr("Voir aussi", "انظر أيضا") else tr("Choisis un mot", "اختر كلمة"), style = MaterialTheme.typography.titleMedium); more.forEach { h -> Tile({ show(h.word?.fr ?: h.fr) }, Modifier.fillMaxWidth(), align = Alignment.CenterStart, label = h.fr) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Pic(h.image, null, Modifier.size(40.dp)); Fr(h.fr, Modifier.weight(1f), align = TextAlign.Start); Ar(h.ar) } } } }
        val words = if (q.isBlank()) emptyList() else found.words; if (ready && words.size > 1) { Text(tr("Je ne connais pas cette phrase entière. Voici les mots que je connais :", "لا أعرف هذه الجملة كاملة. هذه الكلمات التي أعرفها:"), color = p.review); words.forEach { w -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Fr(w.display); Ar(w.ar) } } }
        if (q.isNotBlank() && ready && res.isEmpty() && words.size < 2) Text(tr("Ce mot n'est pas encore dans l'application. Un adulte peut l'ajouter dans l'espace pédagogique.", "هذه الكلمة ليست في التطبيق بعد. يمكن لراشد إضافتها في الفضاء البيداغوجي."))
        if (q.isBlank()) { Text(tr("Écris un mot, ou dis-le en français.", "اكتب كلمة أو قلها بالفرنسية."), color = p.soft)
            if (hist.isNotEmpty()) { Text(tr("Favoris et dernières recherches", "المفضلة وآخر البحوث"), style = MaterialTheme.typography.titleMedium); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { hist.take(12).forEach { h -> Tile({ show(h.query) }, padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp), border = p.soft.copy(alpha = .4f)) { Text((if (h.favorite) "★ " else "") + h.query) } } } }
            Text(tr("${lib.glossary.senses.size} mots et expressions, ${lib.phrases.size} phrases, disponibles sans Internet.", "${lib.glossary.senses.size} كلمة وعبارة و${lib.phrases.size} جملة بلا إنترنت."), color = p.soft) } } }
