package com.stardust.modernmywe.portal

/**
 * JavaScript that drives the portal's own sign-in page inside the WebView.
 *
 * The page builds and signs every request itself. Nothing here knows a service path or a field of
 * the service API: the app only types into the page's own inputs, reads the choices the page offers,
 * presses the page's own button, and reads back what the page shows.
 *
 * The steps are separate on purpose. Typing and pressing in one turn raced the page's own re-render:
 * its Login button stays disabled until React has re-rendered with the typed values, so a click sent
 * in the same turn is swallowed and the attempt ends in a timeout with nothing on the wire.
 */
object LoginJs {

    private fun q(s: String): String = org.json.JSONObject.quote(s)

    /** Finds the service-number input, falling back from the known id to the visible labels. */
    private const val NUMBER_INPUT = """
  function vis(e) {
    if (!e) return false;
    if (e.offsetParent) return true;
    return !!(e.getClientRects && e.getClientRects().length);
  }
  function words(e) {
    return ((e.innerText || '') + ' ' + (e.value || '') + ' ' + (e.getAttribute('aria-label') || '') + ' ' + (e.placeholder || '')).toLowerCase();
  }
  function findNumber() {
    var u = document.getElementById('login_loginid_input_01');
    if (u) return u;
    // A renamed field, but only inside the form that also holds the password: a page that is not
    // the sign-in page can never hand back a field for the app to type a number into.
    if (!findPassword()) return null;
    var ins = document.querySelectorAll('input');
    for (var i = 0; i < ins.length; i++) {
      var s = words(ins[i]);
      if (vis(ins[i]) && ins[i].type !== 'password' && (s.indexOf('service') !== -1 || s.indexOf('number') !== -1 || s.indexOf('\u0631\u0642\u0645') !== -1)) return ins[i];
    }
    for (var j = 0; j < ins.length; j++) {
      if (vis(ins[j]) && ins[j].type !== 'password' && ins[j].type !== 'hidden') return ins[j];
    }
    return null;
  }
  function findPassword() {
    var w = document.getElementById('login_password_input_01');
    if (w) return w;
    var ins = document.querySelectorAll('input');
    for (var i = 0; i < ins.length; i++) { if (vis(ins[i]) && ins[i].type === 'password') return ins[i]; }
    return null;
  }
  /**
   * The sign-in page's own service-type control, and nothing else on the page.
   *
   * It is found by the name the page gives it, then by the words beside it. There is no "whatever
   * select is on the page" fallback: a signed-in page carries a line picker full of line numbers,
   * and reading that as a service type is how the sheet once offered two phone numbers instead of
   * WE OneHome, LandLine and Internet.
   */
  function findServiceInput() {
    var byId = document.getElementById('login_input_type_01');
    if (byId && byId.getAttribute('role') === 'combobox') return byId;
    var items = document.querySelectorAll('.ant-form-item');
    for (var i = 0; i < items.length; i++) {
      if (!/service\s*type|\u0646\u0648\u0639\s*\u0627\u0644\u062e\u062f\u0645\u0629/i.test(items[i].innerText || '')) continue;
      var c = items[i].querySelector('input[role=combobox]');
      if (c) return c;
    }
    return null;
  }
  function findService() {
    var i = findServiceInput();
    return i ? (i.closest('.ant-select') || i.parentElement) : null;
  }
  /** The open list that belongs to that control, through the id the page itself gives it. */
  function findServiceDropdown() {
    var i = findServiceInput();
    if (!i) return null;
    var id = i.getAttribute('aria-owns') || i.getAttribute('aria-controls');
    if (!id) return null;
    var list = document.getElementById(id);
    var dd = list ? list.closest('.ant-select-dropdown') : null;
    return dd && vis(dd) ? dd : null;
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
  function findLoginButton() {
    var labels = ['login', 'sign in', 'signin', 'log in', '\u062f\u062e\u0648\u0644', '\u062a\u0633\u062c\u064a\u0644'];
    var all = document.querySelectorAll('button, [role=button], input[type=submit]');
    for (var i = 0; i < all.length; i++) {
      if (!vis(all[i])) continue;
      var t = words(all[i]);
      for (var k = 0; k < labels.length; k++) { if (t.indexOf(labels[k]) !== -1) return all[i]; }
    }
    for (var j = 0; j < all.length; j++) {
      if (vis(all[j]) && String(all[j].className).indexOf('ant-btn-primary') !== -1) return all[j];
    }
    return null;
  }
"""

    /** Whether the page's own sign-in form is there to be filled right now. */
    val FORM = """
(function () {
$NUMBER_INPUT
  return JSON.stringify({ form: !!findNumber(), password: !!findPassword(), button: !!findLoginButton() });
})()
""".trimIndent()

    /** Types the service number into the page's own field. */
    fun setNumber(number: String): String = """
(function () {
$NUMBER_INPUT
  var u = findNumber();
  return JSON.stringify({ ok: setv(u, ${q(number)}), form: !!u });
})()
""".trimIndent()

    /** Types the password into the page's own field. */
    fun setPassword(password: String): String = """
(function () {
$NUMBER_INPUT
  var w = findPassword();
  return JSON.stringify({ ok: setv(w, ${q(password)}), form: !!w });
})()
""".trimIndent()

    /**
     * Presses the page's own Login button and reports whether it was actually pressable. The page
     * keeps the button disabled until it has re-rendered with the typed values, so the caller must
     * look at [enabled] and press again instead of assuming the click landed.
     */
    val PRESS = """
(function () {
$NUMBER_INPUT
  var btn = findLoginButton();
  if (!btn) return JSON.stringify({ btn: false, enabled: false, pressed: false });
  var enabled = !btn.disabled && btn.getAttribute('aria-disabled') !== 'true';
  if (enabled) btn.click();
  return JSON.stringify({ btn: true, enabled: enabled, pressed: enabled });
})()
""".trimIndent()

    /** Whether the page's Login button is there and pressable right now. */
    val BUTTON = """
(function () {
$NUMBER_INPUT
  var btn = findLoginButton();
  return JSON.stringify({ btn: !!btn, enabled: !!btn && !btn.disabled && btn.getAttribute('aria-disabled') !== 'true' });
})()
""".trimIndent()

    /**
     * Opens the service-type selector the page shows for a line that is not a mobile number.
     *
     * The list is not hardcoded here: the page owns it (WE OneHome, the landline, home internet),
     * so this only opens whatever selector the page itself rendered and leaves the reading to
     * [SERVICE_READ]. When the page shows no selector this reports found:false and the app carries
     * on with the number alone.
     */
    /** Whether the page has rendered a service-type selector yet. */
    val SERVICE_FIND = """
(function () {
$NUMBER_INPUT
  var sel = findService();
  return JSON.stringify({ found: !!findServiceInput(), current: sel ? (sel.innerText || '').trim().slice(0, 80) : '' });
})()
""".trimIndent()

    /**
     * Opens the service-type selector the page shows for a line that is not a mobile number.
     *
     * The list is not hardcoded here: the page owns it (WE OneHome, the landline, home internet),
     * so this only opens whatever selector the page itself rendered and leaves the reading to
     * [SERVICE_READ]. When the page shows no selector this reports found:false and the app carries
     * on with the number alone.
     */
    val SERVICE_OPEN = """
(function () {
$NUMBER_INPUT
  var sel = findService();
  if (!sel) return JSON.stringify({ found: false });
  var trigger = sel.querySelector('.ant-select-selector') || sel;
  trigger.click();
  var ev = document.createEvent('MouseEvents');
  ev.initMouseEvent('mousedown', true, true, window, 0, 0, 0, 0, 0, false, false, false, false, 0, null);
  trigger.dispatchEvent(ev);
  var search = sel.querySelector('input');
  if (search) { try { search.focus(); search.dispatchEvent(ev); } catch (e) { } }
  return JSON.stringify({ found: true, current: (sel.innerText || '').trim().slice(0, 80) });
})()
""".trimIndent()

    /**
     * Reads the options the page is offering in its open service-type list, in the page's own words
     * and order, so the app can show exactly what my.te.eg shows.
     */
    val SERVICE_READ = """
(function () {
$NUMBER_INPUT
  function vis(e) {
    if (!e) return false;
    if (e.offsetParent) return true;
    return !!(e.getClientRects && e.getClientRects().length);
  }
  var out = [], seen = {};
  function add(t) {
    t = (t || '').replace(/\s+/g, ' ').trim();
    if (!t || seen[t]) return;
    seen[t] = 1; out.push(t);
  }
  // Only the list that belongs to the service-type control. The page also keeps a hidden listbox
  // of its own codes (CONVERGENT, FV), and other pages keep dropdowns full of line numbers;
  // neither of those is a service type.
  var dd = findServiceDropdown();
  var opts = dd ? dd.querySelectorAll('.ant-select-item-option') : [];
  for (var i = 0; i < opts.length; i++) { if (vis(opts[i])) add(opts[i].innerText); }
  return JSON.stringify({ options: out });
})()
""".trimIndent()

    /** Picks the option whose own words the user chose, then closes the list. */
    fun serviceChoose(label: String): String = """
(function () {
$NUMBER_INPUT
  function vis(e) {
    if (!e) return false;
    if (e.offsetParent) return true;
    return !!(e.getClientRects && e.getClientRects().length);
  }
  var want = ${q(label)}.replace(/\s+/g, ' ').trim();
  var dd = findServiceDropdown();
  var opts = dd ? dd.querySelectorAll('.ant-select-item-option') : [];
  for (var i = 0; i < opts.length; i++) {
    if (!vis(opts[i])) continue;
    var t = (opts[i].innerText || '').replace(/\s+/g, ' ').trim();
    if (t === want || t.indexOf(want) !== -1) {
      opts[i].click();
      return JSON.stringify({ picked: true, text: t });
    }
  }
  return JSON.stringify({ picked: false });
})()
""".trimIndent()

    /**
     * Reports what the page currently shows: the sign-in inputs, an open verification dialog with
     * its image, the page's own error line, and whether the account page has been reached.
     */
    val PROBE = """
(function () {
  function vis(e) {
    if (!e) return false;
    if (e.offsetParent) return true;
    return !!(e.getClientRects && e.getClientRects().length);
  }
  var out = { url: location.href, inputs: false, form: false, modal: false, img: '', imgUrl: '', code: false, ok: false, err: '', submitted: false };
  var u = document.getElementById('login_loginid_input_01');
  out.inputs = vis(u);
  var allIns = document.querySelectorAll('input');
  for (var i = 0; i < allIns.length; i++) { if (vis(allIns[i])) { out.form = true; break; } }
  var modal = document.querySelector('.ant-modal-content') || document.querySelector('.ant-modal');
  out.modal = vis(modal);
  var scope = modal && vis(modal) ? modal : document.body;
  // The verification picture. Its address has changed between builds, so the page is not asked
  // for a name: the picture is picked by where it sits and how big it is, and its own drawing is
  // copied out through a canvas, which works whatever the address looks like.
  var inModal = !!(modal && vis(modal));
  var imgs = scope.querySelectorAll('img'), best = null, bestScore = -1;
  for (var i = 0; i < imgs.length; i++) {
    var im = imgs[i], s = im.src || '';
    if (!vis(im) || im.width < 60 || im.height < 20) continue;
    var name = String(im.className || '') + ' ' + String(im.alt || '') + ' ' + String(im.id || '');
    if (/logo|avatar|brand|banner|icon/i.test(name)) continue;
    var looks = /captcha|verify|imgcode|kaptcha|rand|getimage|image/i.test(s) || s.indexOf('data:image') === 0 || s.indexOf('blob:') === 0;
    if (!looks && !inModal) continue;
    var score = im.width * im.height;
    if (s.indexOf('data:image') === 0) score += 1e9; else if (looks) score += 1e8; else score += 1e7;
    if (score > bestScore) { bestScore = score; best = im; }
  }
  if (best) {
    var bsrc = best.src || '';
    if (bsrc.indexOf('data:image') === 0) out.img = bsrc;
    else {
      try {
        var cv = document.createElement('canvas');
        cv.width = best.naturalWidth || best.width;
        cv.height = best.naturalHeight || best.height;
        cv.getContext('2d').drawImage(best, 0, 0);
        out.img = cv.toDataURL('image/png');
      } catch (e) { out.img = ''; }
      if (!out.img) out.imgUrl = bsrc;
    }
  }
  var ins = scope.querySelectorAll('input');
  for (var j = 0; j < ins.length; j++) {
    if (ins[j].type !== 'password' && vis(ins[j])) out.code = true;
  }
  var bs = scope.querySelectorAll('button');
  for (var k = 0; k < bs.length; k++) {
    if (vis(bs[k]) && String(bs[k].className).indexOf('ant-btn-primary') !== -1) out.ok = true;
  }
  // The page's own error line. Only an error element is read as a refusal: Ant Design's message,
  // alert, notification and modal containers also hold loading, info and success notices, and a
  // sign-in that really authenticated while one of those was on screen was reported as refused.
  var e = document.querySelector('.ant-form-item-explain-error, .ant-message-error, .ant-alert-error, .ant-notification-notice-error, .ant-alert-error .ant-alert-message');
  if (vis(e)) out.err = (e.innerText || '').trim().slice(0, 200);
  if (!out.err) {
    var words = /(incorrect|invalid|wrong|not match|failed|error|\u062e\u0637\u0623|\u063a\u064a\u0631 \u0635\u062d\u064a\u062d|\u0645\u0634 \u0635\u062d\u064a\u062d|\u0641\u0634\u0644)/i;
    var scopes = document.querySelectorAll('.ant-message, .ant-notification, .ant-alert, .ant-form-item-explain-error, .ant-modal-body, [role=alert]');
    for (var s = 0; s < scopes.length && !out.err; s++) {
      var scope = scopes[s];
      if (!vis(scope)) continue;
      if (scope.closest && scope.closest('footer, nav')) continue;
      // A success, a loading spinner and an info line are not refusals, whatever words they carry.
      if (scope.querySelector && scope.querySelector('.ant-message-success, .ant-message-loading, .ant-message-info, .ant-notification-notice-success, .ant-notification-notice-info')) continue;
      if (/ant-message-success|ant-message-loading|ant-message-info/.test(String(scope.className || ''))) continue;
      var lines = (scope.innerText || '').split('\n');
      for (var m = lines.length - 1; m >= 0; m--) {
        var line = (lines[m] || '').trim();
        if (line.length > 4 && line.length < 160 && words.test(line)) { out.err = line; break; }
      }
    }
  }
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
  function vis(e) {
    if (!e) return false;
    if (e.offsetParent) return true;
    return !!(e.getClientRects && e.getClientRects().length);
  }
  var out = { url: location.href, inputs: [], buttons: [], selects: [], imgs: 0 };
  var ins = document.querySelectorAll('input');
  for (var i = 0; i < ins.length; i++) {
    if (vis(ins[i])) out.inputs.push({ id: ins[i].id, type: ins[i].type, ph: ins[i].placeholder });
  }
  var bs = document.querySelectorAll('button');
  for (var j = 0; j < bs.length; j++) {
    if (vis(bs[j])) out.buttons.push((bs[j].innerText || '').trim().slice(0, 24));
  }
  var ss = document.querySelectorAll('.ant-select, select');
  for (var k = 0; k < ss.length; k++) { if (vis(ss[k])) out.selects.push((ss[k].innerText || '').trim().slice(0, 40)); }
  var ims = document.querySelectorAll('img');
  for (var m = 0; m < ims.length; m++) { if (vis(ims[m]) && ims[m].width >= 60) out.imgs++; }
  return JSON.stringify(out);
})()
""".trimIndent()
}
