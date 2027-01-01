package tn.monfrancais.intelligent.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/** Pictogrammes dessinés pour l'application, sur une grille de 24, trait de 2. Certains se retournent en arabe. */
enum class Ic(val d: String, val fill: Boolean = false, val mirror: Boolean = false) {
    BACK("M15 5 L8 12 L15 19", mirror = true), NEXT("M9 5 L16 12 L9 19", mirror = true), PLAY("M7 4.5 L19.5 12 L7 19.5 Z", true), STOP("M6 6 H18 V18 H6 Z", true),
    SOUND("M4 9.5 H7.5 L12 5.5 V18.5 L7.5 14.5 H4 Z M15.5 9 C17 10.6 17 13.4 15.5 15 M18.3 6.5 C21.2 9.5 21.2 14.5 18.3 17.5"), SLOW("M4 9.5 H7.5 L12 5.5 V18.5 L7.5 14.5 H4 Z M15 12 H21"),
    MIC("M12 3 C10.3 3 9 4.3 9 6 V11.5 C9 13.2 10.3 14.5 12 14.5 C13.7 14.5 15 13.2 15 11.5 V6 C15 4.3 13.7 3 12 3 Z M5.5 11.5 C5.5 15.2 8.4 18 12 18 C15.6 18 18.5 15.2 18.5 11.5 M12 18 V21 M8.5 21 H15.5"),
    HELP("M12 21 C17 21 21 17 21 12 C21 7 17 3 12 3 C7 3 3 7 3 12 C3 17 7 21 12 21 Z M9.3 9.4 C9.3 7.8 10.5 6.8 12 6.8 C13.6 6.8 14.7 7.9 14.7 9.3 C14.7 11.4 12 11.5 12 13.7 M12 16.8 V17"),
    CHECK("M4.5 12.5 L10 18 L20 6.5"), RETRY("M19.5 12 A7.5 7.5 0 1 1 17 6.4 M17.5 2.8 V7 H13.3"), DELETE("M9 5.5 H21 V18.5 H9 L3 12 Z M12.5 9.5 L17.5 14.5 M17.5 9.5 L12.5 14.5"), HOME("M4 11 L12 4 L20 11 V20 H14.5 V14.5 H9.5 V20 H4 Z"),
    LINK("M8 4 H16 V20 H8 Z M11 17.3 H13 M19 8 C20.5 10.5 20.5 13.5 19 16 M5 8 C3.5 10.5 3.5 13.5 5 16"), STAR("M12 3 L14.8 9 L21 9.7 L16.4 14 L17.7 20.3 L12 17.1 L6.3 20.3 L7.6 14 L3 9.7 L9.2 9 Z"), LOCK("M6 11 H18 V20.5 H6 Z M8.5 11 V7.5 C8.5 5.3 10 4 12 4 C14 4 15.5 5.3 15.5 7.5 V11"),
    BOOK("M12 6.5 C9.5 4.8 6.5 4.5 3.5 5 V18.5 C6.5 18 9.5 18.3 12 20 C14.5 18.3 17.5 18 20.5 18.5 V5 C17.5 4.5 14.5 4.8 12 6.5 Z M12 6.5 V20"), CAMERA("M3.5 7.5 H8 L9.5 5 H14.5 L16 7.5 H20.5 V19 H3.5 Z M12 16.5 C13.9 16.5 15.5 14.9 15.5 13 C15.5 11.1 13.9 9.5 12 9.5 C10.1 9.5 8.5 11.1 8.5 13 C8.5 14.9 10.1 16.5 12 16.5 Z"), PEN("M4 20 L5 15.5 L16 4.5 L19.5 8 L8.5 19 Z M14 6.5 L17.5 10"), PAUSE("M7 5 V19 M17 5 V19"), SEARCH("M10.5 17 A6.5 6.5 0 1 0 10.5 4 A6.5 6.5 0 0 0 10.5 17 Z M15.3 15.3 L20.5 20.5"), PLUS("M12 5 V19 M5 12 H19"), MINUS("M5 12 H19"), EAR("M7 9.5 C7 6 9.2 4 12 4 C15 4 17.3 6.2 17.3 9.3 C17.3 13 13.8 13.6 13.8 17 C13.8 19 12.6 20.3 11 20.3 C9.5 20.3 8.4 19.3 8.2 17.8 M10 9.8 C10 8.2 10.8 7.2 12.1 7.2 C13.4 7.2 14.3 8.1 14.3 9.4 C14.3 11 12.4 11.3 12 13"),
}
@Composable fun Glyph(ic: Ic, size: Dp, tint: Color = LocalContentColor.current) = Canvas(Modifier.size(size)) { val s = this.size.minDimension / 24f; val path = PathParser().parsePathString(ic.d).toPath(); val flip = ic.mirror && layoutDirection == LayoutDirection.Rtl
    scale(if (flip) -s else s, s, Offset.Zero) { translate(if (flip) -24f else 0f, 0f) { if (ic.fill) drawPath(path, tint) else drawPath(path, tint, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } } }
