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
import kotlinx.coroutines.launch
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.audio.SpeechOutcome
import tn.monfrancais.intelligent.data.Lookup
import tn.monfrancais.intelligent.ui.*

/** Traduction pédagogique limitée aux mots et phrases vérifiés de l'application. */
object Dictionary {
    data class Hit(val fr: String, val ar: String, val image: String?, val word: Word?, val exact: Boolean, val sense: Sense? = null)
    private val marks = Regex("[\u064B-\u065F\u0670\u0640]"); private fun ar(s: String) = marks.replace(s, "").replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه').replace(Regex("[؟!،.?]"), "").trim()
    fun isArabic(q: String) = q.any { it in '\u0600'..'\u06FF' }
    private fun frKey(s: String) = French.stripAccents(French.words(s).joinToString(" ")).trim()
    fun search(lib: Library, q: String): List<Hit> { if (q.isBlank()) return emptyList(); val all = lib.words.map { Hit(it.display, it.ar, it.image, it, false, lib.glossary.sense(it.fr)) } + lib.glossary.senses.filter { it.word?.fr != it.fr }.map { Hit(it.fr, it.ar, it.word?.image, null, false, it) } + lib.phrases.map { Hit(it.fr, it.ar, it.image, null, false) }
        val scored = if (isArabic(q)) { val k = ar(q); all.mapNotNull { h -> val a = ar(h.ar); val s = when { a == k || a == "ال$k" || k == "ال$a" -> 0; a.startsWith(k) -> 1; " $k" in a -> 2; k.length >= 3 && k in a -> 3; else -> return@mapNotNull null }; s to h } }
        else { val k = frKey(q); if (k.isEmpty()) return emptyList(); all.mapNotNull { h -> val f = frKey(h.fr); val w = h.word?.let { frKey(it.fr) }; val s = when { f == k || w == k -> 0; w?.startsWith(k) == true || f.startsWith(k) -> 1; " $k" in " $f" -> 2; k.length >= 4 && WritingChecker.distance(w ?: f, k) == 1 -> 3; else -> return@mapNotNull null }; s to h } }
        return scored.sortedWith(compareBy({ it.first }, { it.second.word == null }, { it.second.fr.length })).distinctBy { it.second.fr }.take(20).map { (s, h) -> h.copy(exact = s == 0) } }
    /** Phrase inconnue : on montre seulement les mots connus, en le disant. */
    fun byWord(lib: Library, q: String): List<Word> = if (isArabic(q)) emptyList() else { val ks = French.words(q).map { frKey(it) }; val by = lib.words.associateBy { frKey(it.fr) }; ks.mapNotNull { by[it] ?: by[it.removeSuffix("s")] }.distinct() }
}

@Composable fun TranslateScreen() { val app = LocalApp.current; val nav = LocalNav.current; val s = LocalSettings.current; val p = LocalPalette.current; val lib = library(); val scope = rememberCoroutineScope(); var q by rememberSaveable { mutableStateOf("") }; var note by remember { mutableStateOf<String?>(null) }; val hist by remember { app.dao.lookups(s.profileId) }.collectAsState(emptyList()); val res = remember(q, lib) { Dictionary.search(lib, q) }; val exact = res.firstOrNull { it.exact }; val fullScreenSense = exact?.sense; val single = if (q.isNotBlank() && exact == null) Dictionary.byWord(lib, q) else emptyList(); val nope = tr("Je n'ai pas compris. Réessaie ou écris le mot.", "لم أفهم. أعد أو اكتب الكلمة.")
    fun keep(x: String, fav: Boolean? = null) = scope.launch { if (s.profileId != 0L && x.isNotBlank()) { val o = hist.find { it.query == x }; app.dao.save(Lookup(s.profileId, x, fav ?: o?.favorite ?: false, System.currentTimeMillis())) } }
    val mic = rememberMic(null) { o -> note = null; if (o is SpeechOutcome.Heard) { q = findWord(lib, o.recognition.text)?.takeIf { Dictionary.search(lib, o.recognition.text).none { h -> h.exact } }?.fr ?: Tutor(lib).understand(o.recognition.text).takeIf { it.request != null && Dictionary.search(lib, o.recognition.text).none { h -> h.exact } }?.sense?.fr ?: o.recognition.text; keep(q) } else note = nope }
    Screen(tr("Dictionnaire parlant", "القاموس الناطق"), { nav.back() }) { TwoPane({
        Field(q, { q = it.take(80) }, tr("Un mot en français ou en arabe", "كلمة بالفرنسية أو بالعربية"), ime = ImeAction.Search, onSearch = { keep(q.trim()) })
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { MicButton(mic, focus = true); Text(tr("Dis le mot en français", "قل الكلمة بالفرنسية"), style = MaterialTheme.typography.bodyMedium) }; note?.let { Text(it, color = p.review) }
        if (hist.isNotEmpty()) { Text(tr("Favoris et dernières recherches", "المفضلة وآخر البحوث"), style = MaterialTheme.typography.titleMedium); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { hist.take(12).forEach { h -> Tile({ q = h.query }, padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp), border = p.soft.copy(alpha = .4f)) { Text((if (h.favorite) "★ " else "") + h.query) } } } } }) {
        if (fullScreenSense == null) exact?.let { h -> Panel(Modifier.fillMaxWidth(), p.tints[0]) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { Pic(h.image, null, Modifier.size(100.dp)); Column(Modifier.weight(1f)) { Fr(h.fr, style = MaterialTheme.typography.displayMedium, align = TextAlign.Start); Ar(h.ar, style = MaterialTheme.typography.headlineMedium, color = p.ink); h.word?.tn?.let { Ar("بالتونسي: $it") } } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Btn(tr("Écouter", "اسمع"), { app.speaker.play(h.fr); keep(h.word?.fr ?: h.fr) }, icon = Ic.SOUND, primary = true); Btn(tr("En arabe", "بالعربية"), { app.speaker.play(h.ar, lang = "ar") }, icon = Ic.SOUND); Btn(tr("Répéter", "كرر"), { nav.go("say/${android.net.Uri.encode(h.fr)}") }, icon = Ic.MIC); val k = h.word?.fr ?: h.fr; val fav = hist.any { it.query == k && it.favorite }; IconBtn(Ic.STAR, if (fav) tr("Retirer des favoris", "حذف من المفضلة") else tr("Ajouter aux favoris", "أضف إلى المفضلة"), { keep(k, !fav) }, color = if (fav) p.accent else p.surface) }
            h.word?.exampleFr?.takeIf { it.isNotBlank() }?.let { e -> Fr(e, align = TextAlign.Start); Ar(h.word.exampleAr) } }; val noTts by app.speaker.unavailable.collectAsState(); if (noTts) Text(tr("La voix arabe demande une voix installée dans l'appareil (réglages de synthèse vocale).", "الصوت العربي يحتاج إلى صوت مثبت في الجهاز (إعدادات تحويل النص إلى كلام)."), style = MaterialTheme.typography.bodyMedium) }
        fullScreenSense?.let { x -> Panel(Modifier.fillMaxWidth(), p.tints[0]) { WordCardBody(x, null, lib, false) { o -> q = o.fr } } }
        val more = res.filter { it !== exact }.take(8); if (more.isNotEmpty()) { Text(tr("Voir aussi", "انظر أيضا"), style = MaterialTheme.typography.titleMedium); more.forEach { h -> Tile({ q = h.word?.fr ?: h.fr; keep(q) }, Modifier.fillMaxWidth(), align = Alignment.CenterStart) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Pic(h.image, null, Modifier.size(40.dp)); Fr(h.fr, Modifier.weight(1f), align = TextAlign.Start); Ar(h.ar) } } } }
        if (single.isNotEmpty() && single.size > 1) { Text(tr("Je ne connais pas cette phrase entière. Voici les mots que je connais :", "لا أعرف هذه الجملة كاملة. هذه الكلمات التي أعرفها:"), color = p.review); single.forEach { w -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Fr(w.display); Ar(w.ar) } } }
        if (q.isNotBlank() && res.isEmpty() && single.size < 2) Text(tr("Ce mot n'est pas encore dans l'application. Un adulte peut l'ajouter dans l'espace pédagogique.", "هذه الكلمة ليست في التطبيق بعد. يمكن لراشد إضافتها في الفضاء البيداغوجي.")); if (q.isBlank()) Text(tr("${lib.glossary.senses.size} mots et expressions, ${lib.phrases.size} phrases, disponibles sans Internet.", "${lib.glossary.senses.size} كلمة وعبارة و${lib.phrases.size} جملة بلا إنترنت."), color = p.soft) } } }
