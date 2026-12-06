(function () {
  'use strict';

  window.__swBack = function () {
    var modals = ['calcModal', 'reasonSheetModal', 'confirmModal',
                  'editTxModal', 'billViewerModal', 'categoryModal'];
    var anyOpen = modals.some(function (id) {
      var el = document.getElementById(id);
      return el && !el.classList.contains('hidden');
    });
    if (anyOpen) {
      document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
      return 'handled';
    }
    var active = document.querySelector('.nav-btn.nav-active');
    if (active && active.dataset.page !== 'expense') {
      var home = document.querySelector('.nav-btn[data-page="expense"]');
      if (home) home.click();
      return 'handled';
    }
    return 'exit';
  };

  var style = document.createElement('style');
  style.textContent =
    'nav[aria-label="Bottom navigation"]{transition:bottom .22s ease,opacity .22s ease}' +
    'body.kb-open nav[aria-label="Bottom navigation"]{bottom:-6rem;opacity:0;pointer-events:none}';
  document.head.appendChild(style);

  var tag = function (e) { return /^(INPUT|TEXTAREA|SELECT)$/.test(e.target.tagName); };
  document.addEventListener('focusin', function (e) {
    if (tag(e)) document.body.classList.add('kb-open');
  });
  document.addEventListener('focusout', function (e) {
    if (tag(e)) document.body.classList.remove('kb-open');
  });
})();
