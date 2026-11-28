import { messages, courseModules } from './home-copy.js';

const languageNames = { uk: 'Українська', de: 'Deutsch', en: 'English' };
const preferenceKey = 'ichderbuchhalter.language';
const languagePicker = document.querySelector('#site-language');
const dialog = document.querySelector('#course-dialog');
const courseLanguage = document.querySelector('#course-language');
let language;
let activeCourse;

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
  document.querySelector('meta[name="description"]').content = copy.description;
  const germanCourseAction = document.querySelector('[data-course="de"] .course-action');
  germanCourseAction.textContent = language === 'en' ? copy.chooseCourseLanguage : copy.program;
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
  if (dialog.open) renderCourse();
}

function renderCourseLanguages(supported) {
  const options = supported.map((locale) => {
    const option = new Option(languageNames[locale], locale);
    option.lang = locale;
    return option;
  });
  if (!supported.includes(language)) {
    const prompt = new Option(messages[language].languagePrompt, '');
    prompt.disabled = true;
    options.unshift(prompt);
  }
  courseLanguage.replaceChildren(...options);
  courseLanguage.value = supported.includes(language) ? language : '';
}

function renderCourse() {
  const modules = courseModules[activeCourse][language];
  document.querySelector('#dialog-title').textContent = messages[language][`${activeCourse}Title`];
  renderCourseLanguages(Object.keys(courseModules[activeCourse]));
  document.querySelector('#course-language-notice').hidden = Boolean(modules);
  document.querySelector('#course-syllabus').hidden = !modules;
  document.querySelector('#course-modules').replaceChildren(...(modules ?? []).map((title) => {
    const item = document.createElement('li');
    item.textContent = title;
    return item;
  }));
}

languagePicker.addEventListener('change', () => setLanguage(languagePicker.value));
courseLanguage.addEventListener('change', () => setLanguage(courseLanguage.value));

document.querySelectorAll('[data-course]').forEach((button) => {
  button.addEventListener('click', () => {
    activeCourse = button.dataset.course;
    renderCourse();
    dialog.showModal();
  });
});

document.querySelector('.dialog-close').addEventListener('click', () => dialog.close());

document.querySelector('.explain-button').addEventListener('click', (event) => {
  const button = event.currentTarget;
  const expanded = button.getAttribute('aria-expanded') === 'true';
  button.setAttribute('aria-expanded', String(!expanded));
  button.querySelector('.explain-icon').textContent = expanded ? '+' : '−';
  document.querySelector('#example-explanation').hidden = expanded;
});

setLanguage(initialLanguage());
