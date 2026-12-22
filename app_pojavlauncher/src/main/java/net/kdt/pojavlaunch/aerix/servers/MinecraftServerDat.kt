package net.kdt.pojavlaunch.aerix.servers

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.LinkedHashMap
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Reads and writes Minecraft's compressed NBT servers.dat file.
 *
 * Unknown root/server tags are retained when the launcher edits the server list, so fields added
 * by Minecraft or another launcher are not discarded.
 */
internal object MinecraftServerDat {
    private const val MAX_FILE_BYTES = 8 * 1024 * 1024
    private const val MAX_COLLECTION_SIZE = 100_000
    private const val MAX_DEPTH = 32

    private data class Tag(val type: Int, val value: Any)
    private data class NbtList(val elementType: Int, val values: List<Any>)

    data class Entry(val name: String, val address: String)

    fun read(gameDirectory: File): List<Entry> {
        val file = File(gameDirectory, "servers.dat")
        if (!file.exists()) return emptyList()
        require(file.isFile && file.length() <= MAX_FILE_BYTES) { "Minecraft servers.dat is too large or invalid" }

        DataInputStream(BufferedInputStream(GZIPInputStream(FileInputStream(file)))).use { input ->
            val rootType = input.readUnsignedByte()
            require(rootType == 10) { "Minecraft servers.dat has an invalid root tag" }
            input.readUTF() // root name
            @Suppress("UNCHECKED_CAST")
            val root = readPayload(input, 10, 0) as LinkedHashMap<String, Tag>
            val servers = root["servers"] ?: return emptyList()
            require(servers.type == 9) { "Minecraft server list has an invalid NBT type" }
            val list = servers.value as? NbtList ?: return emptyList()
            require(list.elementType == 10) { "Minecraft server list is not a compound list" }

            return list.values.mapNotNull { value ->
                @Suppress("UNCHECKED_CAST")
                val tags = value as? LinkedHashMap<String, Tag> ?: return@mapNotNull null
                val name = (tags["name"]?.value as? String)?.take(80).orEmpty()
                val address = (tags["ip"]?.value as? String)?.take(300).orEmpty()
                val parsed = ServerAddress.parse(address) ?: return@mapNotNull null
                Entry(name.ifBlank { parsed.host }, parsed.canonical())
            }.take(100)
        }
    }

    fun write(gameDirectory: File, entries: List<Entry>) {
        require(entries.size <= 100) { "You can save up to 100 servers." }
        require(entries.all { it.name.isNotBlank() && it.name.length <= 80 && ServerAddress.parse(it.address) != null }) {
            "A server name or address is invalid."
        }
        check(gameDirectory.mkdirs() || gameDirectory.isDirectory) { "Could not open the selected Minecraft instance folder." }

        val file = File(gameDirectory, "servers.dat")
        val temp = File(gameDirectory, "servers.dat.tmp")
        val root = readRootOrEmpty(file)
        val existing = (root["servers"]?.takeIf { it.type == 9 }?.value as? NbtList)
            ?.values.orEmpty().mapNotNull { value ->
                @Suppress("UNCHECKED_CAST")
                value as? LinkedHashMap<String, Tag>
            }

        val unusedExisting = existing.toMutableList()
        val updated = entries.map { entry ->
            val canonicalAddress = ServerAddress.parse(entry.address)!!.canonical()
            val exactIndex = unusedExisting.indexOfFirst { tags ->
                tags.stringValue("ip")?.equals(canonicalAddress, ignoreCase = true) == true &&
                    tags.stringValue("name") == entry.name
            }
            val addressIndex = if (exactIndex >= 0) exactIndex else unusedExisting.indexOfFirst { tags ->
                tags.stringValue("ip")?.equals(canonicalAddress, ignoreCase = true) == true
            }
            val tags = if (addressIndex >= 0) {
                unusedExisting.removeAt(addressIndex).toMutableMap()
            } else {
                linkedMapOf("acceptTextures" to Tag(1, 0.toByte()))
            }
            tags["name"] = Tag(8, entry.name.take(80))
            tags["ip"] = Tag(8, canonicalAddress)
            tags
        }

        root["servers"] = Tag(9, NbtList(10, updated))
        try {
            DataOutputStream(BufferedOutputStream(GZIPOutputStream(FileOutputStream(temp)))).use { output ->
                output.writeByte(10)
                output.writeUTF("")
                writePayload(output, 10, root)
                output.flush()
            }
            if (file.exists() && !file.delete()) error("Could not replace Minecraft servers.dat")
            check(temp.renameTo(file)) { "Could not save Minecraft servers.dat" }
        } finally {
            temp.delete()
        }
    }

    private fun readRootOrEmpty(file: File): LinkedHashMap<String, Tag> {
        if (!file.exists()) return LinkedHashMap()
        require(file.isFile && file.length() <= MAX_FILE_BYTES) { "Minecraft servers.dat is too large or invalid" }
        return DataInputStream(BufferedInputStream(GZIPInputStream(FileInputStream(file)))).use { input ->
            require(input.readUnsignedByte() == 10) { "Minecraft servers.dat has an invalid root tag" }
            input.readUTF()
            @Suppress("UNCHECKED_CAST")
            readPayload(input, 10, 0) as LinkedHashMap<String, Tag>
        }
    }

    private fun Map<String, Tag>.stringValue(key: String): String? =
        this[key]?.takeIf { it.type == 8 }?.value as? String

    private fun readPayload(input: DataInputStream, type: Int, depth: Int): Any {
        require(depth <= MAX_DEPTH) { "Minecraft NBT data is nested too deeply" }
        return when (type) {
            1 -> input.readByte()
            2 -> input.readShort()
            3 -> input.readInt()
            4 -> input.readLong()
            5 -> input.readFloat()
            6 -> input.readDouble()
            7 -> ByteArray(readLength(input)).also { input.readFully(it) }
            8 -> input.readUTF()
            9 -> {
                val elementType = input.readUnsignedByte()
                val count = readLength(input)
                require(elementType in 0..12 && (count == 0 || elementType != 0)) { "Invalid Minecraft NBT list" }
                NbtList(elementType, List(count) { readPayload(input, elementType, depth + 1) })
            }
            10 -> {
                val tags = LinkedHashMap<String, Tag>()
                while (true) {
                    val childType = input.readUnsignedByte()
                    if (childType == 0) break
                    require(childType in 1..12) { "Invalid Minecraft NBT tag" }
                    val name = input.readUTF()
                    tags[name] = Tag(childType, readPayload(input, childType, depth + 1))
                    require(tags.size <= MAX_COLLECTION_SIZE) { "Minecraft NBT compound is too large" }
                }
                tags
            }
            11 -> {
                val count = readLength(input)
                IntArray(count) { input.readInt() }
            }
            12 -> {
                val count = readLength(input)
                LongArray(count) { input.readLong() }
            }
            else -> error("Unsupported Minecraft NBT tag: $type")
        }
    }

    private fun writePayload(output: DataOutputStream, type: Int, value: Any) {
        when (type) {
            1 -> output.writeByte((value as Byte).toInt())
            2 -> output.writeShort((value as Short).toInt())
            3 -> output.writeInt(value as Int)
            4 -> output.writeLong(value as Long)
            5 -> output.writeFloat(value as Float)
            6 -> output.writeDouble(value as Double)
            7 -> {
                val bytes = value as ByteArray
                output.writeInt(bytes.size)
                output.write(bytes)
            }
            8 -> output.writeUTF(value as String)
            9 -> {
                val list = value as NbtList
                output.writeByte(list.elementType)
                output.writeInt(list.values.size)
                list.values.forEach { writePayload(output, list.elementType, it) }
            }
            10 -> {
                @Suppress("UNCHECKED_CAST")
                val tags = value as LinkedHashMap<String, Tag>
                tags.forEach { (name, tag) ->
                    output.writeByte(tag.type)
                    output.writeUTF(name)
                    writePayload(output, tag.type, tag.value)
                }
                output.writeByte(0)
            }
            11 -> {
                val values = value as IntArray
                output.writeInt(values.size)
                values.forEach(output::writeInt)
            }
            12 -> {
                val values = value as LongArray
                output.writeInt(values.size)
                values.forEach(output::writeLong)
            }
            else -> error("Unsupported Minecraft NBT tag: $type")
        }
    }

    private fun readLength(input: DataInputStream): Int {
        val length = input.readInt()
        require(length in 0..MAX_COLLECTION_SIZE) { "Minecraft NBT collection is too large" }
        return length
    }
}
