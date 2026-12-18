# Ich, der Buchhalter

![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white)
![Quarkus](https://img.shields.io/badge/Framework-Quarkus-4695EB?logo=quarkus&logoColor=white)
![HTMX](https://img.shields.io/badge/Web-HTMX-3366CC?logo=htmx&logoColor=white)
![Version: unreleased](https://img.shields.io/badge/Version-unreleased-64748B)
![Status: in development](https://img.shields.io/badge/Status-in_development-F59E0B)
![Languages: EN, DE, UK](https://img.shields.io/badge/README-EN_%7C_DE_%7C_UK-22C55E)

**This README is available in English, German, and Ukrainian below.**  
**Dieses README ist unten auf Englisch, Deutsch und Ukrainisch verfügbar.**  
**Нижче README подано англійською, німецькою та українською мовами.**

[English](#english) · [Deutsch](#deutsch) · [Українська](#ukrainian)

---

<a id="english"></a>

## English

Ich, der Buchhalter is a free educational web project for anyone who wants to learn the fundamentals of German and Ukrainian accounting from scratch. It is being created for students, aspiring entrepreneurs, and Ukrainians in Germany who want to understand accounting and feel confident using professional terminology.

### From theory to your own solution

Each lesson will combine concise theory, a step-by-step example, and interactive exercises. Learners will prepare journal entries, fill in T-accounts, and compile balance sheets themselves, receiving instant feedback and explanations of their mistakes.

Learning is built around trying again, using hints, and earning points for correctly completed parts of a task. Even an incorrect answer should help learners understand the next step.

### Learn at your own pace

- All learning content is available free of charge, with no registration required.
- An account lets you save your progress and continue learning on another device.
- Exercises are designed for smartphones and computers, including keyboard navigation.

**Important!** This project is intended for educational purposes. Its materials do not constitute individual accounting, tax, or legal advice; all practice documents and case studies are fictional.

---

<a id="deutsch"></a>

## Deutsch

Ich, der Buchhalter ist ein kostenloses Webprojekt für alle, die die Grundlagen der deutschen und ukrainischen Buchhaltung von Grund auf lernen möchten. Es entsteht für Studierende, angehende Unternehmerinnen und Unternehmer sowie Ukrainerinnen und Ukrainer in Deutschland, die Buchhaltung verstehen und sicher mit Fachbegriffen umgehen möchten.

### Von der Theorie zur eigenen Lösung

Jede Lektion wird kurze Theorieabschnitte, ein Schritt für Schritt erläutertes Beispiel und interaktive Übungen verbinden. Die Lernenden werden selbst Buchungssätze bilden, T-Konten führen und Bilanzen erstellen. Dabei erhalten sie sofort Rückmeldung und Erklärungen zu ihren Fehlern.

Im Mittelpunkt steht die Möglichkeit, es erneut zu versuchen, Hinweise zu nutzen und Punkte für richtig gelöste Teile einer Aufgabe zu erhalten. Auch eine falsche Antwort soll helfen, den nächsten Schritt zu verstehen.

### Lernen im eigenen Tempo

- Alle Lerninhalte sind kostenlos und ohne verpflichtende Registrierung zugänglich.
- Mit einem Konto lässt sich der Lernfortschritt speichern und das Lernen auf einem anderen Gerät fortsetzen.
- Die Übungen sind für Smartphones und Computer ausgelegt und lassen sich auch per Tastatur bedienen.

**Wichtig!** Dieses Projekt dient Lernzwecken. Die Materialien stellen keine individuelle Buchhaltungs-, Steuer- oder Rechtsberatung dar; alle Übungsbelege und Fallbeispiele sind fiktiv.

---

<a id="ukrainian"></a>

## Українська

Ich, der Buchhalter — безкоштовний навчальний вебпроєкт для тих, хто хоче опанувати основи німецького та українського бухгалтерського обліку з нуля. Він створюється для студентів, підприємців-початківців та українців у Німеччині, яким важливо розуміти облік і впевнено орієнтуватися у фаховій термінології.

### Від теорії до власного розв’язку

Кожен урок поєднуватиме стислу теорію, покроковий приклад та інтерактивні вправи. Учень самостійно складатиме проведення, заповнюватиме Т-рахунки й зводитиме баланс, отримуючи миттєву перевірку та пояснення помилок.

В основі навчання — можливість пробувати знову, користуватися підказками та отримувати бали за правильно виконані частини завдання. Навіть помилкова відповідь має допомагати зрозуміти наступний крок.

### Навчання у власному темпі

- Увесь навчальний контент доступний безкоштовно й без обов’язкової реєстрації.
- Обліковий запис дозволяє зберігати прогрес і продовжувати навчання з іншого пристрою.
- Вправи пристосовані для роботи зі смартфона та комп’ютера, зокрема з клавіатури.

**Важливо!** Проєкт призначений для навчання. Матеріали не є індивідуальними бухгалтерськими, податковими чи юридичними консультаціями; навчальні документи та кейси — вигадані.

---

## Local development: accounts and email

Requires JDK 25 and Docker Compose. From the repository root, start the local email catcher:

```bash
docker compose -f compose.mailpit.yaml up -d
./gradlew :backend:quarkusDev
```

Open [registration](http://localhost:8080/auth/register?language=uk) or [sign in](http://localhost:8080/auth/login?language=uk).
Captured confirmation emails appear in [Mailpit](http://localhost:8025); they are not delivered to real addresses.
Opening the emailed link displays a confirmation form; submitting it activates the account. Confirmation links expire after 24 hours.
The sign-in page links to [resending confirmation](http://localhost:8080/auth/resend-verification?language=uk).
A replacement invalidates the previous link and starts a fresh 24-hour lifetime. Sending is suppressed for 60 seconds
after the previous email; a delivery rejection preserves the previous token and permits an immediate retry.
Valid resend requests receive the same response for pending, confirmed and unknown addresses.
Passwords require at least 15 Unicode code points and at most 72 UTF-8 bytes. Accounts persist in the local `accounts.sqlite` file
in the backend's working directory; this file is ignored by Git and is not a build output.

```bash
./gradlew :backend:test
docker compose -f compose.mailpit.yaml down
```

Tests use MockMailbox and temporary SQLite databases, without a running SMTP service.
Resend requests are limited to 5 per normalized email and 20 per client IP in a rolling hour, including requests
for unknown addresses and requests during the sending cooldown. Exceeding either limit returns HTTP 429 with
`Retry-After`. Configure these defaults with `app.auth.resend-email-limit`, `app.auth.resend-ip-limit`,
`app.auth.resend-window` and `app.auth.resend-cooldown`. Quotas are held in memory per application instance
and reset on restart; confirmation tokens and delivery timestamps persist in SQLite.
The resend transaction holds the SQLite write lock during SMTP delivery to serialize token replacement with
confirmation and roll back on rejection. SMTP and database commit are not a distributed transaction;
delivery accepted by SMTP followed by a database commit failure requires a later resend.
Password recovery, limiting registration/sign-in requests, and saved learning progress are separate follow-ups.
Sign out clears this browser's authentication cookie; it does not revoke a copied cookie on another device.

Production requires `APP_DATABASE_PATH` (an absolute SQLite path on persistent local storage), `APP_PUBLIC_BASE_URL`
(the public HTTPS origin), `AUTH_COOKIE_KEY` (a secret of at least 16 characters, stable across restarts), and `MAIL_FROM`.
Set the standard `QUARKUS_MAILER_*` SMTP options for the provider selected before deployment.
If TLS terminates at a reverse proxy, configure Quarkus to trust forwarded HTTPS information only from that proxy
so authentication cookies receive the Secure flag. Production mail delivery and deployment configuration need separate verification.
