package tn.monfrancais.domain

import org.junit.Assert.*
import org.junit.Test
import tn.monfrancais.domain.companion.*
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CompletableFuture

/** De vraies connexions TCP sur la machine locale. */
class CompanionTest {
    private fun link(mode: PairMode, phone: ByteArray, tv: ByteArray?): Pair<Result<SecureChannel>, Result<SecureChannel>> {
        val ss = ServerSocket(0, 1, InetAddress.getLoopbackAddress())
        val f = CompletableFuture.supplyAsync { runCatching { Pairing.server(ss.accept(), "tv1", "TV du salon") { _, _ -> tv } } }
        val c = runCatching { Pairing.client(Socket(ss.inetAddress, ss.localPort), mode, "tel1", "Téléphone", phone) }
        return c to f.get().also { ss.close() }
    }
    @Test fun `code identique des deux cotes et parcours complet`() {
        val (c, s) = link(PairMode.CODE, ByteArray(0), null).let { it.first.getOrThrow() to it.second.getOrThrow() }
        assertEquals(c.code, s.code); assertEquals(6, c.code.length); assertEquals("TV du salon", c.peerName); assertArrayEquals(c.longTermSecret, s.longTermSecret)
        s.send(Prompt(1, "la roue", "العجلة")); assertEquals(Prompt(1, "la roue", "العجلة"), c.receive())
        c.send(Listening(true)); c.send(Level(.4f)); c.send(SpeechResult(1, "la roue", .8f))
        assertEquals(Listening(true), s.receive()); assertEquals(Level(.4f), s.receive()); val r = s.receive() as SpeechResult
        assertEquals(Verdict.SUCCESS, PronunciationScorer.score("la roue", Recognition(r.text, r.confidence)).verdict)
        val (c2, s2) = link(PairMode.RESUME, c.longTermSecret, s.longTermSecret).let { it.first.getOrThrow() to it.second.getOrThrow() }
        s2.send(Ping); assertEquals(Ping, c2.receive()); assertNotEquals(c.code, c2.code)
    }
    @Test fun `mauvais secret refuse`() { val (c, s) = link(PairMode.QR, ByteArray(16) { 1 }, ByteArray(16) { 2 }).let { it.first.getOrThrow() to it.second.getOrThrow() }; c.send(Ping); assertThrows(PairingException::class.java) { s.receive() } }
    @Test fun `appareil inconnu refuse`() { val (c, s) = link(PairMode.RESUME, ByteArray(32), null); assertTrue(c.exceptionOrNull() is PairingException); assertTrue(s.isFailure) }
    @Test fun `message altere refuse`() {
        val ss = ServerSocket(0); val relay = ServerSocket(0)
        val f = CompletableFuture.supplyAsync { Pairing.server(ss.accept(), "tv", "TV") { _, _ -> null } }
        Thread { val a = relay.accept(); val b = Socket("127.0.0.1", ss.localPort)
            Thread { runCatching { b.getInputStream().copyTo(a.getOutputStream()) } }.start()
            val i = java.io.DataInputStream(a.getInputStream()); val o = java.io.DataOutputStream(b.getOutputStream()); var n = 0
            runCatching { while (true) { val x = ByteArray(i.readInt()); i.readFully(x); if (n++ == 2) x[3] = (x[3] + 1).toByte(); o.writeInt(x.size); o.write(x); o.flush() } } }.start()
        val c = Pairing.client(Socket("127.0.0.1", relay.localPort), PairMode.CODE, "t", "t"); c.send(Ping); val s = f.get(); assertThrows(PairingException::class.java) { s.receive() }
    }
    @Test fun `lien QR`() { val q = Pairing.QrLink.create("192.168.1.20", 4555); val p = Pairing.QrLink.parse(q.toString())!!; assertEquals(q.host, p.host); assertArrayEquals(q.secret, p.secret)
        assertNull(Pairing.QrLink.parse("monfrancais://pair?h=8.8.8.8&p=1&s=AAAAAAAAAAAAAAAAAAAAAA")); assertNull(Pairing.QrLink.parse("https://x")); assertNull(Pairing.QrLink.parse("monfrancais://pair?h=evil.com&p=1&s=AAAAAAAAAAAAAAAAAAAAAA")) }
}
