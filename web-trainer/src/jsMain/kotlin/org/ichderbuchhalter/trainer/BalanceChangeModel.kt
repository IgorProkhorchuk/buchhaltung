package org.ichderbuchhalter.trainer

internal data class BalanceChangeDraft(var changeType: String? = null, var amount: String = "")

internal data class BalanceChangeModel(
    val key: DraftKey,
    val language: String,
    val currency: String,
    val changeTypes: List<String>,
    val referenceType: String,
    val referenceDelta: String?,
) {
    companion object {
        fun from(data: dynamic): BalanceChangeModel {
            val specification = data.exercise.specification
            require(specification.scoring.policy == "per_field" && specification.scoring.points == 1)
            val types = specification.change_type_ids
            return BalanceChangeModel(
                DraftKey.from(data), data.language as String,
                when (data.track_id as String) {
                    "DE" -> "EUR"
                    "UA" -> "UAH"
                    else -> error("Unknown accounting track")
                },
                (0 until (types.length as Int)).map { types[it] as String },
                specification.reference.change_type as String,
                if (specification.check_delta == true) specification.reference.delta as String else null,
            )
        }
    }
}
