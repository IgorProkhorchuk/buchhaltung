package org.ichderbuchhalter.content

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*

fun main(args: Array<String>) {
    require(args.size == 3) { "Usage: content-generator <source-directory> <output-directory> <include-preview>" }
    val root = Path.of(args[0]).toRealPath()
    val output = Path.of(args[1]).toAbsolutePath().normalize()
    require(!root.startsWith(output) && !output.startsWith(root)) { "Джерела й результат генерації мають бути окремими папками" }
    val archive = ExerciseRevisionArchive(root)
    val pages = LearningSiteGenerator(root).generate(args[2].toBooleanStrict(), archive)
    writeGeneratedSite(output, pages, archive.save())
    println("Generated ${pages.size} learning pages from $root")
}

internal class LearningSiteGenerator(private val root: Path) {
    fun generate(preview: Boolean, archive: ExerciseRevisionArchive): Map<String, String> {
        val reader = AuthoringReader(root)
        val catalogue = MarkdownCatalogue(reader)
        val courses = Files.walk(root).use { paths -> paths.filter {
            it.fileName.toString().matches(Regex("contents\\.(uk|de|en)\\.md"))
        }.sorted().toList().map { catalogue.course(it) } }
        require(courses.isNotEmpty()) { "$root: не знайдено Markdown-змісту" }
        val templates = SitePages(reader, PageTemplates())
        val result = linkedMapOf<String, String>()
        courses.groupBy { it.track }.forEach { (track, translations) ->
            validateTranslations(track, translations)
            val lessons = translations.flatMap { it.sections.flatMap { section -> section.lessons } }.groupBy { it.slug }
            val published = lessons.filterValues { it.all { lesson -> lesson.published } }.keys
            val revisions = lessons.mapValues { revision(it.value, translations.first()) }
            translations.forEach { course ->
                val definitions = PracticeDefinitions(course, reader)
                val glossary = GlossaryCatalogue(course, reader)
                course.sections.flatMap { it.lessons }.forEach {
                    definitions.validate(it)
                    glossary.forLesson(it, preview = it.slug !in published)
                }
                course.sections.flatMap { it.lessons }.filter { it.slug in published }.forEach { lesson ->
                    definitions.exercises(lesson, revisions.getValue(lesson.slug)).forEach { (_, model) ->
                        archive.include(model)
                    }
                }
                listOf(false, true).filter { !it || preview }.forEach { includeDrafts ->
                    val visible = if (includeDrafts) lessons.keys else published
                    result[contentsUrl(track, course.language, includeDrafts)] = templates.contents(course, visible, includeDrafts)
                    course.sections.forEach { section -> section.lessons.filter { it.slug in visible }.forEach { lesson ->
                        result.putAll(templates.lesson(course, section, lesson, definitions, glossary, revisions.getValue(lesson.slug), includeDrafts))
                    } }
                }
            }
            if (track == "de") {
                result[contentsUrl(track, "en")] = templates.languageChoice(track, false)
                if (preview) result[contentsUrl(track, "en", true)] = templates.languageChoice(track, true)
            }
        }
        return result
    }

    private fun validateTranslations(track: String, courses: List<SiteCourse>) {
        require(courses.map { it.plan }.distinct().size == 1) { "$track: у перекладах задано різні плани рахунків" }
        require(courses.map { it.language }.sorted() == courseLanguages.getValue(track).sorted()) {
            "$track: потрібні переклади змісту ${courseLanguages.getValue(track)} без повторів"
        }
        val layout = courses.first().sections.map { it.lessons.map { lesson -> lesson.slug } }
        require(courses.all { it.sections.map { section -> section.lessons.map { lesson -> lesson.slug } } == layout }) {
            "$track: розділи та порядок уроків у перекладах змісту не збігаються"
        }
        courses.flatMap { it.sections.flatMap { section -> section.lessons } }.groupBy { it.slug }.forEach { (slug, lessons) ->
            val definitions = lessons.first().exercises.map(::exerciseReference)
            require(lessons.all { it.exercises.map(::exerciseReference) == definitions }) {
                "$track/$slug: типи, порядок або еталони вправ у перекладах відрізняються"
            }
        }
    }

    private fun exerciseReference(data: Map<String, Any?>): Pair<Any?, Any?> = data["тип"] to when (data["тип"]) {
        "тест" -> ChoiceSpecificationData.reference(data)
        "проведення" -> listOf(data["еталон"], data.getOrDefault("альтернативні_еталони", emptyList<Any?>()),
            data.getOrDefault("дублікати", "reject"), data.getOrDefault("допуск", "0.00"))
        "пов’язані проведення" -> listOf(data["chronology"], data["follow_through"], data["steps"])
        "повний цикл" -> FullCycleSpecificationData.reference(data)
        "розрахунок" -> CalculationSpecificationData.reference(data)
        "аналіз документа" -> DocumentSpecificationData.reference(data)
        "зіставлення" -> listOf(data["еталон"], data["повторювати_праві"] in setOf(true, "так"),
            mapping(data["ліві"]).keys, mapping(data["праві"]).keys)
        else -> data["еталон"]
    }
}

