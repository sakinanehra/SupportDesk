// Runs before the page paints (loaded in <head>). Applies the saved theme (default: light).
(function () {
  var root = document.documentElement;
  var theme = 'light';
  try {
    var saved = localStorage.getItem('sd-theme');
    if (saved === 'dark' || saved === 'light') theme = saved;
  } catch (e) { /* storage blocked: stay on the default */ }
  root.setAttribute('data-theme', theme);
  root.classList.add('js'); // entrance animations only run when JavaScript is available
})();
