package org.ichderbuchhalter.trainer

internal data class MatchingModel(
    val key: DraftKey,
    val language: String,
    val left: List<AssignmentOption>,
    val right: List<AssignmentOption>,
    val reference: Map<String, String>,
    val reuseRight: Boolean,
) {
    companion object {
        fun from(data: dynamic): MatchingModel {
            val specification = data.exercise.specification
            require(specification.mode == "matching")
            require(specification.scoring.policy == "per_item" && specification.scoring.points == 1)
            require(specification.reuse_right == true || specification.reuse_right == false)
            val language = data.language as String
            val left = options(specification.left, language)
            return MatchingModel(DraftKey.from(data), language, left, options(specification.right, language),
                left.associate { it.id to (specification.reference[it.id] as String) }, specification.reuse_right as Boolean)
        }

        private fun options(values: dynamic, language: String): List<AssignmentOption> =
            (0 until (values.length as Int)).map {
                AssignmentOption(values[it].id as String, values[it].label[language] as String)
            }
    }
}
