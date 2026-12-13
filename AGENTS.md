# Заметки по проекту «Мафия · нейро» (Android)

## Сборка
- В песочнице агента **нет JDK и Android SDK** — APK там не собирается. Проверка только на стороне разработчика.
- APK собирается у вас: либо Android Studio / `./gradlew assembleDebug`, либо GitHub Actions (`.github/workflows/build-apk.yml`, кнопка Run workflow).
- `build.gradle.kts` подписывает debug-сборку файлом `debug.keystore` из корня проекта. В CI он генерируется шагом `keytool`; при локальной сборке его тоже нужно создать (`debug.keystore`, storepass `android`, alias `androiddebugkey`).
- Release-сборка требует `my-upload-key.jks` и переменных `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`.
- `google-services.json` в проекте нет: плагин работает в режиме WARN (`googleServices.missing.passthrough=true`), сборку это не ломает.

## Архитектура
- `app/src/main/java/com/example/game/Roles.kt` — каталог 44 ролей (команды, ночные действия, раздача: balanced / madness / manual). Чистый Kotlin, без Android — можно логировать/тестировать отдельно.
- `app/src/main/java/com/example/game/Lang.kt` — локализация uk/ru/en: ключ → `arrayOf(ru, uk, en)`, точка входа `L.t("key")`, текущий язык в `L.lang`.
- `app/src/main/java/com/example/net/LanServer.kt` — свой HTTP + WebSocket сервер на `java.net` (без сторонних зависимостей): страница входа, `/state`, комната, лобби-чат, ретрансляция голоса. Плюс `NetUtil.lanIp()`.
- `app/src/main/assets/join.html` — страница для людей: вход по имени, лобби-чат, push-to-talk голос, лента партии, своя роль, кнопки речи/голоса.
- `app/src/main/java/com/example/viewmodel/MafiaViewModel.kt` — вся партия: промпты, ночная/дневная фазы по ролям, ожидание хода людей, публикация состояния для комнаты.
- `public/assets/aistudio/mafia-dark__4__422ad94b.html` — исходный веб-прототип (эталон промптов и логики), в рантайме не используется.

## Что важно знать при правках
- После любого изменения игрового состояния надо звать `publishState()`, иначе у людей в комнате останется старая картина.
- Состояние для людей (`buildState()`) — JSON собирается руками через `LanServer.esc()`, разбор на клиенте простой: править обе стороны вместе.
- Ссылка на комнату — локальная: `http://<lan-ip>:<порт>/room/<КОД>`, работает только в одной Wi-Fi сети. Интернет-ссылка потребует внешнего туннеля.
- Голос — Opus-чанки браузеров, которые ретранслирует сервер (push-to-talk). ИИ голос не слышит, хост-приложение звук не играет.
- Роли по умолчанию жёстко завязаны на id из `Roles.kt`: в фазах ночи/дня используются `Roles.isMafiaLike()` и `Act` — не хардкодить «mafia»/«sheriff» в новой логике.
- Сервер живёт в ViewModel (останавливается в `onCleared`). При сворачивании приложения Android может его усыпить — фоновая работа потребует foreground-сервиса.
