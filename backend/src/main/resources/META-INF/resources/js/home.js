import { messages } from './home-copy.js';

const preferenceKey = 'ichderbuchhalter.language';
const languagePicker = document.querySelector('#site-language');
let language;

function initialLanguage() {
  const requested = new URL(location.href).searchParams.get('lang');
  const saved = localStorage.getItem(preferenceKey);
  const browserLanguages = navigator.languages.map((locale) => locale.split('-')[0]);
  return [requested, saved, ...browserLanguages, 'uk']
    .find((candidate) => Object.hasOwn(messages, candidate));
}

function translatePage() {
  const copy = messages[language];
  document.querySelectorAll('[data-i18n]').forEach((element) => {
    element.textContent = copy[element.dataset.i18n];
  });
  document.querySelectorAll('[data-i18n-aria]').forEach((element) => {
    element.setAttribute('aria-label', copy[element.dataset.i18nAria]);
  });
  document.title = copy.title;
  document.querySelector('[data-auth-login]').href = `/auth/login?language=${language}`;
  document.querySelector('meta[name="description"]').content = copy.description;
  const germanCourseAction = document.querySelector('[data-course="de"] .course-action');
  germanCourseAction.textContent = language === 'en' ? copy.chooseCourseLanguage : copy.program;
  document.querySelectorAll('[data-course]').forEach((link) => {
    const track = link.dataset.course;
    const saved = localStorage.getItem(`ichderbuchhalter.course.${track}.language`);
    const courseLanguage = track === 'de' && language === 'en' && ['de', 'uk'].includes(saved)
      ? saved : language;
    link.href = `/courses/${track}?lang=${courseLanguage}`;
  });
}

function formatExample() {
  const format = new Intl.NumberFormat(language, { style: 'currency', currency: 'EUR' });
  document.querySelectorAll('[data-amount]').forEach((element) => {
    element.textContent = format.format(BigInt(element.dataset.amount));
  });
}

function setLanguage(nextLanguage) {
  language = nextLanguage;
  document.documentElement.lang = language;
  languagePicker.value = language;
  localStorage.setItem(preferenceKey, language);
  const url = new URL(location.href);
  url.searchParams.set('lang', language);
  history.replaceState(null, '', url);
  translatePage();
  formatExample();
}

languagePicker.addEventListener('change', () => setLanguage(languagePicker.value));
document.querySelector('.explain-button').addEventListener('click', (event) => {
  const button = event.currentTarget;
  const expanded = button.getAttribute('aria-expanded') === 'true';
  button.setAttribute('aria-expanded', String(!expanded));
  button.querySelector('.explain-icon').textContent = expanded ? '+' : '−';
  document.querySelector('#example-explanation').hidden = expanded;
});

setLanguage(initialLanguage());
