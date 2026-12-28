# Текущий статус Jarvis Home KZ

Последняя проверка: 29 декабря 2026 года.

## Репозиторий и CI
- Репозиторий: https://github.com/autolinekazahstan-debug/Yehno-Urta-kz
- Основная ветка: main; на момент проверки существует только одна ветка.
- Последний проверенный коммит до добавления runtime: 8d6c9d4af57d261c4bcb1daf0c106fb9f50632d6.
- GitHub Actions run 52405466473: **success**.
- Успешно завершились Build debug APK, Run unit tests и Upload debug APK.
- Артефакт Room-коммита: jarvis-home-debug, artifact ID 18096940446, размер 16,098,336 байт.
- После этого добавлены IntegrationRegistry и CommandDispatcher с unit tests; их CI ещё должен завершиться, поэтому они пока не считаются проверенными.

## Реализовано в коде
- Kotlin + Jetpack Compose, RU/KZ resources и переключение языка.
- Главный экран и навигация по пяти разделам.
- Доменные модели Home, Room, Device, Capability, State, Command, Scene, Automation.
- Room entities, relations, DAO, database и локальные repositories.
- Контракт IntegrationAdapter.
- IntegrationRegistry для регистрации адаптеров.
- CommandDispatcher и policy gate: команда не передаётся адаптеру без CONNECTED, CONTROLLABLE и подтверждённой capability.

## Ещё не реализовано
- Связь Room repositories с Compose UI и первичная инициализация Home.
- CRUD комнат и проверка сохранения после перезапуска.
- DAO/instrumentation tests и миграции.
- Реальный NSD/mDNS discovery и экран найденных сервисов.
- Production HTTP/MQTT/BLE/Matter/vendor adapters.
- Фактическое управление Яндекс Станцией Мини.
- Голос, wake word, TTS, сценарии и foreground home-center service.
- UX acceptance на физическом Android устройстве.

## Следующий шаг
Сначала дождаться CI для runtime-кода. Если он успешен, следующий технический этап — подключить Room к интерфейсу: создать домашний профиль при первом запуске, отображать комнаты из базы, реализовать создание/переименование/удаление и проверить сохранение после перезапуска. Только после закрытия этого этапа начинать NSD/mDNS discovery.

## Правило качества
Не выпускать промежуточный APK как готовый продукт. Не показывать фиктивные устройства, не считать найденное устройство управляемым и не сообщать об успехе команды без подтверждения.
