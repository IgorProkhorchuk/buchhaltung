package org.ichderbuchhalter.theory

import io.quarkus.qute.i18n.MessageBundle

@MessageBundle(value = "theory", locale = "uk")
interface TheoryMessages {
    fun label(): String
    fun back(): String
    fun minutes(count: Int): String
    fun draft(): String
    fun draftNote(): String
    fun practice(): String
    fun practicePending(): String
}
