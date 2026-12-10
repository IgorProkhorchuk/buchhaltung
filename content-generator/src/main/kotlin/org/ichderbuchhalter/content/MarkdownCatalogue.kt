package org.ichderbuchhalter.content

import org.commonmark.node.*
import java.nio.file.Path
import java.util.Locale
import kotlin.io.path.name

internal class MarkdownCatalogue(private val reader: AuthoringReader) {
    private val lessonReader = LessonReader(reader)

    fun course(path: Path): SiteCourse = located(path) {
        val doc = reader.read(path)
        val track = doc.header.text("курс").lowercase(Locale.ROOT)
        val language = doc.header.text("мова")
        require(track in courseLanguages && language in courseLanguages.getValue(track)) { "Невідомий напрям або мова" }
        require(path.parent.name == track) { "Курс у шапці не відповідає папці $track" }
        require(path.name == "contents.$language.md") { "Мова шапки не відповідає імені файла" }
        SiteCourse(track, language, doc.header.text("назва"), doc.header["опис"] as String? ?: "",
            doc.header["план_рахунків"] as String? ?: if (track == "de") "SKR03" else "UA291",
            path, sections(doc, language, courseLanguages.getValue(track)))
    }

    private fun sections(doc: AuthoringDocument, language: String, languages: List<String>): List<SiteSection> {
        val sections = mutableListOf<SiteSection>()
        var title: String? = null
        var body = Document()
        var lessons = mutableListOf<SiteLesson>()
        fun finish() {
            title?.let { sections += SiteSection(slug(it), it, body, lessons.toList()) }
        }
        doc.body.children().forEach { node ->
            if (node is Heading && node.level == 2) {
                finish()
                title = plain(node)
                body = Document()
                lessons = mutableListOf()
            } else {
                require(title != null) { "Розмістіть текст змісту під заголовком розділу ##" }
                val links = descendants(node).filterIsInstance<Link>().filter { !it.destination.startsWith("#") }
                if (links.isEmpty()) body.appendChild(node)
                else {
                    require(node is BulletList || node is OrderedList) { "Уроки мають бути посиланнями у списку" }
                    node.children().forEach { item ->
                        val lessonLinks = descendants(item).filterIsInstance<Link>().filter { !it.destination.startsWith("#") }
                        if (lessonLinks.isEmpty()) {
                            val list = BulletList()
                            list.appendChild(item)
                            body.appendChild(list)
                        } else {
                            require(lessonLinks.size == 1) { "Один пункт змісту має посилатися на один урок" }
                            lessons += lessonReader.read(reader.resolve(doc.path, lessonLinks.single().destination),
                                language, languages)
                        }
                    }
                }
            }
        }
        finish()
        require(sections.isNotEmpty()) { "Зміст не має розділів ##" }
        require(sections.map { it.id }.distinct().size == sections.size) { "Повторюються назви розділів" }
        val slugs = sections.flatMap { it.lessons }.map { it.slug }
        require(slugs.distinct().size == slugs.size) { "Урок повторюється у змісті" }
        return sections
    }

    private fun descendants(node: Node): List<Node> = node.children().flatMap { listOf(it) + descendants(it) }
    private fun plain(node: Node): String = descendants(node).filterIsInstance<Text>().joinToString("") { it.literal }
}

internal fun slug(text: String): String = text.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), "-").trim('-')
