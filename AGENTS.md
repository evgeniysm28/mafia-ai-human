# Заметки по проекту «Мафия · нейро» (Android)

## Сборка
- В песочнице агента **нет JDK и Android SDK** — APK там не собирается. Проверка только на стороне разработчика.
- APK собирается у вас: либо Android Studio / `./gradlew assembleDebug`, либо GitHub Actions (`.github/workflows/build-apk.yml`, кнопка Run workflow).
- `build.gradle.kts` подписывает debug-сборку файлом `debug.keystore` из корня проекта. В CI он генерируется шагом `keytool`; при локальной сборке его тоже нужно создать (`debug.keystore`, storepass `android`, alias `androiddebugkey`).
- Release-сборка требует `my-upload-key.jks` и переменных `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`.
- `google-services.json` в проекте нет: плагин работает в режиме WARN (`googleServices.missing.passthrough=true`), сборку это не ломает.

## Архитектура
- `app/src/main/java/com/example/game/Roles.kt` — каталог 45 ролей (команды, ночные действия, раздача: balanced / madness / manual). Чистый Kotlin, без Android — можно логировать/тестировать отдельно.
- `app/src/main/java/com/example/screens/Ui.kt` — `BtnRow`: прокручиваемая строка кнопок, которая не ломает подписи по буквам.
- `app/src/main/java/com/example/screens/SettingsCommon.kt` — общее для экранов: палитра (BG/CARD/TX/LAV/MINT/ROSE), `SCard`, `LField`, `Dropdown`, `FlagRow`, `MenuRow`, `ScreenHeader`, `PagerList`, `CopyShareRow`.
- `app/src/main/java/com/example/screens/SettingsScreen.kt` — меню настроек (список разделов) и разводка подэкранов.

## Навигация (важно)
- Нижнее меню — 4 вкладки: `chat` (партия), `lobby`, `mind`, `api` (настройки). Больше вкладок не добавлять, чтобы не превращать меню в кашу.
- Настройки — это меню + подэкраны. Текущий подэкран хранится в `MafiaViewModel.settingsScreen` (`menu|me|prov|models|party|lang|roles|net|diag`), переключается `setSettingsScreen()`; `setTab()` сбрасывает его в `menu`.
- Ник хозяина комнаты: `MafiaViewModel.myNick` (prefs `myNick`, ≤20 символов), наружу — `viewModel.nick` (пусто → «Хост»). Правится в «Настройки → Мой ник» (`NickSection`), подставляется в лобби-чат (`sendLobby`) и уходит людям в `buildState()` как `host`.
- Разделы настроек разложены по файлам: `SettingsProviders.kt`, `SettingsModels.kt`, `SettingsParty.kt` (партия + язык), `SettingsNetwork.kt` (сеть + журнал), `RolesScreen.kt` (выбор ролей), `PlayersScreen.kt` (состав и модели ИИ).
- Лобби — тоже три вкладки внутри `LobbyScreen.kt`: «Комната» (сервер, случайная ссылка, старт партии, люди), «ИИ-игроки» (PlayersScreen), «Чат людей» (лобби-чат + подсказка про голос).
- Новая случайная ссылка: `MafiaViewModel.newRoomLink()` перезапускает сервер с новым кодом комнаты.

- `app/src/main/java/com/example/game/Lang.kt` — локализация uk/ru/en: ключ → `arrayOf(ru, uk, en)`, точка входа `L.t("key")`, текущий язык в `L.lang`.
- `app/src/main/java/com/example/net/LanServer.kt` — свой HTTP + WebSocket сервер на `java.net` (без сторонних зависимостей): страница входа, `/state`, комната, лобби-чат, ретрансляция голоса. Плюс `NetUtil.lanIp()`.
- `app/src/main/assets/join.html` — страница для людей: вход по имени, лобби-чат, push-to-talk голос, лента партии, своя роль, кнопки речи/голоса.
- `app/src/main/java/com/example/viewmodel/MafiaViewModel.kt` — вся партия: промпты, ночная/дневная фазы по ролям, ожидание хода людей, публикация состояния для комнаты.
- `public/assets/aistudio/mafia-dark__4__422ad94b.html` — исходный веб-прототип (эталон промптов и логики), в рантайме не используется.

## Что важно знать при правках
- `minSdk = 24`: не использовать API 26+ (`java.util.Base64`, `java.time` и т.п.) — компилятор промолчит, но приложение упадёт на Android 7. В `LanServer.kt` для этого есть свой `b64enc()`.
- `ExposedDropdownMenu` — не отдельный импорт, а член скоупа `ExposedDropdownMenuBox`: импорт `androidx.compose.material3.ExposedDropdownMenu` даёт UNRESOLVED_IMPORT, вызывать можно только внутри лямбды бокса.
- Строки кнопок собирай через `screens/Ui.kt → BtnRow(spacing = …)`, а не `Row(horizontalArrangement = …)`. Обычный Row сжимает кнопки до нулевой ширины, и подпись превращается в вертикальную «капсулу» на всю высоту. Внутрь `BtnRow` нельзя класть детей с `Modifier.weight()` — там остаётся обычный Row. Подписи кнопок держи с `maxLines = 1, softWrap = false`.
- После любого изменения игрового состояния надо звать `publishState()`, иначе у людей в комнате останется старая картина.
- `LField(label, value, onChange, password)` — лямбда передаётся третьим аргументом позиционно; хвостовая лямбда не работает (последний параметр `password: Boolean`).
- Экраны настроек (`Settings*.kt`) лежат в пакете `com.example.screens` и не имеют общих wildcard-импортов: в каждом файле нужны свои `import androidx.compose.ui.Modifier` и `@OptIn(ExperimentalMaterial3Api::class)` там, где есть `menuAnchor()`/`ExposedDropdownMenu`.
- Состояние для людей (`buildState()`) — JSON собирается руками через `LanServer.esc()`, разбор на клиенте простой: править обе стороны вместе.
- Ссылка на комнату: по умолчанию `http://<lan-ip>:<порт>/room/<КОД>` (только одна Wi-Fi сеть). Для подключения из других стран есть «Настройки → Сеть и люди → Публичный адрес»: `MafiaViewModel.publicUrl` (prefs `publicUrl`), сеттер `setPublicUrl()`, пересчёт ссылки — `refreshServerUrl()`. Инструкция по туннелям — `TUNNEL.md`.
- Голос — Opus-чанки браузеров, которые ретранслирует сервер (push-to-talk). ИИ голос не слышит, хост-приложение звук не играет.
- Роли по умолчанию жёстко завязаны на id из `Roles.kt`: в фазах ночи/дня используются `Roles.isMafiaLike()` и `Act` — не хардкодить «mafia»/«sheriff» в новой логике.
- Шапка (`MainActivity`) — заголовок на отдельной строке с `maxLines = 1, overflow = Ellipsis`, кнопки Старт/Пауза/Стоп — в `BtnRow` под ним. Иначе при крупном системном шрифте заголовок сжимается в столбик по одной букве, а кнопки уезжают за экран.
- В карточках «аватар + текст + иконки» текстовая `Column` обязана иметь `Modifier.weight(1f)`, а `Text` — `maxLines`/`overflow`. Иначе при крупном шрифте колонка расширяется за экран, а иконки обрезаются.
- `join.html`: люди входят и по вставленной ссылке/коду — блок `#linkCard`, функция `connectByLink()` (парсит `/room/<КОД>`, при другом origin уводит на `origin + '/room/' + код`).
