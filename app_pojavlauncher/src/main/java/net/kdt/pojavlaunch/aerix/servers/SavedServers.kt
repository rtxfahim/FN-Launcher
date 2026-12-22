package net.kdt.pojavlaunch.aerix.servers

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class SavedServer(val id: String, val name: String, val address: String, val banner: Boolean = false)

object SavedServers {
    private const val PREFS = "aerix_saved_servers"
    private const val MAX_SERVERS = 100
    private const val DEFAULT_SERVER_NAME = "try [RXT NETWORK]"
    private const val DEFAULT_SERVER_ADDRESS = "play.rxtsmp.top"

    /**
     * Add the RXT default server once for this instance. The initialization marker persists when
     * the player removes the entry, so launching this profile never silently restores it.
     */
    fun ensureDefaultForInstance(context: Context, instanceId: String, gameDirectory: File) {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val initializedKey = defaultInitializedKey(instanceId)
        if (preferences.getBoolean(initializedKey, false)) return

        val minecraftEntries = MinecraftServerDat.read(gameDirectory)
        if (minecraftEntries.none { it.address.equals(DEFAULT_SERVER_ADDRESS, ignoreCase = true) }) {
            MinecraftServerDat.write(
                gameDirectory,
                minecraftEntries + MinecraftServerDat.Entry(DEFAULT_SERVER_NAME, DEFAULT_SERVER_ADDRESS)
            )
        }
        preferences.edit().putBoolean(initializedKey, true).apply()
    }

    /** Load Minecraft's actual server list and attach per-instance banner metadata. */
    fun loadForInstance(context: Context, instanceId: String, gameDirectory: File): List<SavedServer> {
        ensureDefaultForInstance(context, instanceId, gameDirectory)
        val minecraftEntries = MinecraftServerDat.read(gameDirectory)
        val metadata = loadMetadata(context, instanceId).toMutableList()
        return minecraftEntries.map { server ->
            val exact = metadata.indexOfFirst {
                it.address.equals(server.address, ignoreCase = true) && it.name == server.name
            }
            val byAddress = if (exact >= 0) exact else metadata.indexOfFirst {
                it.address.equals(server.address, ignoreCase = true)
            }
            val saved = if (byAddress >= 0) metadata.removeAt(byAddress) else null
            val stableId = UUID.nameUUIDFromBytes(
                (instanceId + "|" + server.name + "|" + server.address).toByteArray(Charsets.UTF_8)
            ).toString()
            SavedServer(
                id = saved?.id ?: stableId,
                name = server.name,
                address = server.address,
                banner = saved?.banner ?: false
            )
        }
    }

    /** Save to the selected instance's servers.dat, which Minecraft reads on launch. */
    fun saveForInstance(
        context: Context,
        instanceId: String,
        gameDirectory: File,
        entries: List<SavedServer>
    ) {
        require(entries.size <= MAX_SERVERS) { "You can save up to 100 servers." }
        MinecraftServerDat.write(
            gameDirectory,
            entries.map { MinecraftServerDat.Entry(it.name, it.address) }
        )
        val array = JSONArray()
        entries.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("address", item.address)
                    .put("banner", item.banner)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(metadataKey(instanceId), array.toString())
            .putBoolean(defaultInitializedKey(instanceId), true)
            .apply()
    }

    private fun loadMetadata(context: Context, instanceId: String): List<SavedServer> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(metadataKey(instanceId), "[]")
        val json = JSONArray(raw)
        (0 until minOf(json.length(), MAX_SERVERS)).mapNotNull { i ->
            val o = json.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            val name = o.optString("name")
            val address = o.optString("address")
            if (!id.matches(Regex("[0-9a-f-]{36}")) || name.isBlank() ||
                ServerAddress.parse(address) == null
            ) {
                null
            } else {
                SavedServer(id, name.take(80), address, o.optBoolean("banner"))
            }
        }.distinctBy { it.id }
    }.getOrDefault(emptyList())

    private fun metadataKey(instanceId: String): String =
        "instance_" + instanceId.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun defaultInitializedKey(instanceId: String): String =
        "default_server_initialized_" + instanceId.replace(Regex("[^A-Za-z0-9_-]"), "_")

    fun newId(): String = UUID.randomUUID().toString()

    fun bannerFile(context: Context, id: String): File {
        require(id.matches(Regex("[0-9a-f-]{36}")))
        return File(File(context.filesDir, "server_banners"), id + ".jpg")
    }

    fun clearBanner(context: Context, id: String) {
        bannerFile(context, id).delete()
    }

    fun importBanner(context: Context, id: String, uri: Uri) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0
            while (true) {
                val count = stream.read(chunk)
                if (count < 0) break
                total += count
                require(total <= 8 * 1024 * 1024) { "Image is larger than 8 MB" }
                out.write(chunk, 0, count)
            }
            out.toByteArray()
        } ?: error("Could not open image")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth in 1..8192 && bounds.outHeight in 1..8192) {
            "Unsupported image dimensions"
        }
        var sample = 1
        while ((bounds.outWidth / sample).toLong() * (bounds.outHeight / sample) > 1_500_000L) {
            sample *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: error("Could not decode image")
        val file = bannerFile(context, id)
        val temp = File(file.parentFile, file.name + ".tmp")
        try {
            check(file.parentFile?.mkdirs() == true || file.parentFile?.isDirectory == true) {
                "Cannot save banner"
            }
            temp.outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 86, it)) {
                    "Could not save banner"
                }
            }
            check(temp.renameTo(file)) { "Could not save banner" }
        } finally {
            bitmap.recycle()
            temp.delete()
        }
    }
}
