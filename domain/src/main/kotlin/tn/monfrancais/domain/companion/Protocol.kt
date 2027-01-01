package tn.monfrancais.domain.companion

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.Socket
import java.nio.ByteBuffer
import java.security.*
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Liaison TV <-> téléphone sur le réseau local. Aucun son ne circule : le téléphone analyse la voix et n'envoie que le résultat.
 *
 * Échange de clés ECDH P-256 éphémère avec engagement, puis AES-256-GCM. Trois façons de s'authentifier :
 *  - CODE : les deux écrans affichent le même code à 6 chiffres, chaque personne confirme (contre l'interception) ;
 *  - QR : un secret de 128 bits lu sur l'écran de la TV ;
 *  - RESUME : le secret gardé après un premier appairage.
 */
enum class PairMode { CODE, QR, RESUME }

@Serializable sealed class Msg
@Serializable @SerialName("confirm") data class Confirm(val accepted: Boolean) : Msg()
@Serializable @SerialName("prompt") data class Prompt(val id: Int, val expected: String?, val ar: String? = null, val options: List<String> = emptyList()) : Msg()
@Serializable @SerialName("listening") data class Listening(val on: Boolean) : Msg()
@Serializable @SerialName("level") data class Level(val value: Float) : Msg()
@Serializable @SerialName("result") data class SpeechResult(val id: Int, val text: String, val confidence: Float? = null, val times: List<Float> = emptyList(), val engine: String = "", val speech: Boolean = true, val durationMs: Int = 0) : Msg()
@Serializable @SerialName("command") data class Command(val name: String) : Msg()
/** La TV demande une photo du cahier. Le téléphone l'analyse lui-même et rend le résultat, puis l'image nettoyée en morceaux. id = 0 : demande annulée. */
@Serializable @SerialName("shoot") data class Shoot(val id: Int, val text: String, val ar: String? = null, val before: Float? = null) : Msg()
@Serializable @SerialName("look") data class PageLook(val id: Int, val again: String? = null, val report: tn.monfrancais.domain.WritingReport? = null, val canRead: Boolean = true, val parts: Int = 0) : Msg()
@Serializable @SerialName("part") data class PagePart(val id: Int, val n: Int, val hex: String) : Msg()
@Serializable @SerialName("ping") data object Ping : Msg()
@Serializable @SerialName("bye") data object Bye : Msg()

@Serializable data class Hello(val v: Int = 1, val mode: PairMode, val deviceId: String, val name: String, val commit: String)
@Serializable data class ServerHello(val v: Int = 1, val ok: Boolean, val deviceId: String = "", val name: String = "", val pub: String = "", val nonce: String = "", val error: String? = null)
@Serializable data class Reveal(val pub: String, val nonce: String)

class PairingException(message: String) : IOException(message)

private val J = Json { ignoreUnknownKeys = true; encodeDefaults = true; classDiscriminator = "t" }
// Hexadécimal : java.util.Base64 n'existe qu'à partir d'Android 8.
private fun ByteArray.hex() = joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
private fun String.unhex(): ByteArray { require(length % 2 == 0); return ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() } }
private fun random(n: Int) = ByteArray(n).also { SecureRandom().nextBytes(it) }
private fun hmac(key: ByteArray, vararg data: ByteArray): ByteArray = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key, "HmacSHA256")); data.forEach { update(it) }; doFinal() }
private fun sha(vararg d: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").run { d.forEach { update(it) }; digest() }

/** Canal chiffré. Chaque sens a sa clé et son compteur : un message rejoué, modifié ou réordonné est refusé. */
class SecureChannel internal constructor(private val socket: Socket, private val input: DataInputStream, private val output: DataOutputStream, private val sendKey: ByteArray, private val recvKey: ByteArray,
                                         val code: String, val peerId: String, val peerName: String, val longTermSecret: ByteArray, val mode: PairMode) {
    private var sent = 0L; private var received = 0L
    @Synchronized fun send(m: Msg) {
        val c = cipher(Cipher.ENCRYPT_MODE, sendKey, sent++).doFinal(J.encodeToString(Msg.serializer(), m).toByteArray())
        writeFrame(output, c)
    }
    fun receive(): Msg {
        val c = readFrame(input)
        val p = try { cipher(Cipher.DECRYPT_MODE, recvKey, received++).doFinal(c) } catch (e: GeneralSecurityException) { throw PairingException("Message non authentifié") }
        return J.decodeFromString(Msg.serializer(), p.decodeToString())
    }
    fun close() = runCatching { socket.close() }
    private fun cipher(mode: Int, key: ByteArray, n: Long) = Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, ByteBuffer.allocate(12).putInt(0).putLong(n).array())) }
}

private const val MAX_FRAME = 64 * 1024
private fun writeFrame(o: DataOutputStream, b: ByteArray) { o.writeInt(b.size); o.write(b); o.flush() }
private fun readFrame(i: DataInputStream): ByteArray { val n = i.readInt(); if (n !in 1..MAX_FRAME) throw PairingException("Trame invalide"); return ByteArray(n).also { i.readFully(it) } }

object Pairing {
    const val READ_TIMEOUT_MS = 15_000; const val PING_MS = 5_000L; const val SERVICE = "_monfrancais._tcp."
    private fun newKeys(): KeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

    private fun derive(own: KeyPair, peerPub: ByteArray, psk: ByteArray, transcript: ByteArray): Array<ByteArray> {
        val pub = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(peerPub))
        val shared = KeyAgreement.getInstance("ECDH").run { init(own.private); doPhase(pub, true); generateSecret() }
        val prk = hmac(transcript, shared, psk)
        return arrayOf("c2s", "s2c", "sas", "ltk").map { hmac(prk, it.toByteArray(), byteArrayOf(1)) }.toTypedArray()
    }
    private fun code(sas: ByteArray) = "%06d".format(java.util.Locale.ROOT, (ByteBuffer.wrap(sas).int.toLong() and 0xffffffffL) % 1_000_000)

    /** Côté téléphone. [secret] : secret du QR ou de l'appairage précédent. */
    fun client(socket: Socket, mode: PairMode, deviceId: String, name: String, secret: ByteArray = ByteArray(0)): SecureChannel {
        socket.soTimeout = READ_TIMEOUT_MS; socket.tcpNoDelay = true
        val i = DataInputStream(socket.getInputStream().buffered()); val o = DataOutputStream(socket.getOutputStream().buffered())
        val kp = newKeys(); val pub = kp.public.encoded; val nonce = random(16)
        val h = J.encodeToString(Hello.serializer(), Hello(1, mode, deviceId, name.take(40), sha(pub, nonce).hex())).toByteArray(); writeFrame(o, h)
        val sb = readFrame(i); val s = J.decodeFromString(ServerHello.serializer(), sb.decodeToString()); if (!s.ok) throw PairingException(s.error ?: "Refusé")
        val r = J.encodeToString(Reveal.serializer(), Reveal(pub.hex(), nonce.hex())).toByteArray(); writeFrame(o, r)
        val k = derive(kp, s.pub.unhex(), secret, sha(h, sb, r))
        return SecureChannel(socket, i, o, k[0], k[1], code(k[2]), s.deviceId, s.name, k[3], mode)
    }
    /** Côté TV. [secretFor] rend le secret attendu, ou null pour refuser. */
    fun server(socket: Socket, deviceId: String, name: String, secretFor: (PairMode, String) -> ByteArray?): SecureChannel {
        socket.soTimeout = READ_TIMEOUT_MS; socket.tcpNoDelay = true
        val i = DataInputStream(socket.getInputStream().buffered()); val o = DataOutputStream(socket.getOutputStream().buffered())
        val hb = readFrame(i); val h = J.decodeFromString(Hello.serializer(), hb.decodeToString())
        val secret = if (h.v != 1) null else if (h.mode == PairMode.CODE) ByteArray(0) else secretFor(h.mode, h.deviceId)
        if (secret == null) { writeFrame(o, J.encodeToString(ServerHello.serializer(), ServerHello(ok = false, error = "Appairage inconnu")).toByteArray()); socket.close(); throw PairingException("Appareil refusé") }
        val kp = newKeys()
        val s = J.encodeToString(ServerHello.serializer(), ServerHello(1, true, deviceId, name.take(40), kp.public.encoded.hex(), random(16).hex())).toByteArray(); writeFrame(o, s)
        val rb = readFrame(i); val r = J.decodeFromString(Reveal.serializer(), rb.decodeToString())
        if (!MessageDigest.isEqual(sha(r.pub.unhex(), r.nonce.unhex()), h.commit.unhex())) throw PairingException("Engagement invalide")
        val k = derive(kp, r.pub.unhex(), secret, sha(hb, s, rb))
        return SecureChannel(socket, i, o, k[1], k[0], code(k[2]), h.deviceId, h.name, k[3], h.mode)
    }

    /** Contenu du QR : ouvre l'application du téléphone par lien, sans permission caméra dans l'application. */
    data class QrLink(val host: String, val port: Int, val secret: ByteArray) {
        override fun toString() = "monfrancais://pair?h=$host&p=$port&s=${secret.hex()}"
        companion object {
            fun create(host: String, port: Int) = QrLink(host, port, random(16))
            fun parse(link: String): QrLink? = runCatching {
                require(link.startsWith("monfrancais://pair?")); val q = link.substringAfter('?').split('&').associate { it.substringBefore('=') to it.substringAfter('=') }
                val host = q["h"]!!; require(Regex("(10|127|192\\.168|172\\.(1[6-9]|2\\d|3[01])|169\\.254)(\\.\\d{1,3}){1,3}").matches(host)) // réseau local seulement
                QrLink(host, q["p"]!!.toInt().also { require(it in 1..65535) }, q["s"]!!.unhex().also { require(it.size == 16) })
            }.getOrNull()
        }
    }
}
