package org.ichderbuchhalter.content

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import kotlin.io.path.*

internal fun writeGeneratedSite(output: Path, pages: Map<String, String>, revisions: Map<String, String>) {
    output.parent.createDirectories()
    val staging = Files.createTempDirectory(output.parent, "learning-site-")
    val previous = output.resolveSibling("${output.name}.previous")
    try {
        pages.forEach { (url, html) ->
            val path = staging.resolve(url.trimStart('/') + "index.html")
            path.parent.createDirectories()
            path.writeText(html)
        }
        revisions.forEach { (relative, json) ->
            val path = staging.resolve(relative)
            path.parent.createDirectories()
            path.writeText(json)
        }
        check(!previous.exists()) { "Попередня заміна $output не завершена: $previous" }
        if (output.exists()) Files.move(output, previous, ATOMIC_MOVE)
        try {
            Files.move(staging, output, ATOMIC_MOVE)
        } catch (error: Exception) {
            if (previous.exists()) Files.move(previous, output, ATOMIC_MOVE)
            throw error
        }
        previous.toFile().deleteRecursively()
    } finally {
        staging.toFile().deleteRecursively()
    }
}
