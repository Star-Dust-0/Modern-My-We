package com.stardust.modernmywe.portal

/**
 * JavaScript that drives the portal's own sign-in page inside the WebView.
 *
 * The page builds and signs every request itself. Nothing here knows a service path or a field of
 * the service API: the app only types into the page's own inputs, presses the page's own button,
 * and reads back what the page shows. The captcha image is read from the page and drawn natively.
 */
object LoginJs {

    private fun q(s: String): String = org.json.JSONObject.quote(s)

    /**
     * Types the line number and password into the page and presses its Login button.
     *
     * The selectors fall back from the ids the portal is known to use to the placeholder and the
     * button's own words in English or Arabic, so a re-labelled form still gets filled. The result
     * says whether a form was found at all; when it was not, the app offers the site itself.
     */
    fun fill(number: String, password: String): String = """
(function () {
  var n = ${q(number)}, p = ${q(password)};
  function vis(e) { return !!(e && e.offsetParent); }
  function words(e) {
    return ((e.innerText || '') + ' ' + (e.value || '') + ' ' + (e.getAttribute('aria-label') || '') + ' ' + (e.placeholder || '')).toLowerCase();
  }
  function setv(el, v) {
    if (!el) return false;
    var proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
    var d = Object.getOwnPropertyDescriptor(proto, 'value');
    if (d && d.set) d.set.call(el, v); else el.value = v;
    el.dispatchEvent(new Event('input', { bubbles: true }));
    el.dispatchEvent(new Event('change', { bubbles: true }));
    el.dispatchEvent(new Event('blur', { bubbles: true }));
    return el.value === v;
  }
  var ins = document.querySelectorAll('input');
  var u = document.getElementById('login_loginid_input_01');
  var w = document.getElementById('login_password_input_01');
  if (!u) {
    for (var i = 0; i < ins.length; i++) {
      var s = words(ins[i]);
      if (vis(ins[i]) && ins[i].type !== 'password' && (s.indexOf('service') !== -1 || s.indexOf('number') !== -1 || s.indexOf('\u0631\u0642\u0645') !== -1)) { u = ins[i]; break; }
    }
  }
  if (!u) {
    for (var i = 0; i < ins.length; i++) {
      if (vis(ins[i]) && ins[i].type !== 'password' && ins[i].type !== 'hidden') { u = ins[i]; break; }
    }
  }
  if (!w) {
    for (var i = 0; i < ins.length; i++) { if (vis(ins[i]) && ins[i].type === 'password') { w = ins[i]; break; } }
  }
  var okU = setv(u, n), okP = setv(w, p);
  var labels = ['login', 'sign in', 'signin', 'log in', '\u062f\u062e\u0648\u0644', '\u062a\u0633\u062c\u064a\u0644'];
  var btn = null, all = document.querySelectorAll('button, [role=button], input[type=submit]');
  for (var i = 0; i < all.length && !btn; i++) {
    if (!vis(all[i])) continue;
    var t = words(all[i]);
    for (var k = 0; k < labels.length; k++) { if (t.indexOf(labels[k]) !== -1) { btn = all[i]; break; } }
  }
  if (!btn) {
    for (var i = 0; i < all.length; i++) {
      if (vis(all[i]) && String(all[i].className).indexOf('ant-btn-primary') !== -1) { btn = all[i]; break; }
    }
  }
  if (btn) btn.click();
  return JSON.stringify({ u: okU, p: okP, btn: !!btn, form: !!(u || w) });
})()
""".trimIndent()

    /**
     * Reports what the page currently shows: the sign-in inputs, an open verification dialog with
     * its image, the page's own error line, and whether the account page has been reached.
     */
    val PROBE = """
(function () {
  function vis(e) { return !!(e && e.offsetParent); }
  var out = { url: location.href, inputs: false, form: false, modal: false, img: '', imgUrl: '', code: false, ok: false, err: '' };
  var u = document.getElementById('login_loginid_input_01');
  out.inputs = vis(u);
  var allIns = document.querySelectorAll('input');
  for (var i = 0; i < allIns.length; i++) { if (vis(allIns[i])) { out.form = true; break; } }
  var modal = document.querySelector('.ant-modal-content') || document.querySelector('.ant-modal');
  out.modal = vis(modal);
  var scope = modal && vis(modal) ? modal : document.body;
  var imgs = scope.querySelectorAll('img'), best = null;
  for (var i = 0; i < imgs.length; i++) {
    var im = imgs[i], s = im.src || '';
    if (!vis(im) || im.width < 60) continue;
    if (s.indexOf('data:image') === 0) { best = im; break; }
    if (s.indexOf('captcha') !== -1) best = im;
  }
  if (best) {
    if ((best.src || '').indexOf('data:image') === 0) out.img = best.src; else out.imgUrl = best.src;
  }
  var ins = scope.querySelectorAll('input');
  for (var j = 0; j < ins.length; j++) {
    if (ins[j].type !== 'password' && vis(ins[j])) out.code = true;
  }
  var bs = scope.querySelectorAll('button');
  for (var k = 0; k < bs.length; k++) {
    if (vis(bs[k]) && String(bs[k].className).indexOf('ant-btn-primary') !== -1) out.ok = true;
  }
  var e = document.querySelector('.ant-form-item-explain-error, .ant-message-error, [class*=error_tip], [class*=errorMsg], [class*=error_info]');
  if (vis(e)) out.err = (e.innerText || '').trim().slice(0, 200);
  return JSON.stringify(out);
})()
""".trimIndent()

    /** Types the code the user read from the image into the page's own dialog and confirms it. */
    fun submitCaptcha(code: String): String = """
(function () {
  var c = ${q(code)};
  var modal = document.querySelector('.ant-modal-content') || document.querySelector('.ant-modal') || document.body;
  var inp = null, ins = modal.querySelectorAll('input');
  for (var i = 0; i < ins.length; i++) {
    if (ins[i].type !== 'password' && ins[i].offsetParent) { inp = ins[i]; break; }
  }
  if (!inp) return JSON.stringify({ input: false, btn: false });
  var d = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value');
  if (d && d.set) d.set.call(inp, c); else inp.value = c;
  inp.dispatchEvent(new Event('input', { bubbles: true }));
  inp.dispatchEvent(new Event('change', { bubbles: true }));
  var btn = null, bs = modal.querySelectorAll('button');
  for (var k = 0; k < bs.length; k++) {
    if (bs[k].offsetParent && String(bs[k].className).indexOf('ant-btn-primary') !== -1) { btn = bs[k]; break; }
  }
  if (btn) btn.click();
  return JSON.stringify({ input: true, btn: !!btn });
})()
""".trimIndent()

    /** Asks the page for a fresh image, using whatever refresh control it offers. */
    val REFRESH = """
(function () {
  var modal = document.querySelector('.ant-modal-content') || document.querySelector('.ant-modal');
  if (modal) {
    var ic = modal.querySelector('[class*=refresh], [class*=reload], .anticon-reload, .anticon-sync');
    if (ic) { ic.click(); return 'refresh-control'; }
    var im = modal.querySelector('img');
    if (im) { im.click(); return 'image'; }
    var close = modal.querySelector('.ant-modal-close');
    if (close) { close.click(); return 'closed'; }
  }
  return 'none';
})()
""".trimIndent()

    /** Debug only: names of the visible inputs and buttons, so a mismatch can be diagnosed. */
    val SHAPE = """
(function () {
  function vis(e) { return !!(e && e.offsetParent); }
  var out = { url: location.href, inputs: [], buttons: [], imgs: 0 };
  var ins = document.querySelectorAll('input');
  for (var i = 0; i < ins.length; i++) {
    if (vis(ins[i])) out.inputs.push({ id: ins[i].id, type: ins[i].type, ph: ins[i].placeholder });
  }
  var bs = document.querySelectorAll('button');
  for (var j = 0; j < bs.length; j++) {
    if (vis(bs[j])) out.buttons.push((bs[j].innerText || '').trim().slice(0, 24));
  }
  var ims = document.querySelectorAll('img');
  for (var k = 0; k < ims.length; k++) { if (vis(ims[k]) && ims[k].width >= 60) out.imgs++; }
  return JSON.stringify(out);
})()
""".trimIndent()
}
