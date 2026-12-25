# HomeWall

[![Build HomeWall APK](https://github.com/videooko/HomeWall/actions/workflows/build.yml/badge.svg)](https://github.com/videooko/HomeWall/actions/workflows/build.yml)
[![Latest Release](https://img.shields.io/github/v/release/videooko/HomeWall)](https://github.com/videooko/HomeWall/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**Безкоштовний, легкий, open-source (MIT) нативний Kotlin-додаток для настінних планшетів Home Assistant.**

Створений як повністю відкрита й безкоштовна альтернатива **Fully Kiosk Browser** — оптимізований для стабільної роботи навіть на старих планшетах починаючи з **Android 7.0 (SDK 24)** до **Android 15/16**.

[🇬🇧 English documentation (README.md)](README.md)

---

## Можливості

- **100% нативний Kotlin + WebView** — мінімальний розмір APK та витрата ОЗП, апаратне прискорення, WebSocket/DOM Storage, автооновлення при відновленні Wi-Fi або за таймером, чистий екран помилки замість білого екрана.
- **Вбудоване приховування шапки та бокового меню Home Assistant (без HACS)** — одним перемикачем ховає верхню панель і ліве меню всередині Home Assistant прямо через Shadow-DOM CSS-ін’єкцію (працює з налаштувань планшета, веб-адмінки, REST API `hideHaHeader` та MQTT-перемикача).
- **Режим кіоску (Lockdown)** — повноекранний Immersive-режим, запуск замість головного екрана (Launcher), автозапуск після перезавантаження, блокування кнопки «Назад», PIN-код на налаштування та вихід (свайп з лівого краю або 7 тапів у лівий верхній кут).
- **Два способи інтеграції з Home Assistant (без HACS-плагінів):**
  1. **Офіційна інтеграція `Fully Kiosk Browser` (`:2323`)** — вбудований HTTP REST API, сумісний із HA (`deviceInfo`, `listSettings`, `setStringSetting`, `setBooleanSetting`, `screenOn`, `screenOff`, `startScreensaver`, `stopScreensaver`, `loadURL`, `textToSpeech`, `playSound`, `setAudioVolume`, `lockKiosk`, `unlockKiosk`, `getCamshot`).
  2. **Нативний MQTT Auto-Discovery** — автоматична реєстрація пристрою в Home Assistant (батарея, температура, ОЗП, вільне місце, IP, поточний URL, датчики світла/наближення, перемикачі екрана/заставки/кіоску/руху, яскравість, таймери, TTS).
- **Вбудована темна веб-адмінка (офлайн)** — доступна за адресою `http://<IP-планшета>:2323` у локальній мережі (жодних зовнішніх CDN).
- **Пробудження екрана та датчики:**
  - Економна детекція руху фронтальною камерою (`Camera2`, мінімальна роздільність YUV, налаштування чутливості та інтервалу).
  - Автоматичне використання апаратного датчика наближення та освітленості (якщо вони є в планшеті).
  - Дистанційне пробудження по HTTP/MQTT від зовнішніх Zigbee/mmWave датчиків.
- **Аудіо та TTS** — системний синтез мовлення Android (TTS), програвання аудіо за URL, керування гучністю.
- **Дві мови інтерфейсу** — українська та англійська.

---

## Швидкий старт

### 1. Встановлення на планшет
Завантажте APK із **GitHub Releases** або зберіть локально, після чого встановіть:
```bash
adb install -r -g HomeWall.apk
```
У **Налаштуваннях HomeWall** рекомендується:
- Вказати **Стартовий URL** Home Assistant (напр. `http://192.168.50.10:8123`).
- Надати дозвіл на **зміну системної яскравості**.
- Дозволити **ігнорувати оптимізацію батареї**.
- Увімкнути **адміністратор пристрою** (для апаратного вимкнення екрана).
- За потреби надати дозвіл на **камеру** (для детекції руху).

### 2. Підключення до Home Assistant

#### Варіант А: Через вбудовану інтеграцію Fully Kiosk Browser
1. У Home Assistant: **Налаштування → Пристрої та служби → Додати інтеграцію → Fully Kiosk Browser**.
2. Вкажіть IP планшета (напр. `192.168.50.46`) та пароль адмінки (за замовчуванням: `homewall`).
3. Готово — батарея, екран, яскравість, заставка, URL і TTS одразу з’являться в HA.

#### Варіант Б: Через MQTT Auto-Discovery
1. У налаштуваннях HomeWall (або через веб-адмінку `http://<IP-планшета>:2323`) увімкніть **MQTT Auto-Discovery** і вкажіть адресу брокера Mosquitto.
2. Планшет автоматично з’явиться в розділі **MQTT** з усіма сенсорами та елементами керування.

---

## Автоматизація захисту батареї (25–80%)

Щоб акумулятор стаціонарного планшета не здувся, живіть його через розумну розетку:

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

## Збірка з вихідного коду

Потрібні **JDK 17** та **Android SDK 34**.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Зібраний APK: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Ліцензія

Проєкт поширюється під ліцензією [MIT](LICENSE).
