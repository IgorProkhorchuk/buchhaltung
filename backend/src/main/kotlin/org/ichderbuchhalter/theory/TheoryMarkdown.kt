package org.ichderbuchhalter.theory

import jakarta.enterprise.context.ApplicationScoped
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.Heading
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer

@ApplicationScoped
class TheoryMarkdown {
    private val extensions = listOf(TablesExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions)
        .escapeHtml(true).sanitizeUrls(true).build()

    fun render(source: String): String {
        val document = parser.parse(source)
        // The page title comes from lesson metadata, not a second H1 in Markdown.
        val first = document.firstChild
        if (first is Heading && first.level == 1) first.unlink()
        return renderer.render(document)
    }
}
