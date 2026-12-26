package com.homewall.kiosk.network

/**
 * Self-contained dark-mode Web Admin UI (zero external CDN requests; works 100% offline on LAN).
 */
object WebAdminHtml {
    const val PAGE: String = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>HomeWall Admin</title>
<style>
  :root {
    --bg:#0f1419; --card:#182028; --alt:#222d38; --accent:#29b6f6;
    --text:#eceff1; --dim:#90a4ae; --ok:#66bb6a; --err:#ef5350;
  }
  * { box-sizing:border-box; }
  body { margin:0; font-family:-apple-system,Segoe UI,Roboto,sans-serif; background:var(--bg); color:var(--text); }
  header { background:var(--card); padding:16px 20px; border-bottom:1px solid #26323d; display:flex; align-items:center; justify-content:space-between; flex-wrap:wrap; gap:8px; }
  header h1 { margin:0; font-size:20px; color:var(--accent); }
  .badge { font-size:12px; padding:4px 10px; border-radius:999px; background:var(--alt); color:var(--dim); }
  .badge.ok { color:var(--ok); }
  main { max-width:980px; margin:0 auto; padding:18px; display:grid; gap:16px; }
  .card { background:var(--card); border:1px solid #24303a; border-radius:12px; padding:16px; }
  .card h2 { margin:0 0 12px; font-size:15px; color:var(--accent); text-transform:uppercase; letter-spacing:.04em; }
  .grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(145px,1fr)); gap:10px; }
  .stat { background:var(--alt); border-radius:8px; padding:10px 12px; }
  .stat .k { font-size:11px; color:var(--dim); text-transform:uppercase; }
  .stat .v { font-size:18px; font-weight:600; margin-top:4px; word-break:break-all; }
  .btns { display:flex; flex-wrap:wrap; gap:8px; }
  button { background:var(--alt); color:var(--text); border:1px solid #30404e; border-radius:8px; padding:9px 14px; font-size:13px; cursor:pointer; }
  button:hover { border-color:var(--accent); }
  button.primary { background:var(--accent); color:#0b1217; border-color:var(--accent); font-weight:600; }
  button.danger { border-color:var(--err); color:var(--err); }
  .row { display:grid; grid-template-columns:repeat(auto-fit,minmax(220px,1fr)); gap:12px; margin-bottom:10px; }
  label { display:flex; flex-direction:column; gap:4px; font-size:12px; color:var(--dim); }
  label.chk { flex-direction:row; align-items:center; gap:8px; color:var(--text); font-size:13px; margin-top:6px; }
  input[type=text],input[type=number],input[type=password],input[type=url] {
    background:var(--alt); color:var(--text); border:1px solid #30404e; border-radius:8px; padding:8px 10px; font-size:13px; width:100%;
  }
  input[type=range] { width:100%; }
  #loginBox { max-width:340px; margin:80px auto; }
  #toast { position:fixed; bottom:18px; right:18px; background:var(--card); border:1px solid var(--accent); padding:10px 16px; border-radius:8px; display:none; font-size:13px; }
  .inline { display:flex; gap:8px; margin-top:10px; flex-wrap:wrap; }
  .inline input { flex:1; min-width:180px; }
  .hidden { display:none; }
</style>
</head>
<body>
<header>
  <h1>HomeWall Kiosk Admin</h1>
  <span id="connBadge" class="badge">Connecting...</span>
</header>

<div id="loginBox" class="card hidden">
  <h2>Authentication</h2>
  <label>Remote Admin Password
    <input id="pwdInput" type="password" placeholder="Enter password">
  </label>
  <div class="inline">
    <button class="primary" onclick="doLogin()">Sign In</button>
  </div>
  <div id="loginErr" style="color:var(--err);font-size:12px;margin-top:8px;"></div>
</div>

<main id="app" class="hidden">
  <section class="card">
    <h2>Device Status</h2>
    <div class="grid">
      <div class="stat"><div class="k">Battery</div><div id="sBat" class="v">--</div></div>
      <div class="stat"><div class="k">Temp</div><div id="sTemp" class="v">--</div></div>
      <div class="stat"><div class="k">Screen</div><div id="sScr" class="v">--</div></div>
      <div class="stat"><div class="k">Motion</div><div id="sMot" class="v">--</div></div>
      <div class="stat"><div class="k">RAM Free</div><div id="sRam" class="v">--</div></div>
      <div class="stat"><div class="k">Storage Free</div><div id="sSto" class="v">--</div></div>
      <div class="stat"><div class="k">IP Address</div><div id="sIp" class="v">--</div></div>
      <div class="stat"><div class="k">MQTT</div><div id="sMqtt" class="v">--</div></div>
    </div>
    <div class="stat" style="margin-top:10px;"><div class="k">Current URL</div><div id="sUrl" class="v" style="font-size:13px;">--</div></div>
  </section>

  <section class="card">
    <h2>Quick Controls</h2>
    <div class="btns">
      <button class="primary" onclick="act('screenOn')">Screen On</button>
      <button onclick="act('screenOff')">Screen Off</button>
      <button onclick="act('startScreensaver')">Screensaver On</button>
      <button onclick="act('stopScreensaver')">Screensaver Off</button>
      <button onclick="act('loadStartUrl')">Load Start URL</button>
      <button onclick="act('reload')">Reload</button>
      <button onclick="act('clearCache')">Clear Cache</button>
      <button onclick="act('triggerMotion')">Trigger Motion</button>
      <button class="danger" onclick="act('restartApp')">Restart App</button>
    </div>
    <div class="inline">
      <label style="flex:1"><span>Brightness (<b id="brVal">180</b>)</span>
        <input id="brRange" type="range" min="0" max="255" value="180" oninput="document.getElementById('brVal').textContent=this.value" onchange="act('brightness',{value:this.value})">
      </label>
      <label style="flex:1"><span>Volume (<b id="volVal">80</b>%)</span>
        <input id="volRange" type="range" min="0" max="100" value="80" oninput="document.getElementById('volVal').textContent=this.value" onchange="act('volume',{level:this.value})">
      </label>
    </div>
    <div class="inline">
      <input id="loadUrlInput" type="url" placeholder="http://192.168.1.10:8123/lovelace/0">
      <button onclick="act('loadUrl',{url:document.getElementById('loadUrlInput').value})">Open URL</button>
    </div>
    <div class="inline">
      <input id="ttsInput" type="text" placeholder="Say something via tablet speaker...">
      <select id="ttsLocale" style="background:var(--alt);color:var(--text);border:1px solid #30404e;border-radius:8px;padding:8px 10px;font-size:13px;">
        <option value="">Auto</option>
        <option value="uk-UA">uk-UA</option>
        <option value="en-US">en-US</option>
        <option value="pl-PL">pl-PL</option>
        <option value="de-DE">de-DE</option>
      </select>
      <button onclick="act('tts',{text:document.getElementById('ttsInput').value,locale:document.getElementById('ttsLocale').value})">Speak TTS</button>
    </div>
  </section>

  <section class="card">
    <h2>Configuration</h2>
    <div class="row">
      <label>Start URL<input id="f_startURL" type="url"></label>
      <label>Device Name<input id="f_deviceName" type="text"></label>
      <label>Screen Brightness (0-255)<input id="f_screenBrightness" type="number"></label>
      <label>Screensaver Brightness<input id="f_screensaverBrightness" type="number"></label>
      <label>Idle to Screensaver (s)<input id="f_timeToScreensaverV2" type="number"></label>
      <label>Idle to Screen Off (s)<input id="f_timeToScreenOffV2" type="number"></label>
      <label>Motion Sensitivity (1-100)<input id="f_motionSensitivity" type="number"></label>
      <label>Motion Interval (ms)<input id="f_motionIntervalMs" type="number"></label>
      <label>MQTT Host<input id="f_mqttBrokerUrl" type="text"></label>
      <label>MQTT Port<input id="f_mqttBrokerPort" type="number"></label>
      <label>MQTT Username<input id="f_mqttBrokerUsername" type="text"></label>
      <label>MQTT Password<input id="f_mqttBrokerPassword" type="password" placeholder="(unchanged)"></label>
      <label>MQTT Base Topic<input id="f_mqttBaseTopic" type="text"></label>
      <label>New Admin Password<input id="f_remoteAdminPassword" type="password" placeholder="(unchanged)"></label>
      <label>Battery Badge Size (sp)<input id="f_batteryOverlaySizeSp" type="number" min="12" max="32"></label>
      <label>Battery Badge Position<select id="f_batteryOverlayPosition" style="background:var(--alt);color:var(--text);border:1px solid #30404e;border-radius:8px;padding:8px 10px;font-size:13px;"><option value="top_right">Top Right</option><option value="top_center">Top Center</option><option value="bottom_right">Bottom Right</option><option value="bottom_left">Bottom Left</option></select></label>
    </div>
    <div class="row">
      <label class="chk"><input id="c_kioskMode" type="checkbox"> Kiosk Mode Lock</label>
      <label class="chk"><input id="c_keepScreenOn" type="checkbox"> Keep Screen On</label>
      <label class="chk"><input id="c_screensaverShowClock" type="checkbox"> Clock on Screensaver</label>
      <label class="chk"><input id="c_motionDetection" type="checkbox"> Camera Motion Wake</label>
      <label class="chk"><input id="c_proximityWakeEnabled" type="checkbox"> Proximity Sensor Wake</label>
      <label class="chk"><input id="c_autoReloadOnReconnect" type="checkbox"> Auto-reload on Reconnect</label>
      <label class="chk"><input id="c_hideHaHeader" type="checkbox"> Hide HA Header &amp; Sidebar</label>
      <label class="chk"><input id="c_showBatteryOverlay" type="checkbox"> Show Battery Badge</label>
      <label class="chk"><input id="c_mqttEnabled" type="checkbox"> MQTT Auto-Discovery</label>
    </div>
    <div class="inline">
      <button class="primary" onclick="saveSettings()">Save &amp; Apply</button>
    </div>
  </section>
</main>

<div id="toast"></div>
<script>
let pwd = localStorage.getItem('hw_pwd') || '';
const textFields = ['startURL','deviceName','screenBrightness','screensaverBrightness','timeToScreensaverV2','timeToScreenOffV2','motionSensitivity','motionIntervalMs','mqttBrokerUrl','mqttBrokerPort','mqttBrokerUsername','mqttBaseTopic','batteryOverlaySizeSp','batteryOverlayPosition'];
const boolFields = ['kioskMode','keepScreenOn','screensaverShowClock','motionDetection','proximityWakeEnabled','autoReloadOnReconnect','hideHaHeader','showBatteryOverlay','mqttEnabled'];

function toast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg; el.style.display = 'block';
  setTimeout(() => el.style.display = 'none', 2600);
}
function authHeaders() { return { 'Content-Type':'application/json; charset=utf-8', 'X-Password': pwd }; }

async function doLogin() {
  pwd = document.getElementById('pwdInput').value;
  localStorage.setItem('hw_pwd', pwd);
  const ok = await refresh(true);
  if (!ok) document.getElementById('loginErr').textContent = 'Invalid password';
}

async function refresh(loadForm) {
  try {
    const r = await fetch('/api/status', { headers: authHeaders() });
    if (r.status === 401) {
      document.getElementById('loginBox').classList.remove('hidden');
      document.getElementById('app').classList.add('hidden');
      document.getElementById('connBadge').textContent = 'Locked';
      return false;
    }
    const d = await r.json();
    document.getElementById('loginBox').classList.add('hidden');
    document.getElementById('app').classList.remove('hidden');
    const b = document.getElementById('connBadge');
    b.textContent = 'Online'; b.classList.add('ok');

    const i = d.info;
    document.getElementById('sBat').textContent = i.batteryLevel + '%' + (i.plugged ? ' ⚡' : '');
    document.getElementById('sTemp').textContent = i.batteryTemperature + ' °C';
    document.getElementById('sScr').textContent = i.screenOn ? (i.isInScreensaver ? 'Saver' : 'On') : 'Off';
    document.getElementById('sMot').textContent = i.motionDetected ? 'Detected' : 'Clear';
    document.getElementById('sRam').textContent = Math.round(i.ramFreeMemory / 1048576) + ' MB';
    document.getElementById('sSto').textContent = (i.internalStorageFreeSpace / 1073741824).toFixed(2) + ' GB';
    document.getElementById('sIp').textContent = i.ip4;
    document.getElementById('sMqtt').textContent = i.mqttConnected ? 'Connected' : 'Off';
    document.getElementById('sUrl').textContent = i.currentPage || '-';

    if (loadForm && d.settings) {
      textFields.forEach(k => { const el = document.getElementById('f_'+k); if (el && d.settings[k] !== undefined) el.value = d.settings[k]; });
      boolFields.forEach(k => { const el = document.getElementById('c_'+k); if (el) el.checked = !!d.settings[k]; });
      document.getElementById('brRange').value = d.settings.screenBrightness || 180;
      document.getElementById('brVal').textContent = d.settings.screenBrightness || 180;
    }
    return true;
  } catch (e) {
    document.getElementById('connBadge').textContent = 'Offline';
    return false;
  }
}

async function act(cmd, extra) {
  const body = Object.assign({ cmd }, extra || {});
  const r = await fetch('/api/action', { method:'POST', headers: authHeaders(), body: JSON.stringify(body) });
  const j = await r.json();
  toast(j.statustext || j.status || 'Done');
  setTimeout(() => refresh(false), 350);
}

async function saveSettings() {
  const payload = {};
  textFields.forEach(k => payload[k] = document.getElementById('f_'+k).value);
  boolFields.forEach(k => payload[k] = document.getElementById('c_'+k).checked);
  const mp = document.getElementById('f_mqttBrokerPassword').value;
  if (mp) payload.mqttBrokerPassword = mp;
  const ap = document.getElementById('f_remoteAdminPassword').value;
  if (ap) { payload.remoteAdminPassword = ap; }
  const r = await fetch('/api/settings', { method:'POST', headers: authHeaders(), body: JSON.stringify(payload) });
  const j = await r.json();
  if (ap && j.status === 'OK') { pwd = ap; localStorage.setItem('hw_pwd', pwd); }
  toast(j.statustext || 'Saved');
  refresh(true);
}

refresh(true);
setInterval(() => refresh(false), 5000);
</script>
</body>
</html>"""
}
