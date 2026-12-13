package com.example.game

import kotlin.random.Random

/**
 * Каталог ролей. Чистый Kotlin: без импортов Android, чтобы файл можно было
 * компилировать и тестировать отдельно от приложения.
 */
enum class Team { MAFIA, CITY, NEUTRAL }

/** Ночное действие роли. */
enum class Act {
    NONE,        // нет ночного действия
    KILL,        // убийство в стиле мафии (можно спасти доктором)
    SHOT,        // выстрел ветерана: убивает любого гостя, независимо от роли
    HEAL,        // лечит: цель не умирает этой ночью
    PROTECT,     // делает цель невосприимчивой к ночным смертям
    CHECK_MAFIA, // узнаёт «мафия / не мафия»
    CHECK_ROLE,  // узнаёт точную роль
    BLOCK,       // блокирует действие цели
    SPY,         // следит за целью и видит, кто к ней ходил
    TRAP,        // ставит ловушку: убивает того, кто придёт к цели
    REVENGE      // мстит убийством после своей смерти
}

data class RoleDef(
    val id: String,
    val team: Team,
    val ru: String,
    val uk: String,
    val en: String,
    val descRu: String,
    val descUk: String,
    val descEn: String,
    val act: Act = Act.NONE,
    /** Может стрелять днём один раз за игру (диктатор). */
    val dayShot: Boolean = false,
    /** Может стрелять каждую ночь в любого, независимо от роли (ветеран). */
    val anyTarget: Boolean = false,
    /** Сколько копий роли допустимо в обычной раздаче. */
    val maxCopies: Int = 1
)

object Roles {

    /** Порядок разрешения ночи: сначала блоки и защита, потом смерти, потом проверки. */
    fun priority(act: Act): Int = when (act) {
        Act.BLOCK -> 1
        Act.HEAL -> 2
        Act.PROTECT -> 3
        Act.KILL, Act.SHOT, Act.TRAP -> 4
        Act.CHECK_MAFIA, Act.CHECK_ROLE, Act.SPY -> 5
        else -> 9
    }

    val all: List<RoleDef> = listOf(
        // ---------- МАФИЯ ----------
        RoleDef(
            "mafia", Team.MAFIA, "Мафия", "Мафія", "Mafia",
            "Ночью вместе с напарниками выбираешь жертву. Днём притворяйся мирным.",
            "Вночі разом з напарниками обираєш жертву. Вдень вдавай мирного.",
            "At night you pick a victim with your partners. By day, play innocent.",
            Act.KILL, anyTarget = false, maxCopies = 6
        ),
        RoleDef(
            "don", Team.MAFIA, "Дон мафии", "Дон мафії", "Don",
            "Босс мафии: выбираешь жертву и дополнительно ищешь комиссара.",
            "Бос мафії: обираєш жертву і додатково шукаєш комісара.",
            "Mafia boss: picks the victim and hunts the sheriff.",
            Act.KILL, anyTarget = false
        ),
        RoleDef(
            "killer", Team.MAFIA, "Киллер", "Кілер", "Hitman",
            "Ночью убиваешь выбранного. Днём голосуешь как все.",
            "Вночі вбиваєш обраного. Вдень голосуєш як усі.",
            "Kills a chosen target at night.",
            Act.KILL
        ),
        RoleDef(
            "lawyer", Team.MAFIA, "Адвокат", "Адвокат", "Lawyer",
            "Прикрываешь мафию: проверки показывают выбранного как мирного.",
            "Прикриваєш мафію: перевірки показують обраного мирним.",
            "Covers the mafia: checks show your target as innocent.",
            Act.BLOCK
        ),
        RoleDef(
            "spy", Team.MAFIA, "Шпион", "Шпигун", "Spy",
            "Выясняешь точную роль одного игрока за ночь.",
            "З'ясовуєш точну роль одного гравця за ніч.",
            "Learns the exact role of one player each night.",
            Act.CHECK_ROLE
        ),
        RoleDef(
            "thief", Team.MAFIA, "Вор", "Злодій", "Thief",
            "Обкрадываешь игрока: его ночное действие пропадает.",
            "Обкрадаєш гравця: його нічна дія зникає.",
            "Robs a player: their night action is lost.",
            Act.BLOCK
        ),
        RoleDef(
            "bomber", Team.MAFIA, "Подрывник", "Підривник", "Bomber",
            "Ставишь взрывчатку: цель погибает ночью, доктор не спасает.",
            "Ставиш вибухівку: ціль гине вночі, лікар не рятує.",
            "Plants a bomb: the target dies and medics cannot save them.",
            Act.KILL
        ),
        RoleDef(
            "werewolf", Team.MAFIA, "Оборотень", "Перевертень", "Werewolf",
            "Рвёшь жертву ночью, но проверки могут выдать тебя.",
            "Рвеш жертву вночі, але перевірки можуть видати тебе.",
            "Mauls a victim at night, but checks may expose you.",
            Act.KILL
        ),
        RoleDef(
            "conspirator", Team.MAFIA, "Заговорщик", "Змовник", "Conspirator",
            "Сеешь ложные слухи: ночью путаешь проверку одного игрока.",
            "Сієш фальшиві чутки: вночі плутаєш перевірку одного гравця.",
            "Spreads lies: muddles one player's check result.",
            Act.BLOCK
        ),
        RoleDef(
            "darkmedic", Team.MAFIA, "Тёмный лекарь", "Темний лікар", "Dark Medic",
            "Лечишь своих: ночью спасаешь одного игрока мафии.",
            "Лікуєш своїх: вночі рятуєш одного гравця мафії.",
            "Heals your own: saves one mafia member at night.",
            Act.HEAL
        ),
        RoleDef(
            "hypnotist", Team.MAFIA, "Гипнотизёр", "Гіпнотизер", "Hypnotist",
            "Гипнотизируешь: цель ночью ничего не делает.",
            "Гіпнотизуєш: ціль вночі нічого не робить.",
            "Hypnotises a target: they do nothing at night.",
            Act.BLOCK
        ),
        RoleDef(
            "blackmailer", Team.MAFIA, "Шантажист", "Шантажист", "Blackmailer",
            "Шантажируешь: цель молчит первый круг следующего дня.",
            "Шантажуєш: ціль мовчить перше коло наступного дня.",
            "Blackmails a target: they stay silent for the first round.",
            Act.BLOCK
        ),

        // ---------- ГОРОД ----------
        RoleDef(
            "citizen", Team.CITY, "Мирный", "Мирний", "Citizen",
            "Особых способностей нет. Ищи мафию по поведению.",
            "Особливих здібностей немає. Шукай мафію за поведінкою.",
            "No special powers. Find the mafia by behaviour.",
            Act.NONE, maxCopies = 20
        ),
        RoleDef(
            "sheriff", Team.CITY, "Комиссар", "Комісар", "Sheriff",
            "Каждую ночь проверяешь игрока: мафия или нет.",
            "Щоночі перевіряєш гравця: мафія чи ні.",
            "Each night you check a player: mafia or not.",
            Act.CHECK_MAFIA
        ),
        RoleDef(
            "doctor", Team.CITY, "Доктор", "Доктор", "Doctor",
            "Каждую ночь спасаешь одного. Себя — можно, но не дважды подряд.",
            "Щоночі рятуєш одного. Себе — можна, але не двічі підряд.",
            "Saves one player each night. Yourself once in a row.",
            Act.HEAL
        ),
        RoleDef(
            "veteran", Team.CITY, "Ветеран", "Ветеран", "Veteran",
            "Каждую ночь стреляет в одного гостя, независимо от его роли.",
            "Щоночі стріляє в одного гостя, незалежно від його ролі.",
            "Shoots one guest every night, whatever their role is.",
            Act.SHOT, anyTarget = true
        ),
        RoleDef(
            "dictator", Team.CITY, "Диктатор", "Диктатор", "Dictator",
            "Один раз за игру стреляет днём. Жертва гибнет сразу, голосование отменяется.",
            "Один раз за гру стріляє вдень. Жертва гине одразу, голосування скасовується.",
            "Once per game shoots by day; the target dies and the vote is cancelled.",
            Act.NONE, dayShot = true
        ),
        RoleDef(
            "mayor", Team.CITY, "Мэр", "Мер", "Mayor",
            "Твой голос на голосовании считается за два.",
            "Твій голос на голосуванні рахується за два.",
            "Your vote counts twice.",
            Act.NONE
        ),
        RoleDef(
            "judge", Team.CITY, "Судья", "Суддя", "Judge",
            "Один раз за игру отменяешь изгнание приговорённого.",
            "Один раз за гру скасовуєш вигнання засудженого.",
            "Once per game you cancel an execution.",
            Act.NONE
        ),
        RoleDef(
            "bodyguard", Team.CITY, "Телохранитель", "Тілоохоронець", "Bodyguard",
            "Защищаешь игрока: если в него стреляют, погибаешь сам.",
            "Захищаєш гравця: якщо в нього стріляють, гинеш сам.",
            "Guards a player: if they are shot, you die instead.",
            Act.PROTECT
        ),
        RoleDef(
            "sergeant", Team.CITY, "Сержант", "Сержант", "Sergeant",
            "Помощник комиссара: проверяешь, но результат туманный.",
            "Помічник комісара: перевіряєш, але результат туманний.",
            "Sheriff's deputy: you check, but the result is fuzzy.",
            Act.CHECK_MAFIA
        ),
        RoleDef(
            "journalist", Team.CITY, "Журналист", "Журналіст", "Journalist",
            "Сравниваешь двух: узнаёшь, в одной ли они команде.",
            "Порівнюєш двох: дізнаєшся, чи в одній вони команді.",
            "Compares two players: same team or not.",
            Act.CHECK_ROLE
        ),
        RoleDef(
            "sniper", Team.CITY, "Снайпер", "Снайпер", "Sniper",
            "Стреляешь через ночь. Промах по мирному — позор тебе.",
            "Стріляєш через ніч. Промах по мирному — ганьба тобі.",
            "Shoots every other night. Miss and you shoot a friend.",
            Act.SHOT, anyTarget = true
        ),
        RoleDef(
            "sapper", Team.CITY, "Сапёр", "Сапер", "Sapper",
            "Ставишь растяжку: тот, кто придёт к цели, погибает.",
            "Ставиш розтяжку: той, хто прийде до цілі, гине.",
            "Sets a tripwire: whoever visits your target dies.",
            Act.TRAP
        ),
        RoleDef(
            "priest", Team.CITY, "Священник", "Священик", "Priest",
            "Благословляешь игрока: этой ночью его не убить.",
            "Благословляєш гравця: цієї ночі його не вбити.",
            "Blesses a player: they cannot be killed tonight.",
            Act.PROTECT
        ),
        RoleDef(
            "mistress", Team.CITY, "Любовница", "Коханка", "Mistress",
            "Отвлекаешь игрока: он пропускает ночное действие.",
            "Відволікаєш гравця: він пропускає нічну дію.",
            "Distracts a player: their night action is skipped.",
            Act.BLOCK
        ),
        RoleDef(
            "bartender", Team.CITY, "Бармен", "Бармен", "Bartender",
            "Поишь игрока: он не помнит ночь и путается.",
            "Поїш гравця: він не пам'ятає ніч і плутається.",
            "Gets a player drunk: their night is a blur.",
            Act.BLOCK
        ),
        RoleDef(
            "fortune", Team.CITY, "Гадалка", "Ворожка", "Fortune teller",
            "Видишь роль одного игрока, но иногда карты врут.",
            "Бачиш роль одного гравця, але іноді карти брешуть.",
            "Sees one player's role, but the cards sometimes lie.",
            Act.CHECK_ROLE
        ),
        RoleDef(
            "mechanic", Team.CITY, "Механик", "Механік", "Mechanic",
            "Чинишь ловушки и защиту: цель ночью в безопасности.",
            "Лагодиш пастки й захист: ціль вночі в безпеці.",
            "Fixes traps and shields: your target sleeps safe.",
            Act.PROTECT
        ),
        RoleDef(
            "twins", Team.CITY, "Близнец", "Близнюк", "Twin",
            "Чувствуешь второго близнеца: если он умирает, ты знаешь кто убил.",
            "Відчуваєш другого близнюка: якщо він гине, ти знаєш хто вбив.",
            "You sense your twin: if they die, you learn the killer.",
            Act.SPY
        ),
        RoleDef(
            "elder", Team.CITY, "Старейшина", "Старійшина", "Elder",
            "Переживаешь первое ночное убийство.",
            "Переживаєш перше нічне вбивство.",
            "Survives the first night kill.",
            Act.NONE
        ),
        RoleDef(
            "avenger", Team.CITY, "Мститель", "Месник", "Avenger",
            "Погибая, забираешь с собой убийцу.",
            "Гинучи, забираєш із собою вбивцю.",
            "When you die, you take your killer with you.",
            Act.REVENGE
        ),
        RoleDef(
            "executioner", Team.CITY, "Палач", "Кат", "Executioner",
            "Приводишь приговор в исполнение: голос против цели стоит двух.",
            "Виконуєш вирок: голос проти цілі коштує двох.",
            "Carries out sentences: your vote against a target is doubled.",
            Act.NONE
        ),
        RoleDef(
            "smuggler", Team.CITY, "Контрабандист", "Контрабандист", "Smuggler",
            "Торгуешь: знаешь, у кого ночью было оружие.",
            "Торгуєш: знаєш, у кого вночі була зброя.",
            "You trade: you know who had a weapon at night.",
            Act.SPY
        ),
        RoleDef(
            "provocateur", Team.CITY, "Провокатор", "Провокатор", "Provocateur",
            "Вынуждаешь игрока говорить первым и выдавать себя.",
            "Змушуєш гравця говорити першим і видавати себе.",
            "Forces a player to speak first and give themselves away.",
            Act.NONE
        ),
        RoleDef(
            "peacemaker", Team.CITY, "Миротворец", "Миротворець", "Peacemaker",
            "Один раз за игру отменяешь ночное убийство целиком.",
            "Один раз за гру скасовуєш нічне вбивство цілком.",
            "Once per game you cancel a night kill entirely.",
            Act.PROTECT
        ),
        RoleDef(
            "customs", Team.CITY, "Таможенник", "Митник", "Customs officer",
            "Досматриваешь игрока и узнаёшь его команду.",
            "Оглядаєш гравця і дізнаєшся його команду.",
            "Searches a player and learns their team.",
            Act.CHECK_MAFIA
        ),
        RoleDef(
            "clown", Team.CITY, "Клоун", "Клоун", "Clown",
            "Шутишь всю игру: если тебя изгонят, город теряет день.",
            "Жартуєш усю гру: якщо тебе виженуть, місто втрачає день.",
            "You clown around: if lynched, the city loses a day.",
            Act.NONE
        ),
        RoleDef(
            "ghost", Team.CITY, "Призрак", "Привид", "Ghost",
            "После смерти видишь роль одного игрока за ночь.",
            "Після смерті бачиш роль одного гравця за ніч.",
            "After death you see one player's role per night.",
            Act.CHECK_ROLE
        ),
        RoleDef(
            "stalker", Team.CITY, "Сталкер", "Сталкер", "Stalker",
            "Следишь за игроком и знаешь всех, кто к нему ходил.",
            "Слідкуєш за гравцем і знаєш усіх, хто до нього ходив.",
            "You follow a player and see everyone who visited.",
            Act.SPY
        ),

        // ---------- НЕЙТРАЛЫ ----------
        RoleDef(
            "maniac", Team.NEUTRAL, "Маньяк", "Маньяк", "Maniac",
            "Убиваешь каждую ночь. Побеждаешь, если останешься один.",
            "Вбиваєш щоночі. Перемагаєш, якщо залишишся один.",
            "Kills every night. You win when you are the last one standing.",
            Act.KILL
        ),
        RoleDef(
            "witch", Team.NEUTRAL, "Ведьма", "Відьма", "Witch",
            "Проклинаешь игрока: он погибает на следующую ночь.",
            "Проклинаєш гравця: він гине наступної ночі.",
            "Curses a player: they die the next night.",
            Act.KILL
        ),
        RoleDef(
            "jester", Team.NEUTRAL, "Шут", "Блазень", "Jester",
            "Побеждаешь, если тебя изгонят голосованием.",
            "Перемагаєш, якщо тебе виженуть голосуванням.",
            "You win if the city lynches you.",
            Act.NONE
        ),
        RoleDef(
            "vampire", Team.NEUTRAL, "Вампир", "Вампір", "Vampire",
            "Кусаешь игрока: он теряет голос до утра.",
            "Кусаєш гравця: він втрачає голос до ранку.",
            "Bites a player: they lose their vote until morning.",
            Act.BLOCK
        ),
        RoleDef(
            "zombie", Team.NEUTRAL, "Зомби", "Зомбі", "Zombie",
            "Тянешь игрока в свою команду после смерти одного из них.",
            "Тягнеш гравця до своєї команди після смерті одного з них.",
            "Drags a player onto your side once one of yours dies.",
            Act.NONE
        )
    )

    val byId: Map<String, RoleDef> = all.associateBy { it.id }

    fun def(id: String): RoleDef = byId[id] ?: byId.getValue("citizen")

    fun title(id: String, lang: String): String = when (lang) {
        "uk" -> def(id).uk
        "en" -> def(id).en
        else -> def(id).ru
    }

    fun desc(id: String, lang: String): String = when (lang) {
        "uk" -> def(id).descUk
        "en" -> def(id).descEn
        else -> def(id).descRu
    }

    fun isMafiaLike(id: String): Boolean = def(id).team == Team.MAFIA

    fun teamTitle(team: Team, lang: String): String = when (team) {
        Team.MAFIA -> if (lang == "uk") "Мафія" else if (lang == "en") "Mafia" else "Мафия"
        Team.CITY -> if (lang == "uk") "Місто" else if (lang == "en") "City" else "Город"
        Team.NEUTRAL -> if (lang == "uk") "Нейтрал" else if (lang == "en") "Neutral" else "Нейтрал"
    }

    /** Обычная сбалансированная раздача. */
    fun balanced(n: Int, donOn: Boolean, rnd: Random = Random.Default): List<String> {
        val mafia = when {
            n >= 14 -> 4
            n >= 9 -> 3
            n >= 6 -> 2
            else -> 1
        }
        val res = mutableListOf<String>()
        if (donOn && mafia >= 2) {
            res.add("don")
            repeat(mafia - 1) { res.add("mafia") }
        } else {
            repeat(mafia) { res.add("mafia") }
        }
        res.add("sheriff")
        res.add("doctor")
        if (n >= 5) res.add("veteran")
        if (n >= 7) res.add("bodyguard")
        if (n >= 8) res.add("mayor")
        if (n >= 9) res.add("journalist")
        if (n >= 10) res.add("sergeant")
        if (n >= 11) res.add("sniper")
        if (n >= 12) res.add("sapper")
        while (res.size < n) res.add("citizen")
        return res.take(n).shuffled(rnd)
    }

    /** Режим безумия: роли случайные, баланс не соблюдается. */
    fun madness(n: Int, rnd: Random = Random.Default): List<String> {
        val pool = all.map { it.id }
        val res = mutableListOf<String>()
        repeat(n) { res.add(pool[rnd.nextInt(pool.size)]) }
        return res
    }

    /** Ручной набор: выбранные роли + добор мирными. */
    fun manual(n: Int, picks: List<String>, rnd: Random = Random.Default): List<String> {
        val res = picks.filter { byId.containsKey(it) }.toMutableList()
        while (res.size < n) res.add("citizen")
        return res.take(n).shuffled(rnd)
    }

    /** Сколько игроков нужно на партию. */
    const val MIN_PLAYERS = 5
    const val MAX_PLAYERS = 16
}