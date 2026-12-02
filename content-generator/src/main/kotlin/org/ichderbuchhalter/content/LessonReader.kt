package org.ichderbuchhalter.content

import org.commonmark.node.FencedCodeBlock
import java.nio.file.Path
import kotlin.io.path.name

/** Reads one lesson from its theory and practice companions in the same folder. */
internal class LessonReader(private val reader: AuthoringReader) {
    fun read(path: Path, language: String): SiteLesson = located(path) {
        require(path.name == "theory.$language.md") { "Посилання уроку має вести на theory.$language.md" }
        val slug = path.parent.name
        require(slug.matches(Regex("[a-z0-9]+(?:-[a-z0-9]+)*"))) {
            "Ім’я папки уроку має містити латинські літери, цифри й дефіси"
        }
        val theory = reader.read(path)
        val practice = reader.read(reader.resolve(path, "practice.$language.md"))
        val theoryPublished = published(theory, language)
        val practicePublished = published(practice, language)
        val minutes = theory.header["час"]?.toString()?.toInt()
        require(minutes == null || minutes > 0) { "Час уроку має бути додатним" }
        SiteLesson(slug, language, theory.header.text("назва"), theoryPublished && practicePublished,
            minutes, theory.path, practice.path, theory.body, exercises(practice))
    }

    private fun published(document: AuthoringDocument, language: String): Boolean = located(document.path) {
        require(document.header.text("мова") == language) { "Не збігається мова уроку" }
        val status = document.header["статус"] as String? ?: "чернетка"
        require(status in setOf("чернетка", "на перевірці", "перевірено", "застаріло")) {
            "Невідомий статус «$status»"
        }
        status == "перевірено"
    }

    private fun exercises(document: AuthoringDocument): List<Map<String, Any?>> =
        document.body.children().filterIsInstance<FencedCodeBlock>()
            .filter { it.info == "practice" }.map { reader.yaml(it.literal, document.path) }
}
