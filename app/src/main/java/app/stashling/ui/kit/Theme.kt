package app.stashling.ui.kit

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.stashling.R

/**
 * An old storybook: cream pages, brown-black ink, moss and rust from the watercolours.
 * The glade and the burrows are pictures; text sits on paper labels laid over them.
 */
object C {
    val paper = Color(0xFFF4EBD7)
    val paper2 = Color(0xFFE9DCBE)
    val paperEdge = Color(0xFFCDB98F)
    val ink = Color(0xFF3A2E22)
    val ink2 = Color(0xFF6E5B44)
    val faint = Color(0xFF9C8869)
    val moss = Color(0xFF5E7148)
    val mossDeep = Color(0xFF3E5032)
    val mossLight = Color(0xFFDDE3C8)
    val rust = Color(0xFFA5532E)
    val gold = Color(0xFFB98A36)
    val goldLight = Color(0xFFF1DDA6)
    val slate = Color(0xFF5B6B78)
    val frost = Color(0xFFCFDAE2)
    val night = Color(0xFF2B2620)
    val scrim = Color(0x99231B12)
}

/** Kurale: a book face with a fairy-tale hand, for names and titles. */
val Display = FontFamily(Font(R.font.kurale, FontWeight.Normal))
/** Alegreya: old-style book text, for titles of finds and the reader. */
val Serif = FontFamily(
    Font(R.font.serif_regular, FontWeight.Normal),
    Font(R.font.serif_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.serif_bold, FontWeight.Bold),
)
/** Alegreya Sans for the small print of the interface. */
val Sans = FontFamily(
    Font(R.font.sans_regular, FontWeight.Normal),
    Font(R.font.sans_medium, FontWeight.Medium),
    Font(R.font.sans_bold, FontWeight.Bold),
)

object T {
    val big = TextStyle(fontFamily = Display, fontSize = 32.sp, lineHeight = 38.sp, color = C.ink)
    val title = TextStyle(fontFamily = Display, fontSize = 25.sp, lineHeight = 30.sp, color = C.ink)
    val h3 = TextStyle(fontFamily = Display, fontSize = 19.sp, lineHeight = 24.sp, color = C.ink)
    val name = TextStyle(fontFamily = Display, fontSize = 15.sp, lineHeight = 18.sp, color = C.ink)
    val item = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 16.5.sp, lineHeight = 21.sp, color = C.ink)
    val body = TextStyle(fontFamily = Serif, fontSize = 17.sp, lineHeight = 24.sp, color = C.ink)
    val read = TextStyle(fontFamily = Serif, fontSize = 18.5.sp, lineHeight = 28.sp, color = C.ink)
    val italic = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, lineHeight = 22.sp, color = C.ink2)
    val ui = TextStyle(fontFamily = Sans, fontSize = 15.5.sp, lineHeight = 20.sp, color = C.ink)
    val uiM = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, lineHeight = 20.sp, color = C.ink)
    val small = TextStyle(fontFamily = Sans, fontSize = 13.5.sp, lineHeight = 18.sp, color = C.ink2)
    val tiny = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 15.sp, color = C.ink2)
    val btn = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 0.3.sp)
}

@Composable
fun StashTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(primary = C.moss, background = C.paper, surface = C.paper, onSurface = C.ink, onBackground = C.ink),
        content = content,
    )
}
