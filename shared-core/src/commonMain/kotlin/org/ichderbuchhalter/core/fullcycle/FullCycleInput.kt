package org.ichderbuchhalter.core.fullcycle

/** Binds each stage to reference identities, retaining the first entry and reporting structural errors. */
internal class FullCycleInput(specification: FullCycleSpecification, answer: FullCycleAnswer) {
    private val codes = mutableSetOf<String>()
    val opening = index(answer.opening, specification.opening.map { it.accountId }, "opening") { it.accountId }
    val operations = index(answer.operations, specification.operations.map { it.id }, "operation") { it.id }
    val closing = index(answer.closing, specification.closingReference.map { it.accountId }, "closing") { it.accountId }
    val balance = index(answer.balance, specification.balanceReference.map { it.accountId }, "balance") { it.accountId }
    val feedbackCodes: Set<String> get() = codes.toSet()

    private fun <T> index(rows: List<T>, expected: List<String?>, stage: String, id: (T) -> String?): Map<String?, T> {
        val unique = rows.distinctBy(id)
        val identities = unique.map(id).toSet()
        if (unique.size != rows.size) codes += "duplicate_$stage"
        if (!identities.containsAll(expected)) codes += "missing_$stage"
        if (identities.any { it !in expected }) codes += "extra_$stage"
        return unique.filter { id(it) in expected }.associateBy(id)
    }
}
