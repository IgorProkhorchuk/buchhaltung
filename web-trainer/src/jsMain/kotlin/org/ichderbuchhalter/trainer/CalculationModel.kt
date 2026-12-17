package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.calculation.CalculationSpecification

internal class CalculationDraft {
    val values = mutableMapOf<String, String>()
    val posting = PostingDraft()
}

internal data class CalculationModel(
    val key: DraftKey,
    val language: String,
    val currency: String,
    val labels: Map<String, String>,
    val specification: CalculationSpecification,
    val posting: EditorModel?,
) {
    companion object {
        fun from(data: dynamic): CalculationModel {
            val source = data.exercise.specification
            val specification = CalculationDefinition.from(source)
            val language = data.language as String
            return CalculationModel(DraftKey.from(data), language,
                when (data.track_id as String) {
                    "DE" -> "EUR"
                    "UA" -> "UAH"
                    else -> error("Unknown accounting track")
                },
                (0 until (source.fields.length as Int)).associate {
                    (source.fields[it].id as String) to (source.fields[it].label[language] as String)
                }, specification, specification.posting?.let { EditorModel.from(data, it) })
        }
    }
}
