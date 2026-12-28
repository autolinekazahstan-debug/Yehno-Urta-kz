# Jarvis Home KZ — фундамент этапа 1

## Обязательные ограничения

- Android-first и Local First: базовый функционал не зависит от отдельного компьютера, сервера, Raspberry Pi или Home Assistant.
- Никаких обязательных API-ключей, токенов сторонних сервисов, регистраций или подписок.
- Запрещены обход авторизации, извлечение чужих cookies/tokens и небезопасные методы доступа.
- Приоритет бесплатным открытым технологиям с проверенной лицензией.
- Неизученные API, лицензии, прошивки и совместимость маркировать «требует проверки».
- Облачные интеграции, если они появятся, необязательны и не блокируют локальные функции.

## Архитектурные слои

1. `app` — composition root, Android lifecycle и навигация.
2. `core/model` — доменные модели, не зависящие от UI, Android Context, БД и сетевых DTO.
3. `core/integration` — контракты адаптеров и типы результатов.
4. `domain` — use cases, политики безопасности, маршрутизация команд и сценарии.
5. `data/local` — Room entities, DAO, миграции и локальные источники данных.
6. `data/repository` — реализация репозиториев и мапперы.
7. `discovery` — NSD/mDNS и последующие discovery-механизмы.
8. `integrations` — независимые HTTP, MQTT, Matter, BLE и vendor адаптеры.
9. `service` — opt-in foreground runtime и восстановление сети.
10. `ui` — Compose-экраны, компоненты, тема и ресурсы RU/KZ.

На первом этапе сохраняем один Gradle-модуль `app` и используем package-level модульность. Делить на Gradle-модули будем только при появлении реальных границ и необходимости изоляции зависимостей.

## Доменные модели

- `Home`: id, name, createdAtEpochMs.
- `Room`: id, homeId, name, sortOrder.
- `Device`: id, roomId?, name, manufacturer?, model?, integrationId, discoveryStatus, connectionStatus, controlStatus, capabilities, lastSeenAtEpochMs?.
- `DeviceCapability`: key, kind, label, minValue?, maxValue?, unit?.
- `DeviceState`: deviceId, values, updatedAtEpochMs, isStale.
- `DeviceCommand`: id, deviceId, capabilityKey, parameters, createdAtEpochMs, status.
- `Scene`: id, name, actions, enabled.
- `Automation`: id, name, trigger, conditions, actions, enabled.
- `IntegrationAdapter`: discover, connect, getCapabilities, getState, execute, disconnect.

### Состояния устройства не смешиваются

- `DISCOVERED`: найден сетевой сервис.
- `CONNECTED`: сопряжение/соединение проверено.
- `CONTROLLABLE`: адаптер подтвердил минимум одну capability.
- `OFFLINE` и `ERROR`: состояние связи, не признак совместимости.

Команда разрешается только при наличии соответствующей подтверждённой capability. Отправка команды не равна успеху: результат должен быть подтверждён ответом или обновлением состояния; тайм-аут отображается как неподтверждённый результат.

## Границы интеграции

Адаптер не зависит от Compose, не меняет Room напрямую и не хранит секреты в доменных моделях. Он сообщает найденные сервисы, результат подключения, подтверждённые capabilities, состояние и результат команды. Авторизация выполняется только легитимным способом, предусмотренным устройством или протоколом.

## Безопасность

- Секреты не помещаются в `DeviceCommand`, `DeviceState`, исходники или логи.
- Для секретов использовать Android Keystore и минимальное локальное хранение.
- TLS-соединения требуют проверки сертификата; отключение проверки запрещено.
- Pairing требует явного подтверждения пользователя.
- Опасные команды требуют отдельной политики и подтверждения.
- Диагностика должна редактировать адреса/идентификаторы и исключать секреты.

## Проверки и критерии этапа 1

- [x] Android-first / Local First и запрет обязательных сторонних credentials закреплены.
- [x] Определены модели Home, Room, Device, DeviceCapability, DeviceState, DeviceCommand, Scene, Automation.
- [x] Определён контракт IntegrationAdapter и разделены discovery/connection/control.
- [x] Закреплена дизайн-система и RU/KZ правила.
- [ ] Unit tests и Android debug build должны пройти в CI после коммита.
- [ ] Проверка установки и визуальная проверка на реальном телефоне остаются обязательными перед закрытием этапа.
- [ ] Контрастность WCAG AA должна быть проверена по фактическим цветовым парам инструментально.

Этап 1 не включает реальное сетевое обнаружение, интеграции, голос, сценарии и круглосуточный фон. Это следующие этапы, и они не объявляются выполненными заранее.
