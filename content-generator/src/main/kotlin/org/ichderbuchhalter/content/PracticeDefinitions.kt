package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal
import java.security.MessageDigest
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.readText

internal class PracticeDefinitions(private val course: SiteCourse, private val reader: AuthoringReader) {
    private val accounts = AccountCatalogue(course)
    private val specifications = PostingSpecificationData(accounts)

    fun validate(lesson: SiteLesson) = located(lesson.practicePath) {
        lesson.exercises.forEachIndexed { index, data ->
            try {
                ExerciseHelpData.from(data, course.language)
                when (data.text("тип")) {
                    "проведення" -> {
                        data.text("умова")
                        val reference = mapping(data["еталон"])
                        val debit = rows(reference, "дебет")
                        val credit = rows(reference, "кредит")
                        require(debit.compareTo(credit) == 0) { "Суми еталона не збігаються: дебет $debit, кредит $credit" }
                    }
                    "тест" -> {
                        data.text("питання")
                        ChoiceSpecificationData.from(data, course.language)
                    }
                    "класифікація" -> {
                        data.text("умова")
                        ClassificationSpecificationData.from(data, accounts.data, course.language)
                    }
                    "зміна балансу" -> {
                        data.text("умова")
                        BalanceChangeSpecificationData.from(data)
                    }
                    "зіставлення" -> {
                        data.text("умова")
                        MatchingSpecificationData.from(data, course.language)
                    }
                    else -> error("Невідомий тип вправи «${data["тип"]}»")
                }
            } catch (error: Exception) {
                throw IllegalArgumentException("Вправа ${index + 1}: ${error.message}", error)
            }
        }
    }

    private fun rows(reference: Map<String, Any?>, side: String): BigDecimal {
        val codes = mutableSetOf<String>()
        val rows = reference.items(side)
        require(rows.isNotEmpty()) { "Еталон «$side» не має рядків" }
        return rows.fold(BigDecimal.ZERO) { total, value ->
            val row = mapping(value)
            val code = row.text("рахунок")
            require(code.matches(Regex("[0-9]+"))) { "Номер рахунку має бути цифровим рядком у лапках" }
            require(codes.add(code)) { "Рахунок $code повторюється на стороні $side" }
            accounts.requireCode(code)
            val amount = row.text("сума")
            require(amount.matches(Regex("[0-9]+\\.[0-9]{2}"))) { "Сума має бути рядком на кшталт \"600.00\"" }
            val decimal = BigDecimal(amount)
            require(decimal > BigDecimal.ZERO) { "Сума проведення має бути додатною" }
            total + decimal
        }
    }

    fun exercises(lesson: SiteLesson, revision: String): List<Pair<Map<String, Any?>, JsonObject>> =
        lesson.exercises.mapIndexedNotNull { index, data ->
            val type = data.text("тип")
            val specification = when (type) {
                "проведення" -> specifications.from(data)
                "тест" -> ChoiceSpecificationData.from(data, course.language)
                "класифікація" -> ClassificationSpecificationData.from(data, accounts.data, course.language)
                "зміна балансу" -> BalanceChangeSpecificationData.from(data)
                "зіставлення" -> MatchingSpecificationData.from(data, course.language)
                else -> return@mapIndexedNotNull null
            }
            val posting = type == "проведення"
            val prompt = data.text(if (type == "тест") "питання" else "умова")
            val exercise = buildJsonObject {
                put("id", "${lesson.slug}-ex${index + 1}")
                put("version", 1)
                put("revision", revision)
                put("type", when (type) {
                    "проведення" -> 3
                    "зміна балансу" -> 2
                    else -> 1
                })
                put("title", buildJsonObject { put(course.language, data["назва"] as String? ?: "${index + 1}") })
                put("prompt", buildJsonObject { put(course.language, prompt) })
                put("specification", specification)
                ExerciseHelpData.from(data, course.language).forEach { (key, value) -> put(key, value) }
            }
            val model = buildJsonObject {
                put("track_id", course.track.uppercase())
                put("lesson_id", lesson.slug)
                put("language", course.language)
                put("plan_id", course.plan)
                put("exercise", exercise)
                if (posting) put("accounts", checkNotNull(accounts.data))
            }
            mapOf<String, Any?>("posting" to posting, "title" to (data["назва"] ?: "${index + 1}"),
                "prompt" to io.quarkus.qute.RawString(reader.render(prompt))) to model
        }

    fun requirePublishedAccounts() {
        accounts.requirePublished()
    }
}

internal fun revision(lessons: List<SiteLesson>, course: SiteCourse): String {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(course.plan.toByteArray(Charsets.UTF_8))
    val accounts = course.path.parent.resolve("accounts.json")
    if (accounts.exists()) digest.update(accounts.readBytes())
    lessons.sortedBy { it.language }.forEach { lesson ->
        listOf(lesson.theoryPath, lesson.practicePath).forEach { path ->
            digest.update(path.readText().toByteArray(Charsets.UTF_8))
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
