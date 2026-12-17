package org.ichderbuchhalter.trainer

/** Generated Type 6 contract data only; no formula evaluator or editor implementation. */
internal fun calculationFixture(
    language: String = "uk",
    revision: String = "calculation-one",
    posting: Boolean = false,
    decimal: Boolean = false,
): dynamic {
    val data = exerciseWithHelp(postingFixture(language, exerciseId = "fixture-calculation"))
    val postingSpecification = data.exercise.specification
    for (index in 0..1) postingSpecification.references[0].rows[index].amount = "900.00"
    data.exercise.type = 6
    data.exercise.revision = revision
    data.exercise.title = JSON.parse<dynamic>("""{"uk":"Тестовий розрахунок","de":"Testberechnung","en":"Test calculation"}""")
    data.exercise.prompt = JSON.parse<dynamic>("""{"uk":"Обчисли знижку та суму до оплати.","de":"Berechne Rabatt und Zahlbetrag.","en":"Calculate discount and payable amount."}""")
    data.exercise.specification = JSON.parse<dynamic>("""
        {
          "parameters":{"base":"1000.00","rate":"0.10"},
          "fields":[
            {"id":"discount","label":{"uk":"Знижка","de":"Rabatt","en":"Discount"},
             "input_kind":"money","reference":"100.00",
             "formula":{"op":"round","args":[{"op":"multiply","args":[{"parameter":"base"},{"parameter":"rate"}]}],"scale":2,"rounding":"half_up"}},
            {"id":"payable","label":{"uk":"До оплати","de":"Zahlbetrag","en":"Payable"},
             "input_kind":"money","reference":"900.00",
             "formula":{"op":"subtract","args":[{"parameter":"base"},{"answer":"discount"}]}}
          ],
          "follow_through":"submitted_dependencies",
          "scoring":{"policy":"per_field","points":1}
        }
    """.trimIndent())
    if (posting) data.exercise.specification.posting = postingSpecification
    else js("Reflect").deleteProperty(data, "accounts")
    if (decimal) data.exercise.specification.fields.push(JSON.parse<dynamic>("""
        {"id":"ratio","label":{"uk":"Коефіцієнт","de":"Verhältnis","en":"Ratio"},
         "input_kind":"decimal","scale":3,"reference":"-0.125","formula":{"constant":"-0.125"}}
    """.trimIndent()))
    data.exercise.feedback = JSON.parse<dynamic>("""
        {
          "wrong_amount":{"uk":"AUTHOR AMOUNT ERROR","de":"AUTOR SUMMENFEHLER","en":"AUTHOR AMOUNT EN"},
          "follow_through":{"uk":"AUTHOR CARRIED","de":"AUTOR FOLGEFEHLER","en":"AUTHOR CARRIED EN"},
          "dependency_unavailable":{"uk":"AUTHOR UNAVAILABLE","de":"AUTOR NICHT VERFÜGBAR","en":"AUTHOR UNAVAILABLE EN"}
        }
    """.trimIndent())
    data.exercise.hints[0].text.en = "AUTHOR HINT ONE EN"
    data.exercise.hints[1].text.en = "AUTHOR HINT TWO EN"
    data.exercise.solution_explanation.en = "AUTHOR SOLUTION EN"
    if (posting) for (index in 0..2) data.accounts.accounts[index].names.en = "Test account ${index + 1}"
    return data
}
