/* Builds the WhatsApp link for the booking form. Nothing is sent from this page: the link opens WhatsApp with the message ready. */
(function () {
  var D = JSON.parse(document.getElementById('book-data').textContent), f = document.getElementById('book'), a = document.getElementById('bk-send');
  function build() {
    var svc = (f.querySelector('input[name=svc]:checked') || {}).value, s = D.services.find(function (x) { return x.k === svc; }) || D.services[0];
    var msg = 'Hello, I would like to request: ' + s.name + '.' + (f['bk-name'] && f['bk-name'].value ? '\nName: ' + f['bk-name'].value : '') + (document.getElementById('bk-day').value ? '\nPreferred day: ' + document.getElementById('bk-day').value : '') + (document.getElementById('bk-time').value ? '\nPreferred time (India time): ' + document.getElementById('bk-time').value : '');
    a.href = 'https://wa.me/919301034842?text=' + encodeURIComponent(msg);
  }
  f.addEventListener('input', build); f.addEventListener('change', build); build();
})();
