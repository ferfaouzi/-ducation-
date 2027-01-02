package tn.monfrancais.intelligent.data

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.Serializable
import tn.monfrancais.domain.*
import java.util.TimeZone

class ContentRepository(private val context: Context, private val dao: AppDao, scope: CoroutineScope) {
    private val images by lazy { context.assets.list("img")!!.map { it.removeSuffix(".webp") }.toHashSet() }
    private val flags by lazy { context.assets.list("flags")!!.map { it.removeSuffix(".webp") }.toHashSet() }
    private val audio by lazy { context.assets.list("audio")!!.map { it.removeSuffix(".ogg") }.toHashSet() }
    fun hasImage(id: String) = if (id.startsWith("flag:")) id.drop(5) in flags else id in images
    fun hasAudio(text: String) = audioKey(text) in audio

    private fun asset(p: String) = context.assets.open(p).bufferedReader().use { it.readText() }
    val base: ContentPack by lazy { ContentJson.decodeFromString(ContentPack.serializer(), asset("content/base.json")) }
    val world: World by lazy { ContentJson.decodeFromString(World.serializer(), asset("content/world.json")) }
    /** Ouverture de la bouche (un chiffre toutes les 50 ms) et début des mots, pour chaque voix enregistrée. */
    @Serializable data class VoiceMark(val m: String, val w: List<Int>? = null)
    private val marks: Map<String, Map<String, VoiceMark>> by lazy { runCatching { ContentJson.decodeFromString(kotlinx.serialization.serializer<Map<String, Map<String, VoiceMark>>>(), asset("content/voice.json")) }.getOrDefault(emptyMap()) }
    suspend fun mark(voice: String, text: String) = withContext(Dispatchers.Default) { marks[voice]?.get(audioKey(text)) }
    /** « Mon école » : lue une seule fois, hors du fil de l'affichage. */
    private val schoolData by lazy { School.read { asset("ecole/${it.file}.txt") } }
    @Volatile var schoolReady: School? = null; private set
    suspend fun school(): School = schoolReady ?: withContext(Dispatchers.Default) { schoolData.also { schoolReady = it } }
    val packs = dao.packs()
    val library: StateFlow<Library?> = combine(dao.packs(), dao.disabled()) { p, off ->
        Library(listOf(base) + p.filter { it.enabled }.mapNotNull { r -> runCatching { ContentJson.decodeFromString(ContentPack.serializer(), r.json) }.getOrNull() }, off.toSet())
        // Le glossaire est prêt avant l'affichage : aucun écran n'a à le construire.
            .also { it.glossary; it.translations }
    }.flowOn(Dispatchers.Default).stateIn(scope, SharingStarted.Eagerly, null)
    init { scope.launch(Dispatchers.Default) { library.filterNotNull().collect { it.warm() } } }
    suspend fun lib() = library.filterNotNull().first()

    sealed interface Import { data class Ready(val pack: ContentPack, val issues: List<ContentValidator.Issue>) : Import; data class Invalid(val message: String) : Import }
    /** Lit et vérifie sans rien publier : l'adulte valide ensuite. */
    suspend fun inspect(text: String): Import = withContext(Dispatchers.Default) {
        if (text.length > 8_000_000) return@withContext Import.Invalid("Fichier trop grand")
        runCatching { ContentJson.decodeFromString(ContentPack.serializer(), text) }.fold({ p ->
            when { p.schema != CONTENT_SCHEMA_VERSION -> Import.Invalid("Version de schéma non prise en charge : ${p.schema}"); p.id == base.id -> Import.Invalid("L'identifiant « ${base.id} » est réservé"); !Regex("[A-Za-z0-9_-]{1,40}").matches(p.id) -> Import.Invalid("Identifiant de pack invalide")
                else -> Import.Ready(p, ContentValidator.check(p, lib(), ::hasImage, ::hasAudio)) } }, { Import.Invalid(it.message?.take(300) ?: "Fichier illisible") })
    }
    suspend fun publish(p: ContentPack) { dao.save(PackRow(p.id, p.version, p.titleFr, ContentJson.encodeToString(ContentPack.serializer(), p), true, System.currentTimeMillis())); dao.log(AuditLog(action = "Pack publié : ${p.id} v${p.version}", at = System.currentTimeMillis())) }
    suspend fun remove(id: String) { dao.deletePack(id); dao.log(AuditLog(action = "Pack supprimé : $id", at = System.currentTimeMillis())) }

    /** Le pack « perso » regroupe ce que l'adulte ajoute à la main. */
    suspend fun custom(): ContentPack = packs.first().find { it.id == CUSTOM }?.let { ContentJson.decodeFromString(ContentPack.serializer(), it.json) } ?: ContentPack(1, CUSTOM, 0, "Mes contenus", "محتواي")
    suspend fun editCustom(f: (ContentPack) -> ContentPack) { val c = custom(); publish(f(c).copy(version = c.version + 1)) }

    companion object {
        const val CUSTOM = "perso"
        /** Transforme un texte simple en brouillon de leçon de lecture. L'adulte relit avant de publier. */
        fun draftFromText(title: String, text: String, source: String): ContentPack {
            val s = text.replace(Regex("\\s+"), " ").trim().split(Regex("(?<=[.!?…])\\s+")).map { it.trim() }.filter { it.length > 1 }.take(60)
            val id = "txt_" + audioKey(title + text).take(8)
            val steps = buildList<Step> { add(Read(id)); s.filter { it.split(" ").size in 3..8 }.take(4).forEach { x -> add(Order("Mets les mots dans le bon ordre.", "رتّب الكلمات.", Regex("[^ ]+(?: [?!:;])?").findAll(x).map { it.value }.toList(), x)); add(Repeat(x)) } }
            return ContentPack(1, id, 1, title, title, texts = listOf(ReadingText(id, 2, title, title, "1f4d6", s.map { Sentence(it, "") })),
                lessons = listOf(Lesson("lire_$id", title, title, 6, module = "lecture", theme = "lecture", trimester = 3, objectiveFr = "Lire un texte ajouté", objectiveAr = "قراءة نص مضاف", image = "1f4d6", source = SourceInfo("user_import", source.ifBlank { "Ajouté par un adulte" }), steps = steps)))
        }
    }
}

fun today(ms: Long = System.currentTimeMillis()) = (ms + TimeZone.getDefault().getOffset(ms)) / 86_400_000L

enum class Badge(val image: String, val fr: String, val ar: String, val howFr: String, val howAr: String) {
    FIRST("2b50", "Première étoile", "النجمة الأولى", "Finir une leçon", "إنهاء درس واحد"),
    LETTERS("1f524", "Champion des lettres", "بطل الحروف", "10 leçons de lettres", "10 دروس حروف"),
    SOUNDS("1f444", "Champion des sons", "بطل الأصوات", "5 leçons de sons", "5 دروس أصوات"),
    WORDS("1f4da", "Ami des mots", "صديق الكلمات", "50 mots réussis", "50 كلمة ناجحة"),
    READER("1f4d6", "Super lecteur", "القارئ الممتاز", "5 textes lus", "قراءة 5 نصوص"),
    TALK("1f4ac", "Champion de la conversation", "بطل المحادثة", "4 dialogues", "4 حوارات"),
    WRITER("270d", "Belle plume", "القلم الجميل", "3 dictées", "3 إملاءات"),
    EXPLORER("1f30d", "Explorateur du monde", "مستكشف العالم", "10 pays reconnus", "التعرف على 10 بلدان"),
    REGULAR("1f4c5", "Régulier", "المواظب", "Apprendre 5 jours, pas forcément de suite", "التعلم 5 أيام"),
    VOICE("1f3a4", "Belle voix", "الصوت الجميل", "Parler 30 fois", "التكلم 30 مرة"),
    PUPIL("1f3eb", "Élève de la classe", "تلميذ القسم", "Finir une séance de classe", "إنهاء حصة في القسم"),
    DIPLOMA("1f393", "Diplôme de la classe", "شهادة القسم", "Finir 5 séances de classe", "إنهاء 5 حصص في القسم"),
}

/** Les séances de classe partagent la table des leçons : leur identifiant commence par « classe_ » ou « auto_ ». */
/** Identifiant d'un chapitre de « Mon école » dans la table des leçons. */
const val ECOLE = "ecole_"
fun isClass(id: String) = id.startsWith("classe_") || id.startsWith("auto_")

class ProgressRepository(private val dao: AppDao) {
    val srs = SpacedRepetition()
    suspend fun practice(profile: Long, skill: String?, ok: Boolean, expected: String?, given: String?, ms: Long = 0, now: Long = System.currentTimeMillis()) {
        if (profile == 0L) return
        dao.add(Attempt(profileId = profile, kind = "exercise", skill = skill, expected = expected?.take(200), given = given?.take(200), ok = ok, durationMs = ms, at = now)); if (skill != null) bump(profile, skill, ok, now)
    }
    /** Réponse donnée dans « Mon école » : gardée à part, elle ne change pas le suivi du français. */
    suspend fun school(profile: Long, chapter: String, ok: Boolean, expected: String, given: String, now: Long = System.currentTimeMillis()) { if (profile != 0L) dao.add(Attempt(profileId = profile, kind = "school", skill = ECOLE + chapter, expected = expected.take(200), given = given.take(200), ok = ok, at = now)) }
    /** Seul un résultat sûr compte : le doute du moteur n'est jamais enregistré comme une erreur de l'enfant. */
    suspend fun speech(profile: Long, r: PronunciationResult, target: String?, wordId: String?, now: Long = System.currentTimeMillis()) {
        if (profile == 0L) return
        dao.add(Attempt(profileId = profile, kind = "speech", skill = target?.let { "sound:$it" }, expected = r.expected.take(200), given = r.recognized.take(200), ok = r.verdict == Verdict.SUCCESS, detail = r.verdict.name + r.hints.joinToString("") { ";${it.expected}>${it.heard}" }, confidence = r.confidence, durationMs = r.durationMs.toLong(), at = now))
        if (r.verdict == Verdict.SUCCESS || r.verdict == Verdict.CLOSE) { target?.let { bump(profile, "sound:$it", r.verdict == Verdict.SUCCESS || r.hints.none { h -> h.expected == target }, now) }; wordId?.let { bump(profile, "say:$it", r.verdict == Verdict.SUCCESS, now) } }
    }
    /** Résultat d'une activité de classe. Une réponse personnelle (prénom, ville) n'est jamais gardée. */
    suspend fun classroom(profile: Long, session: String, r: ClassResult, now: Long = System.currentTimeMillis()) { if (profile == 0L) return; val a = r.activity; val personal = a.frames.isNotEmpty() || a.open
        dao.add(Attempt(profileId = profile, kind = "class", skill = a.skill, expected = a.ask.fr.take(200), given = if (personal) null else r.given.take(200).ifEmpty { null }, ok = r.ok == true, detail = listOf(session, a.type.name, a.domain.name, r.help, if (r.ok == null) "practice" else "graded", r.kind?.name ?: "SKIPPED").joinToString(";"), confidence = r.scored?.confidence, at = now))
        val s = r.scored; if (s != null && !personal) speech(profile, s, a.sound, a.wordId, now)
        else if (r.ok != null && a.skill.substringBefore(':') in setOf("sound", "word", "letter")) bump(profile, a.skill, r.ok == true && r.help <= 1, now) }
    /** Toutes les activités de l'enfant, relues pour le carnet de progrès. */
    suspend fun practices(profile: Long): List<Practice> = dao.attempts(profile, 0, 5000).mapNotNull { x -> val d = x.detail.orEmpty().split(";"); when (x.kind) {
        "class" -> if (d.getOrNull(5) == "SKIPPED") null else runCatching { Practice(Domain.valueOf(d[2]), x.skill.orEmpty(), d[1], if (d[4] == "practice") null else x.ok, d[3].toInt(), today(x.at)) }.getOrNull()
        "school" -> null
        "speech" -> Practice(Domain.PRONOUNCE, x.skill ?: "speech", "SPEECH", if (d[0] == Verdict.SUCCESS.name) true else if (d[0] == Verdict.CLOSE.name) false else null, 0, today(x.at))
        else -> Practice(Notebook.domainOf(x.kind, x.skill), x.skill ?: "autre", "EXERCISE", x.ok, 0, today(x.at)) } }
    /** Remise à zéro demandée par un parent. Les récompenses et le temps passé restent. */
    suspend fun reset(profile: Long, onlyClass: Boolean) { dao.lessonsNow(profile).filter { isClass(it.lessonId) }.forEach { dao.clearLesson(profile, it.lessonId) }; dao.clearClassAttempts(profile); if (!onlyClass) { dao.clearLessons(profile); dao.clearAttempts(profile); dao.clearSkills(profile) }; dao.log(AuditLog(action = if (onlyClass) "Progrès de la classe remis à zéro" else "Tous les progrès remis à zéro", at = System.currentTimeMillis())) }
    /** Page de cahier lue avec certitude. Une écriture que le moteur n'a pas su lire n'est jamais comptée contre l'enfant. */
    suspend fun writing(p: Long, letter: String?, r: WritingReport, now: Long = System.currentTimeMillis()) { if (p == 0L || !r.sure) return; val ok = r.match >= .8f; dao.add(Attempt(profileId = p, kind = "writing", skill = letter?.let { "write:$it" }, expected = r.expected.take(200), given = r.read.take(200), ok = ok, detail = "reg;${(r.regularity * 100).toInt()}", at = now)); if (letter != null) bump(p, "write:$letter", ok, now) }
    suspend fun lastRegularity(p: Long): Float? = dao.attempts(p, 0, 400).firstOrNull { it.kind == "writing" }?.detail?.substringAfter("reg;", "")?.toIntOrNull()?.let { it / 100f }
    /** Mot dont l'enfant a ouvert la fiche : gardé dans l'historique, et proposé en révision dès le lendemain s'il est nouveau. */
    suspend fun looked(p: Long, s: Sense, now: Long = System.currentTimeMillis()) { if (p == 0L) return; val o = dao.lookup(p, s.fr); dao.save(Lookup(p, s.fr, o?.favorite ?: false, now)); val k = s.word?.let { "word:${it.id}" } ?: "gloss:${s.fr}"; if (s.cls != WordClass.ARTICLE && dao.skill(p, k) == null) dao.save(Skill.of(p, SkillState(k, dueDay = today(now) + 1))) }
    suspend fun favorite(p: Long, key: String, on: Boolean) { if (p != 0L) dao.save(Lookup(p, key, on, System.currentTimeMillis())) }
    private suspend fun bump(p: Long, skill: String, ok: Boolean, now: Long) { val s = dao.skill(p, skill)?.state() ?: SkillState(skill); dao.save(Skill.of(p, srs.update(s, ok, today(now)))) }
    suspend fun saveStep(p: Long, lesson: String, step: Int) { if (p == 0L) return; val o = dao.lesson(p, lesson); dao.save(LessonProgress(p, lesson, step, o?.done ?: false, o?.stars ?: 0, System.currentTimeMillis())) }
    suspend fun finish(p: Long, lesson: String?, stars: Int) { if (p == 0L) return
        lesson?.let { val o = dao.lesson(p, it); dao.save(LessonProgress(p, it, 0, true, maxOf(stars, o?.stars ?: 0), System.currentTimeMillis())) }; addTime(p, 0, 1) }
    suspend fun addTime(p: Long, seconds: Long, lessons: Int = 0) { if (p == 0L) return; val d = today(); val o = dao.daysNow(p).find { it.day == d }; dao.save(StudyDay(p, d, (o?.seconds ?: 0) + seconds, (o?.lessons ?: 0) + lessons)) }

    /** Rend les badges nouvellement gagnés. */
    suspend fun checkBadges(p: Long, lib: Library): List<Badge> { if (p == 0L) return emptyList()
        val done = dao.lessonsNow(p).filter { it.done }.mapNotNull { lib.lessonById[it.lessonId]?.module }.groupingBy { it }.eachCount(); val sk = dao.skillsNow(p); val have = dao.rewardsNow(p).map { it.reward }.toSet(); val voice = dao.attempts(p, 0).count { it.kind == "speech" }; val classes = dao.lessonsNow(p).count { it.done && isClass(it.lessonId) }
        val won = Badge.entries.filter { b -> b.name !in have && when (b) { Badge.FIRST -> done.values.sum() >= 1; Badge.LETTERS -> (done["alphabet"] ?: 0) >= 10; Badge.SOUNDS -> (done["phonetique"] ?: 0) >= 5; Badge.WORDS -> sk.count { it.skill.startsWith("word:") && it.successes > 0 } >= 50
            Badge.READER -> (done["lecture"] ?: 0) >= 5; Badge.TALK -> (done["conversation"] ?: 0) >= 4; Badge.WRITER -> (done["ecriture"] ?: 0) >= 3; Badge.EXPLORER -> sk.count { it.skill.startsWith("country:") && it.successes > 0 } >= 10; Badge.REGULAR -> dao.daysNow(p).count { it.seconds > 60 } >= 5; Badge.VOICE -> voice >= 30; Badge.PUPIL -> classes >= 1; Badge.DIPLOMA -> classes >= 5 } }
        won.forEach { dao.add(RewardRow(p, it.name, System.currentTimeMillis())) }; return won }

    data class Report(val profile: Profile, val todaySeconds: Long, val week: List<Pair<Long, Long>>, val lessonsDone: Int, val lessonsByModule: Map<String, Pair<Int, Int>>, val mastered: Int, val inProgress: Int, val toReinforce: List<SkillState>, val dueCount: Int,
                      val exerciseCount: Int, val exerciseOk: Int, val speechCount: Int, val speechOk: Int, val speechUnsure: Int, val confusions: List<Pair<String, Int>>, val recent: List<LessonProgress>, val school: Map<String, Pair<Int, Int>> = emptyMap())
    suspend fun report(p: Profile, lib: Library): Report { val t = today(); val days = dao.daysNow(p.id).associateBy { it.day }; val sk = dao.skillsNow(p.id).map { it.state() }; val m = sk.groupBy { srs.mastery(it, t) }; val at = dao.attempts(p.id, System.currentTimeMillis() - 30L * 86_400_000); val ls = dao.lessonsNow(p.id); val done = ls.filter { it.done }.map { it.lessonId }.toSet(); val sp = at.filter { it.kind == "speech" }; val ex = at.filter { it.kind == "exercise" }
        return Report(p, days[t]?.seconds ?: 0, (6 downTo 0).map { (t - it) to (days[t - it]?.seconds ?: 0) }, done.size, lib.lessons.groupBy { it.module }.mapValues { (_, l) -> l.count { it.id in done } to l.size }, m[Mastery.MASTERED]?.size ?: 0, m[Mastery.IN_PROGRESS]?.size ?: 0, (m[Mastery.REINFORCE] ?: emptyList()).sortedBy { it.rate },
            (m[Mastery.TO_REVIEW]?.size ?: 0), ex.size, ex.count { it.ok }, sp.size, sp.count { it.ok }, sp.count { it.detail?.startsWith("UNSURE") == true || it.detail?.startsWith("NO_SPEECH") == true }, sp.flatMap { it.detail.orEmpty().split(";").drop(1) }.groupingBy { it }.eachCount().toList().sortedByDescending { it.second }.take(5), ls.take(12), at.filter { it.kind == "school" }.groupBy { it.skill.orEmpty().removePrefix(ECOLE) }.mapValues { (_, l) -> l.count { it.ok } to l.size }) }
}

@Serializable data class BackupProfile(val profile: Profile, val skills: List<Skill>, val lessons: List<LessonProgress>, val days: List<StudyDay>, val rewards: List<RewardRow>, val attempts: List<Attempt>)
@Serializable data class Backup(val format: Int = 1, val createdAt: Long, val profiles: List<BackupProfile>)

/** Sauvegarde locale des progrès. Les enregistrements de voix n'y sont jamais. */
class BackupService(private val dao: AppDao) {
    suspend fun export(): String = ContentJson.encodeToString(Backup.serializer(), Backup(1, System.currentTimeMillis(), dao.profilesNow().map { p -> BackupProfile(p, dao.skillsNow(p.id), dao.lessonsNow(p.id), dao.daysNow(p.id), dao.rewardsNow(p.id), dao.attempts(p.id, 0, 5000)) }))
    /** Ajoute les profils sauvegardés à côté des profils présents. Rend leur nombre. */
    suspend fun restore(text: String): Int { val b = ContentJson.decodeFromString(Backup.serializer(), text); require(b.format == 1) { "Format inconnu" }
        b.profiles.forEach { x -> val id = dao.save(x.profile.copy(id = 0)); x.skills.forEach { dao.save(it.copy(profileId = id)) }; x.lessons.forEach { dao.save(it.copy(profileId = id)) }; x.days.forEach { dao.save(it.copy(profileId = id)) }; x.rewards.forEach { dao.add(it.copy(profileId = id)) }; x.attempts.forEach { dao.add(it.copy(id = 0, profileId = id)) } }
        dao.log(AuditLog(action = "Restauration : ${b.profiles.size} profil(s)", at = System.currentTimeMillis())); return b.profiles.size }
}
