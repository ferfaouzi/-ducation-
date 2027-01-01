package tn.monfrancais.intelligent

import android.app.Application
import android.content.Context
import kotlinx.coroutines.*
import tn.monfrancais.domain.ContentJson
import tn.monfrancais.domain.Gestures
import tn.monfrancais.intelligent.audio.*
import tn.monfrancais.intelligent.companion.CompanionManager
import tn.monfrancais.intelligent.data.*
import java.io.File

/** Assemblage à la main : une vingtaine d'objets, sans générateur de code. */
class Container(val context: Context, val db: AppDb = AppDb.open(context), val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)) {
    val dao = db.dao(); val settings = SettingsStore(context); val content = ContentRepository(context, dao, scope); val progress = ProgressRepository(dao); val backup = BackupService(dao)
    val speaker = Speaker(context, scope); val mic = Mic(context); val localEngine = LocalEngine(context); val systemSpeech = SystemRecognizer(context)
    val companion = CompanionManager(context, dao, settings, scope); val coach = SpeechCoach(mic, localEngine, systemSpeech, companion, settings, scope); val journal = Journal(context); val notebook = tn.monfrancais.intelligent.writing.NotebookReader(context)
    val gestures by lazy { runCatching { ContentJson.decodeFromString(Gestures.serializer(), context.assets.open("content/gestes.json").use { it.readBytes().decodeToString() }) }.getOrDefault(Gestures(emptyMap(), emptyMap())) }
    val recordingsDir = File(context.filesDir, "recordings")

    init { companion.listen = { expected, level, analysing -> coroutineScope {
        val a = launch { coach.level.collect { level(it) } }; val b = launch { coach.phase.collect { if (it == CoachPhase.ANALYSING) analysing() } }
        try { coach.listen(expected, forceLocal = true) } finally { a.cancel(); b.cancel() } } } }

    /** Garde la voix seulement si le parent l'a permis. */
    suspend fun keepRecording(profile: Long, expected: String, x: FloatArray?) { if (x == null || profile == 0L || !settings.now().keepRecordings) return; withContext(Dispatchers.IO) { val f = File(recordingsDir, "${System.currentTimeMillis()}.wav"); Wav.write(f, x); dao.add(Recording(profileId = profile, expected = expected, file = f.name, at = System.currentTimeMillis())) } }
    suspend fun deleteRecording(r: Recording) = withContext(Dispatchers.IO) { File(recordingsDir, r.file).delete(); dao.delete(r) }
    suspend fun deleteAllRecordings() { dao.recordingsNow().forEach { deleteRecording(it) }; withContext(Dispatchers.IO) { recordingsDir.deleteRecursively() } }
    suspend fun purgeOldRecordings() { val limit = System.currentTimeMillis() - settings.now().recordingDays * 86_400_000L; dao.recordingsNow().filter { it.at < limit }.forEach { deleteRecording(it) } }
    suspend fun deleteProfile(p: Profile) { dao.recordingsNow().filter { it.profileId == p.id }.forEach { deleteRecording(it) }; dao.delete(p); val left = dao.profilesNow().firstOrNull(); settings.update { if (it.profileId == p.id) it.copy(profileId = left?.id ?: 0, onboarded = left != null) else it } }
}

class App : Application() {
    val container by lazy { Container(this) }
    /** Le moteur vocal a son propre processus : il n'a besoin ni de la base ni des réglages. */
    private val voice get() = runCatching { File("/proc/self/cmdline").readText().trim('\u0000').endsWith(":voix") }.getOrDefault(false)
    override fun onCreate() { super.onCreate(); if (voice) return; container.journal.install(); container.scope.launch { runCatching { container.purgeOldRecordings() } } }
}
