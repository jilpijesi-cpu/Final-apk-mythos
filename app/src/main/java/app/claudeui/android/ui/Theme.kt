package app.claudeui.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

object C {
    val paper = Color(0xFFFAF9F5)
    val panel = Color(0xFFF3F1EC)
    val white = Color(0xFFFFFFFF)
    val ink = Color(0xFF141413)
    val secondary = Color(0xFF616161)
    val muted = Color(0xFF8C8983)
    val line = Color(0xFFE8E4DD)
    val faint = Color(0xFFF0EDE7)
    val terracotta = Color(0xFFD97757)
    val codeBg = Color(0xFFF2EEE7)
    val danger = Color(0xFFB3261E)
}

@Composable
fun ClaudeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = C.terracotta,
            onPrimary = C.white,
            background = C.paper,
            onBackground = C.ink,
            surface = C.paper,
            onSurface = C.ink,
        ),
        content = content,
    )
}

/** Logo bintang Claude: empat garis berpotongan. */
@Composable
fun ClaudeMark(markSize: Dp = 27.dp, color: Color = C.terracotta) {
    Canvas(Modifier.size(markSize)) {
        val c = center
        val r = this.size.minDimension * 0.41f
        val w = this.size.minDimension * 0.13f
        for (deg in listOf(0.0, 45.0, 90.0, 135.0)) {
            val rad = Math.toRadians(deg)
            val dx = (r * cos(rad)).toFloat()
            val dy = (r * sin(rad)).toFloat()
            drawLine(color, Offset(c.x - dx, c.y - dy), Offset(c.x + dx, c.y + dy), strokeWidth = w, cap = StrokeCap.Round)
        }
    }
}
