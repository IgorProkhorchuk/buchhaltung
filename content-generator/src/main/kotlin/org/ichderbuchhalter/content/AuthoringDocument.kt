package org.ichderbuchhalter.content

import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.Node
import org.commonmark.node.Link
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.html.AttributeProvider
import org.snakeyaml.engine.v2.api.Load
import org.snakeyaml.engine.v2.api.LoadSettings
import java.nio.file.Path
import kotlin.io.path.readText

internal class AuthoringDocument(val path: Path, val header: Map<String, Any?>, val body: Node)

internal class AuthoringReader(private val root: Path) {
    private val extensions = listOf(TablesExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val html = HtmlRenderer.builder().extensions(extensions).escapeHtml(true).sanitizeUrls(true)
        .attributeProviderFactory {
            AttributeProvider { node, _, attributes ->
                if (node is Link && node.destination.startsWith("glossary:")) {
                    val id = node.destination.removePrefix("glossary:")
                    attributes["href"] = "#glossary-$id"
                    attributes["data-glossary-term"] = id
                }
            }
        }.build()

    fun read(path: Path): AuthoringDocument = located(path) {
        val lines = path.readText().lines()
        require(lines.firstOrNull() == "---") { "Потрібна шапка між рядками ---" }
        val end = (1 until lines.size).firstOrNull { lines[it] == "---" }
        require(end != null) { "Не закрито шапку уроку" }
        AuthoringDocument(path, yaml(lines.subList(1, end).joinToString("\n"), path),
            parse(lines.drop(end + 1).joinToString("\n")))
    }

    fun yaml(source: String, path: Path): Map<String, Any?> = located(path) {
        val settings = LoadSettings.builder().setLabel(path.toString()).setAllowDuplicateKeys(false).build()
        mapping(Load(settings).loadFromString(source))
    }

    fun resolve(document: Path, link: String): Path {
        require(!Path.of(link).isAbsolute) { "$document: абсолютне посилання $link" }
        val resolved = document.parent.resolve(link).normalize().toRealPath()
        require(resolved.startsWith(root.toRealPath())) { "$document: посилання виходить за межі контенту: $link" }
        return resolved
    }

    fun render(node: Node): String = html.render(node)
    fun parse(source: String): Node = parser.parse(source)
    fun render(source: String): String = render(parse(source))
}

internal fun <T> located(path: Path, action: () -> T): T = try {
    action()
} catch (error: Exception) {
    throw IllegalArgumentException("$path: ${error.message}", error)
}

internal fun mapping(value: Any?): Map<String, Any?> {
    require(value is Map<*, *> && value.keys.all { it is String }) { "Очікується словник полів" }
    return value.entries.associate { it.key as String to it.value }
}

internal fun Map<String, Any?>.text(key: String): String {
    val value = get(key)
    require(value is String && value.isNotBlank()) { "Потрібне непорожнє текстове поле «$key»" }
    return value
}

internal fun Map<String, Any?>.items(key: String): List<Any?> {
    val value = get(key)
    require(value is List<*>) { "Потрібен список «$key»" }
    return value
}

internal fun Node.children(): List<Node> = generateSequence(firstChild) { it.next }.toList()
