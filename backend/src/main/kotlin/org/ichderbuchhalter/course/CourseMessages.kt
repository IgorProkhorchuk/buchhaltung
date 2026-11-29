package org.ichderbuchhalter.course

import io.quarkus.qute.i18n.MessageBundle

@MessageBundle(value = "course", locale = "uk")
interface CourseMessages {
    fun skip(): String
    fun home(): String
    fun navigation(): String
    fun courses(): String
    fun method(): String
    fun about(): String
    fun language(): String
    fun back(): String
    fun syllabus(): String
    fun modules(): String
    fun contents(): String
    fun learningLanguage(): String
    fun preparation(): String
    fun preparationNote(): String
    fun module(): String
    fun level(number: Int): String
    fun topics(): String
    fun prerequisites(): String
    fun noPrerequisites(): String
    fun chooseLanguage(): String
    fun unsupported(): String
    fun footer(): String
    fun disclaimer(): String
    fun up(): String
}
