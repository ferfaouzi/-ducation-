package tn.monfrancais.intelligent

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.MutableStateFlow
import tn.monfrancais.intelligent.data.Settings
import tn.monfrancais.intelligent.ui.*

class MainActivity : ComponentActivity() {
    /** Lien d'appairage lu par l'appareil photo du téléphone. */
    private val link = MutableStateFlow<String?>(null)
    override fun onCreate(state: Bundle?) {
        super.onCreate(state); enableEdgeToEdge(); if (state == null) read(intent); val app = (application as App).container
        setContent { val s by app.settings.flow.collectAsState(Settings()); val l by link.collectAsState(); CompositionLocalProvider(LocalApp provides app) { AppTheme(s) { if (s.ready) Root(s, l) { link.value = null } } } }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); read(intent) }
    private fun read(i: Intent?) { i?.data?.takeIf { it.scheme == "monfrancais" && it.host == "pair" }?.let { link.value = it.toString() } }
    override fun onStart() { super.onStart(); (application as App).container.journal.opened() }
    override fun onStop() { super.onStop(); val c = (application as App).container; c.speaker.stop(); c.localEngine.release(); c.journal.closed() }
}
