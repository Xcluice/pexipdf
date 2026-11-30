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

enum class ToastType { INFO, SUCCESS, ERROR }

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
    var toastType by mutableStateOf(ToastType.INFO)
    var overlay by mutableStateOf<Overlay?>(null)
    var tab by mutableIntStateOf(0)
    var result by mutableStateOf<OutFile?>(null)
    var showAbout by mutableStateOf(false)

    var busy by mutableStateOf(false)
    var busyLabel by mutableStateOf("")
    var busyProgress by mutableFloatStateOf(0f)

    // Light (1) is default; Dark (2), System (0)
    var themeMode by mutableIntStateOf(prefs.getInt("theme", 1))
    var compressDefault by mutableStateOf(prefs.getBoolean("compress", true))
    var fitA4Default by mutableStateOf(prefs.getBoolean("fit_a4", true))
    var libraryGrid by mutableStateOf(prefs.getBoolean("lib_grid", false))
    var recents by mutableStateOf(loadRecents())

    fun setTheme(m: Int) {
        themeMode = m
        prefs.edit().putInt("theme", m).apply()
    }

    fun setCompress(v: Boolean) {
        compressDefault = v
        prefs.edit().putBoolean("compress", v).apply()
    }

    fun setFitA4(v: Boolean) {
        fitA4Default = v
        prefs.edit().putBoolean("fit_a4", v).apply()
    }

    fun setLibraryGridMode(grid: Boolean) {
        libraryGrid = grid
        prefs.edit().putBoolean("lib_grid", grid).apply()
    }

    fun showToast(m: String, type: ToastType = ToastType.INFO) {
        toastType = type
        toast = m
    }

    fun addUris(uris: List<Uri>) {
        for (u in uris) pages.add(PageItem(nextId++, u, Engine.displayName(app, u)))
        if (uris.isNotEmpty()) {
            showToast("${uris.size} page${if (uris.size > 1) "s" else ""} added", ToastType.SUCCESS)
        }
    }

    fun reversePages() {
        if (pages.size > 1) {
            val rev = pages.reversed()
            pages.clear()
            pages.addAll(rev)
            showToast("Page order reversed", ToastType.INFO)
        }
    }

    fun clearPages() {
        pages.clear()
        selected = null
        showToast("Cleared all pages", ToastType.INFO)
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

enum class ToolId { COMPRESS_PDF, PDF_IMAGES, EXTRACT, MERGE }
