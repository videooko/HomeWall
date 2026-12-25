# HomeWall

[![Build HomeWall APK](https://github.com/videooko/HomeWall/actions/workflows/build.yml/badge.svg)](https://github.com/videooko/HomeWall/actions/workflows/build.yml)
[![Latest Release](https://img.shields.io/github/v/release/videooko/HomeWall)](https://github.com/videooko/HomeWall/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**Free, lightweight, open-source (MIT) native Kotlin Android kiosk app for Home Assistant wall tablets.**

Designed as a zero-cost, full-control alternative to Fully Kiosk Browser — optimized to run smoothly even on older tablets starting from **Android 7.0 (SDK 24)** up to **Android 15/16**.

[🇺🇦 Українська документація (README.uk.md)](README.uk.md)

---

## Features

- **Native Kotlin + WebView** — tiny footprint, no React Native / Flutter overhead, hardware-accelerated rendering, full WebSocket/DOM Storage support, automatic reload on Wi-Fi reconnect or idle schedule, clean offline error screen.
- **Built-in Hide HA Header & Sidebar (No HACS Needed)** — one toggle cleanly hides Home Assistant's top bar and left navigation drawer directly via Shadow-DOM CSS injection (controllable from tablet settings, Web Admin UI, REST API `hideHaHeader`, and MQTT switch).
- **Kiosk Lockdown** — Immersive sticky fullscreen, optional default Home Launcher, auto-launch on boot, Back-button lock, PIN-protected settings & exit (swipe from left edge or tap top-left corner 7 times).
- **Dual Home Assistant Integration (Zero Custom Plugins Required)**
  1. **Official `Fully Kiosk Browser` Integration Compatible (`:2323`)** — built-in HTTP REST API (`deviceInfo`, `listSettings`, `setStringSetting`, `setBooleanSetting`, `screenOn`, `screenOff`, `startScreensaver`, `stopScreensaver`, `loadURL`, `textToSpeech`, `playSound`, `setAudioVolume`, `lockKiosk`, `unlockKiosk`, `getCamshot`, etc.).
  2. **Native MQTT Auto-Discovery** — automatic entity registration in Home Assistant (battery, temperature, RAM, storage, IP, current URL, light/proximity sensors, screen/screensaver/kiosk/motion switches, brightness & timeout sliders, reload/TTS/URL controls).
- **Offline Dark-Mode Web Admin UI** — open `http://<tablet-ip>:2323` from any browser on your LAN (zero external CDN requests).
- **Smart Screen Wake & Battery Protection Telemetry**
  - Low-CPU front camera motion detection (`Camera2`, smallest YUV frame, configurable sensitivity & interval).
  - Hardware proximity & ambient light sensor support (automatically detected if present).
  - Accurate battery level, charging state, temperature & voltage reporting for 25–80% smart plug charging automations.
- **Audio & TTS** — native Android Text-to-Speech, audio URL playback, and volume control.
- **Localized UI** — English & Ukrainian.

---

## Quick Start

### 1. Install on Android
Download the APK from **GitHub Releases** (or build it yourself below) and install via ADB or file manager:
```bash
adb install -r -g HomeWall.apk
```
Recommended system setup inside **HomeWall Settings**:
- Set your Home Assistant **Start URL** (e.g. `http://192.168.1.10:8123`).
- Grant **Modify System Settings** (for screen brightness control).
- Grant **Ignore Battery Optimization** (keeps HTTP server & MQTT alive 24/7).
- Enable **Device Admin** (allows `screenOff` to physically lock/turn off the display).
- Grant **Camera Permission** if you want front-camera motion wake.
- Optionally set HomeWall as the **Default Home Launcher**.

### 2. Connect to Home Assistant

#### Option A: Built-in Fully Kiosk Integration (Easiest — No MQTT Needed)
1. In Home Assistant go to **Settings → Devices & Services → Add Integration → Fully Kiosk Browser**.
2. Enter your tablet's IP address (e.g. `192.168.50.46`) and your HomeWall Remote Admin password (default: `homewall`).
3. Done! Battery, screen switch, brightness, URL loading, screensaver, and TTS are immediately available.

#### Option B: MQTT Auto-Discovery
1. Open HomeWall Settings (or Web Admin UI at `http://<tablet-ip>:2323`).
2. Enable **MQTT Auto-Discovery** and enter your Mosquitto broker host, port (`1883`), username, and password.
3. The tablet automatically appears under **Settings → Devices & Services → MQTT** with all sensors, switches, numbers, buttons, and text entities.

---

## REST API Reference (`:2323`)

```text
GET http://<tablet-ip>:2323/?cmd=<command>&password=<password>&type=json
```

| Command | Extra params | Description |
|---|---|---|
| `deviceInfo` | — | Full device telemetry & state JSON |
| `listSettings` | — | Current configuration JSON |
| `setStringSetting` / `setBooleanSetting` | `key`, `value` | Update setting dynamically |
| `screenOn` / `screenOff` | — | Wake or turn off screen |
| `startScreensaver` / `stopScreensaver` | — | Toggle clock / black screensaver |
| `loadURL` / `loadStartURL` | `url` | Navigate dashboard or return home |
| `clearCache` / `restartApp` | — | Maintenance actions |
| `lockKiosk` / `unlockKiosk` | — | Toggle kiosk lockdown |
| `enableLockedMode` / `disableLockedMode` | — | Toggle maintenance overlay |
| `textToSpeech` / `stopTextToSpeech` | `text`, `locale`, `queue` | Speak text on tablet speaker |
| `playSound` / `stopSound` | `url`, `stream` | Play audio URL |
| `setAudioVolume` | `level` (0–100), `stream` | Adjust volume |
| `triggerMotion` | — | Simulate motion wake & MQTT event |
| `getCamshot` | — | Latest JPEG frame from front camera |

---

## Battery Protection Automation Example (Home Assistant)

Prevent lithium-ion battery swelling on 24/7 wall tablets by powering the charger through a smart plug:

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

---

## Building from Source

Requires **JDK 17** and **Android SDK 34**.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

---

## License

Released under the [MIT License](LICENSE).
