# Jarvis Home KZ — текущий статус

Проверка: 29 декабря 2026 года.

## Репозиторий и CI
- Репозиторий: https://github.com/autolinekazahstan-debug/Yehno-Urta-kz
- Основная ветка: main.
- Room и RuleEngine foundation прошли CI ранее.
- Wi-Fi trigger core + TriggerRuntime: run 52410117182 — Build debug APK, unit tests и artifact upload успешны.
- Wi-Fi transport observer (включая сеть без интернета): run 52410202517 — Build debug APK, unit tests и artifact upload успешны.
- Тесты для wifi_away и запрета ручного запуска Wi-Fi правила: run 52410275454 — Build debug APK, unit tests и artifact upload успешны.
- Последний небольшой fix: точное сравнение SSID с учётом регистра, commit 618e9f67327571c601d915e8f9a88274552a4f22. Его CI run 52410356850 ещё выполняется на момент этой записи.

## Реализовано
- Kotlin + Compose, RU/KZ, графитово-красная дизайн-система с золотом и бирюзой.
- Room v1: Home, Room, Device, DeviceCapability.
- Room v2: AutomationRule, Condition, Action; migration v1→v2.
- LocalAutomationRepository, включая выбор включённых правил по trigger type.
- IntegrationAdapter, IntegrationRegistry, CommandDispatcher.
- RuleEngine: ручной запуск и автоматическая маршрутизация wifi_home / wifi_away.
- TriggerSource / TriggerEvent / TriggerRuntime.
- WifiPresenceTriggerSource: события смены присутствия по SSID, без фонового сканирования; unknown state fail-safe.
- Unit tests для RuleEngine и TriggerRuntime.

## Не реализовано
- RuleEngine и repositories ещё не подключены к Compose UI.
- Нет редактора правил и кнопки ручного запуска на экране.
- Нет настройки и сохранения домашнего SSID в UI.
- Нет runtime permission request для ACCESS_FINE_LOCATION.
- TriggerRuntime ещё не запущен из Foreground Service; фоновая работа не включена.
- Нет NSD/mDNS discovery и production device adapters.
- Нет теста Room migration на реальном Android SQLite runtime.
- Нет физической проверки Wi-Fi transitions на целевом телефоне.

## Следующий этап
1. Подключить Room repositories к Compose UI и создать редактор правил.
2. Добавить экран настройки домашней Wi-Fi сети и запрос разрешения только при включении presence.
3. Подключить TriggerRuntime к opt-in Foreground Service с понятным уведомлением.
4. Проверить приход/уход, переходы между точками доступа, отключение интернета, отзыв разрешения и перезагрузку на физическом телефоне.
5. Затем переходить к NFC и NSD/mDNS по очереди.

## Качество
Никаких демонстрационных устройств. Не считать Discovered равным Connected, а Connected — равным Controllable. Не считать Wi-Fi SSID или NFC-метку надёжной аутентификацией. Не сообщать об успешном выполнении команды без подтверждения адаптера.
