package org.ichderbuchhalter.auth.localization

data class AuthCopy(
    val language: String,
    val registerTitle: String,
    val loginTitle: String,
    val verifyTitle: String,
    val accountTitle: String,
    val email: String,
    val password: String,
    val passwordHelp: String,
    val register: String,
    val login: String,
    val verify: String,
    val logout: String,
    val home: String,
    val accepted: String,
    val confirmed: String,
    val invalid: String,
    val invalidToken: String,
    val unavailable: String,
    val loginError: String,
    val confirmMail: String,
    val ignoreMail: String,
    val resendTitle: String,
    val resend: String,
    val invalidEmail: String,
    val tooManyRequests: String,
) {
    companion object {
        fun forLanguage(language: String): AuthCopy = when (language) {
            "de" -> german
            "en" -> english
            else -> ukrainian
        }

        private val ukrainian = AuthCopy(
            language = "uk", registerTitle = "Створити обліковий запис", loginTitle = "Вхід",
            verifyTitle = "Підтвердження email", accountTitle = "Обліковий запис",
            email = "Email", password = "Пароль", passwordHelp = "Щонайменше 15 символів, не більше 72 байтів UTF-8.",
            register = "Зареєструватися", login = "Увійти", verify = "Підтвердити email", logout = "Вийти",
            home = "До навчання", accepted = "Якщо адреса потребує підтвердження, ми надіслали лист із посиланням.",
            confirmed = "Email підтверджено. Тепер можна увійти.",
            invalid = "Перевірте адресу email та вимоги до пароля.",
            invalidToken = "Посилання недійсне, вже використане або строк його дії минув.",
            unavailable = "Не вдалося надіслати лист. Спробуйте зареєструватися пізніше.",
            loginError = "Не вдалося увійти. Перевірте email, пароль і підтвердження адреси.",
            confirmMail = "Підтвердьте email для Ich, der Buchhalter за посиланням нижче.",
            ignoreMail = "Якщо ви не реєструвалися, проігноруйте цей лист.",
            resendTitle = "Повторне підтвердження email", resend = "Надіслати підтвердження ще раз",
            invalidEmail = "Перевірте адресу email.",
            tooManyRequests = "Забагато запитів. Спробуйте пізніше.",
        )
        private val german = AuthCopy(
            language = "de", registerTitle = "Konto erstellen", loginTitle = "Anmeldung",
            verifyTitle = "E-Mail bestätigen", accountTitle = "Benutzerkonto",
            email = "E-Mail", password = "Passwort", passwordHelp = "Mindestens 15 Zeichen, höchstens 72 UTF-8-Bytes.",
            register = "Registrieren", login = "Anmelden", verify = "E-Mail bestätigen", logout = "Abmelden",
            home = "Zum Lernen", accepted = "Falls eine Bestätigung erforderlich ist, haben wir einen Link per E-Mail gesendet.",
            confirmed = "Ihre E-Mail-Adresse wurde bestätigt. Sie können sich jetzt anmelden.",
            invalid = "Prüfen Sie die E-Mail-Adresse und die Passwortanforderungen.",
            invalidToken = "Der Link ist ungültig, wurde bereits verwendet oder ist abgelaufen.",
            unavailable = "Die E-Mail konnte nicht gesendet werden. Versuchen Sie die Registrierung später erneut.",
            loginError = "Anmeldung fehlgeschlagen. Prüfen Sie E-Mail, Passwort und die Bestätigung Ihrer Adresse.",
            confirmMail = "Bestätigen Sie Ihre E-Mail-Adresse für Ich, der Buchhalter über den folgenden Link.",
            ignoreMail = "Wenn Sie sich nicht registriert haben, ignorieren Sie diese Nachricht.",
            resendTitle = "E-Mail-Bestätigung erneut senden", resend = "Bestätigung erneut senden",
            invalidEmail = "Prüfen Sie die E-Mail-Adresse.",
            tooManyRequests = "Zu viele Anfragen. Versuchen Sie es später erneut.",
        )
        private val english = AuthCopy(
            language = "en", registerTitle = "Create an account", loginTitle = "Sign in",
            verifyTitle = "Confirm your email", accountTitle = "Your account",
            email = "Email", password = "Password", passwordHelp = "At least 15 characters, at most 72 UTF-8 bytes.",
            register = "Register", login = "Sign in", verify = "Confirm email", logout = "Sign out",
            home = "Start learning", accepted = "If this address needs confirmation, we have sent an email with a link.",
            confirmed = "Your email is confirmed. You can now sign in.",
            invalid = "Check your email address and the password requirements.",
            invalidToken = "This link is invalid, has already been used, or has expired.",
            unavailable = "The email could not be sent. Please try registering again later.",
            loginError = "Sign-in failed. Check your email, password and email confirmation.",
            confirmMail = "Confirm your email for Ich, der Buchhalter using the link below.",
            ignoreMail = "If you did not register, ignore this email.",
            resendTitle = "Resend email confirmation", resend = "Resend confirmation",
            invalidEmail = "Check your email address.",
            tooManyRequests = "Too many requests. Please try again later.",
        )
    }
}
