// /live (issue #94): a filter applies as soon as it changes, and the list refreshes every minute, but never while
// you're typing a search, never in a background tab, and never over a change you haven't applied yet. Without
// JavaScript, the "Show jobs" button and the browser's reload do the same. Served from this site, so the CSP holds.
(() => {
  const form = document.querySelector('.filter-bar');
  let unsaved = false;
  if (form) {
    form.querySelectorAll('select').forEach(select => select.addEventListener('change', () => form.submit()));
    form.addEventListener('input', event => {
      if (event.target.name === 'q') {
        unsaved = true;
      }
    });
  }
  setInterval(() => {
    const typing = form !== null && form.contains(document.activeElement);
    if (!unsaved && !typing && document.visibilityState === 'visible') {
      location.reload();
    }
  }, 60000);
})();
