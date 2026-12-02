package ru.momnotes.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.zip.ZipInputStream

data class PluginMeta(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val main: String,
    val icon: String,
    val enabled: Boolean,
    val directory: File
)

data class RegistryEntry(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val icon: String,
    val downloadUrl: String
)

/** Пакет «Дополнительных» плагинов: ставит набор совместимых плагинов одной кнопкой. */
data class ExtraPackage(
    val id: String,
    val name: String,
    val icon: String,
    val description: String,
    val pluginIds: List<String>
)

/**
 * Управление плагинами заметок.
 *
 * Каждый плагин — папка вида <filesDir>/plugins/<id>/ c файлами:
 *   manifest.json — паспорт плагина (id, name, version, author, description, main, icon)
 *   plugin.js     — код плагина: activate(app) встраивает интерфейс, deactivate() срабатывает при закрытии
 *
 * Данные плагина хранятся отдельно, в <filesDir>/plugin_data/<id>.json — чтобы обновление
 * или удаление плагина не трогало данные пользователя.
 */
object PluginManager {

    const val DEFAULT_REGISTRY_URL =
        "https://raw.githubusercontent.com/Legoman-1337/notes-plugins-registry/main/index.json"

    private const val PREFS = "mom_notes_plugins"
    private const val KEY_ENABLED_PREFIX = "enabled_"
    private const val KEY_THEME_PREFIX = "theme_"
    private const val KEY_REGISTRY_URL = "registry_url"
    private const val KEY_PREINSTALLED = "preinstalled_v1"

    fun pluginsDir(context: Context): File = File(context.filesDir, "plugins").apply { mkdirs() }

    private fun dataDir(context: Context): File = File(context.filesDir, "plugin_data").apply { mkdirs() }

    fun dataFile(context: Context, pluginId: String): File =
        File(dataDir(context), "${sanitizeId(pluginId)}.json")

    fun registryUrl(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_REGISTRY_URL, DEFAULT_REGISTRY_URL) ?: DEFAULT_REGISTRY_URL

    fun setRegistryUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_REGISTRY_URL, url.trim()).apply()
    }

    fun pluginTheme(context: Context, pluginId: String): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_THEME_PREFIX + pluginId, "").orEmpty()

    fun setPluginTheme(context: Context, pluginId: String, themeId: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_THEME_PREFIX + pluginId, themeId).apply()
    }

    /** Читает manifest.json из папки плагина. */
    fun readManifest(dir: File): PluginMeta? {
        val manifest = File(dir, "manifest.json")
        if (!manifest.isFile) return null
        return try {
            val json = JSONObject(manifest.readText(Charsets.UTF_8))
            val id = json.optString("id").trim().ifBlank { dir.name }
            PluginMeta(
                id = id,
                name = json.optString("name", id).trim().ifBlank { id },
                version = json.optString("version", "1.0.0").ifBlank { "1.0.0" },
                author = json.optString("author"),
                description = json.optString("description"),
                main = json.optString("main", "plugin.js").ifBlank { "plugin.js" },
                icon = json.optString("icon", "🧩").ifBlank { "🧩" },
                enabled = false,
                directory = dir
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Список установленных плагинов с состоянием «включён». */
    fun installed(context: Context): List<PluginMeta> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return pluginsDir(context).listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { dir ->
                readManifest(dir)?.let { meta ->
                    meta.copy(enabled = prefs.getBoolean(KEY_ENABLED_PREFIX + meta.id, false))
                }
            }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
    }

    fun isEnabled(context: Context, pluginId: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED_PREFIX + pluginId, false)

    fun setEnabled(context: Context, pluginId: String, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED_PREFIX + pluginId, enabled).apply()
    }

    fun isInstalled(context: Context, pluginId: String): Boolean {
        val direct = File(pluginsDir(context), sanitizeId(pluginId))
        if (direct.isDirectory && readManifest(direct) != null) return true
        return pluginsDir(context).listFiles()
            ?.any { it.isDirectory && readManifest(it)?.id == pluginId } == true
    }

    /**
     * Установка плагина из архива (.zip) или одиночного .js файла.
     * Поддерживает архивы с вложенной корневой папкой и автосоздание manifest.json из RegistryEntry.
     */
    fun install(
        context: Context,
        pluginId: String,
        bytes: ByteArray,
        fallbackEntry: RegistryEntry? = null
    ): PluginMeta {
        if (bytes.isEmpty()) throw IOException("Пустой файл плагина")

        val staging = File(context.cacheDir, "plugin_install_${UUID.randomUUID()}").apply { mkdirs() }
        try {
            val sourceRoot: File = if (looksLikeZip(bytes)) {
                unzip(bytes, staging)
                val foundManifest = findShallowestFile(staging, "manifest.json")
                if (foundManifest != null) {
                    foundManifest.parentFile ?: staging
                } else {
                    val foundJs = findShallowestFile(staging, "plugin.js")
                        ?: findShallowestJsFile(staging)
                        ?: throw IOException("В архиве нет ни manifest.json, ни .js файла плагина")
                    val jsDir = foundJs.parentFile ?: staging
                    writeGeneratedManifest(
                        dir = jsDir,
                        pluginId = fallbackEntry?.id ?: pluginId,
                        mainFile = foundJs.name,
                        fallbackEntry = fallbackEntry
                    )
                    jsDir
                }
            } else {
                if (looksLikeHtmlPage(bytes)) {
                    throw IOException("По ссылке получена HTML-страница вместо файла плагина")
                }
                File(staging, "plugin.js").writeBytes(bytes)
                writeGeneratedManifest(
                    dir = staging,
                    pluginId = fallbackEntry?.id ?: pluginId,
                    mainFile = "plugin.js",
                    fallbackEntry = fallbackEntry
                )
                staging
            }

            normalizeManifestFile(
                dir = sourceRoot,
                defaultId = fallbackEntry?.id ?: pluginId,
                fallbackEntry = fallbackEntry
            )

            val rawMeta = readManifest(sourceRoot)
                ?: throw IOException("Не удалось прочитать manifest.json")
            val mainFile = File(sourceRoot, rawMeta.main)
            if (!mainFile.isFile) {
                throw IOException("В плагине отсутствует основной файл ${rawMeta.main}")
            }

            val finalId = rawMeta.id.ifBlank { fallbackEntry?.id ?: pluginId }
            val target = File(pluginsDir(context), sanitizeId(finalId))
            if (target.exists()) target.deleteRecursively()
            target.mkdirs()
            copyDirectoryContents(sourceRoot, target)

            val meta = readManifest(target)
                ?: throw IOException("Ошибка сохранения manifest.json")
            setEnabled(context, meta.id, true)
            return meta.copy(enabled = true)
        } finally {
            runCatching { staging.deleteRecursively() }
        }
    }

    fun uninstall(context: Context, pluginId: String) {
        setEnabled(context, pluginId, false)
        File(pluginsDir(context), sanitizeId(pluginId)).deleteRecursively()
        pluginsDir(context).listFiles()?.forEach { dir ->
            if (dir.isDirectory && readManifest(dir)?.id == pluginId) {
                dir.deleteRecursively()
            }
        }
    }

    /**
     * Первичная инициализация каталога плагинов.
     * Приложение стартует без предустановленных плагинов — пользователь сам ставит нужные через «Плагины».
     */
    fun preinstallBundled(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_PREINSTALLED, false)) {
            prefs.edit().putBoolean(KEY_PREINSTALLED, true).apply()
        }
    }

    /** Читает manifest дополнительного вшитого плагина из assets приложения. */
    fun readBundledExtra(context: Context, pluginId: String): PluginMeta? {
        val json = runCatching {
            context.assets.open("plugins_extra/$pluginId/manifest.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return null
        return runCatching {
            val m = JSONObject(json)
            val installed = isInstalled(context, pluginId)
            PluginMeta(
                id = m.optString("id").ifBlank { pluginId },
                name = m.optString("name", pluginId).ifBlank { pluginId },
                version = m.optString("version", "1.0.0"),
                author = m.optString("author", "Legoman"),
                description = m.optString("description"),
                main = m.optString("main", "plugin.js").ifBlank { "plugin.js" },
                icon = m.optString("icon", "🧩").ifBlank { "🧩" },
                enabled = installed && isEnabled(context, pluginId),
                directory = File(pluginsDir(context), sanitizeId(pluginId))
            )
        }.getOrNull()
    }

    /** Ставит дополнительный вшитый плагин (копирование из assets, без интернета). */
    fun installBundledExtra(context: Context, pluginId: String): PluginMeta {
        val assetFolder = "plugins_extra/$pluginId"
        val target = File(pluginsDir(context), sanitizeId(pluginId))
        if (target.exists()) target.deleteRecursively()
        target.mkdirs()

        val assetFiles = runCatching { context.assets.list(assetFolder)?.toList().orEmpty() }
            .getOrDefault(emptyList())
            .ifEmpty { listOf("manifest.json", "plugin.js") }

        copyAssetSubtree(context, assetFolder, assetFiles, target)

        val meta = readManifest(target) ?: run {
            target.deleteRecursively()
            throw IOException("В плагине нет manifest.json")
        }
        setEnabled(context, meta.id, true)
        return meta.copy(enabled = true)
    }

    /** Ставит все недостающие плагины пакета; возвращает, сколько установлено. */
    fun installExtraPackage(context: Context, pkg: ExtraPackage): Int {
        var count = 0
        pkg.pluginIds.forEach { id ->
            if (!isInstalled(context, id)) {
                installBundledExtra(context, id)
                count++
            }
        }
        return count
    }

    /** Загружает index.json из реестра (GitHub) с поддержкой редиректов. */
    fun fetchRegistry(url: String): List<RegistryEntry> {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) throw IOException("Адрес каталога пуст")
        val body = String(openFollowingRedirects(cleanUrl, connectTimeoutMs = 8000, readTimeoutMs = 8000, acceptJson = true), Charsets.UTF_8)
        val trimmed = body.trim()
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("plugins")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("entries")
                    ?: JSONArray()
            }
            else -> throw IOException("Неверный формат каталога")
        }
        val baseUrl = runCatching { URL(cleanUrl) }.getOrNull()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").trim()
            if (id.isEmpty()) return@mapNotNull null
            val rawUrl = item.optString("download_url").ifBlank {
                item.optString("downloadUrl").ifBlank {
                    item.optString("url").ifBlank { item.optString("zip_url") }
                }
            }.trim()
            val resolvedUrl = if (rawUrl.isNotBlank() && baseUrl != null && !rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) {
                runCatching { URL(baseUrl, rawUrl).toString() }.getOrDefault(rawUrl)
            } else {
                rawUrl
            }
            RegistryEntry(
                id = id,
                name = item.optString("name", id).ifBlank { id },
                version = item.optString("version", ""),
                author = item.optString("author", ""),
                description = item.optString("description", ""),
                icon = item.optString("icon", "🧩").ifBlank { "🧩" },
                downloadUrl = resolvedUrl
            )
        }
    }

    /** Скачивает файл плагина по URL с поддержкой редиректов (включая кросс-доменные GitHub). */
    fun download(url: String): ByteArray {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) throw IOException("У плагина не указана ссылка для скачивания")
        return openFollowingRedirects(cleanUrl, connectTimeoutMs = 10000, readTimeoutMs = 15000, acceptJson = false)
    }

    private fun openFollowingRedirects(
        startUrl: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        acceptJson: Boolean
    ): ByteArray {
        var currentUrl = startUrl
        repeat(6) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "MomNotes-Android")
                if (acceptJson) setRequestProperty("Accept", "application/json")
            }
            try {
                val code = connection.responseCode
                if (code in setOf(
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308
                    )
                ) {
                    val location = connection.getHeaderField("Location")?.trim()
                        ?: throw IOException("Пустой редирект: HTTP $code")
                    currentUrl = URL(URL(currentUrl), location).toString()
                    return@repeat
                }
                if (code !in 200..299) {
                    throw IOException("Не удалось загрузить: HTTP $code")
                }
                return connection.inputStream.use { it.readBytes() }
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("Слишком много перенаправлений при загрузке")
    }

    private fun copyAssetSubtree(
        context: Context,
        assetFolder: String,
        children: List<String>,
        targetDir: File
    ) {
        children.forEach { child ->
            val childAssetPath = "$assetFolder/$child"
            val subChildren = runCatching { context.assets.list(childAssetPath)?.toList().orEmpty() }
                .getOrDefault(emptyList())
            val outFile = File(targetDir, child)
            if (subChildren.isNotEmpty()) {
                outFile.mkdirs()
                copyAssetSubtree(context, childAssetPath, subChildren, outFile)
            } else {
                outFile.parentFile?.mkdirs()
                context.assets.open(childAssetPath).use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }

    private fun looksLikeZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()

    private fun looksLikeHtmlPage(bytes: ByteArray): Boolean {
        val sample = String(bytes, 0, minOf(bytes.size, 256), Charsets.UTF_8).trimStart().lowercase()
        return sample.startsWith("<!doctype html") || sample.startsWith("<html")
    }

    private fun findShallowestFile(root: File, fileName: String): File? {
        val queue = ArrayDeque<File>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val dir = queue.removeFirst()
            val candidate = File(dir, fileName)
            if (candidate.isFile) return candidate
            dir.listFiles()
                ?.filter { it.isDirectory && it.name != "__MACOSX" }
                ?.sortedBy { it.name }
                ?.forEach { queue.addLast(it) }
        }
        return null
    }

    private fun findShallowestJsFile(root: File): File? {
        val queue = ArrayDeque<File>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val dir = queue.removeFirst()
            val js = dir.listFiles()
                ?.filter { it.isFile && it.extension.equals("js", ignoreCase = true) }
                ?.minByOrNull { it.name }
            if (js != null) return js
            dir.listFiles()
                ?.filter { it.isDirectory && it.name != "__MACOSX" }
                ?.sortedBy { it.name }
                ?.forEach { queue.addLast(it) }
        }
        return null
    }

    private fun writeGeneratedManifest(
        dir: File,
        pluginId: String,
        mainFile: String,
        fallbackEntry: RegistryEntry?
    ) {
        val cleanId = (fallbackEntry?.id?.takeIf { it.isNotBlank() } ?: pluginId).trim().ifBlank { "plugin" }
        val json = JSONObject()
            .put("id", cleanId)
            .put("name", fallbackEntry?.name?.ifBlank { cleanId } ?: cleanId)
            .put("version", fallbackEntry?.version?.ifBlank { "1.0.0" } ?: "1.0.0")
            .put("author", fallbackEntry?.author.orEmpty())
            .put("description", fallbackEntry?.description.orEmpty())
            .put("main", mainFile.ifBlank { "plugin.js" })
            .put("icon", fallbackEntry?.icon?.ifBlank { "🧩" } ?: "🧩")
        File(dir, "manifest.json").writeText(json.toString(2), Charsets.UTF_8)
    }

    private fun normalizeManifestFile(
        dir: File,
        defaultId: String,
        fallbackEntry: RegistryEntry?
    ) {
        val manifestFile = File(dir, "manifest.json")
        if (!manifestFile.isFile) return
        runCatching {
            val json = JSONObject(manifestFile.readText(Charsets.UTF_8))
            val id = json.optString("id").trim().ifBlank { defaultId }
            val name = json.optString("name").trim().ifBlank { fallbackEntry?.name?.ifBlank { id } ?: id }
            val version = json.optString("version").trim().ifBlank { fallbackEntry?.version?.ifBlank { "1.0.0" } ?: "1.0.0" }
            val icon = json.optString("icon").trim().ifBlank { fallbackEntry?.icon?.ifBlank { "🧩" } ?: "🧩" }
            var main = json.optString("main").trim().ifBlank { "plugin.js" }
            if (!File(dir, main).isFile && File(dir, "plugin.js").isFile) {
                main = "plugin.js"
            }
            json.put("id", id)
            json.put("name", name)
            json.put("version", version)
            json.put("icon", icon)
            json.put("main", main)
            if (json.optString("description").isBlank() && !fallbackEntry?.description.isNullOrBlank()) {
                json.put("description", fallbackEntry!!.description)
            }
            if (json.optString("author").isBlank() && !fallbackEntry?.author.isNullOrBlank()) {
                json.put("author", fallbackEntry!!.author)
            }
            manifestFile.writeText(json.toString(2), Charsets.UTF_8)
        }
    }

    private fun copyDirectoryContents(source: File, target: File) {
        val canonicalSource = source.canonicalPath
        source.listFiles()?.forEach { child ->
            if (child.name == "__MACOSX") return@forEach
            if (!child.canonicalPath.startsWith(canonicalSource + File.separator)) return@forEach
            val dest = File(target, child.name)
            if (child.isDirectory) {
                dest.mkdirs()
                copyDirectoryContents(child, dest)
            } else {
                dest.parentFile?.mkdirs()
                child.inputStream().use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }

    private fun unzip(bytes: ByteArray, target: File) {
        val canonicalTarget = target.canonicalPath
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            var extracted = false
            while (entry != null) {
                val out = File(target, entry.name)
                if (!out.canonicalPath.startsWith(canonicalTarget + File.separator) && out.canonicalPath != canonicalTarget) {
                    throw IOException("Опасный путь в архиве: ${entry.name}")
                }
                if (entry.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    out.outputStream().use { output -> zip.copyTo(output) }
                    extracted = true
                }
                entry = zip.nextEntry
            }
            if (!extracted) throw IOException("Архив пуст")
        }
    }

    private fun sanitizeId(id: String): String =
        id.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "plugin" }
}