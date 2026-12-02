package org.ichderbuchhalter.trainer

internal fun postingFixture(
    language: String = "uk",
    version: Int = 1,
    exerciseId: String = "fixture-posting",
): dynamic = JSON.parse<dynamic>(
    """
    {
      "track_id": "DE",
      "lesson_id": "fixture-topic",
      "language": "$language",
      "plan_id": "fixture-plan",
      "exercise": {
        "id": "$exerciseId",
        "version": $version,
        "type": 3,
        "title": {"uk": "Тестове проведення", "de": "Testbuchung"},
        "prompt": {"uk": "Складіть проведення.", "de": "Bilden Sie den Buchungssatz."},
        "specification": {
          "allowed_account_ids": ["fixture-a", "fixture-b"],
          "duplicate_policy": "reject",
          "references": [{"rows": [
            {"account_id": "fixture-a", "side": "debit", "amount": "600.00"},
            {"account_id": "fixture-b", "side": "credit", "amount": "600.00"}
          ]}],
          "scoring": {"policy": "posting_components", "account_points": 1, "amount_points": 1}
        }
      },
      "accounts": {
        "version": 1,
        "accounts": [
          {
            "id": "fixture-a",
            "type": "Asset",
            "normal_side": "debit",
            "codes": {"fixture-plan": "1010", "other-plan": "9010"},
            "names": {"uk": "Тестовий актив A", "de": "Testaktivkonto A"}
          },
          {
            "id": "fixture-b",
            "type": "Asset",
            "normal_side": "debit",
            "codes": {"fixture-plan": "2020", "other-plan": "9020"},
            "names": {"uk": "Тестовий актив B", "de": "Testaktivkonto B"}
          },
          {
            "id": "fixture-c",
            "type": "Liability",
            "normal_side": "credit",
            "codes": {"fixture-plan": "3030", "other-plan": "9030"},
            "names": {"uk": "Тестове зобов’язання C", "de": "Testpassivkonto C"}
          }
        ]
      }
    }
    """.trimIndent(),
)
