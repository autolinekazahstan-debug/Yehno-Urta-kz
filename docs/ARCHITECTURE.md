# Jarvis Home KZ — локальная Android-архитектура

## Цель
Android-приложение координирует локальные устройства и сценарии. Home Assistant, Яндекс и любые облака — необязательные адаптеры, не фундамент системы.

## Слои
1. Presentation: Compose UI.
2. Domain: Home, Room, Device, Capability, State, Command, Automation.
3. Policy: проверка статуса устройства, capability, риска и подтверждения.
4. IntegrationRegistry: адаптеры по integration ID.
5. CommandDispatcher: единая точка отправки команд.
6. RuleEngine: ручной запуск и обработка TriggerEvent; все действия идут через один CommandDispatcher.
7. TriggerSources: независимые источники TriggerEvent (Wi-Fi presence реализован; NFC, время и зарядка запланированы).
8. TriggerRuntime: собирает потоки источников в coroutine scope, изолирует отказ одного источника от остальных.
9. Protocol adapters: HTTP/REST, MQTT, Matter, BLE и vendor LAN APIs.
10. Room persistence: правила, действия, условия, устройства и локальные состояния.
11. Background runtime: opt-in Foreground Service, работающий в рамках ограничений Android.

## Реализованное ядро
- IntegrationAdapter, IntegrationRegistry и CommandDispatcher.
- Command policy проверяет совпадение deviceId, статус PENDING, CONNECTED, CONTROLLABLE и наличие запрошенной capability.
- Room v2 хранит AutomationRuleEntity, AutomationConditionEntity и AutomationActionEntity.
- AutomationRepository сохраняет и наблюдает правила, включает/выключает и удаляет их; также выбирает включённые правила по trigger type.
- RuleEngine поддерживает ручной запуск и onTriggerEvent для wifi_home / wifi_away.
- Действия выполняются последовательно. Первое неподтверждённое действие останавливает конкретное правило.
- Неподдерживаемые условия блокируются, а не считаются истинными.
- Runtime не зависит от Compose и Room: использует доменный RuleStore и RuleDeviceLookup.
- WifiPresenceTriggerSource наблюдает Wi-Fi transport через ConnectivityManager, не запускает периодическое сканирование сетей и не требует интернет-доступа у точки доступа.

Это пока не полностью работающая фоновая автоматизация. TriggerRuntime ещё не запущен из Foreground Service, домашний SSID ещё не настраивается через UI, runtime-разрешение ещё не запрашивается, а реальные действия возможны только при наличии подключённых controllable устройств и адаптеров.

## Поток выполнения
1. TriggerSource публикует TriggerEvent.
2. TriggerRuntime собирает события источников.
3. RuleEngine выбирает включённые правила соответствующего типа.
4. ConditionEvaluator проверяет каждое условие; неизвестное условие отклоняется.
5. RuleEngine разрешает Device и создаёт DeviceCommand.
6. CommandDispatcher проверяет безопасность и capability.
7. Registry выбирает IntegrationAdapter.
8. Адаптер возвращает Confirmed / Rejected / Failed / TimedOut.
9. RuleEngine прекращает выполнение текущего правила при первой ошибке или тайм-ауте. Успех сообщается только после подтверждения всех действий.

## Wi-Fi presence
- Источник использует ConnectivityManager.registerNetworkCallback с TRANSPORT_WIFI; он наблюдает подключённый Wi-Fi transport, включая сеть без интернета, и не выполняет startScan.
- SSID сравнивается точно с учётом регистра: имена Wi-Fi сетей чувствительны к регистру.
- Для чтения SSID Android требует доступ к location-sensitive Wi-Fi information; приложение объявляет ACCESS_FINE_LOCATION. Разрешение нужно запросить у пользователя при включении функции.
- Если SSID неизвестен или разрешение отсутствует, источник выдаёт SourceUnavailable; это никогда не превращается в событие «ушёл».
- Начальное состояние «не дома» задаёт baseline и не запускает автоматизацию ухода. Повторные одинаковые состояния не эмитятся.
- Совпадение только по SSID не является криптографическим доказательством присутствия: одинаковое имя сети может встречаться в другом месте. BSSID/набор точек доступа можно добавить как дополнительную проверку при настройке.

## NFC: безопасность и ограничения
- Метка содержит идентификатор правила или opaque tag token, но не команды устройств, пароли и API-токены.
- Сканирование не является доказательством личности пользователя: NDEF-метку можно прочитать и клонировать.
- Опасные действия (замки, нагреватели, плиты, удалённый shell и т.п.) не выполняются автоматически только из-за NFC.
- Неизвестная, отключённая или отвязанная метка не запускает сценарий.
- Android dispatch и фоновое поведение NFC должны быть проверены на конкретной версии Android.

## Текущая модель хранения
Rule table: id, name, enabled, triggerType, triggerConfiguration, createdAt.
Conditions: ruleId, position, type, configuration.
Actions: ruleId, position, deviceId, capabilityKey, parameters.
Триггеры Wi-Fi используют уже существующее строковое поле triggerType; миграция Room для их добавления не требуется.

## Безопасность
- Секреты хранить через Android Keystore, не в Git, логах или NDEF.
- Только локальные протоколы, если они документированы и безопасны; внешние соединения — TLS.
- Pairing требует явного подтверждения пользователя.
- Никаких произвольных shell-команд или скрытого обхода авторизации.
- Сценарий не считается успешным без подтверждения каждого действия.
- Отмена coroutine пробрасывается вызывающему коду.

## Android как домашний центр
Android ограничивает фоновые процессы, NFC dispatch, microphone access и энергопотребление. Домашний центр должен включаться явно, показывать постоянное уведомление и учитывать battery optimization. Нельзя обещать гарантированную работу 24/7 без тестирования конкретного телефона. Для критически важных автоматизаций позднее можно предложить отдельный локальный hub, но он не обязателен для первой версии.
