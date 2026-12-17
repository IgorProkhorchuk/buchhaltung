package org.ichderbuchhalter.core.fullcycle

import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSide
import org.ichderbuchhalter.core.posting.PostingSpecification
import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Explicit examples from the Type 5 contract; these helpers perform no ledger arithmetic. */
internal fun cycleSpecification(): FullCycleSpecification = FullCycleSpecification(
    opening = listOf(debit("bank", "1000.00"), debit("cash", "100.00"),
        credit("payable", "500.00"), credit("equity", "600.00")),
    operations = listOf(
        cycleOperation("withdraw", debit("cash", "200.00"), credit("bank", "200.00")),
        cycleOperation("pay-bank", debit("payable", "100.00"), credit("bank", "100.00")),
        cycleOperation("deposit", debit("bank", "50.00"), credit("cash", "50.00")),
        cycleOperation("pay-cash", debit("payable", "50.00"), credit("cash", "50.00")),
    ),
    closingReference = listOf(
        cycleClosing("bank", "50.00", "300.00", debit("bank", "750.00")),
        cycleClosing("cash", "200.00", "100.00", debit("cash", "200.00")),
        cycleClosing("payable", "150.00", "0.00", credit("payable", "350.00")),
        cycleClosing("equity", "0.00", "0.00", credit("equity", "600.00")),
    ),
    balanceReference = listOf(debit("bank", "750.00"), debit("cash", "200.00"),
        credit("payable", "350.00"), credit("equity", "600.00")),
    normalSides = mapOf("bank" to PostingSide.DEBIT, "cash" to PostingSide.DEBIT,
        "payable" to PostingSide.CREDIT, "equity" to PostingSide.CREDIT, "transit" to PostingSide.CREDIT),
)

internal fun cycleOperation(id: String, vararg rows: PostingRow): FullCycleOperation =
    FullCycleOperation(id, PostingSpecification(setOf("bank", "cash", "payable", "equity", "transit"), listOf(rows.toList())))

internal fun cycleClosing(account: String, debit: String?, credit: String?, balance: PostingRow) =
    FullCycleAccountClosing(account, debit, credit, balance)

internal fun cycleAnswer(specification: FullCycleSpecification = cycleSpecification()): FullCycleAnswer = FullCycleAnswer(
    specification.opening,
    specification.operations.map { FullCycleOperationAnswer(it.id, it.posting.references[0]) },
    specification.closingReference,
    specification.balanceReference,
)

internal fun FullCycleAnswer.withOperation(id: String, vararg rows: PostingRow): FullCycleAnswer =
    copy(operations = operations.map { if (it.id == id) it.copy(rows = rows.toList()) else it })

internal fun FullCycleAnswer.withOpening(row: PostingRow): FullCycleAnswer =
    copy(opening = opening.map { if (it.accountId == row.accountId) row else it })

internal fun FullCycleAnswer.withClosing(row: FullCycleAccountClosing): FullCycleAnswer =
    copy(closing = closing.map { if (it.accountId == row.accountId) row else it })

internal fun FullCycleAnswer.withBalance(row: PostingRow): FullCycleAnswer =
    copy(balance = balance.map { if (it.accountId == row.accountId) row else it })

internal fun FullCycleResult.opening(id: String) = openingResults.single { it.accountId == id }.score
internal fun FullCycleResult.operation(id: String) = operationResults.single { it.id == id }.posting
internal fun FullCycleResult.closing(id: String) = closingResults.single { it.accountId == id }
internal fun FullCycleResult.final(id: String) = balanceResults.single { it.accountId == id }.score

internal fun assertCycleScore(result: FullCycleResult, earned: Int, maximum: Int = 36, correct: Boolean = false) {
    assertEquals(earned, result.earnedPoints)
    assertEquals(maximum, result.maxPoints)
    assertEquals(correct, result.isCorrect)
    val componentSum = result.openingResults.sumOf { it.score.earnedPoints } +
        result.operationResults.sumOf { it.posting.earnedPoints } +
        result.closingResults.sumOf { it.debitTurnover.earnedPoints + it.creditTurnover.earnedPoints + it.balance.earnedPoints } +
        result.balanceResults.sumOf { it.score.earnedPoints }
    assertEquals(earned, componentSum, "Summary equals the observable component scores")
}

internal fun assertTransferred(score: FullCycleComponentResult, vararg sources: FullCycleSource) {
    assertEquals(1, score.earnedPoints)
    assertTrue("follow_through" in score.feedbackCodes)
    assertEquals(sources.toSet(), score.followThroughSources)
}

internal fun assertUnaided(score: FullCycleComponentResult) {
    assertTrue(score.followThroughSources.isEmpty())
    assertTrue("follow_through" !in score.feedbackCodes)
}

internal fun wrongWithdrawalWithConsistentContinuation(): FullCycleAnswer = cycleAnswer()
    .withOperation("withdraw", debit("cash", "190.00"), credit("bank", "190.00"))
    .withClosing(cycleClosing("bank", "50.00", "290.00", debit("bank", "760.00")))
    .withClosing(cycleClosing("cash", "190.00", "100.00", debit("cash", "190.00")))
    .withBalance(debit("bank", "760.00"))
    .withBalance(debit("cash", "190.00"))

internal fun transitCycle(): FullCycleSpecification = cycleSpecification().copy(
    opening = listOf(debit("bank", "1000.00"), debit("cash", "0.00"),
        credit("transit", "0.00"), credit("equity", "1000.00")),
    operations = listOf(
        cycleOperation("out", debit("transit", "200.00"), credit("bank", "200.00")),
        cycleOperation("in", debit("cash", "200.00"), credit("transit", "200.00")),
    ),
    closingReference = listOf(
        cycleClosing("bank", "0.00", "200.00", debit("bank", "800.00")),
        cycleClosing("cash", "200.00", "0.00", debit("cash", "200.00")),
        cycleClosing("transit", "200.00", "200.00", credit("transit", "0.00")),
        cycleClosing("equity", "0.00", "0.00", credit("equity", "1000.00")),
    ),
    balanceReference = listOf(debit("bank", "800.00"), debit("cash", "200.00"),
        credit("transit", "0.00"), credit("equity", "1000.00")),
    mustCloseAccountIds = setOf("transit"),
)
