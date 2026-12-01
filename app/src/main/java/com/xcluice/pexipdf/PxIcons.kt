package com.xcluice.pexipdf

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Exact stroke icons from the web UI (Feather-style, 24x24 viewBox). Generated from scripts/ui_body.html. */
object PxIcons {
    private fun icon(name: String, sw: Float, vararg d: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            for (p in d) {
                addPath(
                    PathParser().parsePathString(p).toNodes(), fill = null, stroke = SolidColor(Color.Black),
                    strokeLineWidth = sw, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
                )
            }
        }.build()

    val Home = icon("Home", 2f, "M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5.5v-6.5h-5V21H4a1 1 0 0 1-1-1z")
    val Eye = icon("Eye", 2f, "M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7-10-7-10-7z", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val NavGrid = icon("NavGrid", 2f, "M5 3h3.5a2 2 0 0 1 2 2v3.5a2 2 0 0 1 -2 2h-3.5a2 2 0 0 1 -2 -2v-3.5a2 2 0 0 1 2 -2z", "M15.5 3h3.5a2 2 0 0 1 2 2v3.5a2 2 0 0 1 -2 2h-3.5a2 2 0 0 1 -2 -2v-3.5a2 2 0 0 1 2 -2z", "M5 13.5h3.5a2 2 0 0 1 2 2v3.5a2 2 0 0 1 -2 2h-3.5a2 2 0 0 1 -2 -2v-3.5a2 2 0 0 1 2 -2z", "M15.5 13.5h3.5a2 2 0 0 1 2 2v3.5a2 2 0 0 1 -2 2h-3.5a2 2 0 0 1 -2 -2v-3.5a2 2 0 0 1 2 -2z")
    val Settings = icon("Settings", 2f, "M8.8 12a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0", "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z")
    val Camera = icon("Camera", 1.9f, "M4 8h3l2-3h6l2 3h3v11H4z", "M8.5 13a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0")
    val Pencil = icon("Pencil", 1.9f, "M4 20h4L19 9l-4-4L4 16z", "M13 7l4 4")
    val Shrink = icon("Shrink", 1.9f, "M9 4v5H4M15 4v5h5M9 20v-5H4M15 20v-5h5")
    val Video = icon("Video", 1.9f, "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2z", "M10 9.5v5l4.5-2.5z")
    val Info = icon("Info", 2f, "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M12 16v-4", "M12 8h.01")
    val Check = icon("Check", 2.4f, "M20 6L9 17L4 12")
    val Download = icon("Download", 2f, "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", "M7 10L12 15L17 10", "M12 15L12 3")
    val Share = icon("Share", 2f, "M15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M3 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M15 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M8.59 13.51L15.42 17.49", "M15.41 6.51L8.59 10.49")
    val Grid = icon("Grid", 2f, "M4.5 3h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z", "M15.5 3h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z", "M4.5 14h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z", "M15.5 14h4a1.5 1.5 0 0 1 1.5 1.5v4a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-4a1.5 1.5 0 0 1 1.5 -1.5z")
    val Refresh = icon("Refresh", 2f, "M23 4L23 10L17 10", "M20.49 15a9 9 0 1 1-2.12-9.36L23 10")
    val Search = icon("Search", 2f, "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0", "M21 21L16.65 16.65")
    val Sun = icon("Sun", 2f, "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0", "M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41")
    val Copy = icon("Copy", 2f, "M11 9h9a2 2 0 0 1 2 2v9a2 2 0 0 1 -2 2h-9a2 2 0 0 1 -2 -2v-9a2 2 0 0 1 2 -2z", "M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1")
    val Close = icon("Close", 2f, "M18 6L6 18", "M6 6L18 18")
    val ChevLeft = icon("ChevLeft", 2.2f, "M15 18L9 12L15 6")
    val ChevRight = icon("ChevRight", 2.2f, "M9 18L15 12L9 6")
    val Minus = icon("Minus", 2.2f, "M5 12L19 12")
    val Plus = icon("Plus", 2.2f, "M12 5L12 19", "M5 12L19 12")
    val RotateCw = icon("RotateCw", 2.1f, "M23 4L23 10L17 10", "M20.49 15a9 9 0 1 1-2.12-9.36L23 10")
    val FileDoc = icon("FileDoc", 1.9f, "M6 3h8l4 4v14H6z", "M14 3v4h4", "M8 18L11 14.5L13.5 17L15 15.5L16.5 18")
    val Scissors = icon("Scissors", 1.9f, "M3.5 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0", "M3.5 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0", "M8 7.5L20 18M8 16.5L20 6")
    val Upload = icon("Upload", 2f, "M12 16V4M7 9l5-5 5 5M4 15v4h16v-4")
    val Music = icon("Music", 1.9f, "M9 18V5l11-2v13", "M4 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0", "M15 16a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0")
    val Moon = icon("Moon", 2f, "M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z")
    val Alert = icon("Alert", 2.2f, "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M12 8L12 12", "M12 16L12.01 16")
    val List = icon("List", 2f, "M8 6L21 6", "M8 12L21 12", "M8 18L21 18", "M3 6L3.01 6", "M3 12L3.01 12", "M3 18L3.01 18")
    val Trash = icon("Trash", 2f, "M3 6h18", "M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2", "M10 11v6", "M14 11v6")
    val Lock = icon("Lock", 2f, "M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z", "M7 11V7a5 5 0 0 1 10 0v4")
    val Folder = icon("Folder", 2f, "M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z")
    val Layers = icon("Layers", 2f, "M12 2L2 7l10 5 10-5-10-5z", "M2 17l10 5 10-5", "M2 12l10 5 10-5")
}
