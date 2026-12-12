<%@ page contentType="text/html;charset=UTF-8" import="com.lux.provisioner.*,java.util.*" %>
<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Client Provisioner</title>
<style>
:root{--navy:#1b3a5c;--gold:#c9a84c}
[hidden]{display:none!important}
body{font-family:system-ui,Segoe UI,sans-serif;margin:0;background:#f4f6f8;color:#1a2332}
header{background:var(--navy);color:#fff;padding:14px 28px;display:flex;gap:16px;align-items:center;flex-wrap:wrap}
header h1{margin:0;font-size:19px;flex:1}
header button{background:#ffffff22;color:#fff;border:1px solid #ffffff55;padding:7px 12px;border-radius:6px;cursor:pointer}
nav.tabs{display:flex;gap:6px;flex-wrap:wrap;padding:12px 28px;background:#fff;border-bottom:1px solid #dde3ea;position:sticky;top:0;z-index:5}
.tab{border:1px solid #c7cfd9;background:#fff;border-radius:999px;padding:6px 14px;font-size:13px;cursor:pointer}
.tab.on{background:var(--navy);color:#fff;border-color:var(--navy)}
main{max-width:1000px;margin:20px auto;padding:0 20px 60px}
h2{color:var(--navy);margin:0 0 6px}p.lead{color:#556;margin:0 0 16px}
.g{display:grid;grid-template-columns:repeat(auto-fit,minmax(280px,1fr));gap:14px;margin-bottom:16px}
.fld label,.lbl{display:block;font-size:12px;font-weight:600;text-transform:uppercase;color:#556;margin-bottom:4px}
input,textarea{width:100%;padding:9px;border:1px solid #c7cfd9;border-radius:6px;box-sizing:border-box;font:inherit;font-size:14px}
.tr{display:flex;gap:6px;align-items:flex-start;margin-top:5px}.tr span{background:var(--navy);color:#fff;font-size:10px;font-weight:700;border-radius:4px;padding:6px 6px;margin-top:2px}
.rowset{background:#fff;border:1px solid #dde3ea;border-radius:10px;padding:12px}.rowset h4{margin:0 0 8px;color:var(--navy);font-size:13px}
.box{background:#fff;border:1px solid #dde3ea;border-radius:10px;padding:14px 18px;margin-bottom:16px}
.pal{display:flex;flex-wrap:wrap;gap:10px;margin-bottom:14px}
.pal label{display:flex;align-items:center;gap:8px;border:1px solid #c7cfd9;border-radius:8px;padding:8px 12px;font-size:14px;background:#fff;cursor:pointer}
.pal input{width:auto;margin:0}.sw{width:18px;height:18px;border-radius:4px;border:1px solid #0003}
.chk{display:flex;gap:10px;align-items:flex-start;padding:7px 0;border-bottom:1px solid #eef1f5}.chk input{width:auto;margin-top:4px}
.chk small{display:block;color:#667}
details{background:#fff;border:1px solid #dde3ea;border-radius:10px;padding:10px 16px;margin-bottom:16px}summary{cursor:pointer;font-weight:600;color:var(--navy)}
table.nav{width:100%;border-collapse:collapse;margin-top:10px}table.nav td{padding:3px;vertical-align:top;font-size:12px}table.nav td.k{width:20%;color:#667;word-break:break-all}
.foot{display:flex;justify-content:space-between;margin-top:20px}
button.b{padding:11px 22px;border:0;border-radius:8px;font-weight:700;cursor:pointer}
.pri{background:var(--gold)}.sec{background:var(--navy);color:#fff}.ghost{background:#e5e9ef}button:disabled{opacity:.4;cursor:default}
.msg{padding:8px 12px;border-radius:6px;margin:6px 0;font-size:14px}.ERROR{background:#fde8ea;color:#8b0016}.WARN{background:#fff6dc;color:#6b5200}.OK{background:#e4f6ea;color:#0b5a2a}
pre{background:#0f1b2d;color:#e8e2cf;padding:16px;border-radius:10px;overflow:auto;font-size:13px;white-space:pre-wrap}
</style></head><body>
<header><h1>Client Provisioner</h1>
<button type="button" id="imp">Import existing client.properties</button>
<button type="button" id="clr">Clear saved form</button>
<input type="file" id="file" accept=".properties,.txt" hidden></header>
<nav class="tabs" id="tabs"></nav>

<main><form id="f" method="post" action="<%= request.getContextPath() %>/provision" onsubmit="return false">
<div class="box"><span class="lbl">Operation</span>
<div class="chk"><input type="radio" name="operationMode" id="mode_new" value="NEW_CLIENT" checked><label for="mode_new">New client<small>Create the normal new-client setup package.</small></label></div>
<div class="chk"><input type="radio" name="operationMode" id="mode_update" value="UPDATE_EXISTING"><label for="mode_update">Update existing client<small>Generate the build-only existing-client updater. Existing database, datasource and deployment are not provisioned by this updater.</small></label></div>
</div>

<section class="step" data-step="1" data-title="Business &amp; agent">
<h2>Business &amp; agent</h2><p class="lead">Who the site is for. Fields marked * are required.</p>
<%= Ui.fields(Catalog.BUSINESS) %><%= Ui.fields(Catalog.AGENT) %>
<div class="box"><span class="lbl">Service regions</span>
<div class="chk"><input type="checkbox" name="region.dc" id="rg_dc"><label for="rg_dc">Washington DC</label></div>
<div class="chk"><input type="checkbox" name="region.md" id="rg_md"><label for="rg_md">Maryland</label></div>
<div class="chk"><input type="checkbox" name="region.va" id="rg_va"><label for="rg_va">Virginia</label></div>
<small>The regions this client serves. Search, filters and the valuation tool follow this list.</small></div>
</section>

<section class="step" data-step="2" data-title="Contact">
<h2>Contact</h2><p class="lead">Phone, hours, offices and social links. Leave unused rows empty.</p>
<%= Ui.fields(Catalog.CONTACT) %>
<h3>Office hours</h3><%= Ui.group(Catalog.HOURS) %>
<h3>Office locations</h3><%= Ui.group(Catalog.OFFICES) %>
<h3>Social media</h3><%= Ui.fields(Catalog.SOCIAL) %></section>

<section class="step" data-step="3" data-title="Branding &amp; APIs">
<h2>Branding &amp; APIs</h2><p class="lead">Pick a palette, then adjust any color if needed.</p>
<div class="pal">
<% for (Palette pl : Palette.ALL.values()) { %>
<label><input type="radio" name="palette" value="<%= pl.id %>"><span class="sw" style="background:<%= pl.primaryColor %>"></span><span class="sw" style="background:<%= pl.backgroundColor %>"></span><%= Ui.h(pl.label) %></label>
<% } %></div>
<%= Ui.fields(Catalog.COLORS) %>
<h3>Google &amp; analytics</h3><%= Ui.fields(Catalog.APIS) %>
<h3>Hero media (optional)</h3><%= Ui.fields(Catalog.HERO_MEDIA) %>
<h3>Server setup (used only for the setup script)</h3>
<div class="g">
<div class="fld"><label>Datasource name</label><input name="client.datasourceName" placeholder="blank = java:/jdbc/&lt;Name&gt;DS"></div>
<div class="fld"><label>Database name</label><input name="srv.dbName" placeholder="blank = &lt;name&gt;db"></div>
<div class="fld"><label>Install folder</label><input name="srv.installDir" placeholder="blank = /home/ramon/&lt;name&gt;"></div>
<div class="fld"><label>Port</label><input name="srv.port" value="8080"></div>
<%= Ui.fields(Catalog.VIDEO_STORAGE) %>
</div>
<h3>Email delivery (optional)</h3>
<div class="box">
<div class="chk"><input type="checkbox" name="<%= Catalog.EMAIL_ENABLED_KEY %>" id="srv_email_enabled"><label for="srv_email_enabled">Enable client email delivery<small>Newsletter remains a separate platform feature.</small></label></div>
<small>Only non-secret settings are collected here. Passwords, tokens and other credentials remain outside the provisioner request and generated client.properties file.</small>
</div>
<%= Ui.fields(Catalog.EMAIL) %>
</section>

<section class="step" data-step="4" data-title="Features &amp; languages">
<h2>Features &amp; languages</h2><p class="lead">Switch modules on or off and choose the site languages. English is always on.</p>
<div class="box"><span class="lbl">Languages</span>
<% for (String[] l : Catalog.LANGS) { %>
<div class="chk"><input type="checkbox" name="lang.<%= l[0] %>" id="lang_<%= l[0] %>"><label for="lang_<%= l[0] %>"><%= l[1] %></label></div>
<% } %><small>Ticking a language shows extra translation boxes in steps 1, 5 and 6.</small></div>
<div class="box"><span class="lbl">Platform modules</span>
<% for (Feature ft : Feature.LIVE.values()) { %>
<div class="chk"><input type="checkbox" name="feature.<%= ft.key %>" id="ft_<%= ft.key %>"><label for="ft_<%= ft.key %>"><%= Ui.h(ft.label) %><small><%= Ui.h(ft.note) %></small></label></div>
<% } %></div>
<details><summary>Planned modules (not built into the platform yet)</summary>
<% for (Feature ft : Feature.PLANNED.values()) { %>
<div class="chk"><input type="checkbox" name="feature.<%= ft.key %>" id="ft_<%= ft.key %>"><label for="ft_<%= ft.key %>"><%= Ui.h(ft.label) %><small><%= Ui.h(ft.note) %></small></label></div>
<% } %></details></section>

<section class="step" data-step="5" data-title="Home page">
<h2>Home page</h2><p class="lead">Buttons, bio and closing text shown on the home page.</p>
<%= Ui.fields(Catalog.HOME_HERO) %><%= Ui.fields(Catalog.HOME_LINKS) %>
<h3>Bio paragraphs</h3><%= Ui.group(Catalog.BIO) %>
<h3>Neighborhood lines</h3><%= Ui.group(Catalog.MARKETS) %>
<h3>Explore the Area locations</h3><%= Ui.group(Catalog.MAPS) %>
<h3>Closing call to action</h3><%= Ui.fields(Catalog.CTA) %></section>

<section class="step" data-step="6" data-title="Navigation &amp; SEO">
<h2>Navigation &amp; SEO</h2><p class="lead">Search-engine text, plus the menu labels. Menu labels come pre-filled with the standard English, Spanish and French wording.</p>
<%= Ui.fields(Catalog.SEO) %>
<h3>Legal footer (optional)</h3><%= Ui.fields(Catalog.LEGAL) %>
<details><summary>Menu labels (<%= Defaults.navKeys().size() %> items) &mdash; open only to customize</summary>
<table class="nav"><% for (String k : Defaults.navKeys()) { %>
<tr><td class="k"><%= Ui.h(k.substring("client.nav.".length())) %></td>
<td><input name="<%= Ui.h(k) %>" value="<%= Ui.h(Defaults.get(k)) %>"></td>
<td class="tr lang-es" hidden><input name="<%= Ui.h(k) %>.es" value="<%= Ui.h(Defaults.get(k + ".es")) %>" placeholder="ES"></td>
<td class="tr lang-fr" hidden><input name="<%= Ui.h(k) %>.fr" value="<%= Ui.h(Defaults.get(k + ".fr")) %>" placeholder="FR"></td></tr>
<% } %></table></details></section>

<section class="step" data-step="7" data-title="Review &amp; download">
<h2>Review &amp; download</h2><p class="lead">Fix any red items. Yellow items are warnings you can still download with.</p>
<div id="checks"></div>
<div class="foot" style="justify-content:flex-start;gap:12px">
<button type="button" class="b sec" id="prev">Preview client.properties</button>
<button type="button" class="b pri" id="zip">Download setup package (.zip)</button></div>
<pre id="out" hidden></pre></section>

<div class="foot"><button type="button" class="b ghost" id="back">Back</button>
<button type="button" class="b sec" id="next">Next</button></div>
</form></main>

<script>
const PALETTES = <%= Palette.json() %>;
const form = document.getElementById('f');
const steps = [...document.querySelectorAll('.step')];
const LS = 'prov.v2';
let cur = 1;

// ---- tabs
const tabs = document.getElementById('tabs');
steps.forEach(s => {
  const b = document.createElement('button');
  b.type = 'button'; b.className = 'tab'; b.dataset.step = s.dataset.step;
  b.innerHTML = s.dataset.step + '. ' + s.dataset.title;
  b.onclick = () => show(+s.dataset.step);
  tabs.appendChild(b);
});
function show(n) {
  cur = n;
  steps.forEach(s => s.hidden = (+s.dataset.step !== n));
  tabs.querySelectorAll('.tab').forEach(t => t.classList.toggle('on', +t.dataset.step === n));
  document.getElementById('back').disabled = n === 1;
  document.getElementById('next').hidden = n === steps.length;
  if (n === steps.length) review();
  window.scrollTo(0, 0);
}
document.getElementById('back').onclick = () => show(Math.max(1, cur - 1));
document.getElementById('next').onclick = () => show(Math.min(steps.length, cur + 1));

// ---- languages
function applyLangs() {
  ['es', 'fr'].forEach(l => {
    const on = form.elements['lang.' + l].checked;
    document.querySelectorAll('.lang-' + l).forEach(e => e.hidden = !on);
  });
}
form.elements['lang.es'].addEventListener('change', applyLangs);
form.elements['lang.fr'].addEventListener('change', applyLangs);

// ---- palettes
document.querySelectorAll('input[name=palette]').forEach(r => r.addEventListener('change', () => {
  const p = PALETTES[r.value];
  if (!p) return;
  Object.keys(p).forEach(k => { form.elements[k].value = p[k]; });
  save();
}));

// ---- autosave (browser only; use "Clear saved form" on a shared computer)
function save() {
  const o = {};
  [...form.elements].forEach(el => {
    if (!el.name) return;
    if (el.type === 'checkbox') o[el.name] = el.checked;
    else if (el.type === 'radio') { if (el.checked) o[el.name] = el.value; }
    else o[el.name] = el.value;
  });
  try { localStorage.setItem(LS, JSON.stringify(o)); } catch (e) {}
}
function restore() {
  let o; try { o = JSON.parse(localStorage.getItem(LS) || 'null'); } catch (e) { o = null; }
  if (!o) return;
  Object.keys(o).forEach(k => {
    const el = form.elements[k];
    if (!el) return;
    if (el.type === 'checkbox') el.checked = !!o[k];
    else if (el instanceof RadioNodeList) el.value = o[k];
    else el.value = o[k];
  });
}
form.addEventListener('input', save);
form.addEventListener('change', save);
document.getElementById('clr').addEventListener('click', () => {
  if (!confirm('Clear everything you typed and start over?')) return;

  localStorage.removeItem(LS);
  form.reset();
  applyLangs();
  location.replace(location.pathname);
});

// ---- import an existing client.properties
function unesc(s) {
  return s.replace(/\\u([0-9a-fA-F]{4})/g, (m, h) => String.fromCharCode(parseInt(h, 16)))
          .replace(/\\n/g, '\n').replace(/\\t/g, '\t').replace(/\\(.)/g, '$1');
}
function parseProps(text) {
  const out = {}; const lines = text.split(/\r?\n/);
  for (let i = 0; i < lines.length; i++) {
    let line = lines[i].replace(/^\s+/, '');
    if (!line || line[0] === '#' || line[0] === '!') continue;
    while (/(^|[^\\])(\\\\)*\\$/.test(line) && i + 1 < lines.length) { line = line.slice(0, -1) + lines[++i].replace(/^\s+/, ''); }
    const m = line.match(/^([^=:\s]+)\s*[=:]\s*(.*)$/);
    if (m) out[m[1]] = unesc(m[2]);
  }
  return out;
}
document.getElementById('imp').onclick = () => document.getElementById('file').click();
document.getElementById('file').onchange = async e => {
  const f = e.target.files[0]; if (!f) return;
  const p = parseProps(await f.text());
  let n = 0;
  Object.keys(p).forEach(k => {
    if (k === 'client.regions') {
      const r = p[k].split(',').map(x => x.trim());
      ['dc', 'md', 'va'].forEach(c => { form.elements['region.' + c].checked = r.includes(c); }); n++; return;
    }
    if (k === 'client.languages') {
      const l = p[k].split(',').map(s => s.trim());
      form.elements['lang.es'].checked = l.includes('es'); form.elements['lang.fr'].checked = l.includes('fr'); n++; return;
    }
    const el = form.elements[k]; if (!el) return;
    if (el.type === 'checkbox') el.checked = p[k] === 'true'; else el.value = p[k];
    n++;
  });
  applyLangs(); save();
  alert('Imported ' + n + ' values. Review each step, then check the final page.');
};

// ---- review / preview / download
async function post(action) {
  const fd = new URLSearchParams(new FormData(form)); fd.set('action', action);
  const r = await fetch(form.action, { method: 'POST', body: fd });
  if (r.redirected && r.url.indexOf('/login') >= 0) {
    alert('Your sign-in expired. Your form is saved. A sign-in page will open in a new tab: sign in there, then come back and click again.');
    window.open(r.url, '_blank');
    throw new Error('session expired');
  }
  return r;
}
async function review() {
  const box = document.getElementById('checks'); box.textContent = 'Checking...';
  const r = await post('check'); const t = (await r.text()).trim();
  box.innerHTML = '';
  const lines = t ? t.split('\n') : [];
  if (!lines.length) lines.push('OK: Nothing to fix.');
  lines.forEach(l => {
    const d = document.createElement('div'); const cls = l.split(':')[0];
    d.className = 'msg ' + (cls === 'ERROR' || cls === 'WARN' ? cls : 'OK'); d.textContent = l; box.appendChild(d);
  });
}
document.getElementById('prev').onclick = async () => {
  const r = await post('preview'); const o = document.getElementById('out');
  o.hidden = false; o.textContent = await r.text();
};
document.getElementById('zip').onclick = async () => {
  const r = await post('zip');
  if (!r.ok) { alert(await r.text()); return; }
  const b = await r.blob(), a = document.createElement('a'); a.href = URL.createObjectURL(b);
  a.download = ((form.elements['client.agentName'].value || 'client').toLowerCase().replace(/[^a-z0-9]+/g, '') || 'client') + '-setup-' + new Date().toISOString().slice(0, 16).replace(/[-:T]/g, '') + '.zip'; a.click();
};

setInterval(() => { fetch(form.action, { method: 'POST', body: new URLSearchParams({ action: 'check' }) }).catch(() => {}); }, 5 * 60 * 1000);
restore(); applyLangs(); show(1);
</script></body></html>
