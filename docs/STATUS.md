# Jarvis Home KZ — текущий статус

Проверка: 29 декабря 2026 года.

## Репозиторий и CI
- Репозиторий: https://github.com/autolinekazahstan-debug/Yehno-Urta-kz
- Основная ветка: main.
- Предыдущий core registry commit прошёл CI: run 52406309934.
- Room rules schema, DAO и миграция прошли CI: run 52409244513.
- RuleEngine и разделение core/data прошли CI: runs 52409263572 и 52409212289.
- Текущий интегральный коммит с unit tests: 4347560dcdd0d37b476755ef56481353970832f8.
- Его GitHub Actions run 52409292888: **success**. Build debug APK, Run unit tests и Upload debug APK завершились успешно.

## Реализовано
- Kotlin + Compose, RU/KZ, тёмная дизайн-система.
- Room v1: Home, Room, Device, DeviceCapability.
- Room v2: AutomationRule, Condition, Action; migration v1→v2.
- LocalAutomationRepository.
- IntegrationAdapter, IntegrationRegistry, CommandDispatcher.
- RuleEngine с ручным запуском, последовательным выполнением действий и fail-closed проверкой условий.
- Unit tests для командной политики и RuleEngine.

## Не реализовано
- RuleEngine ещё не подключён к Compose UI.
- Нет редактора сценариев и кнопки ручного запуска на экране.
- Нет NFC reader/writer и записи NDEF.
- Нет Wi-Fi/time/charging trigger sources.
- Нет NSD/mDNS discovery и production device adapters.
- Нет теста Room migration на реальном Android SQLite runtime.
- Нет физической проверки NFC на целевом телефоне.

## Следующий этап
1. Подключить Room repositories к Compose UI.
2. Добавить редактор правил и кнопку ручного запуска для правил, чьи устройства реально подключены и управляемы.
3. Добавить instrumentation test для миграции Room v1→v2.
4. Только после ручного сценария перейти к NFC NDEF read/write и тесту на физическом устройстве.

## Качество
Никаких демонстрационных устройств. Не считать Discovered равным Connected, а Connected — равным Controllable. Не считать NFC-метку аутентификацией. Не сообщать о выполнении действия без подтверждения адаптера.
