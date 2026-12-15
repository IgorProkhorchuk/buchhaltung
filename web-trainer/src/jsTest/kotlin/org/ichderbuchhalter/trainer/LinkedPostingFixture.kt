package org.ichderbuchhalter.trainer

/** Synthetic accounts exercise the generated Type 4 payload without asserting national accounting rules. */
internal fun linkedPostingFixture(
    language: String = "uk",
    chronology: String = "fixed",
    followThrough: Boolean = false,
    revision: String = "linked-revision-one",
): dynamic {
    val data = postingFixture(language, exerciseId = "fixture-linked-posting")
    data.exercise.type = 4
    data.exercise.revision = revision
    data.exercise.title.en = "Two synthetic postings"
    data.exercise.prompt.en = "Enter each document step separately."
    data.exercise.specification = JSON.parse<dynamic>("""
        {
          "chronology":"$chronology", "follow_through":"none", "scoring":{"policy":"sum_children"},
          "steps":[
            {"id":"cash-out","posting":{
              "allowed_account_ids":["fixture-a","fixture-b","fixture-c"], "duplicate_policy":"reject",
              "references":[{"rows":[
                {"account_id":"fixture-c","side":"debit","amount":"600.00"},
                {"account_id":"fixture-a","side":"credit","amount":"600.00"}
              ]}], "scoring":{"policy":"posting_components","account_points":1,"amount_points":1}
            }},
            {"id":"bank-in","posting":{
              "allowed_account_ids":["fixture-a","fixture-b","fixture-c"], "duplicate_policy":"reject",
              "references":[{"rows":[
                {"account_id":"fixture-b","side":"debit","amount":"600.00"},
                {"account_id":"fixture-c","side":"credit","amount":"600.00"}
              ]}], "scoring":{"policy":"posting_components","account_points":1,"amount_points":1}
            }}
          ]
        }
    """.trimIndent())
    data.exercise.feedback = JSON.parse<dynamic>("""
        {
          "missing_step":{"uk":"AUTHOR MISSING STEP","de":"AUTOR FEHLENDER SCHRITT","en":"AUTHOR MISSING STEP EN"},
          "follow_through":{"uk":"AUTHOR CARRIED AMOUNT","de":"AUTOR FOLGEFEHLER","en":"AUTHOR CARRIED AMOUNT EN"},
          "dependency_unavailable":{"uk":"AUTHOR MISSING AMOUNT","de":"AUTOR FEHLENDER BETRAG","en":"AUTHOR MISSING AMOUNT EN"},
          "dependency_division_by_zero":{"uk":"AUTHOR ZERO DIVISOR","de":"AUTOR DIVISION DURCH NULL","en":"AUTHOR ZERO DIVISOR EN"}
        }
    """.trimIndent())
    val accounts = data.accounts.accounts
    for (index in 0 until (accounts.length as Int)) accounts[index].names.en = "Test account $index"
    if (followThrough) setLinkedDependency(data, """{"step_amount":{"step_id":"cash-out","reference_row":0}}""")
    return data
}

internal fun setLinkedDependency(data: dynamic, expression: String) {
    data.exercise.specification.follow_through = "submitted_dependencies"
    data.exercise.specification.steps[1].dependencies = JSON.parse<dynamic>("""
        [{"target_row":0,"expression":$expression},{"target_row":1,"expression":$expression}]
    """.trimIndent())
}
