package org.ichderbuchhalter.trainer

/** Type 1 choice contract in the common trainer envelope, with an empty account catalogue. */
internal fun choiceFixture(selection: String = "single", language: String = "uk"): dynamic {
    val reference = if (selection == "single") "[\"option-a\"]" else "[\"option-a\",\"option-c\"]"
    return JSON.parse<dynamic>(
        """
        {
          "track_id": "DE", "lesson_id": "fixture-choice-topic", "language": "$language",
          "plan_id": "fixture-plan", "accounts": {"version": 1, "accounts": []},
          "exercise": {
            "id": "fixture-choice-$selection", "version": 1, "type": 1,
            "title": {"uk": "Навчальний тест", "de": "Übungstest"},
            "prompt": {"uk": "Вибери правильні варіанти.", "de": "Wähle die richtigen Antworten."},
            "specification": {
              "mode": "choice", "selection": "$selection",
              "options": [
                {"id": "option-a", "label": {"uk": "Варіант А", "de": "Antwort A"}},
                {"id": "option-b", "label": {"uk": "Варіант Б", "de": "Antwort B"}},
                {"id": "option-c", "label": {"uk": "Варіант В", "de": "Antwort C"}}
              ],
              "reference": $reference,
              "scoring": {"policy": "exact_set", "points": 1}
            }
          }
        }
        """.trimIndent(),
    )
}
