# Open-source research: local triggers and on-device agents

Проверено 29 декабря 2026 года. Проекты рассматриваются как источники идей и кода только после отдельной проверки лицензии, состояния проекта и совместимости Android.

## NFC / local automation
- [NFCC](https://github.com/PATILYASHH/nfcc): локально ориентированный NFC automation project, в GitHub указан MIT. Полезен как reference по UX «tap → automation», но не как готовая Kotlin-библиотека для нашего приложения.
- [NFC-Automation / Automagic-Home-Assistant](https://github.com/NFC-Automation/Automagic-Home-Assistant): пример физических NFC-взаимодействий для домашней автоматизации; демонстрирует удобство меток и пользовательских сценариев, но завязан на Home Assistant.
- [nfcpy / ndeflib](https://github.com/nfcpy/ndeflib): полезный справочник по NDEF record/message форматам, но Python-библиотека не нужна в Android runtime.
- Официальная документация Android: https://developer.android.com/develop/connectivity/nfc/nfc и https://developer.android.com/reference/android/nfc/NfcAdapter.

Упомянутые в обсуждении названия TapNC и HueNFC не удалось однозначно сопоставить с проверенными Android-репозиториями. Не добавлять зависимости и не копировать код до точного подтверждения репозитория и лицензии.

## On-device agents
- [NousResearch Hermes Agent](https://github.com/NousResearch/hermes-agent): документация описывает Android/Termux path, но не весь функционал desktop extras доступен на Android; voice extra имеет известные ограничения Android wheel dependencies. Это не замена детерминированному локальному RuleEngine.
- [Hermes Agent Mobile](https://github.com/phaneron23/hermes-agent-mobile): независимый Android client/bridge для Hermes Agent. Полезен как UX reference, но не как local smart-home automation core.

## Архитектурный вывод
RuleEngine должен быть детерминированным и работать без LLM, интернета и API keys. NFC/Wi-Fi/time/charging — источники событий. Локальный AI-парсер в будущем может переводить естественный язык в draft-правило, но правило должно пройти валидацию, отображаться пользователю и сохраняться только после подтверждения.
