package com.deon.notestocopy.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Hand-drawn Material-style icons (24dp viewport) so the app does not need
 * the multi-megabyte material-icons-extended artifact. All icons use
 * currentColor via the Icon tint.
 */
object AppIcons {

    private fun icon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.filled(block: PathBuilder.() -> Unit) {
        path(fill = SolidColor(Color.Black), pathBuilder = block)
    }

    private fun ImageVector.Builder.stroked(width: Float = 2f, block: PathBuilder.() -> Unit) {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    val Home: ImageVector = icon("Home") {
        filled {
            moveTo(12f, 3f); lineTo(21f, 11f); lineTo(19f, 11f); lineTo(19f, 21f)
            lineTo(14.5f, 21f); lineTo(14.5f, 15f); lineTo(9.5f, 15f); lineTo(9.5f, 21f)
            lineTo(5f, 21f); lineTo(5f, 11f); lineTo(3f, 11f); close()
        }
    }

    val Star: ImageVector = icon("Star") {
        filled {
            moveTo(12f, 2.5f); lineTo(14.9f, 8.6f); lineTo(21.5f, 9.5f)
            lineTo(16.7f, 14.1f); lineTo(17.9f, 20.7f); lineTo(12f, 17.5f)
            lineTo(6.1f, 20.7f); lineTo(7.3f, 14.1f); lineTo(2.5f, 9.5f)
            lineTo(9.1f, 8.6f); close()
        }
    }

    val StarBorder: ImageVector = icon("StarBorder") {
        stroked(1.8f) {
            moveTo(12f, 3.5f); lineTo(14.6f, 8.9f); lineTo(20.5f, 9.7f)
            lineTo(16.2f, 13.8f); lineTo(17.3f, 19.7f); lineTo(12f, 16.9f)
            lineTo(6.7f, 19.7f); lineTo(7.8f, 13.8f); lineTo(3.5f, 9.7f)
            lineTo(9.4f, 8.9f); close()
        }
    }

    val Settings: ImageVector = icon("Settings") {
        stroked(2f) {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(4f, 12f); lineTo(20f, 12f)
            moveTo(4f, 17f); lineTo(20f, 17f)
        }
        filled {
            moveTo(9f, 4.8f); arcTo(2.2f, 2.2f, 0f, false, true, 9f, 9.2f)
            arcTo(2.2f, 2.2f, 0f, false, true, 9f, 4.8f); close()
            moveTo(15f, 9.8f); arcTo(2.2f, 2.2f, 0f, false, true, 15f, 14.2f)
            arcTo(2.2f, 2.2f, 0f, false, true, 15f, 9.8f); close()
            moveTo(7f, 14.8f); arcTo(2.2f, 2.2f, 0f, false, true, 7f, 19.2f)
            arcTo(2.2f, 2.2f, 0f, false, true, 7f, 14.8f); close()
        }
    }

    val Search: ImageVector = icon("Search") {
        stroked(2.2f) {
            moveTo(10.5f, 4f)
            arcTo(6.5f, 6.5f, 0f, false, true, 10.5f, 17f)
            arcTo(6.5f, 6.5f, 0f, false, true, 10.5f, 4f)
            moveTo(15.5f, 15.5f); lineTo(21f, 21f)
        }
    }

    val Add: ImageVector = icon("Add") {
        stroked(2.4f) {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Close: ImageVector = icon("Close") {
        stroked(2.2f) {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val ArrowBack: ImageVector = icon("ArrowBack") {
        stroked(2.2f) {
            moveTo(20f, 12f); lineTo(5f, 12f)
            moveTo(11f, 5f); lineTo(4f, 12f); lineTo(11f, 19f)
        }
    }

    /** Two overlapping sheets — the core copy action. */
    val Copy: ImageVector = icon("Copy") {
        stroked(2f) {
            // back sheet
            moveTo(9f, 9f); lineTo(9f, 5f)
            curveTo(9f, 3.9f, 9.9f, 3f, 11f, 3f)
            lineTo(18f, 3f)
            curveTo(19.1f, 3f, 20f, 3.9f, 20f, 5f)
            lineTo(20f, 15f)
            curveTo(20f, 16.1f, 19.1f, 17f, 18f, 17f)
            lineTo(15f, 17f)
            // front sheet
            moveTo(6f, 9f); lineTo(13f, 9f)
            curveTo(14.1f, 9f, 15f, 9.9f, 15f, 11f)
            lineTo(15f, 19f)
            curveTo(15f, 20.1f, 14.1f, 21f, 13f, 21f)
            lineTo(6f, 21f)
            curveTo(4.9f, 21f, 4f, 20.1f, 4f, 19f)
            lineTo(4f, 11f)
            curveTo(4f, 9.9f, 4.9f, 9f, 6f, 9f)
            close()
        }
    }

    val Pin: ImageVector = icon("Pin") {
        filled {
            moveTo(14.5f, 3f); lineTo(21f, 9.5f); lineTo(17.5f, 11f)
            lineTo(15.5f, 15.5f); lineTo(12f, 12f); lineTo(7f, 17f)
            lineTo(5.5f, 15.5f); lineTo(10.5f, 10.5f); lineTo(7f, 7f)
            lineTo(11.5f, 5f); close()
            moveTo(4f, 20f); lineTo(8.5f, 15.5f); lineTo(10f, 17f); lineTo(5.5f, 21.5f); close()
        }
    }

    val PinBorder: ImageVector = icon("PinBorder") {
        stroked(1.8f) {
            moveTo(14.5f, 3.5f); lineTo(20.5f, 9.5f); lineTo(17.2f, 10.8f)
            lineTo(15.4f, 15f); lineTo(12f, 11.6f); lineTo(7.2f, 16.4f)
            lineTo(5.8f, 15f); lineTo(10.6f, 10.2f); lineTo(7.2f, 6.8f)
            lineTo(11.4f, 5.2f); close()
            moveTo(4.5f, 19.5f); lineTo(8.4f, 15.6f)
        }
    }

    val MoreVert: ImageVector = icon("MoreVert") {
        filled {
            listOf(5f, 12f, 19f).forEach { cy ->
                moveTo(12f, cy - 1.8f)
                arcTo(1.8f, 1.8f, 0f, false, true, 12f, cy + 1.8f)
                arcTo(1.8f, 1.8f, 0f, false, true, 12f, cy - 1.8f)
                close()
            }
        }
    }

    val Edit: ImageVector = icon("Edit") {
        filled {
            moveTo(16.5f, 3.5f); lineTo(20.5f, 7.5f); lineTo(9f, 19f)
            lineTo(4f, 20f); lineTo(5f, 15f); close()
        }
    }

    val Delete: ImageVector = icon("Delete") {
        stroked(2f) {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(9f, 7f); lineTo(9.5f, 4f); lineTo(14.5f, 4f); lineTo(15f, 7f)
            moveTo(6f, 7f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(18f, 7f)
            moveTo(10f, 11f); lineTo(10.3f, 16f)
            moveTo(14f, 11f); lineTo(13.7f, 16f)
        }
    }

    val Share: ImageVector = icon("Share") {
        stroked(2f) {
            moveTo(8.5f, 10.5f); lineTo(15.5f, 6.5f)
            moveTo(8.5f, 13.5f); lineTo(15.5f, 17.5f)
        }
        filled {
            listOf(6f to 12f, 18f to 5f, 18f to 19f).forEach { (cx, cy) ->
                moveTo(cx, cy - 2.6f)
                arcTo(2.6f, 2.6f, 0f, false, true, cx, cy + 2.6f)
                arcTo(2.6f, 2.6f, 0f, false, true, cx, cy - 2.6f)
                close()
            }
        }
    }

    val Check: ImageVector = icon("Check") {
        stroked(2.4f) {
            moveTo(4.5f, 12.5f); lineTo(9.5f, 17.5f); lineTo(19.5f, 6.5f)
        }
    }

    val ViewList: ImageVector = icon("ViewList") {
        stroked(2.2f) {
            moveTo(9f, 6f); lineTo(20f, 6f)
            moveTo(9f, 12f); lineTo(20f, 12f)
            moveTo(9f, 18f); lineTo(20f, 18f)
        }
        filled {
            listOf(6f, 12f, 18f).forEach { cy ->
                moveTo(5f, cy - 1.6f)
                arcTo(1.6f, 1.6f, 0f, false, true, 5f, cy + 1.6f)
                arcTo(1.6f, 1.6f, 0f, false, true, 5f, cy - 1.6f)
                close()
            }
        }
    }

    val Grid2: ImageVector = icon("Grid2") {
        filled {
            moveTo(4f, 4f); lineTo(10.5f, 4f); lineTo(10.5f, 10.5f); lineTo(4f, 10.5f); close()
            moveTo(13.5f, 4f); lineTo(20f, 4f); lineTo(20f, 10.5f); lineTo(13.5f, 10.5f); close()
            moveTo(4f, 13.5f); lineTo(10.5f, 13.5f); lineTo(10.5f, 20f); lineTo(4f, 20f); close()
            moveTo(13.5f, 13.5f); lineTo(20f, 13.5f); lineTo(20f, 20f); lineTo(13.5f, 20f); close()
        }
    }

    val Grid3: ImageVector = icon("Grid3") {
        filled {
            listOf(3.5f, 9.75f, 16f).forEach { x ->
                listOf(3.5f, 9.75f, 16f).forEach { y ->
                    moveTo(x, y); lineTo(x + 4.5f, y); lineTo(x + 4.5f, y + 4.5f)
                    lineTo(x, y + 4.5f); close()
                }
            }
        }
    }

    val Sort: ImageVector = icon("Sort") {
        stroked(2.2f) {
            moveTo(4f, 6f); lineTo(15f, 6f)
            moveTo(4f, 12f); lineTo(12f, 12f)
            moveTo(4f, 18f); lineTo(9f, 18f)
            moveTo(18f, 9f); lineTo(18f, 20f)
            moveTo(14.5f, 16.5f); lineTo(18f, 20f); lineTo(21.5f, 16.5f)
        }
    }

    val Folder: ImageVector = icon("Folder") {
        filled {
            moveTo(3f, 5f); lineTo(9f, 5f); lineTo(11.5f, 8f); lineTo(21f, 8f)
            lineTo(21f, 19f); lineTo(3f, 19f); close()
        }
    }

    val Download: ImageVector = icon("Download") {
        stroked(2.2f) {
            moveTo(12f, 4f); lineTo(12f, 15f)
            moveTo(6.5f, 10f); lineTo(12f, 15.5f); lineTo(17.5f, 10f)
            moveTo(4f, 20f); lineTo(20f, 20f)
        }
    }

    val Upload: ImageVector = icon("Upload") {
        stroked(2.2f) {
            moveTo(12f, 15f); lineTo(12f, 4f)
            moveTo(6.5f, 9f); lineTo(12f, 3.5f); lineTo(17.5f, 9f)
            moveTo(4f, 20f); lineTo(20f, 20f)
        }
    }

    val Info: ImageVector = icon("Info") {
        stroked(2f) {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, false, true, 12f, 21f)
            arcTo(9f, 9f, 0f, false, true, 12f, 3f)
            moveTo(12f, 11f); lineTo(12f, 16.5f)
        }
        filled {
            moveTo(12f, 6.4f)
            arcTo(1.4f, 1.4f, 0f, false, true, 12f, 9.2f)
            arcTo(1.4f, 1.4f, 0f, false, true, 12f, 6.4f)
            close()
        }
    }

    val Duplicate: ImageVector = Copy
}
