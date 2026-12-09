package org.ichderbuchhalter.trainer

internal data class ClassificationOption(val id: String, val label: String)

internal data class ClassificationModel(
    val key: DraftKey,
    val language: String,
    val items: List<ClassificationOption>,
    val categories: List<ClassificationOption>,
    val reference: Map<String, String>,
) {
    companion object {
        fun from(data: dynamic): ClassificationModel {
            val specification = data.exercise.specification
            require(specification.mode == "classification")
            require(specification.scoring.policy == "per_item" && specification.scoring.points == 1)
            val language = data.language as String
            val items = options(specification.items, language)
            return ClassificationModel(DraftKey.from(data), language, items,
                options(specification.categories, language),
                items.associate { it.id to (specification.reference[it.id] as String) })
        }

        private fun options(values: dynamic, language: String): List<ClassificationOption> =
            (0 until (values.length as Int)).map {
                ClassificationOption(values[it].id as String, values[it].label[language] as String)
            }
    }
}
