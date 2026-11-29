package org.ichderbuchhalter.practice

import io.quarkus.qute.i18n.MessageBundle

@MessageBundle(value = "practice", locale = "uk")
interface PracticeMessages {
    fun label(): String
    fun theory(): String
    fun editingNote(): String
    fun javascript(): String
}
