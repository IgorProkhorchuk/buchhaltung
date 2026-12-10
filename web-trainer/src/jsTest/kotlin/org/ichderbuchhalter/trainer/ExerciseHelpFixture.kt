package org.ichderbuchhalter.trainer

/** Adds the existing content-contract help fields to a supported exercise, without implementing help. */
internal fun exerciseWithHelp(data: dynamic = choiceFixture()): dynamic {
    data.exercise.hints = JSON.parse<dynamic>("""
        [
          {"id":"hint-1","text":{"uk":"AUTHOR HINT ONE","de":"AUTOR HINWEIS EINS"}},
          {"id":"hint-2","text":{"uk":"AUTHOR HINT TWO","de":"AUTOR HINWEIS ZWEI"}}
        ]
    """.trimIndent())
    data.exercise.solution_explanation = JSON.parse<dynamic>("""
        {"uk":"AUTHOR SOLUTION","de":"AUTOR LÖSUNG"}
    """.trimIndent())
    data.exercise.feedback = JSON.parse<dynamic>("""
        {
          "incorrect":{"uk":"AUTHOR GENERAL ERROR","de":"AUTOR ALLGEMEINER FEHLER"},
          "wrong_delta":{"uk":"AUTHOR DELTA ERROR","de":"AUTOR BETRAGSFEHLER"},
          "wrong_amount":{"uk":"AUTHOR AMOUNT ERROR","de":"AUTOR SUMMENFEHLER"},
          "misclassified":{"uk":"AUTHOR CLASSIFICATION ERROR","de":"AUTOR ZUORDNUNGSFEHLER"}
        }
    """.trimIndent())
    return data
}

internal fun helpButton(root: dynamic, title: String): dynamic {
    val buttons = root.querySelectorAll("button")
    return (0 until (buttons.length as Int)).map { buttons.item(it) }.firstOrNull {
        it.textContent.trim() == title || it.getAttribute("aria-label") == title
    }
}

internal fun visibleExerciseText(browser: PostingBrowser): String = browser.root.innerText as String

internal fun classificationHelpFixture(): dynamic {
    val data = matchingFixture()
    val original = data.exercise.specification
    val specification = JSON.parse<dynamic>("""
        {"mode":"classification","item_ids":["a","b"],"scoring":{"policy":"per_item","points":1}}
    """.trimIndent())
    specification.items = original.left
    specification.categories = original.right
    specification.reference = original.reference
    data.exercise.id = "fixture-classification-help"
    data.exercise.specification = specification
    return data
}
