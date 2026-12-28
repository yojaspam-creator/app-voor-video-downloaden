package nl.fidyo.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import nl.fidyo.app.R
import nl.fidyo.app.ui.theme.LocalFidyoLook

/** Volledig logo. Logo en illustratie houden altijd de merkkleuren. */
@Composable
fun Logo(modifier: Modifier = Modifier) = Image(
    painterResource(if (LocalFidyoLook.current.dark) R.drawable.logo_dark else R.drawable.logo_light),
    contentDescription = "FIDYO",
    modifier = modifier.size(width = 111.dp, height = 30.5.dp),
)

/** De losse F in de schermkoppen. */
@Composable
fun Mark(modifier: Modifier = Modifier) = Image(
    painterResource(if (LocalFidyoLook.current.dark) R.drawable.mark_dark else R.drawable.mark_light),
    contentDescription = null,
    modifier = modifier.size(width = 35.dp, height = 33.dp),
)

@Composable
fun DownloadIllustration(modifier: Modifier = Modifier) = Image(
    painterResource(if (LocalFidyoLook.current.dark) R.drawable.illustration_dark else R.drawable.illustration_light),
    contentDescription = null,
    modifier = modifier,
)

/** Leeg bakje voor de lege lijst. Getekend in themakleuren, omdat het op gekleurde vlakken ligt. */
@Composable
fun EmptyIllustration(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val icon = painterResource(R.drawable.ic_download)
    val sparkle = remember { PathParser().parsePathString(SPARKLE).toPath() }
    val tray = remember { PathParser().parsePathString(TRAY).toPath() }
    Canvas(modifier.size(width = 168.dp, height = 164.dp)) {
        // Alle maten hieronder zijn in dp.
        scale(density, pivot = Offset.Zero) {
            drawCircle(colors.primaryContainer, radius = 82f, center = Offset(82f, 82f))
            rotate(-10f, pivot = Offset(79.6f, 60f)) {
                drawRoundRect(
                    colors.primary.copy(alpha = .45f),
                    topLeft = Offset(31.6f, 25f),
                    size = Size(96f, 70f),
                    cornerRadius = CornerRadius(13f),
                )
            }
            drawRoundRect(
                colors.primary,
                topLeft = Offset(39f, 29f),
                size = Size(93f, 70f),
                cornerRadius = CornerRadius(13f),
            )
            translate(67f, 40f) {
                with(icon) { draw(Size(36f, 36f), colorFilter = ColorFilter.tint(colors.onPrimary)) }
            }
            drawPath(tray, colors.surface)
            drawPath(tray, colors.outline, style = Stroke(1.3f))
            drawLine(colors.primary, Offset(72f, 109f), Offset(92f, 109f), strokeWidth = 3f, cap = StrokeCap.Round)
            listOf(Offset(11f, 22f) to 1f, Offset(161f, 75f) to .7f, Offset(139f, 152f) to .9f).forEach { (at, size) ->
                translate(at.x, at.y) { scale(size, pivot = Offset.Zero) { drawPath(sparkle, colors.primary) } }
            }
        }
    }
}

private const val TRAY =
    "M17 74H52.5C59 74 58 90 68 90H96C106 90 105 74 111.5 74H147V119Q147 129 137 129H27Q17 129 17 119Z"
private const val SPARKLE =
    "M0 -10C1.4 -3 3 -1.4 10 0C3 1.4 1.4 3 0 10C-1.4 3 -3 1.4 -10 0C-3 -1.4 -1.4 -3 0 -10Z"
