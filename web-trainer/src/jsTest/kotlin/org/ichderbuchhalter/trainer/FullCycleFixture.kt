package org.ichderbuchhalter.trainer

/** Synthetic generated contract: transfer 200 A→B, then 100 B→A; maximum 23 points. */
internal fun fullCycleFixture(language: String = "uk", revision: String = "cycle-one", closed: Boolean = false): dynamic {
    val data = exerciseWithHelp(postingFixture(language, exerciseId = "fixture-full-cycle"))
    data.exercise.type = 5
    data.exercise.revision = revision
    data.exercise.title.en = "Synthetic accounting cycle"
    data.exercise.prompt.en = "Complete all four stages."
    data.exercise.hints[0].text.en = "AUTHOR HINT ONE EN"
    data.exercise.hints[1].text.en = "AUTHOR HINT TWO EN"
    data.exercise.solution_explanation.en = "AUTHOR SOLUTION EN"
    data.exercise.specification = JSON.parse<dynamic>("""
        {
          "opening":[
            {"account_id":"fixture-a","side":"debit","amount":"1000.00"},
            {"account_id":"fixture-b","side":"debit","amount":"0.00"},
            {"account_id":"fixture-c","side":"credit","amount":"1000.00"}
          ],
          "operations":[
            {"id":"out","prompt":{"uk":"OP-out-uk","de":"OP-out-de","en":"OP-out-en"},"posting":{
              "allowed_account_ids":["fixture-a","fixture-b","fixture-c"],"duplicate_policy":"reject",
              "references":[{"rows":[
                {"account_id":"fixture-b","side":"debit","amount":"200.00"},
                {"account_id":"fixture-a","side":"credit","amount":"200.00"}
              ]}],"scoring":{"policy":"posting_components","account_points":1,"amount_points":1}
            }},
            {"id":"back","prompt":{"uk":"OP-back-uk","de":"OP-back-de","en":"OP-back-en"},"posting":{
              "allowed_account_ids":["fixture-a","fixture-b","fixture-c"],"duplicate_policy":"reject",
              "references":[{"rows":[
                {"account_id":"fixture-a","side":"debit","amount":"100.00"},
                {"account_id":"fixture-b","side":"credit","amount":"100.00"}
              ]}],"scoring":{"policy":"posting_components","account_points":1,"amount_points":1}
            }}
          ],
          "closing_reference":[
            {"account_id":"fixture-a","debit_turnover":"100.00","credit_turnover":"200.00",
             "balance":{"account_id":"fixture-a","side":"debit","amount":"900.00"}},
            {"account_id":"fixture-b","debit_turnover":"200.00","credit_turnover":"100.00",
             "balance":{"account_id":"fixture-b","side":"debit","amount":"100.00"}},
            {"account_id":"fixture-c","debit_turnover":"0.00","credit_turnover":"0.00",
             "balance":{"account_id":"fixture-c","side":"credit","amount":"1000.00"}}
          ],
          "balance_reference":[
            {"account_id":"fixture-a","side":"debit","amount":"900.00"},
            {"account_id":"fixture-b","side":"debit","amount":"100.00"},
            {"account_id":"fixture-c","side":"credit","amount":"1000.00"}
          ],
          "follow_through":"ledger_from_submitted_postings",
          "scoring":{"policy":"cycle_components","opening_balance_points":1,"turnover_points":1,
            "closing_balance_points":1,"final_balance_points":1}
        }
    """.trimIndent())
    data.exercise.feedback = JSON.parse<dynamic>("""
        {
          "follow_through":{"uk":"AUTHOR CARRIED","de":"AUTOR FOLGEFEHLER","en":"AUTHOR CARRIED EN"},
          "dependency_unavailable":{"uk":"AUTHOR UNAVAILABLE","de":"AUTOR NICHT VERFÜGBAR","en":"AUTHOR UNAVAILABLE EN"},
          "unbalanced_balance":{"uk":"AUTHOR UNBALANCED","de":"AUTOR BILANZDIFFERENZ","en":"AUTHOR UNBALANCED EN"},
          "account_not_closed":{"uk":"AUTHOR UNCLOSED","de":"AUTOR NICHT ABGESCHLOSSEN","en":"AUTHOR UNCLOSED EN"},
          "wrong_amount":{"uk":"AUTHOR AMOUNT","de":"AUTOR BETRAG","en":"AUTHOR AMOUNT EN"}
        }
    """.trimIndent())
    for (index in 0..2) data.accounts.accounts[index].names.en = "Test account ${index + 1}"
    if (closed) {
        val spec = data.exercise.specification
        for (index in 0..1) spec.operations[1].posting.references[0].rows[index].amount = "200.00"
        spec.closing_reference[0].debit_turnover = "200.00"
        spec.closing_reference[0].balance.amount = "1000.00"
        spec.closing_reference[1].credit_turnover = "200.00"
        spec.closing_reference[1].balance.amount = "0.00"
        spec.balance_reference[0].amount = "1000.00"
        spec.balance_reference[1].amount = "0.00"
        spec.must_close_account_ids = js("['fixture-b']")
    }
    return data
}
