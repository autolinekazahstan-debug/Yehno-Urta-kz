# Аудит открытого кода для Jarvis Home KZ

Дата исследования: 29 декабря 2026 года.

Цель — найти готовые компоненты и идеи, не превращая Jarvis Home в оболочку обязательного Home Assistant.

## Кандидаты

| Проект | Лицензия / статус | Что полезно | Решение |
|---|---|---|---|
| [Kite AOS](https://github.com/andrew-malitchuk/kite-aos) | Apache-2.0 | Kotlin, Compose, modular architecture, MQTT, resilience, discovery patterns | Изучать архитектуру и UX. Не брать как ядро: продукт ориентирован на HA dashboard. |
| [Android Home Assistant Wall Panel](https://github.com/imTigger/Android-Home-Assistant-Wall-Panel) | Apache-2.0 (указано в README) | Native Compose tiles, local WebSocket, device state, night mode | Использовать как UX reference; не использовать HA API как обязательный слой. |
| [AlexxIT/YandexStation](https://github.com/AlexxIT/YandexStation) | MIT | Реальные исследования управления Яндекс Станциями, local/cloud capabilities, TTS/media | Изучить протокол и ограничения. Код Python интеграции не является готовым Android SDK и зависит от HA. Не переносить код без отдельной проверки зависимостей и лицензии. |
| [Nordic kotlin-nrf-matter](https://github.com/nordicsemi/kotlin-nrf-matter) | Библиотека alpha | Kotlin/Compose Matter commissioning и control, пример собственного Matter controller | Только экспериментальный spike. Проверить зрелость, Android/Google Play Services зависимости, NDK и устройства. |
| [Project CHIP / connectedhomeip](https://github.com/project-chip/connectedhomeip) | Apache-2.0 | Эталонная реализация Matter, Android CHIPTool и протокол | Использовать как первичный технический reference; не тащить весь стек в первый APK без оценки размера и сборки. |
| [Android NSD documentation](https://developer.android.com/develop/connectivity/wifi/use-nsd) | Android SDK | DNS-SD/mDNS discovery на Android | Использовать нативный API как первый discovery механизм. |
| [Eclipse Paho Android](https://github.com/eclipse-paho/paho.mqtt.android) | EPL-2.0 / EDL-1.0 | MQTT client features, reconnect, TLS, persistence | Не принимать автоматически: проверить активность поддержки и совместимость с актуальным Android/Gradle. Рассмотреть альтернативы перед выбором. |

## Выводы

1. Готовой бесплатной Android-библиотеки, которая сама управляет всеми брендами умного дома без сервера, не существует.
2. Kite и Wall Panel полезны как образцы Android UI и архитектурных решений, но не решают автономную интеграцию с устройствами.
3. Яндекс Станция — отдельный риск. Известный открытый проект интеграции работает внутри Home Assistant. Наличие этой интеграции не доказывает, что Android-приложение сможет управлять колонкой напрямую.
4. Matter — перспективная основа для новых устройств, но commissioning и управление требуют отдельного controller stack, совместимой сети и проверки поддержки конкретного Android устройства.
5. NSD/mDNS — безопасная стартовая точка обнаружения, но оно найдёт только сервисы, которые действительно объявляют себя в сети. Оно не определит автоматически любой Wi-Fi гаджет.
6. MQTT — транспорт сообщений, а не автоматический универсальный драйвер устройств. Нужен доступный брокер и договорённый topic/schema.

## Правила использования стороннего кода

- Проверять LICENSE в конкретном репозитории и в каждой подключаемой библиотеке.
- Сохранять NOTICE/copyright при заимствовании кода.
- Не копировать большие фрагменты проекта без необходимости.
- Предпочитать официальные Android API и стандартизованные протоколы.
- Для reverse-engineered vendor protocol фиксировать риски поломки, безопасность и условия использования.
- Не встраивать API-ключи, cookies или учётные данные пользователей.

## Источники

- https://github.com/andrew-malitchuk/kite-aos
- https://github.com/imTigger/Android-Home-Assistant-Wall-Panel
- https://github.com/AlexxIT/YandexStation
- https://github.com/nordicsemi/kotlin-nrf-matter
- https://github.com/project-chip/connectedhomeip
- https://developer.android.com/develop/connectivity/wifi/use-nsd
- https://developer.android.com/develop/background-work/services/fgs
- https://github.com/eclipse-paho/paho.mqtt.android
