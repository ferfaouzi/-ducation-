package tn.monfrancais.intelligent

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tn.monfrancais.domain.*
import tn.monfrancais.domain.companion.*
import tn.monfrancais.intelligent.audio.*
import tn.monfrancais.intelligent.companion.*
import tn.monfrancais.intelligent.data.*
import tn.monfrancais.intelligent.ui.Palettes
import tn.monfrancais.intelligent.ui.screens.*
import java.io.File
import java.net.InetAddress

@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
class DataTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun container() = Container(ctx, AppDb.memory(ctx), CoroutineScope(SupervisorJob() + Dispatchers.Default))

    @Test fun contenuFourniValideAvecTousSesFichiers() = runBlocking { val c = container().content; val base = c.base
        val issues = ContentValidator.check(base, null, c::hasImage, c::hasAudio); assertTrue(issues.take(5).toString(), issues.isEmpty())
        val missing = c.world.countries.filter { !c.hasImage("flag:${it.id}") || !c.hasAudio(it.fr) }.map { it.id }; assertTrue(missing.toString(), missing.isEmpty()); assertEquals(24, c.world.governorates.size)
        // Tout ce que l'enfant peut écouter a son enregistrement.
        val lib = c.lib(); val say = lib.letters.map { "letter:${it.id}" } + lib.sounds.map { "sound:${it.id}" } + lib.words.flatMap { listOf(it.display, it.exampleFr) } + lib.dialogues.flatMap { d -> d.turns.flatMap { it.answers + it.fr + it.wrong } } + base.lessons.flatMap { it.steps }.flatMap { s -> when (s) { is Explain -> listOf(s.say ?: s.textFr, s.example ?: ""); is Conjugation -> s.forms; is Compare -> listOf(s.a, s.b, s.textFr); is Answer -> listOf(s.questionFr, s.expected); is Copy -> listOf(s.text); is SyllableCard -> s.items.map { "syll:$it" }; is Order -> if (s.sep == " ") listOf(s.answer) else emptyList(); else -> emptyList() } }
        val mute = say.filter { it.isNotBlank() && !c.hasAudio(it) }.distinct(); assertTrue("${mute.size} sans voix : ${mute.take(8)}", mute.isEmpty()) }
    @Test fun aucuneLeconNeSeDitOfficielle() { assertEquals(0, container().content.base.lessons.count { it.source.kind == SourceKind.OFFICIAL }); assertTrue(container().content.base.lessons.all { it.source.reference.isNotBlank() }) }

    @Test fun progresSauvegardeEtRestauration() = runBlocking { val a = container(); val id = a.dao.save(Profile(name = "Sami", avatar = "1f98a")); a.progress.practice(id, "word:chat", true, "chat", "chat"); a.progress.practice(id, "word:chat", false, "chat", "chien"); a.progress.saveStep(id, "lettre_a", 3); assertEquals(3, a.dao.lesson(id, "lettre_a")!!.step); a.progress.finish(id, "lettre_a", 3); a.progress.finish(id, "lettre_a", 1); assertEquals("les étoiles ne baissent jamais", 3, a.dao.lesson(id, "lettre_a")!!.stars)
        val first = a.progress.checkBadges(id, a.content.lib()); assertTrue(Badge.FIRST in first); assertTrue(a.progress.checkBadges(id, a.content.lib()).isEmpty())
        val json = a.backup.export(); val b = container(); assertEquals(1, b.backup.restore(json)); val p = b.dao.profilesNow().single(); assertEquals("Sami", p.name); assertEquals(2, b.dao.skill(p.id, "word:chat")!!.attempts); assertTrue(b.dao.lesson(p.id, "lettre_a")!!.done); assertEquals(1, b.dao.rewardsNow(p.id).size); assertTrue(runCatching { b.backup.restore("{\"x\":1}") }.isFailure); assertEquals(1, b.dao.profilesNow().size) }
    @Test fun leDouteDuMoteurNestPasUneErreur() = runBlocking { val a = container(); val id = a.dao.save(Profile(name = "S", avatar = "1f98a")); a.progress.speech(id, PronunciationScorer.noSpeech("la lune"), "u", "lune"); assertNull(a.dao.skill(id, "sound:u")); val r = PronunciationScorer.score("la lune", Recognition("la lune", .95f)); a.progress.speech(id, r, "u", "lune"); assertEquals(1, a.dao.skill(id, "sound:u")!!.successes) }

    @Test fun codeParental() = runBlocking { val s = container().settings; s.setPin("2468"); assertFalse(s.now().pin!!.contains("2468")); assertNull(s.checkPin("2468")); repeat(4) { assertEquals(0L, s.checkPin("0000")) }; assertEquals(30L, s.checkPin("0000")); assertNotNull("bloqué même avec le bon code", s.checkPin("2468")); assertNull(s.checkPin("2468", System.currentTimeMillis() + 31_000)) }
    @Test fun enregistrementsSeulementSiLeParentLePermet() = runBlocking { val a = container(); val id = a.dao.save(Profile(name = "S", avatar = "1f98a")); a.settings.update { it.copy(keepRecordings = false) }; a.keepRecording(id, "chat", FloatArray(1600)); assertTrue(a.dao.recordingsNow().isEmpty()); a.settings.update { it.copy(keepRecordings = true) }; a.keepRecording(id, "chat", FloatArray(1600) { .25f }); val r = a.dao.recordingsNow().single(); val f = File(a.recordingsDir, r.file); assertEquals(.25f, Wav.read(f)[10], .001f); a.deleteAllRecordings(); assertFalse(f.exists()); assertTrue(a.dao.recordingsNow().isEmpty()); a.settings.update { it.copy(keepRecordings = false) } }
    @Test fun supprimerUnEnfantEffaceToutesSesDonnees() = runBlocking { val a = container(); val id = a.dao.save(Profile(name = "S", avatar = "1f98a")); a.progress.practice(id, "word:chat", true, "", ""); a.deleteProfile(a.dao.profilesNow().single()); assertTrue(a.dao.skillsNow(id).isEmpty()); assertTrue(a.dao.attempts(id, 0).isEmpty()) }

    @Test fun packImporteVerifiePuisPublie() = runBlocking { val a = container(); val c = a.content; assertTrue(c.inspect("pas du json") is ContentRepository.Import.Invalid); assertTrue(c.inspect("""{"schema":9,"id":"x","version":1,"titleFr":"","titleAr":""}""") is ContentRepository.Import.Invalid)
        val bad = """{"schema":1,"id":"classe","version":1,"titleFr":"Classe","titleAr":"قسم","lessons":[{"id":"l1","titleFr":"T","titleAr":"ت","level":1,"module":"vocabulaire","source":{"status":"user_import","reference":""},"steps":[{"type":"word","wordId":"inconnu"}]}]}"""; val r = c.inspect(bad) as ContentRepository.Import.Ready; assertTrue(r.issues.any { "Mot inconnu" in it.message }); assertTrue(r.issues.any { "Source" in it.message })
        val d = ContentRepository.draftFromText("Le parc", "Je vais au parc. Le chat dort sur la chaise.", ""); c.publish(d); withTimeout(5000) { while (c.library.value?.lessonById?.containsKey("lire_${d.id}") != true) delay(20) }; a.dao.disable(DisabledLesson("lettre_a")); withTimeout(5000) { while (c.library.value!!.lessons.any { it.id == "lettre_a" }) delay(20) } }
    /** L'exemple du guide « Ajouter une séance » doit marcher tel quel. */
    @Test fun lExempleDuGuideSImporte() = runBlocking { val a = container(); val c = a.content; val guide = listOf("docs", "../docs").map { java.io.File(it, "AJOUTER_UNE_SEANCE.md") }.first { it.exists() }.readText(); val r = c.inspect(guide.substringAfter("```json").substringBefore("```")); assertTrue("$r", r is ContentRepository.Import.Ready); r as ContentRepository.Import.Ready; assertEquals(emptyList<String>(), r.issues.filter { "udio" !in it.message }.map { it.where + " : " + it.message })
        c.publish(r.pack); withTimeout(5000) { while (c.library.value?.classById?.containsKey("classe_exemple") != true) delay(20) }; assertNotNull(c.library.value!!.classById["classe_ou"]) }
    @Test fun leconCreeeParUnAdulteEstValide() = runBlocking { val a = container(); val lib = a.content.lib(); val l = buildLesson(lib, "Mes animaux", "حيواناتي", "", 1, lib.words.filter { it.theme == "animaux" }.take(5).map { it.id }); val k = ContentPack(1, "t", 1, "", "", lessons = listOf(l)); assertTrue(ContentValidator.check(k, lib, a.content::hasImage, a.content::hasAudio).isEmpty()); val w = makeWord("x", "La fusée", "صاروخ", "", "", null, "ecole"); assertEquals("fusée", w.fr); assertEquals("f", w.gender) }

    @Test fun traductionDansLesDeuxSens() = runBlocking { val lib = container().content.lib(); assertEquals("le chat", Dictionary.search(lib, "chat").first().fr); assertEquals("le chat", Dictionary.search(lib, "Le Chat").first().fr); assertEquals("le chat", Dictionary.search(lib, lib.wordById["chat"]!!.ar).first().fr); assertTrue(Dictionary.search(lib, "ecole").first().fr.contains("école")); assertTrue(Dictionary.search(lib, "xyzxyz").isEmpty()); assertTrue(Dictionary.byWord(lib, "le chat mange une pomme").map { it.id }.containsAll(listOf("chat", "pomme"))); assertEquals("chat", findWord(lib, "euh le chat")!!.id) }
    @Test fun contrastesLisibles() { fun ratio(a: Color, b: Color): Float { val x = a.luminance() + .05f; val y = b.luminance() + .05f; return maxOf(x, y) / minOf(x, y) }
        val low = Palettes.flatMap { p -> val bgs = p.tints + p.bg + p.surface; bgs.flatMap { b -> listOf("encre" to ratio(p.ink, b), "doux" to ratio(p.soft, b)) }.filter { it.second < 4.5f }.map { "${p.id} ${it.first} ${it.second}" } + listOf(p.bg, p.surface).flatMap { b -> listOf(p.good, p.review, p.model).map { ratio(it, b) }.filter { it < 4.5f }.map { "${p.id} état $it" } } + listOfNotNull(("${p.id} bouton").takeIf { ratio(p.onPrimary, p.primary) < 4.5f }, ("${p.id} focus ${ratio(p.focus, p.bg)}").takeIf { ratio(p.focus, p.bg) < 3f }) }; assertTrue(low.joinToString("\n"), low.isEmpty()) }

    /** Une TV et un téléphone complets sur le réseau local de la machine : appairage, prise de parole, arrêt, coupure. */
    @Test fun televisionEtTelephoneDeBoutEnBout() = runBlocking { val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default); val tvDb = AppDb.memory(ctx).dao(); val phDb = AppDb.memory(ctx).dao(); val st = SettingsStore(ctx); val id: (ByteArray) -> ByteArray = { it }; val tv = CompanionManager(ctx, tvDb, st, scope, id, id); val ph = CompanionManager(ctx, phDb, st, scope, id, id)
        ph.listen = { exp, level, analysing -> level(.4f); analysing(); SpeechOutcome.Heard(Recognition(exp ?: "", .9f, engine = "test"), null, 700) }; suspend fun until(c: () -> Boolean) { withTimeoutOrNull(8000) { while (!c()) delay(10) } ?: fail("délai : TV=${tv.tv.value} téléphone=${ph.phone.value} mémoire=${phDb.companionsNow().map { it.deviceId + it.host + it.port }} / ${tvDb.companionsNow().map { it.deviceId }}") }
        tv.startTv(InetAddress.getLoopbackAddress()); val w = withTimeout(8000) { while (tv.tv.value !is LinkState.Waiting) delay(10); tv.tv.value as LinkState.Waiting }
        ph.connect(w.host!!, w.port); until { !(tv.tv.value !is LinkState.Verify || ph.phone.value !is LinkState.Verify) }; assertEquals((tv.tv.value as LinkState.Verify).code, (ph.phone.value as LinkState.Verify).code); assertFalse(tv.tvConnected); tv.confirmTv(true); ph.confirmPhone(true); until { !(!tv.tvConnected || ph.phone.value !is LinkState.Connected) }
        val o = tv.ask("la pomme", "التفاحة", kotlinx.coroutines.flow.MutableStateFlow(0f)) {}; assertEquals("la pomme", (o as SpeechOutcome.Heard).recognition.text); assertEquals(1, tvDb.companionsNow().size); assertEquals(1, phDb.companionsNow().size)
        ph.disconnect(); until { !(tv.tvConnected) }; assertTrue(tv.ask("x", null, kotlinx.coroutines.flow.MutableStateFlow(0f)) {} is SpeechOutcome.Error)
        // Reprise sans nouveau code, puis QR.
        until { !(tv.tv.value !is LinkState.Waiting) }; assertTrue(ph.resumeLast()); until { !(!tv.tvConnected) }; ph.disconnect(); until { !(tv.tv.value !is LinkState.Waiting) }; assertTrue(ph.connectQr((tv.tv.value as LinkState.Waiting).qr!!)); until { !(!tv.tvConnected) }; tv.stopTv(); ph.disconnect(); assertFalse(ph.connectQr("https://exemple.tn")); scope.cancel() }
    /** Coupures répétées : la TV doit toujours redevenir disponible, et le téléphone toujours pouvoir revenir. */
    @Test fun coupuresRepeteesSansBlocage() = runBlocking { val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default); val st = SettingsStore(ctx); val id: (ByteArray) -> ByteArray = { it }; val tv = CompanionManager(ctx, AppDb.memory(ctx).dao(), st, scope, id, id); val ph = CompanionManager(ctx, AppDb.memory(ctx).dao(), st, scope, id, id)
        suspend fun until(what: String, c: () -> Boolean) { withTimeoutOrNull(15_000) { while (!c()) delay(2) } ?: fail("$what : TV=${tv.tv.value} téléphone=${ph.phone.value}") }
        tv.startTv(InetAddress.getLoopbackAddress()); until("attente") { tv.tv.value is LinkState.Waiting }; assertTrue(ph.connectQr((tv.tv.value as LinkState.Waiting).qr!!)); until("QR") { tv.tvConnected && ph.phone.value is LinkState.Connected }
        repeat(40) { n -> if (n % 3 == 1) delay(20); ph.disconnect(); until("coupure $n") { tv.tv.value is LinkState.Waiting }; assertTrue(ph.resumeLast()); until("reprise $n") { tv.tvConnected } }
        ph.disconnect(); tv.stopTv(); scope.cancel() }
    @Test fun unSeulIdentifiantDAppareil() = runBlocking { val st = SettingsStore(ctx); val ids = List(30) { async(Dispatchers.Default) { st.deviceId() } }.awaitAll(); assertEquals(1, ids.toSet().size); assertEquals(ids[0], st.deviceId()) }
    @Test fun unArretImprevuEstGardePuisMontreUneFois() { val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>(); val old = Thread.getDefaultUncaughtExceptionHandler()
        try { Thread.setDefaultUncaughtExceptionHandler { _, _ -> }; val a = Journal(c); a.install(); assertFalse(a.fresh); a.screen("say/{text}"); Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(Thread.currentThread(), IllegalStateException("panne voulue"))
            val b = Journal(c); b.install(); assertTrue(b.fresh); assertTrue("panne voulue" in b.last()!! && "say/{text}" in b.last()!!); b.screen("home"); b.closed(); val d = Journal(c); d.install(); assertFalse("montré une seule fois", d.fresh); d.screen("speak")
            val e = Journal(c); e.install(); assertFalse("une coupure de courant n'alarme pas", e.fresh); assertTrue("Arrêt brutal" in e.last()!! && "speak" in e.last()!!) } finally { Thread.setDefaultUncaughtExceptionHandler(old); java.io.File(c.filesDir, "arret.txt").delete(); java.io.File(c.filesDir, "encours.txt").delete() } }
}
