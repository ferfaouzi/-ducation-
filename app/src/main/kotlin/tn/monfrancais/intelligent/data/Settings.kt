package tn.monfrancais.intelligent.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

enum class Lang { FR, AR }
/** Langue des explications pendant les leçons. */
enum class Help { NONE, AR, TN }
/** Place de la traduction : sous chaque mot, sous la phrase, ou seulement à la demande. Le bouton « أفهم » reste présent dans les trois. */
enum class Translation { FULL, ASSISTED, IMMERSION }
enum class MicMode { AUTO, LOCAL, SYSTEM, COMPANION }

data class Settings(
    val ready: Boolean = false, val onboarded: Boolean = false, val profileId: Long = 0, val lang: Lang = Lang.FR, val help: Help = Help.AR, val theme: String = "ecole", val textScale: Float = 1f, val reduceMotion: Boolean = false,
    val sounds: Boolean = true, val autoRead: Boolean = true, val speed: Float = 1f, val sessionMinutes: Int = 10, val micMode: MicMode = MicMode.AUTO, val micDevice: Int = 0, val silenceMs: Int = 1400,
    val systemSpeechAllowed: Boolean = false, val keepRecordings: Boolean = false, val recordingDays: Int = 7, val teacher: String = "lina", val pin: String? = null, val pinFails: Int = 0, val pinLockedUntil: Long = 0, val deviceId: String = "",
    /** Code parental oublié : nouveau code possible à partir de cet instant (24 h après la demande). */
    val pinResetAt: Long = 0,
    /** Classe : voix (« auto » suit le professeur), professeur animé, séance courte. */
    val classVoice: String = "auto", val teacherMoves: Boolean = true, val shortClass: Boolean = false,
    val mode: Translation = Translation.ASSISTED,
    /** Année scolaire choisie dans « Mon école », de 1 à 6. */
    val grade: Int = 3,
)

private val Context.store: DataStore<Preferences> by preferencesDataStore("settings")

class SettingsStore(context: Context) {
    private val s = context.applicationContext.store
    val flow: Flow<Settings> = s.data.map(::read)
    suspend fun now() = flow.first()
    private object K {
        val onboarded = booleanPreferencesKey("onboarded"); val profile = longPreferencesKey("profile"); val lang = stringPreferencesKey("lang"); val help = stringPreferencesKey("help"); val theme = stringPreferencesKey("theme"); val scale = floatPreferencesKey("scale"); val motion = booleanPreferencesKey("motion")
        val sounds = booleanPreferencesKey("sounds"); val auto = booleanPreferencesKey("auto"); val speed = floatPreferencesKey("speed"); val session = intPreferencesKey("session"); val mic = stringPreferencesKey("mic"); val micDev = intPreferencesKey("micdev"); val silence = intPreferencesKey("silence"); val system = booleanPreferencesKey("system")
        val keep = booleanPreferencesKey("keep"); val days = intPreferencesKey("days"); val teacher = stringPreferencesKey("teacher"); val pin = stringPreferencesKey("pin"); val fails = intPreferencesKey("fails"); val lock = longPreferencesKey("lock"); val device = stringPreferencesKey("device"); val reset = longPreferencesKey("pinreset"); val voice = stringPreferencesKey("classvoice"); val moves = booleanPreferencesKey("teachermoves"); val short = booleanPreferencesKey("shortclass"); val mode = stringPreferencesKey("mode"); val grade = intPreferencesKey("grade")
    }
    private inline fun <reified E : Enum<E>> e(v: String?, d: E) = enumValues<E>().find { it.name == v } ?: d
    private fun read(p: Preferences): Settings { val d = Settings(); return Settings(true, p[K.onboarded] ?: false, p[K.profile] ?: 0, e(p[K.lang], d.lang), e(p[K.help], d.help), p[K.theme] ?: d.theme, p[K.scale] ?: 1f, p[K.motion] ?: false, p[K.sounds] ?: true, p[K.auto] ?: true, p[K.speed] ?: 1f,
        p[K.session] ?: 10, e(p[K.mic], d.micMode), p[K.micDev] ?: 0, p[K.silence] ?: 1400, p[K.system] ?: false, p[K.keep] ?: false, p[K.days] ?: 7, p[K.teacher] ?: d.teacher, p[K.pin], p[K.fails] ?: 0, p[K.lock] ?: 0, p[K.device] ?: "", p[K.reset] ?: 0, p[K.voice] ?: "auto", p[K.moves] ?: true, p[K.short] ?: false, e(p[K.mode], d.mode), (p[K.grade] ?: 3).coerceIn(1, 6)) }

    suspend fun update(f: (Settings) -> Settings) { s.edit { p -> val n = f(read(p))
        p[K.onboarded] = n.onboarded; p[K.profile] = n.profileId; p[K.lang] = n.lang.name; p[K.help] = n.help.name; p[K.theme] = n.theme; p[K.scale] = n.textScale; p[K.motion] = n.reduceMotion; p[K.sounds] = n.sounds; p[K.auto] = n.autoRead; p[K.speed] = n.speed; p[K.session] = n.sessionMinutes
        p[K.mic] = n.micMode.name; p[K.micDev] = n.micDevice; p[K.silence] = n.silenceMs; p[K.system] = n.systemSpeechAllowed; p[K.keep] = n.keepRecordings; p[K.days] = n.recordingDays; p[K.teacher] = n.teacher; if (n.pin == null) p.remove(K.pin) else p[K.pin] = n.pin; p[K.fails] = n.pinFails; p[K.lock] = n.pinLockedUntil; p[K.device] = n.deviceId; p[K.reset] = n.pinResetAt; p[K.voice] = n.classVoice; p[K.moves] = n.teacherMoves; p[K.short] = n.shortClass; p[K.mode] = n.mode.name; p[K.grade] = n.grade } }

    /** Créé une seule fois, même si deux appels arrivent ensemble : un appareil appairé doit garder son identité. */
    suspend fun deviceId(): String { now().deviceId.takeIf { it.isNotEmpty() }?.let { return it }; val id = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }; update { if (it.deviceId.isEmpty()) it.copy(deviceId = id) else it }; return now().deviceId }
    suspend fun setPin(pin: String) { val h = Pin.hash(pin); update { it.copy(pin = h, pinFails = 0, pinLockedUntil = 0, pinResetAt = 0) } }
    /** null : code juste ; sinon secondes d'attente (0 = on peut réessayer tout de suite). */
    suspend fun checkPin(pin: String, nowMs: Long = System.currentTimeMillis()): Long? {
        val c = now(); if (nowMs < c.pinLockedUntil) return (c.pinLockedUntil - nowMs) / 1000 + 1
        if (c.pin != null && Pin.verify(pin, c.pin)) { update { it.copy(pinFails = 0, pinLockedUntil = 0, pinResetAt = 0) }; return null }
        val f = c.pinFails + 1; val wait = if (f >= 5) 30_000L * (f - 4).coerceAtMost(20) else 0L
        update { it.copy(pinFails = f, pinLockedUntil = if (wait > 0) nowMs + wait else 0) }; return wait / 1000
    }
}

object Pin {
    private fun derive(pin: String, salt: ByteArray) = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(PBEKeySpec(pin.toCharArray(), salt, 60_000, 256)).encoded
    fun hash(pin: String): String { val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }; return Base64.encodeToString(salt, Base64.NO_WRAP) + ":" + Base64.encodeToString(derive(pin, salt), Base64.NO_WRAP) }
    fun verify(pin: String, stored: String): Boolean { val (s, h) = stored.split(":").map { Base64.decode(it, Base64.NO_WRAP) }; return MessageDigest.isEqual(derive(pin, s), h) }
}

/** Chiffre les secrets d'appairage avec une clé qui ne quitte pas l'appareil. */
object Vault {
    private const val ALIAS = "mfi-companion"
    private fun key(): SecretKey { val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run { init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()); generateKey() } }
    fun seal(b: ByteArray): ByteArray = Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.ENCRYPT_MODE, key()); iv + doFinal(b) }
    fun open(b: ByteArray): ByteArray? = runCatching { Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b, 0, 12)); doFinal(b, 12, b.size - 12) } }.getOrNull()
}
