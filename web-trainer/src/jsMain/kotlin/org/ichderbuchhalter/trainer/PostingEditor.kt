package org.ichderbuchhalter.trainer

internal class PostingEditor(
    private val root: dynamic,
    private val model: EditorModel,
    private val draft: PostingDraft,
    private val help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = trainerText(model.language)
    private val checkCopy = postingCheckText(model.language)
    private val submission = PostingSubmission(model)
    private val feedback = ExerciseFeedbackView(checkCopy.points, checkCopy.correct, help, model.language)
    private val amountFields = mutableListOf<Pair<PostingRow, dynamic>>()
    private var directory: AccountDirectory? = null

    init { render() }

    private fun render() {
        directory?.close()
        amountFields.clear()
        feedback.clear()
        root.replaceChildren()
        root.className = "posting-editor"
        val table = element("table")
        val head = element("thead")
        val headings = element("tr")
        listOf(copy.debit, copy.credit).forEach {
            val cell = element("th", it)
            cell.scope = "col"
            headings.appendChild(cell)
        }
        head.appendChild(headings)
        table.appendChild(head)
        val body = element("tbody")
        val row = element("tr")
        row.appendChild(column(copy.debit, draft.debit))
        row.appendChild(column(copy.credit, draft.credit))
        body.appendChild(row)
        table.appendChild(body)
        root.appendChild(table)
        root.appendChild(element("p", "${checkCopy.moneyHint} (${model.currency})", "posting-money-hint"))
        root.appendChild(button(checkCopy.check, "posting-check") { check() })
        root.appendChild(feedback.root)
    }

    private fun column(label: String, rows: MutableList<PostingRow>): dynamic {
        val cell = element("td")
        val group = element("fieldset")
        group.setAttribute("aria-label", label)
        val list = element("div")
        rows.forEach { list.appendChild(row(it, rows)) }
        group.appendChild(list)
        group.appendChild(button(copy.add, "posting-add") {
            clearResult()
            val next = PostingRow()
            rows += next
            val view = row(next, rows)
            list.appendChild(view)
            view.querySelector("input").focus()
        })
        cell.appendChild(group)
        return cell
    }

    private fun row(value: PostingRow, rows: MutableList<PostingRow>): dynamic {
        val view = element("div", css = "posting-row")
        val account = textInput("account", copy.account, value.account) {
            value.account = it
            clearResult()
        }
        account.inputMode = "numeric"
        account.placeholder = copy.account
        val lookup = button("≡", "posting-lookup") {
            directory?.close()
            directory = AccountDirectory(model, {
                value.account = it
                account.value = it
                clearResult()
            }, { account.focus() })
        }
        lookup.setAttribute("aria-label", copy.directory)
        lookup.title = copy.directory
        val amount = textInput("amount", copy.amount, value.amount) {
            value.amount = it
            clearResult()
        }
        amountFields.add(Pair<PostingRow, dynamic>(value, amount))
        amount.inputMode = "decimal"
        amount.placeholder = copy.amount
        val remove = button("×", "posting-remove") {
            rows.removeAt(rows.indexOfFirst { it === value })
            if (rows.isEmpty()) rows += PostingRow()
            render()
        }
        remove.setAttribute("aria-label", copy.remove)
        view.appendChild(account)
        view.appendChild(lookup)
        view.appendChild(amount)
        view.appendChild(remove)
        return view
    }

    override fun unmount() {
        directory?.close()
        amountFields.clear()
        root.replaceChildren()
    }

    private fun clearResult() {
        feedback.clear()
        amountFields.forEach { it.second.removeAttribute("aria-invalid") }
    }

    private fun check() {
        clearResult()
        val checked = submission.check(draft)
        amountFields.forEach { (row, field) ->
            if (checked.invalidRows.any { it === row }) field.setAttribute("aria-invalid", "true")
        }
        val result = checked.result
        feedback.show(result.earnedPoints, result.maxPoints, result.isCorrect,
            result.feedbackCodes.map { help.message(it, checkCopy.feedback.getValue(it)) })
    }
}
