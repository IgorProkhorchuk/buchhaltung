package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*

/** Immutable, Git-owned exercise snapshots; build outputs alone are never the archive. */
internal class ExerciseRevisionArchive(private val root: Path) {
    private val current = linkedMapOf<String, JsonObject>()
    private val format = Json { prettyPrint = true }

    fun include(model: JsonObject) {
        val snapshot = JsonObject(model - "language")
        val address = address(snapshot)
        current[address] = current[address]?.let { merge(it, snapshot).jsonObject } ?: snapshot
    }

    fun save(): Map<String, String> {
        val files = storedFiles().toMutableMap()
        // Check every collision before writing any new snapshot.
        current.forEach { (address, snapshot) ->
            val previous = files[address]
            require(previous == null || Json.parseToJsonElement(previous) == snapshot) {
                "$address: збережену редакцію не можна змінювати; потрібна нова редакція"
            }
            if (previous == null) files[address] = format.encodeToString(JsonObject.serializer(), snapshot) + "\n"
        }
        files.forEach { (address, content) ->
            val path = root.resolve(address)
            if (!path.exists()) writeSnapshot(path, content)
        }
        return files
    }

    private fun storedFiles(): Map<String, String> {
        val archive = root.resolve("exercise-revisions")
        if (!archive.exists()) return emptyMap()
        return Files.walk(archive).use { paths ->
            paths.filter { it.isRegularFile() && it.extension == "json" }.sorted().toList().associate { path ->
                located(path) {
                    val content = path.readText()
                    val relative = root.relativize(path).joinToString("/")
                    require(address(Json.parseToJsonElement(content).jsonObject) == relative) {
                        "Адреса файла не відповідає редакції вправи"
                    }
                    relative to content
                }
            }
        }
    }

    private fun writeSnapshot(path: Path, content: String) {
        path.parent.createDirectories()
        val temporary = Files.createTempFile(path.parent, ".revision-", ".tmp")
        try {
            temporary.writeText(content)
            temporary.moveTo(path)
        } finally {
            temporary.deleteIfExists()
        }
    }

    private fun address(snapshot: JsonObject): String {
        val exercise = snapshot.getValue("exercise").jsonObject
        val track = snapshot.getValue("track_id").jsonPrimitive.content
        val id = exercise.getValue("id").jsonPrimitive.content
        val revision = exercise.getValue("revision").jsonPrimitive.content
        return "exercise-revisions/$track/$id/$revision.json"
    }

    private fun merge(first: JsonElement, second: JsonElement): JsonElement = when {
        first == second -> first
        first is JsonObject && second is JsonObject -> JsonObject(
            (first.keys + second.keys).associateWith { key ->
                val left = first[key]
                val right = second[key]
                if (left != null && right != null) merge(left, right) else checkNotNull(left ?: right)
            }
        )
        first is JsonArray && second is JsonArray -> mergeItems(first, second)
        else -> error("Переклади редакції містять різні спільні значення: $first / $second")
    }

    private fun mergeItems(first: JsonArray, second: JsonArray): JsonArray {
        val right = second.associateBy { it.jsonObject.getValue("id") }
        require(first.map { it.jsonObject.getValue("id") }.toSet() == right.keys && first.size == second.size) {
            "У перекладах редакції не збігаються ID елементів"
        }
        return JsonArray(first.map { merge(it, right.getValue(it.jsonObject.getValue("id"))) })
    }
}
