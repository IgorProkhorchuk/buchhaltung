for (const form of document.querySelectorAll('[data-login], [data-logout]')) {
  form.addEventListener('submit', async event => {
    event.preventDefault();
    const button = form.querySelector('button');
    const error = form.querySelector('[data-error]');
    button.disabled = true;
    error.hidden = true;
    try {
      const response = await fetch(form.action, {
        method: 'POST',
        body: new URLSearchParams(new FormData(form)),
        credentials: 'same-origin',
        redirect: 'error',
      });
      if (!response.ok) throw new Error('Authentication request failed');
      const destination = form.hasAttribute('data-login') ? 'account' : 'login';
      location.assign(`/auth/${destination}?language=${encodeURIComponent(form.dataset.language)}`);
    } catch {
      error.hidden = false;
    } finally {
      button.disabled = false;
    }
  });
}
