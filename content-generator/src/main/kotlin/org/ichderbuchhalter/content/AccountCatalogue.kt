package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import kotlin.io.path.exists
import kotlin.io.path.readText

internal class AccountCatalogue(private val course: SiteCourse) {
    private val path = course.path.parent.resolve("accounts.json")
    val data: JsonObject? = located(path) {
        if (path.exists()) Json.parseToJsonElement(path.readText()).jsonObject else null
    }
    private val codes: Map<String, String>
    val accountIds: Collection<String> get() = codes.values

    init {
        codes = located(path) {
            val source = data
            if (source == null) emptyMap() else {
                require(source.getValue("kind").jsonPrimitive.content == "accounts") { "Потрібен довідник рахунків" }
                require(source.getValue("schema_version").jsonPrimitive.content == "1") { "Невідома схема довідника" }
                require(source.getValue("track_id").jsonPrimitive.content == course.track.uppercase()) { "Інший напрям" }
                val accounts = source.getValue("accounts").jsonArray.map { it.jsonObject }
                val identifiers = accounts.map { it.getValue("id").jsonPrimitive.content }
                require(identifiers.distinct().size == identifiers.size) { "Ідентифікатори рахунків повторюються" }
                accounts.forEach { account ->
                    courseLanguages.getValue(course.track).forEach { language ->
                        require(!account.getValue("names").jsonObject[language]?.jsonPrimitive?.content.isNullOrBlank()) {
                            "Рахунок ${account.getValue("id")}: немає назви мовою $language"
                        }
                    }
                }
                val values = accounts.mapNotNull { account ->
                    account.getValue("codes").jsonObject[course.plan]?.jsonPrimitive?.let {
                        require(it.isString) { "Номер рахунку має бути рядком у лапках" }
                        it.content to account.getValue("id").jsonPrimitive.content
                    }
                }
                require(values.map { it.first }.distinct().size == values.size) { "Коди рахунків повторюються" }
                require(values.all { it.first.matches(Regex("[0-9]+")) }) { "Код рахунку має бути цифровим рядком" }
                values.toMap()
            }
        }
    }

    fun requireCode(code: String) {
        require(code in codes) { "Невідомий рахунок $code у плані ${course.plan}" }
    }

    fun accountId(code: String): String = codes.getValue(code)

    fun requireId(id: String) {
        require(data?.getValue("accounts")?.jsonArray?.any { it.jsonObject.getValue("id").jsonPrimitive.content == id } == true) {
            "Невідомий рахунок $id"
        }
    }

    fun normalSide(id: String): String {
        val account = checkNotNull(data).getValue("accounts").jsonArray
            .single { it.jsonObject.getValue("id").jsonPrimitive.content == id }.jsonObject
        val side = account.getValue("normal_side").jsonPrimitive.content
        require(side in setOf("debit", "credit")) { "Рахунок $id: некоректна normal_side" }
        return side
    }

    fun requirePublished() {
        require(data?.getValue("review_status")?.jsonPrimitive?.content == "verified") {
            "$path: публічна практика потребує перевіреного довідника"
        }
    }
}
