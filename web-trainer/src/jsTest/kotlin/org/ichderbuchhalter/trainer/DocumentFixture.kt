package org.ichderbuchhalter.trainer

/** Generated Type 7 input data only; mounting and assessment always use the real trainer. */
internal fun documentFixture(language: String = "uk", revision: String = "document-one", template: String = "bank_statement"): dynamic {
    val data = exerciseWithHelp(postingFixture(language, exerciseId = "fixture-document"))
    val posting = data.exercise.specification
    for (index in 0..1) posting.references[0].rows[index].amount = "200.00"
    data.exercise.type = 7
    data.exercise.revision = revision
    data.exercise.title = JSON.parse<dynamic>("""{"uk":"Навчальна виписка","de":"Übungsauszug","en":"Training statement"}""")
    data.exercise.prompt = JSON.parse<dynamic>("""{"uk":"Проаналізуй документ і склади проведення.","de":"Prüfe den Beleg und buche.","en":"Analyse the document and post it."}""")
    data.exercise.specification = JSON.parse<dynamic>("""
        {
          "document": {
            "id":"sample-document", "template":"$template",
            "notice":{"uk":"Навчальний документ — не для реального обліку","de":"Musterbeleg – nicht für die reale Buchführung","en":"Training document — not for real accounting"},
            "fields":[
              {"id":"date","label":{"uk":"Дата документа","de":"Belegdatum","en":"Document date"},
               "value":{"uk":"17.12.2026","de":"17.12.2026","en":"17 December 2026"}},
              {"id":"description","label":{"uk":"Призначення платежу","de":"Verwendungszweck","en":"Payment description"},
               "value":{"uk":"Оплата рахунка TEST-42, 200,00 EUR","de":"Zahlung TEST-42, 200,00 EUR","en":"Payment TEST-42, EUR 200.00"}}
            ]
          },
          "questions":[
            {"id":"method","label":{"uk":"Спосіб оплати","de":"Zahlungsart","en":"Payment method"},
             "options":[
               {"id":"bank","label":{"uk":"Банк","de":"Bank","en":"Bank"}},
               {"id":"cash","label":{"uk":"Готівка","de":"Bar","en":"Cash"}}
             ],"reference":["bank"],"document_field_ids":["description"]},
            {"id":"evidence","label":{"uk":"Відомості для перевірки","de":"Prüfangaben","en":"Evidence to check"},
             "options":[
               {"id":"bank","label":{"uk":"Опис","de":"Beschreibung","en":"Description"}},
               {"id":"cash","label":{"uk":"Дата","de":"Datum","en":"Date"}},
               {"id":"other","label":{"uk":"Інше","de":"Andere","en":"Other"}}
             ],"reference":["bank","cash"],"document_field_ids":["date","description"]}
          ],
          "scoring":{"policy":"sum_children","question_points":1}
        }
    """.trimIndent())
    data.exercise.specification.posting = posting
    data.exercise.feedback = JSON.parse<dynamic>("""
        {
          "wrong_answer":{"uk":"AUTHOR DOCUMENT ERROR","de":"AUTOR BELEGFEHLER","en":"AUTHOR DOCUMENT ERROR EN"},
          "wrong_amount":{"uk":"AUTHOR AMOUNT ERROR","de":"AUTOR SUMMENFEHLER","en":"AUTHOR AMOUNT ERROR EN"}
        }
    """.trimIndent())
    data.exercise.hints[0].text.en = "AUTHOR HINT ONE EN"
    data.exercise.hints[1].text.en = "AUTHOR HINT TWO EN"
    data.exercise.solution_explanation.en = "AUTHOR SOLUTION EN"
    for (index in 0..2) data.accounts.accounts[index].names.en = "Test account ${index + 1}"
    return data
}
