package org.ichderbuchhalter.core.linkedposting

/** API scaffold explicitly authorized for the T-012 red stage; scoring is intentionally absent. */
object LinkedPostingChecker {
    fun check(
        specification: LinkedPostingSpecification,
        answer: List<LinkedPostingAnswerStep>,
    ): LinkedPostingResult = throw NotImplementedError("T-012: independent linked posting scoring")
}
