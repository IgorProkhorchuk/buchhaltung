async function rateLimitMessage(response) {
  const page = new DOMParser().parseFromString(await response.text(), 'text/html');
  return page.querySelector('[role="status"]').textContent;
}

for (const form of document.querySelectorAll('[data-login], [data-logout]')) {
  const error = form.querySelector('[data-error]');
  const defaultError = error.textContent;
  form.addEventListener('submit', async event => {
    event.preventDefault();
    const button = form.querySelector('button');
    error.textContent = defaultError;
    button.disabled = true;
    error.hidden = true;
    try {
      const response = await fetch(form.action, {
        method: 'POST',
        body: new URLSearchParams(new FormData(form)),
        credentials: 'same-origin',
        redirect: 'error',
      });
      if (!response.ok) {
        if (response.status === 429) error.textContent = await rateLimitMessage(response);
        error.hidden = false;
        return;
      }
      const destination = form.hasAttribute('data-login') ? 'account' : 'login';
      location.assign(`/auth/${destination}?language=${encodeURIComponent(form.dataset.language)}`);
    } catch {
      error.hidden = false;
    } finally {
      button.disabled = false;
    }
  });
}
