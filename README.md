# HomeWall

[![Build HomeWall APK](https://github.com/videooko/HomeWall/actions/workflows/build.yml/badge.svg)](https://github.com/videooko/HomeWall/actions/workflows/build.yml)
[![Latest Release](https://img.shields.io/github/v/release/videooko/HomeWall)](https://github.com/videooko/HomeWall/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**Free, lightweight, open-source (MIT) native Kotlin Android kiosk app for Home Assistant wall tablets.**  
**Безкоштовний, легкий, open-source (MIT) нативний Android-кіоск на Kotlin для настінних планшетів Home Assistant.**

[🇬🇧 English](#english) | [🇺🇦 Українська](#українська) | [📸 Screenshots / Скріншоти](#screenshots--скріншоти) | [🇺🇦 Окрема укр. сторінка (README.uk.md)](README.uk.md)

---

## Screenshots / Скріншоти

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/01-kiosk-dashboard.png" alt="Fullscreen Kiosk Dashboard" width="260" /><br/>
      <b>1. Fullscreen Dashboard / Повноекранна панель</b><br/>
      <sub>Hidden HA header &amp; sidebar + floating battery badge (<code>⚡ 48%</code>)<br/>Прихована шапка та меню HA + бейдж батареї</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02-screensaver.png" alt="Clock Screensaver" width="260" /><br/>
      <b>2. Clock Screensaver / Заставка-годинник</b><br/>
      <sub>Dimmed clock &amp; date (or pure black screen)<br/>Затемнений годинник і дата (або чорний екран)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/03-pin-dialog.png" alt="Kiosk PIN Dialog" width="260" /><br/>
      <b>3. Kiosk PIN Lock / Захист PIN-кодом</b><br/>
      <sub>Left-edge swipe or 7 taps in top-left corner<br/>Свайп з лівого краю або 7 тапів у лівий верхній кут</sub>
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/04-web-admin.png" alt="Offline Dark-Mode Web Admin UI" width="820" /><br/>
  <b>4. Offline Web Admin UI / Офлайн веб-адмінка (<code>http://&lt;tablet-ip&gt;:2323</code>)</b><br/>
  <sub>Live device telemetry, Quick Controls (Screen, Screensaver, Reload, Brightness, Volume, Open URL, TTS with language selector), and full Configuration editor — zero external CDNs.<br/>Жива телеметрія, швидке керування (екран, заставка, оновлення, яскравість, гучність, URL, TTS з вибором мови) та повний редактор налаштувань.</sub>
</p>

---

## English

### Why HomeWall?
- **100% Native Kotlin + WebView** — tiny APK (~5.9 MB), low RAM usage, runs smoothly even on older tablets from **Android 7.0 (SDK 24)** up to **Android 15/16**.
- **Built-in Hide HA Header & Sidebar (No HACS Needed)** — one toggle injects Shadow-DOM CSS to hide Home Assistant's top header and left drawer cleanly.
- **Floating Battery Badge** — color-coded top-right indicator (`⚡ 48%`), green when charging or `> 40%`, orange at `21–40%`, red at `≤ 20%`. Automatically hidden during screensaver.
- **Dual Home Assistant Integration (Zero Custom Plugins)**
  1. **Official `Fully Kiosk Browser` integration (`:2323`)** — wire-compatible REST API (`deviceInfo`, `listSettings`, `setStringSetting`, `setBooleanSetting`, `screenOn`, `screenOff`, `startScreensaver`, `stopScreensaver`, `loadURL`, `textToSpeech`, `playSound`, `setAudioVolume`, `lockKiosk`, `unlockKiosk`, `getCamshot`).
  2. **Native MQTT Auto-Discovery** — registers sensors, binary sensors, switches, numbers, buttons, and text controls automatically under Home Assistant's MQTT integration.
- **Wake Over Android Lock Screen** — front-camera motion detection (`Camera2`, low CPU), hardware proximity/light sensors (auto-detected if present), and remote wake commands jump directly onto the dashboard without showing Android's lock screen.
- **TTS & Audio (UTF-8 Safe)** — speaks Cyrillic/Unicode reliably via Android TTS (`uk-UA`, `en-US`, `pl-PL`, `de-DE`, or Auto) with volume control and playback status feedback.
- **Localized UI** — English and Ukrainian.

### Settings Reference

Every option can be edited either **on the tablet** (*swipe from left edge or tap top-left corner 7 times → PIN → Settings*) or **from any browser** (`http://<tablet-ip>:2323`):

| Setting | Default | Description |
|---|---|---|
| **Start URL** | *(empty)* | Home Assistant dashboard URL to open on launch (e.g. `http://192.168.1.10:8123/lovelace/home`). |
| **Device Name** | `HomeWall <Model>` | Friendly name reported to Home Assistant. |
| **Auto-reload on Reconnect** | `ON` | Automatically reloads the dashboard when Wi-Fi recovers from an outage. |
| **Auto-reload Idle Interval** | `0` min | Periodically refreshes WebView to prevent long-term memory leaks (`0` = disabled). |
| **Hide HA Header & Sidebar** | `OFF` | Hides Home Assistant's top toolbar and left sidebar directly via Shadow-DOM CSS (no HACS required). |
| **Show Battery Badge** | `ON` | Shows the translucent floating battery indicator in the top-right corner. |
| **Kiosk Mode Lock** | `OFF` | Blocks Back button and protects Settings behind your numeric PIN. |
| **Launch on Boot** | `ON` | Starts HomeWall automatically after tablet reboot. |
| **Kiosk PIN** | `1234` | Numeric PIN required to enter Settings or exit when Kiosk Mode is enabled. |
| **Keep Screen On** | `OFF` | Disables idle screensaver and screen-off timers so the panel stays awake continuously. |
| **Clock on Screensaver** | `ON` | Displays a dimmed live clock and date on the screensaver; `OFF` = pure black screen. |
| **Screen Brightness** | `180` | Active display brightness (`0–255`). Requires *Modify System Settings* permission. |
| **Screensaver Brightness** | `10` | Dimmed brightness used during the screensaver (`0–255`). |
| **Idle to Screensaver (s)** | `0` | Seconds of inactivity before showing the screensaver (`0` = disabled). |
| **Idle to Screen Off (s)** | `120` | Seconds of inactivity before turning the screen off (`0` = disabled). |
| **Camera Motion Wake** | `OFF` | Uses the front camera (lowest YUV resolution) to wake the dashboard when someone walks up. |
| **Proximity Sensor Wake** | `ON` | Wakes the screen via the hardware proximity sensor if the device has one. |
| **Motion Sensitivity** | `70` | Motion threshold (`1–100`; higher = more sensitive). |
| **Motion Interval (ms)** | `600` | Delay between camera frames (`200–5000` ms) to keep CPU usage low on older tablets. |
| **HTTP Remote Admin Port** | `2323` | Port for the Web Admin UI and HA `Fully Kiosk Browser` REST API. |
| **Admin / HA Password** | `homewall` | Password protecting Web Admin UI and REST API requests. |
| **MQTT Auto-Discovery** | `OFF` | Publishes Home Assistant MQTT Discovery configs (`homeassistant/#`) and state updates. |
| **MQTT Broker Host / Port** | `""` / `1883` | IP or hostname and port of your Mosquitto broker. |
| **MQTT Username / Password** | *(empty)* | Broker authentication credentials. |
| **MQTT Base Topic** | `homewall` | Prefix for state, status, command, and `onMotion` event topics. |

**On-tablet System Permission Helpers** *(bottom section of Settings)*:
- **Grant Camera Permission** — required only for front-camera motion wake.
- **Allow Modify System Settings** — allows changing hardware screen brightness.
- **Ignore Battery Optimization** — prevents Android/EMUI Doze from sleeping the HTTP server or MQTT client.
- **Enable Device Admin** — lets `screenOff` physically lock/turn off the display remotely.
- **Set as Default Home Launcher** — replaces the Android home screen so the tablet always stays inside HomeWall.

### Quick Start & Home Assistant Integration

1. Download the APK from [GitHub Releases](https://github.com/videooko/HomeWall/releases) and install:
   ```bash
   adb install -r -g HomeWall.apk
   ```
2. Open **HomeWall**, enter your Home Assistant **Start URL**, and optionally set your password/PIN.
3. Connect to Home Assistant using **either** method:
   - **Option A — Official `Fully Kiosk Browser` Integration:** *Settings → Devices & Services → Add Integration → Fully Kiosk Browser* → Host: `<tablet-ip>`, Password: `homewall` (default).
   - **Option B — MQTT Auto-Discovery:** enable MQTT in HomeWall Settings or Web Admin UI (`http://<tablet-ip>:2323`) with your Mosquitto credentials. The tablet appears automatically under *Settings → Devices & Services → MQTT*.

### REST API Reference (`:2323`)

```text
GET http://<tablet-ip>:2323/?cmd=<command>&password=<password>&type=json
```

| Command | Extra params | Description |
|---|---|---|
| `deviceInfo` | — | Full device telemetry & state JSON |
| `listSettings` | — | Current configuration JSON |
| `setStringSetting` / `setBooleanSetting` | `key`, `value` | Update setting dynamically |
| `screenOn` / `screenOff` | — | Wake (over lock screen) or turn off screen |
| `startScreensaver` / `stopScreensaver` | — | Toggle clock / black screensaver |
| `loadURL` / `loadStartURL` | `url` | Navigate dashboard or return home |
| `clearCache` / `restartApp` | — | Maintenance actions |
| `lockKiosk` / `unlockKiosk` | — | Toggle kiosk lockdown |
| `enableLockedMode` / `disableLockedMode` | — | Toggle maintenance overlay |
| `textToSpeech` / `stopTextToSpeech` | `text`, `locale`, `queue` | Speak UTF-8 text on tablet speaker |
| `playSound` / `stopSound` | `url`, `stream` | Play audio URL |
| `setAudioVolume` | `level` (0–100), `stream` | Adjust volume |
| `triggerMotion` | — | Simulate motion wake & MQTT event |
| `getCamshot` | — | Latest JPEG frame from front camera |

### Battery Protection Automation (25–80%)

```yaml
alias: "Wall Tablet Charge Limit (25-80%)"
trigger:
  - platform: numeric_state
    entity_id: sensor.homewall_battery
    below: 25
    id: charge_on
  - platform: numeric_state
    entity_id: sensor.homewall_battery
    above: 80
    id: charge_off
action:
  - choose:
      - conditions: "{{ trigger.id == 'charge_on' }}"
        sequence:
          - service: switch.turn_on
            target:
              entity_id: switch.tablet_charger_plug
      - conditions: "{{ trigger.id == 'charge_off' }}"
        sequence:
          - service: switch.turn_off
            target:
              entity_id: switch.tablet_charger_plug
```

### Building from Source
Requires **JDK 17** and **Android SDK 34**:
```bash
./gradlew testDebugUnitTest assembleDebug
```

---

## Українська

### Чому саме HomeWall?
- **100% нативний Kotlin + WebView** — компактний APK (~5,9 МБ), мінімум споживання ОЗП, стабільна робота навіть на старих планшетах від **Android 7.0 (SDK 24)** до **Android 15/16**.
- **Вбудоване приховування шапки та бокового меню Home Assistant (без HACS)** — один перемикач прибирає верхню панель і ліве меню прямо через Shadow-DOM CSS-ін’єкцію.
- **Плаваючий бейдж батареї** — напівпрозорий індикатор у правому верхньому куті (`⚡ 48%`): зелений під час зарядки або `> 40%`, помаранчевий (`21–40%`), червоний (`≤ 20%`). Автоматично ховається під час заставки.
- **Два способи інтеграції з Home Assistant без кастомних плагінів:**
  1. **Офіційна інтеграція `Fully Kiosk Browser` (`:2323`)** — сумісний REST API (`deviceInfo`, `listSettings`, `screenOn`, `screenOff`, `loadURL`, `textToSpeech`, `playSound`, `setAudioVolume`, `lockKiosk`, `getCamshot` тощо).
  2. **Нативний MQTT Auto-Discovery** — автоматична поява пристрою та всіх сенсорів/перемикачів/кнопок/TTS у розділі **MQTT** в Home Assistant.
- **Пробудження одразу на панель (повз екран блокування Android)** — при русі перед камерою, сигналі датчика наближення або команді з HA екран одразу відкриває вашу панель без лок-екрана Android.
- **Коректний UTF-8 TTS** — озвучення українською та іншими мовами (`uk-UA`, `en-US`, `pl-PL`, `de-DE`, `Auto`), регулювання гучності й точний статус у відповіді.
- **Дві мови інтерфейсу** — українська та англійська.

### Пояснення до кожного екрану та налаштування

Відкрити налаштування можна **на самому планшеті** (*свайп від лівого краю екрана або 7 тапів у лівий верхній кут → PIN-код*) або **з браузера ноутбука/телефона** за адресою `http://<IP-планшета>:2323` *(важливо: саме **`http://`**, без `s`)*.

#### 1. Головний екран (скріншот 1)
Показує обрану панель Home Assistant на весь екран без системних панелей Android і без шапки/меню HA. У правому верхньому куті відображається статус батареї.

#### 2. Заставка (скріншот 2)
Вмикається після вказаного часу бездіяльності. Може показувати приглушений годинник із датою (для зменшення яскравості вночі) або бути повністю чорною. Дотик до екрана чи рух миттєво повертають панель.

#### 3. Вікно PIN-коду (скріншот 3)
Коли активовано **Режим кіоску**, кнопка «Назад» заблокована, а доступ до налаштувань захищений PIN-кодом (за замовчуванням `1234`). Викликається свайпом від лівого краю або 7 тапами у верхній лівий кут.

#### 4. Веб-адмінка (скріншот 4)
Доступна в локальній мережі без інтернету (усі стилі та скрипти вбудовані в додаток). Містить три блоки:
- **Device Status:** жива телеметрія (заряд і статус зарядки, температура батареї, стан екрана, датчик руху, вільне ОЗП/сховище, IP, статус MQTT, поточний відкритий URL).
- **Quick Controls:** миттєве вмикання/вимикання екрана, заставка, повернення на стартовий URL, перезавантаження, очищення кешу, симуляція руху, перезапуск, повзунки **яскравості** й **гучності**, поле відкриття довільного URL та **TTS-озвучення з вибором мови**.
- **Configuration:** повне налаштування всіх параметрів із миттєвим збереженням кнопкою **Save & Apply**.

#### Повна таблиця параметрів

| Параметр | За замовч. | Пояснення |
|---|---|---|
| **Start URL** | *(порожньо)* | Повна адреса панелі HA (напр. `http://192.168.50.18:8123/dashboard-test/home`). |
| **Device Name** | `HomeWall <Модель>` | Назва планшета в Home Assistant. |
| **Auto-reload on Reconnect** | `ON` | Автоматично оновлює сторінку після відновлення Wi-Fi. |
| **Auto-reload Idle Interval** | `0` хв | Періодичне оновлення для очищення пам’яті (`0` = вимкнено). |
| **Hide HA Header & Sidebar** | `OFF` | Приховує шапку й бокове меню Home Assistant без HACS. |
| **Show Battery Badge** | `ON` | Показує плаваючий індикатор батареї у правому верхньому куті. |
| **Kiosk Mode Lock** | `OFF` | Блокує кнопку «Назад» і захищає налаштування PIN-кодом. |
| **Launch on Boot** | `ON` | Автоматичний запуск HomeWall після перезавантаження планшета. |
| **Kiosk PIN** | `1234` | Цифровий PIN-код для входу в налаштування чи виходу. |
| **Keep Screen On** | `OFF` | Не дає екрану засинати чи переходити в заставку. |
| **Clock on Screensaver** | `ON` | Годинник і дата на заставці; якщо вимкнено — суцільний чорний екран. |
| **Screen Brightness** | `180` | Робоча яскравість екрана (`0–255`). |
| **Screensaver Brightness** | `10` | Яскравість під час заставки (`0–255`). |
| **Idle to Screensaver (s)** | `0` | Секунди простою до показу заставки (`0` = вимкнено). |
| **Idle to Screen Off (s)** | `120` | Секунди простою до вимкнення екрана (`0` = вимкнено). |
| **Camera Motion Wake** | `OFF` | Вмикає екран при русі перед фронтальною камерою. |
| **Proximity Sensor Wake** | `ON` | Вмикає екран апаратним датчиком наближення (якщо є в планшеті). |
| **Motion Sensitivity** | `70` | Чутливість камери (`1–100`; більше = чутливіше). |
| **Motion Interval (ms)** | `600` | Пауза між кадрами (`200–5000` мс) для зменшення навантаження на процесор. |
| **HTTP Remote Admin Port** | `2323` | Порт веб-адмінки та REST API для Home Assistant. |
| **Admin / HA Password** | `homewall` | Пароль для входу у веб-адмінку та доступу до REST API. |
| **MQTT Auto-Discovery** | `OFF` | Автоматична публікація сенсорів і кнопок у Home Assistant через MQTT. |
| **MQTT Broker Host / Port** | `""` / `1883` | IP-адреса та порт вашого брокера Mosquitto. |
| **MQTT Username / Password** | *(порожньо)* | Логін і пароль брокера MQTT. |
| **MQTT Base Topic** | `homewall` | Базовий префікс топіків MQTT. |

#### Системні дозволи (внизу екрану налаштувань планшета)
- **Надати дозвіл на камеру** — потрібен лише для детекції руху фронтальною камерою.
- **Дозволити зміну яскравості системи** — щоб повзунок яскравості реально керував підсвіткою матриці.
- **Ігнорувати оптимізацію батареї** — щоб Android/EMUI не «вбивав» фоновий HTTP-сервер і MQTT-з’єднання.
- **Увімкнути адміністратор пристрою** — дозволяє команді `screenOff` фізично вимикати/блокувати екран.
- **Зробити головним екраном (Launcher)** — замінює робочий стіл Android, щоб планшет завжди працював як панель.

### Швидке підключення до Home Assistant
1. Завантажте APK із [GitHub Releases](https://github.com/videooko/HomeWall/releases) та встановіть: `adb install -r -g HomeWall.apk`.
2. **Варіант А (офіційна інтеграція Fully Kiosk Browser):** *Налаштування → Пристрої та служби → Додати інтеграцію → Fully Kiosk Browser* → IP планшета, пароль `homewall`.
3. **Варіант Б (MQTT Auto-Discovery):** увімкніть MQTT у HomeWall, впишіть IP/логін/пароль Mosquitto — пристрій сам з’явиться в розділі **MQTT**.

### Автоматизація захисту батареї (25–80%)
```yaml
alias: "Захист батареї планшета (25-80%)"
trigger:
  - platform: numeric_state
    entity_id: sensor.homewall_battery
    below: 25
    id: charge_on
  - platform: numeric_state
    entity_id: sensor.homewall_battery
    above: 80
    id: charge_off
action:
  - choose:
      - conditions: "{{ trigger.id == 'charge_on' }}"
        sequence:
          - service: switch.turn_on
            target:
              entity_id: switch.tablet_charger_plug
      - conditions: "{{ trigger.id == 'charge_off' }}"
        sequence:
          - service: switch.turn_off
            target:
              entity_id: switch.tablet_charger_plug
```

---

## License / Ліцензія

Released under the [MIT License](LICENSE).
