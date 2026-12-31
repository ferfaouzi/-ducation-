package tn.monfrancais.intelligent

import android.content.Context
import android.os.Build
import java.io.File

/** Garde sur l'appareil la cause du dernier arrêt imprévu, pour qu'un adulte puisse la photographier. Ni prénom, ni voix, ni envoi. */
class Journal(context: Context) {
    private val dir = context.filesDir; private val crash = File(dir, "arret.txt"); private val open = File(dir, "encours.txt"); @Volatile private var screen = "démarrage"
    private val head = "Version ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} · ${Build.MODEL} · ${Build.SUPPORTED_ABIS.firstOrNull()}"
    /** Vrai si l'arrêt vient d'une erreur de l'application : l'accueil la montre une fois. */
    var fresh = false; private set
    fun install() { if (crash.exists() && crash.lastModified() > 0 && File(dir, "arret.neuf").delete()) fresh = true
        else if (open.exists()) runCatching { crash.writeText("$head\nArrêt brutal sans message (mémoire, moteur du système ou coupure de courant)\nÉcran : ${open.readText()}") }
        open.delete(); val next = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e -> runCatching { crash.writeText("$head\nÉcran : $screen\n" + e.stackTraceToString().take(1500)); File(dir, "arret.neuf").writeText("1"); open.delete() }; next?.uncaughtException(t, e) } }
    fun screen(route: String) { screen = route; runCatching { open.writeText(route) } }
    fun opened() = screen(screen)
    fun closed() { open.delete() }
    fun last() = runCatching { crash.readText() }.getOrNull()
    fun seen() { fresh = false }
}
