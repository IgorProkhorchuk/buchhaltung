const { track, language, supported } = document.body.dataset;

if (supported === 'true') {
  localStorage.setItem(`ichderbuchhalter.course.${track}.language`, language);
}
