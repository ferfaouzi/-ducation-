package tn.monfrancais.intelligent.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import tn.monfrancais.domain.SkillState

@Serializable @Entity data class Profile(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val avatar: String, val grade: String = "TN_PRIMARY_3", val startLevel: Int = 0, val createdAt: Long = System.currentTimeMillis())

@Serializable @Entity(primaryKeys = ["profileId", "skill"], foreignKeys = [ForeignKey(entity = Profile::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)])
data class Skill(val profileId: Long, val skill: String, val box: Int, val attempts: Int, val successes: Int, val streak: Int, val lastDay: Long, val dueDay: Long) {
    fun state() = SkillState(skill, box, attempts, successes, streak, lastDay, dueDay)
    companion object { fun of(p: Long, s: SkillState) = Skill(p, s.skill, s.box, s.attempts, s.successes, s.streak, s.lastDay, s.dueDay) }
}
@Serializable @Entity(primaryKeys = ["profileId", "lessonId"], foreignKeys = [ForeignKey(entity = Profile::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)])
data class LessonProgress(val profileId: Long, val lessonId: String, val step: Int, val done: Boolean, val stars: Int, val updatedAt: Long)

/** Un essai : exercice (kind = exercise) ou parole (kind = speech). Pour la parole, [detail] garde le verdict et la confiance, jamais le son. */
@Serializable @Entity(indices = [Index("profileId", "at")], foreignKeys = [ForeignKey(entity = Profile::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)])
data class Attempt(@PrimaryKey(autoGenerate = true) val id: Long = 0, val profileId: Long, val kind: String, val skill: String?, val expected: String?, val given: String?, val ok: Boolean, val detail: String? = null, val confidence: Float? = null, val durationMs: Long = 0, val at: Long = System.currentTimeMillis())

@Serializable @Entity(primaryKeys = ["profileId", "day"], foreignKeys = [ForeignKey(entity = Profile::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)])
data class StudyDay(val profileId: Long, val day: Long, val seconds: Long, val lessons: Int)

@Serializable @Entity(primaryKeys = ["profileId", "reward"], foreignKeys = [ForeignKey(entity = Profile::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)])
data class RewardRow(val profileId: Long, val reward: String, val at: Long)

@Entity(indices = [Index("profileId")], foreignKeys = [ForeignKey(entity = Profile::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)])
data class Recording(@PrimaryKey(autoGenerate = true) val id: Long = 0, val profileId: Long, val expected: String, val file: String, val at: Long)

@Serializable @Entity(primaryKeys = ["profileId", "query"], foreignKeys = [ForeignKey(entity = Profile::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)])
data class Lookup(val profileId: Long, val query: String, val favorite: Boolean, val at: Long)

@Entity data class PackRow(@PrimaryKey val id: String, val version: Int, val title: String, val json: String, val enabled: Boolean, val importedAt: Long)
@Entity data class DisabledLesson(@PrimaryKey val lessonId: String)
@Entity data class CompanionDevice(@PrimaryKey val deviceId: String, val name: String, val secret: ByteArray, val host: String?, val port: Int, val pairedAt: Long) { override fun equals(other: Any?) = other is CompanionDevice && other.deviceId == deviceId; override fun hashCode() = deviceId.hashCode() }
@Entity data class AuditLog(@PrimaryKey(autoGenerate = true) val id: Long = 0, val action: String, val at: Long)

@Dao interface AppDao {
    @Query("SELECT * FROM Profile ORDER BY createdAt") fun profiles(): Flow<List<Profile>>
    @Query("SELECT * FROM Profile ORDER BY createdAt") suspend fun profilesNow(): List<Profile>
    @Upsert suspend fun save(p: Profile): Long
    @Delete suspend fun delete(p: Profile)
    @Query("SELECT * FROM Skill WHERE profileId=:p") fun skills(p: Long): Flow<List<Skill>>
    @Query("SELECT * FROM Skill WHERE profileId=:p") suspend fun skillsNow(p: Long): List<Skill>
    @Query("SELECT * FROM Skill WHERE profileId=:p AND skill=:s") suspend fun skill(p: Long, s: String): Skill?
    @Upsert suspend fun save(s: Skill)
    @Query("SELECT * FROM LessonProgress WHERE profileId=:p ORDER BY updatedAt DESC") fun lessons(p: Long): Flow<List<LessonProgress>>
    @Query("SELECT * FROM LessonProgress WHERE profileId=:p ORDER BY updatedAt DESC") suspend fun lessonsNow(p: Long): List<LessonProgress>
    @Query("SELECT * FROM LessonProgress WHERE profileId=:p AND lessonId=:l") suspend fun lesson(p: Long, l: String): LessonProgress?
    @Upsert suspend fun save(l: LessonProgress)
    @Insert suspend fun add(a: Attempt)
    @Query("SELECT * FROM Attempt WHERE profileId=:p AND at>=:since ORDER BY at DESC LIMIT :limit") suspend fun attempts(p: Long, since: Long, limit: Int = 2000): List<Attempt>
    @Query("DELETE FROM Attempt WHERE profileId=:p") suspend fun clearAttempts(p: Long)
    @Query("DELETE FROM Attempt WHERE profileId=:p AND kind='class'") suspend fun clearClassAttempts(p: Long)
    @Query("DELETE FROM Skill WHERE profileId=:p") suspend fun clearSkills(p: Long)
    @Query("DELETE FROM LessonProgress WHERE profileId=:p") suspend fun clearLessons(p: Long)
    @Query("DELETE FROM LessonProgress WHERE profileId=:p AND lessonId=:l") suspend fun clearLesson(p: Long, l: String)
    @Query("SELECT * FROM StudyDay WHERE profileId=:p ORDER BY day DESC") fun days(p: Long): Flow<List<StudyDay>>
    @Query("SELECT * FROM StudyDay WHERE profileId=:p ORDER BY day DESC") suspend fun daysNow(p: Long): List<StudyDay>
    @Upsert suspend fun save(d: StudyDay)
    @Query("SELECT * FROM RewardRow WHERE profileId=:p ORDER BY at DESC") fun rewards(p: Long): Flow<List<RewardRow>>
    @Query("SELECT * FROM RewardRow WHERE profileId=:p") suspend fun rewardsNow(p: Long): List<RewardRow>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun add(r: RewardRow)
    @Query("SELECT * FROM Recording ORDER BY at DESC") fun recordings(): Flow<List<Recording>>
    @Query("SELECT * FROM Recording") suspend fun recordingsNow(): List<Recording>
    @Insert suspend fun add(r: Recording)
    @Delete suspend fun delete(r: Recording)
    @Query("SELECT * FROM Lookup WHERE profileId=:p ORDER BY favorite DESC, at DESC LIMIT 60") fun lookups(p: Long): Flow<List<Lookup>>
    @Query("SELECT * FROM Lookup WHERE profileId=:p AND `query`=:q") suspend fun lookup(p: Long, q: String): Lookup?
    @Query("SELECT COUNT(*) FROM Lookup WHERE profileId=:p AND at>=:since") suspend fun lookupsSince(p: Long, since: Long): Int
    @Upsert suspend fun save(l: Lookup)
    @Query("SELECT * FROM PackRow ORDER BY importedAt") fun packs(): Flow<List<PackRow>>
    @Upsert suspend fun save(p: PackRow)
    @Query("DELETE FROM PackRow WHERE id=:id") suspend fun deletePack(id: String)
    @Query("SELECT lessonId FROM DisabledLesson") fun disabled(): Flow<List<String>>
    @Upsert suspend fun disable(d: DisabledLesson)
    @Query("DELETE FROM DisabledLesson WHERE lessonId=:id") suspend fun enable(id: String)
    @Query("SELECT * FROM CompanionDevice ORDER BY pairedAt DESC") fun companions(): Flow<List<CompanionDevice>>
    @Query("SELECT * FROM CompanionDevice ORDER BY pairedAt DESC") suspend fun companionsNow(): List<CompanionDevice>
    @Upsert suspend fun save(c: CompanionDevice)
    @Query("DELETE FROM CompanionDevice") suspend fun forgetCompanions()
    @Insert suspend fun log(a: AuditLog)
    @Query("SELECT * FROM AuditLog ORDER BY at DESC LIMIT 50") fun audit(): Flow<List<AuditLog>>
}

@Database(version = 1, exportSchema = true, entities = [Profile::class, Skill::class, LessonProgress::class, Attempt::class, StudyDay::class, RewardRow::class, Recording::class, Lookup::class, PackRow::class, DisabledLesson::class, CompanionDevice::class, AuditLog::class])
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao
    companion object {
        // Les prochaines versions ajoutent ici leurs migrations : jamais de destruction des progrès.
        fun open(c: Context) = Room.databaseBuilder(c, AppDb::class.java, "mfi.db").build()
        fun memory(c: Context) = Room.inMemoryDatabaseBuilder(c, AppDb::class.java).build()
    }
}
