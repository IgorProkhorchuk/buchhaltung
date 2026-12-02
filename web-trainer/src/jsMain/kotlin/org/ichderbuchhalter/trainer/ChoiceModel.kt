package org.ichderbuchhalter.trainer

internal data class ChoiceOption(val id: String, val label: String)
internal data class ChoiceModel(
    val key: DraftKey,
    val language: String,
    val multiple: Boolean,
    val options: List<ChoiceOption>,
    val reference: Set<String>,
) {
    companion object {
        fun from(data: dynamic): ChoiceModel {
            val specification = data.exercise.specification
            require(specification.mode == "choice") { "Unsupported Type 1 mode" }
            require(specification.selection == "single" || specification.selection == "multiple")
            require(specification.scoring.policy == "exact_set" && specification.scoring.points == 1)
            val language = data.language as String
            val options = specification.options
            val reference = specification.reference
            return ChoiceModel(DraftKey.from(data), language, specification.selection == "multiple",
                (0 until (options.length as Int)).map {
                    ChoiceOption(options[it].id as String, options[it].label[language] as String)
                },
                (0 until (reference.length as Int)).map { reference[it] as String }.toSet())
        }
    }
}
