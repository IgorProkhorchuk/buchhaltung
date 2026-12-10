---
мова: uk
статус: перевірено
---

```practice
тип: проведення
метадані:
  tax_year: 2026
  effective_date: 2026-01-01
  sources:
    - id: synthetic-source
      url: https://example.org/accounting-fixture
  review_status: verified
  last_verified_date: 2026-12-01
  translation_review_status:
    de: verified
    uk: verified
умова: Переказ між навчальними рахунками
еталон:
  дебет:
    - рахунок: "1010"
      сума: "600.00"
  кредит:
    - рахунок: "2020"
      сума: "600.00"
підказка: Визнач, який навчальний рахунок збільшується.
пояснення: Суми дебету й кредиту дорівнюють 600.00.
```
