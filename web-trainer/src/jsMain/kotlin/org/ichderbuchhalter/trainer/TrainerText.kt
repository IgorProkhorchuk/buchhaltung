package org.ichderbuchhalter.trainer

internal data class TrainerText(
    val debit: String, val credit: String, val account: String, val amount: String,
    val directory: String, val add: String, val remove: String, val close: String,
    val search: String, val missingCode: String, val empty: String, val networkError: String,
)

internal fun trainerText(language: String): TrainerText = when (language) {
    "de" -> TrainerText(
        "Soll", "Haben", "Kontonummer", "Betrag", "Kontenverzeichnis öffnen", "Zeile hinzufügen",
        "Zeile entfernen", "Schließen", "Konto suchen", "Kontonummer noch nicht hinterlegt",
        "Keine passenden Konten gefunden", "Die Seite konnte nicht geladen werden. Ihre Eingabe bleibt erhalten.",
    )
    "en" -> TrainerText(
        "Debit", "Credit", "Account number", "Amount", "Open account directory", "Add row",
        "Remove row", "Close", "Search accounts", "Account number not yet provided",
        "No matching accounts", "The page could not be loaded. Your input has been kept.",
    )
    else -> TrainerText(
        "Дебет", "Кредит", "Номер рахунку", "Сума", "Відкрити довідник рахунків", "Додати рядок",
        "Видалити рядок", "Закрити", "Пошук рахунку", "Номер рахунку ще не додано",
        "Рахунків за запитом не знайдено", "Не вдалося завантажити сторінку. Ваше введення збережено.",
    )
}
