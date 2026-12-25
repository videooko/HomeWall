# HomeWall

[![Build HomeWall APK](https://github.com/videooko/HomeWall/actions/workflows/build.yml/badge.svg)](https://github.com/videooko/HomeWall/actions/workflows/build.yml)
[![Latest Release](https://img.shields.io/github/v/release/videooko/HomeWall)](https://github.com/videooko/HomeWall/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**Безкоштовний, легкий, open-source (MIT) нативний Kotlin-додаток для настінних планшетів Home Assistant.**

Створений як повністю відкрита й безкоштовна альтернатива **Fully Kiosk Browser** — оптимізований для стабільної роботи навіть на старих планшетах починаючи з **Android 7.0 (SDK 24)** до **Android 15/16**.

[🇬🇧 English documentation (README.md)](README.md)

---

## Скріншоти

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/01-kiosk-dashboard.png" alt="Повноекранна панель HomeWall" width="260" /><br/>
      <b>1. Повноекранна панель</b><br/>
      <sub>Прихована шапка та меню HA + плаваючий бейдж батареї (<code>⚡ 48%</code>)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02-screensaver.png" alt="Заставка-годинник HomeWall" width="260" /><br/>
      <b>2. Заставка-годинник</b><br/>
      <sub>Затемнений годинник і дата (або повністю чорний екран)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/03-pin-dialog.png" alt="Захист PIN-кодом HomeWall" width="260" /><br/>
      <b>3. Захист PIN-кодом</b><br/>
      <sub>Свайп з лівого краю або 7 тапів у лівий верхній кут</sub>
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/04-web-admin.png" alt="Офлайн веб-адмінка HomeWall" width="820" /><br/>
  <b>4. Офлайн веб-адмінка (<code>http://&lt;IP-планшета&gt;:2323</code>)</b><br/>
  <sub>Жива телеметрія, швидке керування (екран, заставка, оновлення, яскравість, гучність, URL, TTS із вибором мови) та повний редактор налаштувань.</sub>
</p>

---

## Пояснення до кожного екрану

1. **Повноекранна панель** — відображає обраний дашборд Home Assistant на весь екран без системних панелей Android. Якщо ввімкнено опцію *Hide HA Header & Sidebar*, додаток автоматично приховує верхню панель і ліве меню Home Assistant без HACS. У правому верхньому куті показується індикатор батареї (`⚡ 48%`): зелений під час зарядки або `> 40%`, помаранчевий (`21–40%`), червоний (`≤ 20%`).
2. **Заставка-годинник** — вмикається після вказаної кількості секунд бездіяльності. Може відображати приглушений годинник з датою або бути повністю чорною. Дотик чи рух миттєво повертають панель.
3. **Захист PIN-кодом** — у режимі кіоску кнопка «Назад» заблокована, а вхід у налаштування можливий лише через PIN (за замовчуванням `1234`), щоб ніхто випадково не збив налаштування.
4. **Веб-адмінка (`http://<IP-планшета>:2323`)** — працює повністю локально в мережі без інтернету та зовнішніх CDN. Пароль за замовчуванням: `homewall` *(відкривайте саме по `http://`, без `s`)*.

---

## Повний перелік налаштувань

| Параметр | За замовч. | Опис |
|---|---|---|
| **Start URL** | *(порожньо)* | Повна адреса вашої панелі HA (напр. `http://192.168.50.18:8123/dashboard-test/home`). |
| **Device Name** | `HomeWall <Модель>` | Назва пристрою в Home Assistant. |
| **Auto-reload on Reconnect** | `ON` | Автооновлення панелі після відновлення Wi-Fi. |
| **Auto-reload Idle Interval** | `0` хв | Періодичне перезавантаження WebView (`0` = вимкнено). |
| **Hide HA Header & Sidebar** | `OFF` | Вбудоване приховування шапки й бокового меню HA через Shadow-DOM CSS (без HACS). |
| **Show Battery Badge** | `ON` | Відображення індикатора заряду батареї у правому верхньому куті. |
| **Kiosk Mode Lock** | `OFF` | Блокування кнопки «Назад» і захист налаштувань PIN-кодом. |
| **Launch on Boot** | `ON` | Автозапуск після перезавантаження планшета. |
| **Kiosk PIN** | `1234` | Цифровий PIN-код для входу в налаштування та виходу. |
| **Keep Screen On** | `OFF` | Тримає екран постійно увімкненим. |
| **Clock on Screensaver** | `ON` | Показує годинник і дату на заставці (якщо вимкнено — чорний екран). |
| **Screen Brightness** | `180` | Робоча яскравість екрана (`0–255`). |
| **Screensaver Brightness** | `10` | Яскравість під час заставки (`0–255`). |
| **Idle to Screensaver (s)** | `0` | Секунди простою до показу заставки (`0` = вимкнено). |
| **Idle to Screen Off (s)** | `120` | Секунди простою до вимкнення екрана (`0` = вимкнено). |
| **Camera Motion Wake** | `OFF` | Пробудження екрана при русі перед фронтальною камерою (`Camera2`). |
| **Proximity Sensor Wake** | `ON` | Пробудження апаратним датчиком наближення (якщо є в планшеті). |
| **Motion Sensitivity** | `70` | Чутливість детекції руху (`1–100`). |
| **Motion Interval (ms)** | `600` | Пауза між кадрами (`200–5000` мс) для економії ресурсів CPU. |
| **HTTP Remote Admin Port** | `2323` | Порт веб-адмінки та REST API. |
| **Admin / HA Password** | `homewall` | Пароль доступу до веб-адмінки та REST API. |
| **MQTT Auto-Discovery** | `OFF` | Автоматична реєстрація сутностей у Home Assistant через MQTT. |
| **MQTT Broker Host / Port** | `""` / `1883` | IP-адреса та порт вашого брокера Mosquitto. |
| **MQTT Username / Password** | *(порожньо)* | Логін і пароль брокера MQTT. |
| **MQTT Base Topic** | `homewall` | Базовий топік MQTT. |

---

## Системні дозволи на планшеті

- **Надати дозвіл на камеру** — потрібен лише для детекції руху фронтальною камерою.
- **Дозволити зміну яскравості системи** — для апаратного регулювання підсвітки.
- **Ігнорувати оптимізацію батареї** — щоб Android/EMUI не зупиняв HTTP-сервер і MQTT у фоні.
- **Увімкнути адміністратор пристрою** — дозволяє команді `screenOff` фізично вимикати екран.
- **Зробити головним екраном (Launcher)** — гарантує, що планшет завжди залишається в HomeWall.

---

## Встановлення та інтеграція з Home Assistant

### 1. Встановлення
Завантажте APK із [GitHub Releases](https://github.com/videooko/HomeWall/releases) та встановіть:
```bash
adb install -r -g HomeWall.apk
```

### 2. Підключення до Home Assistant
- **Варіант А (офіційна інтеграція `Fully Kiosk Browser`):** *Налаштування → Пристрої та служби → Додати інтеграцію → Fully Kiosk Browser* → вкажіть IP планшета та пароль `homewall`.
- **Варіант Б (MQTT Auto-Discovery):** увімкніть MQTT у налаштуваннях HomeWall або у веб-адмінці `http://<IP-планшета>:2323`, введіть IP, порт (`1883`), логін та пароль Mosquitto — пристрій сам з’явиться у розділі **MQTT**.

---

## Автоматизація захисту батареї (25–80%)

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

Потрібні **JDK 17** та **Android SDK 34**:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Зібраний APK: `app/build/outputs/apk/debug/app-debug.apk`.

---

## Ліцензія

Проєкт поширюється під ліцензією [MIT](LICENSE).
