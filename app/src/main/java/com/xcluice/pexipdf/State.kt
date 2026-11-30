package com.xcluice.pexipdf

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class PageItem(val id: Long, val uri: Uri, val name: String, val rotation: Int = 0)

sealed interface Overlay {
    data object Camera : Overlay
    data object Note : Overlay
    data class Reader(val uri: Uri, val name: String) : Overlay
    data class Tool(val id: ToolId) : Overlay
}

class AppState(val app: Context) {
    private val prefs = app.getSharedPreferences("px", Context.MODE_PRIVATE)

    val pages = mutableStateListOf<PageItem>()
    private var nextId = 1L
    var selected by mutableStateOf<Long?>(null)

    var toast by mutableStateOf<String?>(null)
    var overlay by mutableStateOf<Overlay?>(null)
    var tab by mutableIntStateOf(0)
    var result by mutableStateOf<OutFile?>(null)

    var busy by mutableStateOf(false)
    var busyLabel by mutableStateOf("")
    var busyProgress by mutableFloatStateOf(0f)

    var themeMode by mutableIntStateOf(prefs.getInt("theme", 0))
    var compressDefault by mutableStateOf(prefs.getBoolean("compress", true))
    var recents by mutableStateOf(loadRecents())

    fun setTheme(m: Int) { themeMode = m; prefs.edit().putInt("theme", m).apply() }
    fun setCompress(v: Boolean) { compressDefault = v; prefs.edit().putBoolean("compress", v).apply() }

    fun showToast(m: String) { toast = m }

    fun addUris(uris: List<Uri>) {
        for (u in uris) pages.add(PageItem(nextId++, u, Engine.displayName(app, u)))
        if (uris.isNotEmpty()) showToast("${uris.size} page${if (uris.size > 1) "s" else ""} added")
    }

    fun update(id: Long, f: (PageItem) -> PageItem) {
        val i = pages.indexOfFirst { it.id == id }
        if (i >= 0) pages[i] = f(pages[i])
    }

    fun move(id: Long, delta: Int) {
        val i = pages.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j < 0 || j >= pages.size) return
        val p = pages.removeAt(i)
        pages.add(j, p)
    }

    fun remove(id: Long) {
        pages.removeAll { it.id == id }
        if (selected == id) selected = null
    }

    fun openReader(uri: Uri, name: String) {
        addRecent(uri, name)
        overlay = Overlay.Reader(uri, name)
    }

    private fun loadRecents(): List<Pair<String, String>> {
        val raw = prefs.getString("recents", "") ?: ""
        return raw.split('\n').mapNotNull {
            val k = it.indexOf('\t')
            if (k <= 0) null else it.substring(0, k) to it.substring(k + 1)
        }
    }

    private fun addRecent(uri: Uri, name: String) {
        val list = (listOf(uri.toString() to name) + recents.filter { it.first != uri.toString() }).take(12)
        recents = list
        prefs.edit().putString("recents", list.joinToString("\n") { it.first + "\t" + it.second.replace('\n', ' ') }).apply()
    }

    fun removeRecent(uriStr: String) {
        recents = recents.filter { it.first != uriStr }
        prefs.edit().putString("recents", recents.joinToString("\n") { it.first + "\t" + it.second }).apply()
    }
}

enum class ToolId { COMPRESS_PDF, PDF_IMAGES, PDF_TEXT, EXTRACT, MERGE, IMG_CONVERT, IMG_TEXT, VIDEO, AUDIO }
