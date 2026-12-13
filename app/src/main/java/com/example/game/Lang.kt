package com.example.game

/**
 * Локализация: украинский, русский, английский.
 * Каждый ключ хранит три строки: [ru, uk, en]. Чистый Kotlin, без Android.
 */
object L {

    /** Текущий язык: "ru", "uk" или "en". */
    var lang: String = "ru"

    private val S: Map<String, Array<String>> = mapOf(
        // --- Общее и навигация ---
        "app" to arrayOf("🌙 Мафия · нейро", "🌙 Мафія · нейро", "🌙 Mafia · neuro"),
        "tab_chat" to arrayOf("Чат", "Чат", "Chat"),
        "tab_players" to arrayOf("Игроки", "Гравці", "Players"),
        "tab_mind" to arrayOf("Разум", "Розум", "Mind"),
        "tab_roles" to arrayOf("Роли", "Ролі", "Roles"),
        "tab_settings" to arrayOf("Настройки", "Налаштування", "Settings"),
        "btn_start" to arrayOf("▶ Старт", "▶ Старт", "▶ Start"),
        "btn_resume" to arrayOf("▶ Продолжить", "▶ Продовжити", "▶ Resume"),
        "btn_pause" to arrayOf("⏸ Пауза", "⏸ Пауза", "⏸ Pause"),
        "btn_next" to arrayOf("▶ Дальше", "▶ Далі", "▶ Next"),
        "btn_all" to arrayOf("⏩ Всё", "⏩ Усе", "⏩ All"),
        "viewer_all" to arrayOf("👁 Зритель (вижу всё)", "👁 Глядач (бачу все)", "👁 Spectator (see all)"),
        "viewer_pub" to arrayOf("🏙 Только публичное", "🏙 Лише публічне", "🏙 Public only"),
        "viewer_as" to arrayOf("🧠 Глазами: ", "🧠 Очима: ", "🧠 As: "),
        "status_pause" to arrayOf("Пауза...", "Пауза...", "Paused..."),

        // --- Настройки: секции ---
        "set_providers" to arrayOf("🔌 Провайдеры", "🔌 Провайдери", "🔌 Providers"),
        "set_models" to arrayOf("🤖 Модели", "🤖 Моделі", "🤖 Models"),
        "set_party" to arrayOf("⚙️ Партия", "⚙️ Партія", "⚙️ Game"),
        "set_net" to arrayOf("🌐 Люди и сервер", "🌐 Люди та сервер", "🌐 Humans & server"),
        "set_lang" to arrayOf("🌍 Язык", "🌍 Мова", "🌍 Language"),

        // --- Провайдеры ---
        "prov_list" to arrayOf("Список провайдеров", "Список провайдерів", "Provider list"),
        "prov_add" to arrayOf("＋ Новый", "＋ Новий", "＋ New"),
        "prov_del" to arrayOf("🗑 Удалить", "🗑 Видалити", "🗑 Delete"),
        "prov_name" to arrayOf("Название", "Назва", "Name"),
        "prov_url" to arrayOf("Base URL", "Base URL", "Base URL"),
        "prov_key" to arrayOf("API-ключ", "API-ключ", "API key"),
        "prov_models_count" to arrayOf("моделей: ", "моделей: ", "models: "),
        "prov_load" to arrayOf("Загрузить модели", "Завантажити моделі", "Load models"),
        "prov_restore" to arrayOf("Вернуть скрытые", "Повернути приховані", "Restore hidden"),
        "prov_no_temp" to arrayOf("Не слать temperature", "Не слати temperature", "Don't send temperature"),
        "prov_no_sys" to arrayOf("System вклеивать в запрос", "System вклеювати в запит", "Paste system into prompt"),
        "prov_clear_cache" to arrayOf("Очистка кэша (метка)", "Очищення кешу (мітка)", "Cache busting (nonce)"),
        "prov_mct" to arrayOf("max_completion_tokens", "max_completion_tokens", "max_completion_tokens"),

        // --- Модели ---
        "model_search" to arrayOf("Поиск по моделям", "Пошук по моделях", "Search models"),
        "model_main" to arrayOf("Основная: ", "Основна: ", "Main: "),
        "model_main_none" to arrayOf("Основная модель не выбрана: нажми ☆", "Основну модель не обрано: натисни ☆", "No main model: tap ☆"),
        "model_add_manual" to arrayOf("Добавить модель вручную", "Додати модель вручну", "Add model manually"),
        "model_add" to arrayOf("Добавить", "Додати", "Add"),
        "model_pool" to arrayOf("В пул для раздачи", "У пул для роздачі", "Add to pool"),
        "model_hide" to arrayOf("Скрыть", "Приховати", "Hide"),
        "model_move" to arrayOf("⇄ Перенести к провайдеру", "⇄ Перенести до провайдера", "⇄ Move to provider"),
        "model_none" to arrayOf("Моделей нет. Загрузи список или добавь вручную.", "Моделей немає. Завантаж список або додай вручну.", "No models. Load the list or add one manually."),
        "model_from" to arrayOf("Провайдер", "Провайдер", "Provider"),

        // --- Партия ---
        "party_rounds" to arrayOf("Кругов беседы", "Кіл розмови", "Discussion rounds"),
        "party_temp" to arrayOf("Температура", "Температура", "Temperature"),
        "party_reveal" to arrayOf("Роль погибших", "Роль загиблих", "Reveal dead roles"),
        "party_mode" to arrayOf("Показ сообщений", "Показ повідомлень", "Message mode"),
        "party_badges" to arrayOf("Роли над никами", "Ролі над ніками", "Role badges"),
        "party_guess" to arrayOf("Догадки о ролях у ИИ", "Здогади про ролі в ШІ", "AI role guesses"),
        "party_don" to arrayOf("Дон мафии", "Дон мафії", "Don"),
        "party_think" to arrayOf("Размышления перед ответом", "Роздуми перед відповіддю", "Thinking before reply"),
        "party_blkcap" to arrayOf("Макс. блок заметок", "Макс. блок нотаток", "Notes block cap"),
        "party_blkinline" to arrayOf("Блок в промпте до", "Блок у промпті до", "Block inline limit"),
        "party_timeout" to arrayOf("Таймаут, сек", "Таймаут, сек", "Timeout, sec"),
        "party_maxtok" to arrayOf("Макс. токенов (0 — не слать)", "Макс. токенів (0 — не слати)", "Max tokens (0 — don't send)"),
        "party_showth" to arrayOf("Мысли над сообщениями", "Думки над повідомленнями", "Thoughts above messages"),
        "party_sys" to arrayOf("🧾 Системный промпт", "🧾 Системний промпт", "🧾 System prompt"),
        "party_sys_on" to arrayOf("Использовать", "Використовувати", "Enable"),
        "party_dist" to arrayOf("Раздача ролей", "Роздача ролей", "Role dealing"),
        "dist_balanced" to arrayOf("Сбалансированно", "Збалансовано", "Balanced"),
        "dist_madness" to arrayOf("Режим безумия", "Режим божевілля", "Madness mode"),
        "dist_manual" to arrayOf("Свой набор ролей", "Свій набір ролей", "Custom role set"),
        "party_roles_pick" to arrayOf("Выбрать роли", "Обрати ролі", "Pick roles"),
        "party_roles_picked" to arrayOf("Выбрано ролей: ", "Обрано ролей: ", "Roles picked: "),
        "party_madness_hint" to arrayOf("Роли случайные, баланс не соблюдается", "Ролі випадкові, баланс не дотримується", "Random roles, balance ignored"),
        "on" to arrayOf("Вкл", "Увімк", "On"),
        "off" to arrayOf("Выкл", "Вимк", "Off"),

        // --- Сервер ---
        "srv_title" to arrayOf("Локальный сервер", "Локальний сервер", "Local server"),
        "srv_port" to arrayOf("Порт", "Порт", "Port"),
        "srv_start" to arrayOf("▶ Поднять сервер", "▶ Підняти сервер", "▶ Start server"),
        "srv_stop" to arrayOf("■ Остановить", "■ Зупинити", "■ Stop"),
        "srv_running" to arrayOf("работает", "працює", "running"),
        "srv_stopped" to arrayOf("остановлен", "зупинено", "stopped"),
        "srv_link" to arrayOf("Ссылка для друзей", "Посилання для друзів", "Link for friends"),
        "srv_copy" to arrayOf("Копировать", "Копіювати", "Copy"),
        "srv_share" to arrayOf("Поделиться", "Поділитися", "Share"),
        "srv_room" to arrayOf("Комната", "Кімната", "Room"),
        "srv_humans" to arrayOf("Люди в комнате", "Люди в кімнаті", "Humans in room"),
        "srv_nohumans" to arrayOf("Пока никого. Друзья заходят по ссылке в одном Wi-Fi.", "Поки нікого. Друзі заходять за посиланням в одному Wi-Fi.", "Nobody yet. Friends join via the link on the same Wi-Fi."),
        "srv_need_wifi" to arrayOf("Нет Wi-Fi: подключись к сети, чтобы получить ссылку.", "Немає Wi-Fi: підключись до мережі, щоб отримати посилання.", "No Wi-Fi: connect to a network to get a link."),
        "srv_humans_play" to arrayOf("Люди играют (занимают места ИИ)", "Люди грають (займають місця ШІ)", "Humans play (take AI seats)"),
        "srv_voice" to arrayOf("Голосовой чат", "Голосовий чат", "Voice chat"),
        "srv_lobby_chat" to arrayOf("Лобби-чат (не игровой)", "Лобі-чат (не ігровий)", "Lobby chat (not in-game)"),
        "srv_error" to arrayOf("Ошибка сервера: ", "Помилка сервера: ", "Server error: "),

        // --- Роли ---
        "roles_title" to arrayOf("Роли партии", "Ролі партії", "Game roles"),
        "roles_hint" to arrayOf("Отметь роли, которые хочешь видеть. Недостающее добьётся мирными.",
            "Познач ролі, які хочеш бачити. Решту добирають мирні.",
            "Tick the roles you want. The rest is filled with citizens."),
        "roles_clear" to arrayOf("Очистить", "Очистити", "Clear"),
        "roles_auto" to arrayOf("Сбалансировать", "Збалансувати", "Auto-fill"),
        "roles_all" to arrayOf("Все", "Усі", "All"),
        "roles_mafia" to arrayOf("Мафия", "Мафія", "Mafia"),
        "roles_city" to arrayOf("Город", "Місто", "City"),
        "roles_neutral" to arrayOf("Нейтралы", "Нейтрали", "Neutral"),

        // --- Лобби/чат людей ---
        "lobby" to arrayOf("Лобби", "Лобі", "Lobby"),
        "lobby_empty" to arrayOf("Пока тихо. Напиши что-нибудь.", "Поки тихо. Напиши щось.", "Quiet for now. Say something."),
        "lobby_placeholder" to arrayOf("Сообщение людям…", "Повідомлення людям…", "Message to humans…"),
        "lobby_send" to arrayOf("Отправить", "Надіслати", "Send"),
        "lobby_you" to arrayOf("ты", "ти", "you"),

        // --- Журнал ---
        "diag_title" to arrayOf("🩺 Журнал запросов", "🩺 Журнал запитів", "🩺 Request log"),
        "diag_clear" to arrayOf("Очистить", "Очистити", "Clear"),
        "diag_empty" to arrayOf("Запросов ещё не было.", "Запитів ще не було.", "No requests yet."),

        // --- Игра ---
        "game_over" to arrayOf("Партия окончена", "Партія закінчена", "Game over"),
        "final_roles" to arrayOf("Роли в партии", "Ролі в партії", "Roles in game"),
        "court_day" to arrayOf("Город изгоняет: ", "Місто виганяє: ", "The city exiles: "),
        "night_kill" to arrayOf("Ночью убит: ", "Вночі вбито: ", "Killed at night: "),
        "nobody_died" to arrayOf("Этой ночью никто не погиб.", "Цієї ночі ніхто не загинув.", "Nobody died tonight."),
        "dictator_shot" to arrayOf("Диктатор стреляет: ", "Диктатор стріляє: ", "The dictator shoots: "),
        "veteran_shot" to arrayOf("Ветеран стреляет: ", "Ветеран стріляє: ", "The veteran shoots: "),
        "win_city" to arrayOf("🌷 Мирные победили: вся мафия выбыла", "🌷 Мирні перемогли: уся мафія вибула", "🌷 The city wins: no mafia left"),
        "win_mafia" to arrayOf("🖤 Мафия победила", "🖤 Мафія перемогла", "🖤 The mafia wins"),
        "win_maniac" to arrayOf("🔪 Маньяк победил: остался один", "🔪 Маньяк переміг: залишився один", "🔪 The maniac wins: last one standing"),
        "need_players" to arrayOf("Нужно от 5 до 16 активных игроков.", "Потрібно від 5 до 16 активних гравців.", "Need 5 to 16 active players."),
        "wait_human" to arrayOf("ждём ответа игрока…", "чекаємо відповіді гравця…", "waiting for the human…"),
        "human_timeout" to arrayOf("не ответил — пропуск", "не відповів — пропуск", "no answer — skipped")
    )

    /** Перевод по ключу. Неизвестный ключ возвращается как есть. */
    fun t(key: String): String {
        val v = S[key] ?: return key
        return when (lang) {
            "uk" -> v[1]
            "en" -> v[2]
            else -> v[0]
        }
    }

    /** Названия языков для выпадающего списка. */
    fun langLabel(code: String): String = when (code) {
        "uk" -> "🇺🇦 Українська"
        "en" -> "🇬🇧 English"
        else -> "🇷🇺 Русский"
    }

    val languages = listOf("ru", "uk", "en")
}