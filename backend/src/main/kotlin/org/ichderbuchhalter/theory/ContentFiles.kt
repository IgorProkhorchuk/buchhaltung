package org.ichderbuchhalter.theory

import jakarta.enterprise.context.ApplicationScoped
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.nio.file.Files
import java.nio.file.Path

@ApplicationScoped
class ContentFiles(@ConfigProperty(name = "learning.content-root", defaultValue = "content") directory: String) {
    private val root = Path.of(directory).toAbsolutePath().normalize().let {
        if (Files.exists(it)) it.toRealPath() else it
    }

    fun courseFile(track: String): Path? {
        val path = root.resolve("tracks/$track/course.json")
        return if (Files.isRegularFile(path)) checked(path) else null
    }

    fun resolve(document: Path, reference: String): Path {
        val relative = Path.of(reference)
        require(!relative.isAbsolute) { "Content references must be relative: $reference" }
        return checked(document.parent.resolve(relative))
    }

    fun read(path: Path): String = Files.readString(checked(path))

    private fun checked(path: Path): Path {
        val normalized = path.toAbsolutePath().normalize()
        require(normalized.startsWith(root)) { "Content reference leaves its root: $path" }
        val real = normalized.toRealPath()
        require(real.startsWith(root.toRealPath())) { "Content symlink leaves its root: $path" }
        return real
    }
}
