package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.game.Act
import com.example.game.L
import com.example.game.Roles
import com.example.game.Team
import com.example.net.Human
import com.example.net.LanServer
import com.example.net.NetUtil
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/** Сообщение лобби-чата (люди + хост), вне партии. */
data class ChatLine(
    val at: String,
    val who: String,
    val text: String,
    val mine: Boolean
)

data class DiagLogItem(
    val time: String,
    val who: String?,
    val ms: Long?,
    val pt: Int?,
    val ct: Int?,
    val fr: String?,
    val empty: Boolean,
    val bad: String?,
    val err: String?
)

class MafiaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("mafia_neuro_prefs", Context.MODE_PRIVATE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.openai.com/v1/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val api = retrofit.create(OpenAiApi::class.java)

    // --- State Flows ---
    private val _currentTab = MutableStateFlow("chat")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    private val _selectedViewer = MutableStateFlow("all")
    val selectedViewer: StateFlow<String> = _selectedViewer.asStateFlow()

    private val _selectedMindId = MutableStateFlow<Int?>(null)
    val selectedMindId: StateFlow<Int?> = _selectedMindId.asStateFlow()

    private val _historySel = MutableStateFlow(-1)
    val historySel: StateFlow<Int> = _historySel.asStateFlow()

    private val _shownCount = MutableStateFlow(0)
    val shownCount: StateFlow<Int> = _shownCount.asStateFlow()

    private val _statusText = MutableStateFlow("")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _gameRunning = MutableStateFlow(false)
    val gameRunning: StateFlow<Boolean> = _gameRunning.asStateFlow()

    private val _gamePaused = MutableStateFlow(false)
    val gamePaused: StateFlow<Boolean> = _gamePaused.asStateFlow()

    private val _gameOver = MutableStateFlow(false)
    val gameOver: StateFlow<Boolean> = _gameOver.asStateFlow()

    private val _winText = MutableStateFlow("")
    val winText: StateFlow<String> = _winText.asStateFlow()

    // Settings
    val rounds = MutableStateFlow("2")
    val temp = MutableStateFlow("0.9")
    val reveal = MutableStateFlow("1") // 1: show, 0: hide
    val mode = MutableStateFlow("now") // now, step
    val badges = MutableStateFlow("1")
    val guess = MutableStateFlow("0")
    val donSetting = MutableStateFlow("1")
    val think = MutableStateFlow("0")
    val blkCap = MutableStateFlow("1500")
    val blkInline = MutableStateFlow("700")
    val tmo = MutableStateFlow("120")
    val maxTok = MutableStateFlow("0")
    val showTh = MutableStateFlow("open") // open, fold, hide
    val sysOn = MutableStateFlow("0")
    val sysP = MutableStateFlow("")

    // Язык, раздача ролей и сеть
    val lang = MutableStateFlow("ru")
    val dist = MutableStateFlow("balanced") // balanced | madness | manual
    val pickedRoles = MutableStateFlow<List<String>>(emptyList())
    val humansPlay = MutableStateFlow("1")
    val serverPort = MutableStateFlow("8080")

    /** Публичный адрес (туннель вида cloudflared/ngrok) — чтобы заходили из других стран. */
    val publicUrl = MutableStateFlow("")
    private var realPort: Int = 8080

    private val _serverOn = MutableStateFlow(false)
    val serverOn: StateFlow<Boolean> = _serverOn.asStateFlow()

    private val _serverUrl = MutableStateFlow("")
    val serverUrl: StateFlow<String> = _serverUrl.asStateFlow()

    private val _serverMsg = MutableStateFlow("")
    val serverMsg: StateFlow<String> = _serverMsg.asStateFlow()

    private val _humans = MutableStateFlow<List<Human>>(emptyList())
    val humans: StateFlow<List<Human>> = _humans.asStateFlow()

    private val _lobby = MutableStateFlow<List<ChatLine>>(emptyList())
    val lobby: StateFlow<List<ChatLine>> = _lobby.asStateFlow()

    private val _settingsScreen = MutableStateFlow("menu")
    val settingsScreen: StateFlow<String> = _settingsScreen.asStateFlow()

    /** Ник игрока-человека (хозяина комнаты). */
    private val _myNick = MutableStateFlow("")
    val myNick: StateFlow<String> = _myNick.asStateFlow()

    // Providers & Roster
    private val _providers = MutableStateFlow<List<ProviderConfig>>(emptyList())
    val providers: StateFlow<List<ProviderConfig>> = _providers.asStateFlow()

    private val _curProvIdx = MutableStateFlow(0)
    val curProvIdx: StateFlow<Int> = _curProvIdx.asStateFlow()

    private val _mainModel = MutableStateFlow("")
    val mainModel: StateFlow<String> = _mainModel.asStateFlow()

    private val _pool = MutableStateFlow<List<String>>(emptyList())
    val pool: StateFlow<List<String>> = _pool.asStateFlow()

    private val _roster = MutableStateFlow<List<Player>>(emptyList())
    val roster: StateFlow<List<Player>> = _roster.asStateFlow()

    private val _activePlayers = MutableStateFlow<List<Player>>(emptyList())
    val activePlayers: StateFlow<List<Player>> = _activePlayers.asStateFlow()

    private val _messages = MutableStateFlow<List<GameMessage>>(emptyList())
    val messages: StateFlow<List<GameMessage>> = _messages.asStateFlow()

    private val _diagLogs = MutableStateFlow<List<DiagLogItem>>(emptyList())
    val diagLogs: StateFlow<List<DiagLogItem>> = _diagLogs.asStateFlow()

    val modelFilter = MutableStateFlow("")
    val providerStatus = MutableStateFlow("")
    val cacheTestResult = MutableStateFlow("")

    // Люди в сети
    private var server: LanServer? = null
    private var roomCode: String = ""
    private val humanSeats = mutableMapOf<Int, String>()
    private val speechWait = mutableMapOf<String, CompletableDeferred<String>>()
    private val voteWait = mutableMapOf<String, CompletableDeferred<String>>()
    private var dictShot = false
    private var finalReview = ""

    // Game runtime state
    private var day = 0
    private var stopRequested = false
    private var resumeJob: CompletableDeferred<Unit>? = null
    private var lastSaveName: String? = null
    private var activeCallJob: Job? = null
    private var currentWho: String? = null

    init {
        loadSettings()
        loadProviders()
        loadRoster()
    }

    fun setTab(t: String) {
        _currentTab.value = t
        if (t != "api") _settingsScreen.value = "menu"
    }

    /** Подэкран внутри меню настроек: menu | prov | models | party | lang | roles | net | diag */
    fun setSettingsScreen(s: String) { _settingsScreen.value = s }
    fun setViewer(v: String) { _selectedViewer.value = v }
    fun setMindPlayer(id: Int?) { _selectedMindId.value = id; _historySel.value = -1 }
    fun setHistorySel(idx: Int) { _historySel.value = idx }

    // --- Persistence ---
    private fun loadSettings() {
        rounds.value = prefs.getString("rounds", "2") ?: "2"
        temp.value = prefs.getString("temp", "0.9") ?: "0.9"
        reveal.value = prefs.getString("reveal", "1") ?: "1"
        mode.value = prefs.getString("mode", "now") ?: "now"
        badges.value = prefs.getString("badges", "1") ?: "1"
        guess.value = prefs.getString("guess", "0") ?: "0"
        donSetting.value = prefs.getString("don", "1") ?: "1"
        think.value = prefs.getString("think", "0") ?: "0"
        blkCap.value = prefs.getString("blkCap", "1500") ?: "1500"
        blkInline.value = prefs.getString("blkInline", "700") ?: "700"
        tmo.value = prefs.getString("tmo", "120") ?: "120"
        maxTok.value = prefs.getString("maxTok", "0") ?: "0"
        showTh.value = prefs.getString("showTh", "open") ?: "open"
        sysOn.value = prefs.getString("sysOn", "0") ?: "0"
        sysP.value = prefs.getString("sysP", "") ?: ""
        lang.value = prefs.getString("lang", "ru") ?: "ru"
        _myNick.value = prefs.getString("myNick", "") ?: ""
        dist.value = prefs.getString("dist", "balanced") ?: "balanced"
        humansPlay.value = prefs.getString("humansPlay", "1") ?: "1"
        serverPort.value = prefs.getString("serverPort", "8080") ?: "8080"
        publicUrl.value = prefs.getString("publicUrl", "") ?: ""
        val picked = prefs.getString("pickedRoles", null)
        if (picked != null) {
            pickedRoles.value = picked.split(",").filter { it.isNotBlank() }
        }
        L.lang = lang.value
    }

    fun saveSettings() {
        prefs.edit().apply {
            putString("rounds", rounds.value)
            putString("temp", temp.value)
            putString("reveal", reveal.value)
            putString("mode", mode.value)
            putString("badges", badges.value)
            putString("guess", guess.value)
            putString("don", donSetting.value)
            putString("think", think.value)
            putString("blkCap", blkCap.value)
            putString("blkInline", blkInline.value)
            putString("tmo", tmo.value)
            putString("maxTok", maxTok.value)
            putString("showTh", showTh.value)
            putString("sysOn", sysOn.value)
            putString("sysP", sysP.value)
            putString("lang", lang.value)
            putString("myNick", _myNick.value)
            putString("dist", dist.value)
            putString("humansPlay", humansPlay.value)
            putString("serverPort", serverPort.value)
            putString("publicUrl", publicUrl.value)
            putString("pickedRoles", pickedRoles.value.joinToString(","))
            apply()
        }
    }

    private fun loadProviders() {
        val provJson = prefs.getString("provs_json", null)
        _mainModel.value = prefs.getString("main_model", "") ?: ""
        val poolJson = prefs.getString("pool_json", null)
        
        if (provJson != null) {
            try {
                val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, ProviderConfig::class.java)
                val adapter = moshi.adapter<List<ProviderConfig>>(type)
                _providers.value = adapter.fromJson(provJson) ?: defaultProviders()
            } catch (e: Exception) {
                _providers.value = defaultProviders()
            }
        } else {
            _providers.value = defaultProviders()
        }

        if (poolJson != null) {
            try {
                val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, String::class.java)
                val adapter = moshi.adapter<List<String>>(type)
                _pool.value = adapter.fromJson(poolJson) ?: emptyList()
            } catch (e: Exception) {
                _pool.value = emptyList()
            }
        }
    }

    private fun defaultProviders(): List<ProviderConfig> {
        return listOf(
            ProviderConfig(
                id = "p1",
                name = "Провайдер 1",
                url = "https://api.openai.com/v1",
                key = ""
            )
        )
    }

    fun saveProvidersState() {
        val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, ProviderConfig::class.java)
        val adapter = moshi.adapter<List<ProviderConfig>>(type)
        val poolType = com.squareup.moshi.Types.newParameterizedType(List::class.java, String::class.java)
        val poolAdapter = moshi.adapter<List<String>>(poolType)

        prefs.edit().apply {
            putString("provs_json", adapter.toJson(_providers.value))
            putString("main_model", _mainModel.value)
            putString("pool_json", poolAdapter.toJson(_pool.value))
            apply()
        }
    }

    private fun loadRoster() {
        val rosterJson = prefs.getString("roster_json", null)
        if (rosterJson != null) {
            try {
                val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, Player::class.java)
                val adapter = moshi.adapter<List<Player>>(type)
                _roster.value = adapter.fromJson(rosterJson) ?: defaultRoster()
            } catch (e: Exception) {
                _roster.value = defaultRoster()
            }
        } else {
            _roster.value = defaultRoster()
        }
    }

    fun saveRosterState() {
        val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, Player::class.java)
        val adapter = moshi.adapter<List<Player>>(type)
        prefs.edit().putString("roster_json", adapter.toJson(_roster.value)).apply()
    }

    private fun defaultRoster(): List<Player> {
        return listOf(
            Player(0, "Кира", "киберпанк с розовым ирокезом", "говорят, по ночам она где-то пропадает", "", "дерзкая, импульсивная, не доверяет никому", "быстро, дерзко, сленг, много вопросов"),
            Player(1, "Макс", "сутулый вайбкодер в очках", "", "", "логичный, дотошный, любит факты", "сухо и по пунктам, технические словечки"),
            Player(2, "Лана", "элегантная дама в чёрных перчатках", "кто-то видел её с Борисом в порту", "", "хладнокровная, манипулятивная", "вежливо, красиво, с намёками"),
            Player(3, "Борис", "угрюмый дядька с бородой", "", "", "молчаливый и подозрительный", "коротко, мрачно, по делу"),
            Player(4, "Зина", "школьница с огромным рюкзаком", "", "", "наивная, эмоциональная", "детская речь, восклицания, смайлы словами"),
            Player(5, "Димон", "гопник в адидасе, золотая цепь", "ходят слухи, что он честно торговал на рынке", "", "горячий, любит давить", "по-пацански, громко, без заумностей"),
            Player(6, "Оксана", "бабуля с вязанием, хитрые глаза", "", "", "мудрая, осторожная, терпеливая", "тёплые бабушкины присказки")
        )
    }

    // --- Provider Actions ---
    fun selectProvider(idx: Int) { _curProvIdx.value = idx }
    fun updateCurrentProvider(name: String, url: String, key: String, noTemp: Boolean, noSys: Boolean, clearCache: Boolean) {
        val list = _providers.value.toMutableList()
        if (list.indices.contains(_curProvIdx.value)) {
            val p = list[_curProvIdx.value]
            p.name = name
            p.url = url
            p.key = key
            p.noTemp = noTemp
            p.noSys = noSys
            p.clearCache = clearCache
            _providers.value = list
            saveProvidersState()
        }
    }

    /** Флаги провайдера (включая max_completion_tokens, которого раньше не было в UI). */
    fun updateProviderFlags(noTemp: Boolean, noSys: Boolean, clearCache: Boolean, mct: Boolean) {
        val list = _providers.value.toMutableList()
        if (list.indices.contains(_curProvIdx.value)) {
            val p = list[_curProvIdx.value]
            p.noTemp = noTemp
            p.noSys = noSys
            p.clearCache = clearCache
            p.mct = mct
            _providers.value = list
            saveProvidersState()
        }
    }

    /** Перенос модели к другому провайдеру: ссылки в пуле и анкетах обновляются сами. */
    fun moveModelToProvider(model: String, targetProvId: String) {
        val list = _providers.value.toMutableList()
        val cur = list.getOrNull(_curProvIdx.value) ?: return
        val target = list.find { it.id == targetProvId } ?: return
        if (cur.id == target.id) return
        val from = cur.id + "|" + model
        val to = target.id + "|" + model
        cur.custom.remove(model)
        cur.fetched.remove(model)
        if (!cur.hidden.contains(model)) cur.hidden.add(model)
        target.hidden.remove(model)
        if (!target.custom.contains(model)) target.custom.add(model)
        if (_mainModel.value == from) _mainModel.value = to
        _pool.value = _pool.value.map { if (it == from) to else it }
        val roster = _roster.value.toMutableList()
        roster.forEach { if (it.model == from) it.model = to }
        _roster.value = roster
        _providers.value = list
        saveRosterState()
        saveProvidersState()
    }
    fun addProvider() {
        val list = _providers.value.toMutableList()
        val newP = ProviderConfig(id = "p${System.currentTimeMillis()}", name = "Провайдер ${list.size + 1}", url = "", key = "")
        list.add(newP)
        _providers.value = list
        _curProvIdx.value = list.size - 1
        saveProvidersState()
    }
    fun deleteCurrentProvider() {
        val list = _providers.value.toMutableList()
        if (list.size <= 1) {
            list[0] = ProviderConfig(id = "p${System.currentTimeMillis()}", name = "Провайдер 1", url = "", key = "")
        } else {
            list.removeAt(_curProvIdx.value)
            _curProvIdx.value = 0
        }
        _providers.value = list
        saveProvidersState()
    }
    fun setMainModel(ref: String) { _mainModel.value = ref; saveProvidersState() }
    fun togglePoolModel(ref: String) {
        val p = _pool.value.toMutableList()
        if (p.contains(ref)) p.remove(ref) else p.add(ref)
        _pool.value = p
        saveProvidersState()
    }
    fun hideModel(provId: String, model: String) {
        val list = _providers.value.toMutableList()
        list.find { it.id == provId }?.let { p ->
            p.hidden.add(model)
            p.custom.remove(model)
            p.fetched.remove(model)
        }
        _pool.value = _pool.value.filter { it != "$provId|$model" }
        if (_mainModel.value == "$provId|$model") _mainModel.value = ""
        _providers.value = list
        saveProvidersState()
    }
    fun restoreHiddenModels() {
        val list = _providers.value.toMutableList()
        list.find { it.id == _providers.value[_curProvIdx.value].id }?.hidden?.clear()
        _providers.value = list
        saveProvidersState()
    }
    fun addCustomModel(modelName: String) {
        if (modelName.isBlank()) return
        val list = _providers.value.toMutableList()
        val p = list[_curProvIdx.value]
        p.hidden.remove(modelName)
        if (!p.custom.contains(modelName)) p.custom.add(modelName)
        if (_mainModel.value.isBlank()) _mainModel.value = "${p.id}|$modelName"
        _providers.value = list
        saveProvidersState()
    }

    suspend fun fetchModels() {
        val p = _providers.value[_curProvIdx.value]
        providerStatus.value = "Загружаю список..."
        try {
            val headers = mutableMapOf<String, String>()
            if (p.key.isNotBlank()) headers["Authorization"] = "Bearer ${p.key.trim()}"
            val url = p.url.trim().removeSuffix("/") + "/models"
            val resp = api.getModels(url, headers)
            if (resp.isSuccessful && resp.body() != null) {
                val raw = resp.body()!!.string()
                val parsed = moshi.adapter(ModelsResponse::class.java).fromJson(raw)
                val ids = (parsed?.data?.mapNotNull { it.id ?: it.name } ?: emptyList()).sorted()
                val list = _providers.value.toMutableList()
                list.find { it.id == p.id }?.fetched = ids.toMutableList()
                _providers.value = list
                saveProvidersState()
                providerStatus.value = "Найдено моделей: ${ids.size}"
            } else {
                throw Exception("HTTP ${resp.code()}")
            }
        } catch (e: Exception) {
            providerStatus.value = "Список не загрузился (${e.message}). Впиши модель вручную."
        }
    }

    // --- Roster Actions ---
    fun addOrUpdatePlayer(editIdx: Int, name: String, look: String, rumor: String, model: String, char: String, style: String) {
        val list = _roster.value.toMutableList()
        if (editIdx >= 0 && editIdx < list.size) {
            val old = list[editIdx]
            old.name = name
            old.look = look
            old.rumor = rumor
            old.model = model
            old.char = char
            old.style = style
        } else {
            list.add(Player(list.size, name, look, rumor, model, char, style, true))
        }
        _roster.value = list
        saveRosterState()
    }
    fun deletePlayer(idx: Int) {
        val list = _roster.value.toMutableList()
        if (idx in list.indices) list.removeAt(idx)
        _roster.value = list
        saveRosterState()
    }
    fun togglePlayerOn(idx: Int) {
        val list = _roster.value.toMutableList()
        if (idx in list.indices) {
            list[idx].on = !list[idx].on
        }
        _roster.value = list
        saveRosterState()
    }
    fun spreadModels() {
        val pl = _pool.value
        val list = _roster.value.toMutableList()
        if (pl.size < 2) return
        list.forEachIndexed { index, player ->
            player.model = pl[index % pl.size]
        }
        _roster.value = list
        saveRosterState()
    }
    fun clearPlayerModels() {
        val list = _roster.value.toMutableList()
        list.forEach { it.model = "" }
        _roster.value = list
        saveRosterState()
    }

    // --- Game Engine ---
    fun startNewGame() {
        val lines = _roster.value.filter { it.on }
        if (lines.size !in Roles.MIN_PLAYERS..Roles.MAX_PLAYERS) {
            _statusText.value = L.t("need_players")
            return
        }

        val n = lines.size
        val donEnabled = donSetting.value == "1"
        val roles: List<String> = when (dist.value) {
            "madness" -> Roles.madness(n)
            "manual" -> Roles.manual(n, pickedRoles.value)
            else -> Roles.balanced(n, donEnabled)
        }
        dictShot = false
        finalReview = ""
        humanSeats.clear()

        val newPlayers = lines.mapIndexed { index, l ->
            Player(
                id = index,
                name = l.name,
                look = l.look,
                rumor = l.rumor,
                model = l.model,
                char = l.char,
                style = l.style,
                on = true,
                role = roles[index],
                alive = true,
                dead = "",
                blocks = mutableListOf(
                    GameBlock("susp", "Подозрения", ""),
                    GameBlock("quotes", "Цитаты", ""),
                    GameBlock("diary", "Дневник", ""),
                    GameBlock("guess", "Догадки о ролях", "")
                )
            )
        }

        _activePlayers.value = newPlayers
        _messages.value = emptyList()
        day = 0
        stopRequested = false
        _gameOver.value = false
        _winText.value = ""
        _gameRunning.value = true
        _gamePaused.value = false
        _shownCount.value = 0
        lastSaveName = null

        // Люди занимают места ИИ, если это включено в настройках
        if (humansPlay.value == "1") {
            val hs = _humans.value
            hs.take(newPlayers.size).forEachIndexed { i, h ->
                val idx = newPlayers.size - 1 - i
                if (idx >= 0) {
                    val occupant = newPlayers[idx]
                    occupant.name = h.name
                    humanSeats[occupant.id] = h.id
                    h.seat = occupant.id
                    h.roleId = occupant.role
                    server?.sendRole(h.id, occupant.role, roleLabel(occupant.role), occupant.id)
                }
            }
        }

        // Мафия знает напарников
        val mafias = newPlayers.filter { Roles.isMafiaLike(it.role) }
        mafias.forEach { p ->
            val partners = mafias.filter { it != p }.map { it.name }
            if (partners.isNotEmpty()) {
                val head = when (L.lang) {
                    "en" -> "Your mafia partners: "
                    "uk" -> "Твої напарники з мафії: "
                    else -> "Твои напарники по мафии: "
                }
                p.known.add(head + partners.joinToString(", ") + ".")
            }
        }
        publishState()

        activeCallJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                runGameLoop(newPlayers)
            } catch (e: Exception) {
                if (!stopRequested) {
                    saySys("Сбой: ${e.message} (игра остановлена)")
                }
            } finally {
                _gameRunning.value = false
                _gamePaused.value = false
            }
        }
    }

    fun pauseGame() {
        _gamePaused.value = !_gamePaused.value
        if (!_gamePaused.value) {
            resumeJob?.complete(Unit)
        }
    }

    fun stopGame() {
        stopRequested = true
        _gamePaused.value = false
        resumeJob?.complete(Unit)
        activeCallJob?.cancel()
        _gameRunning.value = false
        _statusText.value = "Игра остановлена."
    }

    fun nextStep() {
        _shownCount.value = _messages.value.size
    }

    fun resumeAfterError() {
        resumeJob?.complete(Unit)
    }

    private suspend fun runGameLoop(players: List<Player>) {
        while (!stopRequested) {
            day++
            dayPhase(players)
            var w = checkWin(players)
            if (w != null) {
                finishGame(w)
                break
            }

            nightPhase(players)
            w = checkWin(players)
            if (w != null) {
                finishGame(w)
                break
            }
        }
    }

    private suspend fun dayPhase(players: List<Player>) {
        sayHead("☀️ День $day · обсуждение")
        val roundsCount = rounds.value.toIntOrNull() ?: 2
        val aliveP = players.filter { it.alive }

        for (r in 1..roundsCount) {
            val startIndex = (day - 1) % aliveP.size
            val order = aliveP.subList(startIndex, aliveP.size) + aliveP.subList(0, startIndex)

            for (p in order) {
                if (stopRequested) return
                checkPause()
                val task = speechTask(p, r, roundsCount)
                val humanId = humanSeats[p.id]
                if (humanId != null) {
                    val text = awaitHuman(humanId, "speech", task, emptyList())
                    sayMsg(p.id, p.name, text.ifBlank { L.t("human_timeout") }, true)
                    continue
                }
                val res = askAi(p, task, "speech")
                parseAndApplyNotes(p, res)
                val text = res?.speech?.trim().takeIf { !it.isNullOrBlank() } ?: "[нет ответа от модели]"
                sayMsg(p.id, p.name, text, true)
            }
        }

        // Диктатор: один раз за игру стреляет днём, голосование этого дня отменяется
        val dictator = aliveP.find { it.role == "dictator" && it.alive }
        if (dictator != null && !dictShot) {
            dictShot = true
            val opts = aliveP.filter { it != dictator && it.alive }
            if (opts.isNotEmpty()) {
                val lead = "Ты диктатор: один раз за игру стреляешь днём. В кого? Варианты: " + opts.joinToString(", ") { it.name }
                val picker = humanSeats[dictator.id]
                val answer = if (picker != null) {
                    awaitHuman(picker, "vote", lead, opts.map { it.name })
                } else {
                    val res = askAi(dictator, "$lead.\nФормат: {\"target\":\"Имя\",\"reason\":\"почему\",\"diary\":\"заметка\"}", null)
                    parseAndApplyNotes(dictator, res)
                    res?.target ?: ""
                }
                val picked = findByName(answer, opts) ?: opts.randomOrNull()
                if (picked != null) {
                    picked.alive = false
                    picked.dead = "день $day (выстрел диктатора)"
                    saySys(L.t("dictator_shot") + picked.name + " (" + roleName(picked.role) + ")")
                    if (Roles.def(picked.role).act == Act.REVENGE && dictator.alive) {
                        dictator.alive = false
                        dictator.dead = "день $day (месть)"
                        saySys("${dictator.name} — ${roleName(dictator.role)} ✝")
                    }
                }
            }
            publishState()
            return
        }

        sayHead("🗳 Голосование")
        val tally = mutableMapOf<String, Int>()
        for (p in aliveP) {
            if (stopRequested) return
            checkPause()
            if (!p.alive) continue
            val opts = aliveP.filter { it != p && it.alive }
            if (opts.isEmpty()) continue
            val optNames = opts.joinToString(", ") { it.name }
            val humanId = humanSeats[p.id]
            var votedName = ""
            var reason = ""
            if (humanId != null) {
                votedName = awaitHuman(humanId, "vote", "За кого голосуешь? Варианты: $optNames", opts.map { it.name })
            } else {
                val res = askAi(p, "Голосование тайное: другие не узнают, за кого ты. За кого голосуешь? Варианты: $optNames.\nФормат: {\"vote\":\"Имя\",\"reason\":\"коротко почему\",\"diary\":\"заметка\"}", null)
                parseAndApplyNotes(p, res)
                votedName = res?.vote ?: ""
                reason = res?.reason ?: ""
            }
            val voted = findByName(votedName, opts) ?: opts.randomOrNull()
            if (voted != null) {
                val weight = if (p.role == "mayor" || p.role == "executioner") 2 else 1
                tally[voted.name] = (tally[voted.name] ?: 0) + weight
                sayPriv(listOf(p), "твой голос: против ${voted.name}" + (if (reason.isNotBlank()) " — $reason" else ""), p.name, "day")
            }
        }

        if (tally.isNotEmpty()) {
            saySys("Голоса получили: " + tally.keys.joinToString(", ") + ". Кто за кого голосовал, никому не известно.")
        }
        val maxVotes = tally.values.maxOrNull() ?: 0
        val top = tally.filter { it.value == maxVotes }.keys
        if (top.size == 1) {
            val targetName = top.first()
            val victim = aliveP.find { it.name == targetName }
            if (victim != null) {
                victim.alive = false
                val showR = reveal.value == "1"
                victim.dead = "день $day" + if (showR) ", был: ${roleName(victim.role)}" else ""
                saySys(L.t("court_day") + victim.name + if (showR) " (${roleName(victim.role)})" else "")
            }
        } else {
            saySys("Голоса разделились (${top.joinToString(", ")}), никто не выбыл.")
        }
        publishState()
    }

    private suspend fun nightPhase(players: List<Player>) {
        sayHead("🌙 Ночь $day")
        val aliveP = players.filter { it.alive }
        val mafias = aliveP.filter { Roles.isMafiaLike(it.role) }
        val others = aliveP.filter { !Roles.isMafiaLike(it.role) }

        val blocked = mutableSetOf<Int>()
        val healed = mutableSetOf<Int>()
        val guarded = mutableSetOf<Int>()
        var victim: Player? = null
        var mafiaKiller: Player? = null
        var trapOn: Player? = null
        val picks = mutableListOf<String>()

        // 1. Блоки: вор, гипнотизёр, любовница, бармен, вампир, адвокат
        for (p in aliveP) {
            val def = Roles.def(p.role)
            if (def.act != Act.BLOCK) continue
            if (stopRequested) return
            checkPause()
            val pool = if (Roles.isMafiaLike(p.role)) others else others.filter { it != p }
            val t = nightPick(p, "Ночь $day. Кого отвлекаешь или обкрадываешь? Варианты: ", pool, false)
            if (t != null) {
                blocked.add(t.id)
                sayPriv(listOf(p), "выбирает: ${t.name}", p.name, "night")
            }
        }

        // 2. Мафия выбирает жертву
        for (m in mafias) {
            if (stopRequested) return
            if (blocked.contains(m.id)) {
                sayPriv(mafias, "${m.name} этой ночью заблокирован", m.name, "night")
                continue
            }
            checkPause()
            val lead = "Ночь $day. Выбери жертву среди: " + (if (picks.isNotEmpty()) "Напарник уже предложил: ${picks.joinToString(", ")}. " else "")
            val t = nightPick(m, lead, others, false)
            if (t != null) {
                victim = t
                mafiaKiller = m
                picks.add(t.name)
                sayPriv(mafias, "выбирает: ${t.name}", m.name, "night")
            }
        }

        // 3. Дон ищет комиссара
        val don = mafias.find { it.role == "don" }
        if (don != null && !blocked.contains(don.id)) {
            if (stopRequested) return
            checkPause()
            val t = nightPick(don, "Ночь $day. Ищи комиссара, кого проверяешь среди: ", others, false)
            if (t != null) {
                val resText = if (t.role == "sheriff") "КОМИССАР" else "не комиссар"
                sayPriv(mafias, "дон проверяет: ${t.name} — $resText", don.name, "night")
                mafias.forEach { it.known.add("Дон проверил в ночь $day: ${t.name} — $resText.") }
            }
        }

        // 4. Лечение, защита и ловушки
        for (p in aliveP) {
            val def = Roles.def(p.role)
            if (def.act != Act.HEAL && def.act != Act.PROTECT && def.act != Act.TRAP) continue
            if (blocked.contains(p.id)) continue
            if (stopRequested) return
            checkPause()
            when (def.act) {
                Act.HEAL -> {
                    val pool = if (Roles.isMafiaLike(p.role)) aliveP.filter { Roles.isMafiaLike(it.role) } else aliveP.toList()
                    val allowed = if (p.role == "doctor") pool.filter { it.name != lastSaveName } else pool
                    val t = nightPick(p, "Ночь $day. Кого лечишь? Варианты: ", allowed, true)
                    if (t != null) {
                        healed.add(t.id)
                        if (p.role == "doctor") lastSaveName = t.name
                        sayPriv(listOf(p), "лечит: ${t.name}", p.name, "night")
                    }
                }
                Act.PROTECT -> {
                    val t = nightPick(p, "Ночь $day. Кого защищаешь? Варианты: ", aliveP.toList(), true)
                    if (t != null) {
                        guarded.add(t.id)
                        sayPriv(listOf(p), "защищает: ${t.name}", p.name, "night")
                    }
                }
                else -> {
                    val t = nightPick(p, "Ночь $day. Где ставишь растяжку? Варианты: ", aliveP.toList(), true)
                    if (t != null) {
                        guarded.add(t.id)
                        trapOn = t
                        sayPriv(listOf(p), "ставит растяжку у: ${t.name}", p.name, "night")
                    }
                }
            }
        }

        // 5. Ветеран и снайпер: выстрел в любого гостя, независимо от роли
        var shotVictim: Player? = null
        var shooter: Player? = null
        for (p in aliveP) {
            val def = Roles.def(p.role)
            if (def.act != Act.SHOT) continue
            if (blocked.contains(p.id)) continue
            if (stopRequested) return
            checkPause()
            val t = nightPick(p, "Ночь $day. Ты стреляешь: выбери цель, кем бы она ни была. Варианты: ", aliveP.toList(), false)
            if (t != null) {
                shotVictim = t
                shooter = p
                sayPriv(listOf(p), "стреляет: ${t.name}", p.name, "night")
            }
        }

        // 6. Проверки и слежка
        for (p in aliveP) {
            val def = Roles.def(p.role)
            if (def.act != Act.CHECK_MAFIA && def.act != Act.CHECK_ROLE && def.act != Act.SPY) continue
            if (Roles.isMafiaLike(p.role)) continue
            if (blocked.contains(p.id)) continue
            if (stopRequested) return
            checkPause()
            val t = nightPick(p, "Ночь $day. Кого проверяешь? Варианты: ", aliveP.toList(), false) ?: continue
            when (def.act) {
                Act.CHECK_MAFIA -> {
                    val resText = if (Roles.isMafiaLike(t.role)) "МАФИЯ" else "не мафия"
                    p.known.add("Проверка в ночь $day: ${t.name} — $resText.")
                    sayPriv(listOf(p), "проверка: ${t.name} — $resText", p.name, "night")
                }
                Act.CHECK_ROLE -> {
                    val resText = roleName(t.role)
                    p.known.add("Проверка в ночь $day: ${t.name} — $resText.")
                    sayPriv(listOf(p), "проверка: ${t.name} — $resText", p.name, "night")
                }
                else -> {
                    p.known.add("Слежка в ночь $day: за ${t.name} кто-то приходил.")
                    sayPriv(listOf(p), "слежка за ${t.name}", p.name, "night")
                }
            }
        }

        // 7. Разрешение смертей
        val showR = reveal.value == "1"
        val deaths = mutableListOf<Pair<Player, String>>()
        fun addDeath(target: Player?, why: String) {
            if (target == null) return
            if (healed.contains(target.id) || guarded.contains(target.id)) return
            if (deaths.any { it.first === target }) return
            deaths.add(target to why)
        }
        addDeath(victim, "ночь $day")
        if (shotVictim != null && shotVictim !== victim) addDeath(shotVictim, "ночь $day (выстрел)")

        // Старейшина переживает первое ночное убийство
        val finalDeaths = deaths.filter { pair ->
            val p = pair.first
            if (p.role == "elder" && !p.known.contains("ELDER_SAVE")) {
                p.known.add("ELDER_SAVE")
                sayPriv(listOf(p), "ты выжил благодаря стойкости", p.name, "night")
                false
            } else true
        }

        // Ловушка сапёра: убийца погибает сам
        if (trapOn != null && mafiaKiller != null && victim === trapOn && mafiaKiller!!.alive) {
            val k = mafiaKiller!!
            if (!finalDeaths.any { it.first === k }) {
                k.alive = false
                k.dead = "ночь $day (растяжка)"
                saySys("${k.name} попал в растяжку и погиб.")
            }
        }

        if (finalDeaths.isEmpty()) {
            saySys(L.t("nobody_died"))
        } else {
            for ((p, why) in finalDeaths) {
                p.alive = false
                p.dead = why + if (showR) ", был: ${roleName(p.role)}" else ""
                saySys(L.t("night_kill") + p.name + if (showR) " (" + roleName(p.role) + ")" else "")
            }
            // Мститель забирает убийцу с собой
            for ((p, _) in finalDeaths) {
                if (Roles.def(p.role).act != Act.REVENGE) continue
                val k = mafiaKiller ?: shooter
                if (k != null && k.alive && !finalDeaths.any { it.first === k }) {
                    k.alive = false
                    k.dead = "ночь $day (месть)"
                    saySys("${p.name} — ${roleName(p.role)}: забирает с собой ${k.name}.")
                }
            }
        }
        publishState()
    }

    /** Ночной выбор цели: человек отвечает кнопкой, ИИ думает сам. */
    private suspend fun nightPick(actor: Player, lead: String, pool: List<Player>, allowSelf: Boolean): Player? {
        val opts = if (allowSelf) pool else pool.filter { it != actor }
        if (opts.isEmpty()) return null
        val optNames = opts.joinToString(", ") { it.name }
        val humanId = humanSeats[actor.id]
        val answer: String = if (humanId != null) {
            awaitHuman(humanId, "vote", lead + optNames, opts.map { it.name })
        } else {
            val res = askAi(actor, lead + optNames + ".\nФормат: {\"target\":\"Имя\",\"say\":\"реплика\",\"diary\":\"заметка\"}", null)
            parseAndApplyNotes(actor, res)
            res?.target ?: ""
        }
        return findByName(answer, opts) ?: opts.randomOrNull()
    }

    private fun checkWin(players: List<Player>): String? {
        val aliveP = players.filter { it.alive }
        val mafiaCount = aliveP.count { Roles.isMafiaLike(it.role) }
        val citizenCount = aliveP.count { Roles.def(it.role).team == Team.CITY }
        val maniac = aliveP.find { it.role == "maniac" }
        return when {
            mafiaCount == 0 && maniac == null && citizenCount > 0 -> L.t("win_city")
            mafiaCount == 0 && maniac != null && aliveP.size == 1 -> L.t("win_maniac")
            mafiaCount > 0 && mafiaCount >= citizenCount -> L.t("win_mafia") + ": " + mafiaCount
            else -> null
        }
    }

    private fun finishGame(text: String) {
        _gameOver.value = true
        _winText.value = text
        saySys(text)
        // Итоговое раскрытие всех ролей после партии
        val alive = _activePlayers.value.filter { it.alive }
        val sb = StringBuilder()
        sb.append(L.t("final_roles")).append(":\n")
        _activePlayers.value.forEach { p ->
            sb.append("• ").append(p.name).append(" — ").append(roleLabel(p.role))
            if (!p.alive) sb.append(" ✝ ").append(p.dead)
            sb.append("\n")
        }
        if (alive.isNotEmpty()) {
            sb.append(if (L.lang == "en") "Alive: " else if (L.lang == "uk") "Живі: " else "Выжили: ")
            sb.append(alive.joinToString(", ") { it.name })
        }
        finalReview = sb.toString()
        saySys(finalReview)
        publishState()
    }

    private suspend fun checkPause() {
        if (_gamePaused.value) {
            resumeJob = CompletableDeferred()
            _statusText.value = "Пауза..."
            resumeJob?.await()
            _statusText.value = ""
        }
    }

    // --- AI Call Wrapper ---

    /** Ответ модели вместе с диагностикой: токены, время, причина остановки. */
    private data class ChatReply(
        val text: String,
        val pt: Int,
        val ct: Int,
        val fr: String?,
        val ms: Long
    )

    private fun logDiag(who: String?, reply: ChatReply?, err: String?) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        val list = _diagLogs.value.toMutableList()
        list.add(
            DiagLogItem(
                time = time,
                who = who,
                ms = reply?.ms,
                pt = reply?.pt,
                ct = reply?.ct,
                fr = reply?.fr,
                empty = reply != null && reply.text.isBlank(),
                bad = null,
                err = err?.take(200)
            )
        )
        while (list.size > 60) list.removeAt(0)
        _diagLogs.value = list
    }

    fun clearDiag() {
        _diagLogs.value = emptyList()
    }

    private suspend fun askAi(p: Player, task: String, fallbackKey: String?): AiResponse? {
        currentWho = p.name
        _statusText.value = "⏳ ${p.name} · ${if (day > 0) "день $day" else ""}"
        
        val pModel = resolveModel(p.model)
        if (pModel == null) {
            saySys("⚠ " + L.t("model_main_none"))
            stopRequested = true
            return null
        }
        val prov = pModel.first
        val modelName = pModel.second

        val sys = if (sysOn.value == "1") sysP.value.trim() else ""
        var extra = ""
        var th = ""
        val need = mutableListOf<String>()

        if (think.value == "1") {
            _statusText.value = "🧠 ${p.name} думает..."
            val thoughtPrompt = buildPrompt(p, task.split("\nФормат")[0] + "\nСначала подумай. Если нужен полный текст крупного блока заметок, перечисли его id.\nФормат: {\"thoughts\":\"что ты думаешь...\",\"need_blocks\":[\"id\"]}", "", emptyList())
            val thReply = try {
                callChatCompletion(prov, modelName, thoughtPrompt, sys).also { logDiag(p.name, it, null) }
            } catch (e: Exception) {
                logDiag(p.name, null, e.message)
                null
            }
            val parsedTh = parseJson(thReply?.text ?: "")
            if (parsedTh != null) {
                th = parsedTh.thoughts?.take(700) ?: ""
                parsedTh.need_blocks?.forEach { need.add(it) }
                extra = "# ТВОИ МЫСЛИ ПЕРЕД ОТВЕТОМ\n$th"
                p.thoughts.add(ThoughtEntry("Д$day", th))
                p.lastTh = th
            }
        }

        _statusText.value = "⏳ ${p.name} отвечает..."
        val prompt = buildPrompt(p, task, extra, need)
        p.last = "Модель: ${p.model}\n\n[USER]\n$prompt"
        p.hist.add(HistEntry("Д$day", p.last, formatNotes(p, p.blocks.map { it.id }), th))
        if (p.hist.size > 40) p.hist.removeAt(0)

        var tries = 0
        var lastErr = ""
        while (tries < 3 && !stopRequested) {
            try {
                val reply = callChatCompletion(prov, modelName, prompt, sys)
                logDiag(p.name, reply, null)
                val parsed = parseJson(reply.text)
                if (parsed != null) return parsed
                val plain = reply.text.replace(Regex("<think>[\\s\\S]*?</think>"), "").trim()
                if (fallbackKey != null && plain.isNotBlank()) {
                    // Модель ответила текстом вместо JSON: вытаскиваем речь как можем
                    if (fallbackKey == "speech") {
                        val m = Regex("\"speech\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)").find(plain)
                        val speech = m?.groupValues?.get(1)?.replace("\\n", "\n") ?: plain
                        return AiResponse(speech.take(600), null, null, null, null, null, null, null, null, null, null, null)
                    }
                    return AiResponse(plain.take(600), null, null, null, null, null, null, null, null, null, null, null)
                }
                lastErr = if (reply.fr == "length") "ответ обрезан лимитом токенов (подними «Макс. токенов»)" else "пустой или неразборчивый ответ"
                _statusText.value = "⚠ ${p.name}: $lastErr · повтор ${tries + 1}/3"
                tries++
                delay(1200)
            } catch (e: Exception) {
                lastErr = e.message ?: "ошибка"
                logDiag(p.name, null, lastErr)
                _statusText.value = "⚠ ${p.name}: " + lastErr.take(70) + " · повтор ${tries + 1}/3"
                tries++
                delay(if (lastErr.contains("429")) 5000 else 1200L * tries)
            }
        }
        if (!stopRequested) saySys("⚠ ${p.name}: нет ответа модели ($lastErr), использован запасной вариант")
        return null
    }

    private suspend fun callChatCompletion(
        prov: ProviderConfig,
        model: String,
        prompt: String,
        sys: String,
        retry: Boolean = false
    ): ChatReply {
        val headers = mutableMapOf("Content-Type" to "application/json")
        if (prov.key.isNotBlank()) headers["Authorization"] = "Bearer ${prov.key.trim()}"

        // Очистка кэша префикса: случайная метка в начале запроса
        val nonce = if (prov.clearCache) "[id:" + java.util.UUID.randomUUID().toString().take(8) + "]\n" else ""

        val messages = mutableListOf<ChatMessage>()
        val useSys = sys.isNotBlank() && !prov.noSys
        if (useSys) {
            messages.add(ChatMessage("system", nonce + sys))
        }
        val userContent = if (sys.isNotBlank() && prov.noSys) "$sys\n\n$prompt" else prompt
        messages.add(ChatMessage("user", if (useSys) userContent else nonce + userContent))

        val tempVal = if (!prov.noTemp) temp.value.toDoubleOrNull() ?: 0.9 else null
        val maxT = maxTok.value.toIntOrNull()?.takeIf { it > 0 }

        val request = ChatRequest(
            model = model,
            messages = messages,
            temperature = tempVal,
            max_tokens = if (!prov.mct) maxT else null,
            max_completion_tokens = if (prov.mct) maxT else null
        )

        // Таймаут из настроек (раньше он ни на что не влиял)
        val sec = (tmo.value.toIntOrNull() ?: 120).coerceIn(10, 900).toLong()
        val callClient = client.newBuilder()
            .connectTimeout(sec, TimeUnit.SECONDS)
            .readTimeout(sec, TimeUnit.SECONDS)
            .writeTimeout(sec, TimeUnit.SECONDS)
            .callTimeout(sec, TimeUnit.SECONDS)
            .build()
        val callApi = retrofit.newBuilder().client(callClient).build().create(OpenAiApi::class.java)

        val url = prov.url.trim().removeSuffix("/") + "/chat/completions"
        val t0 = System.currentTimeMillis()
        val resp = callApi.chatCompletions(url, headers, request)
        if (!resp.isSuccessful) {
            val errBody = resp.errorBody()?.string() ?: ""
            val low = errBody.lowercase()
            if (resp.code() == 400 && !retry) {
                // Провайдер не принимает часть параметров — выключаем и повторяем один раз
                if (!prov.noTemp && tempVal != null && low.contains("temperature")) {
                    prov.noTemp = true
                    saveProvidersState()
                    return callChatCompletion(prov, model, prompt, sys, true)
                }
                if (sys.isNotBlank() && !prov.noSys && (low.contains("system") || low.contains("developer"))) {
                    prov.noSys = true
                    saveProvidersState()
                    return callChatCompletion(prov, model, prompt, sys, true)
                }
                if (maxT != null && (low.contains("max_tokens") || low.contains("max_completion_tokens"))) {
                    prov.mct = !prov.mct
                    saveProvidersState()
                    return callChatCompletion(prov, model, prompt, sys, true)
                }
            }
            throw Exception("HTTP ${resp.code()} " + errBody.take(160))
        }
        val body = resp.body() ?: throw Exception("пустой ответ провайдера")
        val choice = body.choices?.firstOrNull() ?: throw Exception("в ответе нет choices")
        val usage = body.usage
        return ChatReply(
            text = choice.message?.content ?: "",
            pt = usage?.prompt_tokens ?: 0,
            ct = usage?.completion_tokens ?: 0,
            fr = choice.finish_reason,
            ms = System.currentTimeMillis() - t0
        )
    }

    private fun resolveModel(ref: String): Pair<ProviderConfig, String>? {
        val actualRef = if (ref.isBlank()) _mainModel.value else ref
        val parts = actualRef.split("|", limit = 2)
        if (parts.size != 2) return null
        val prov = _providers.value.find { it.id == parts[0] } ?: _providers.value.firstOrNull() ?: return null
        return Pair(prov, parts[1])
    }

    private fun buildPrompt(p: Player, task: String, extra: String, need: List<String>): String {
        val r = rumorsText(p)
        val activeP = _activePlayers.value
        val roleCountStr = activeP.groupingBy { it.role }.eachCount().entries.joinToString(", ") { "${roleName(it.key)} ×${it.value}" }
        val orderStr = activeP.filter { it.alive }.joinToString(" → ") { it.name }

        return (if (r.isNotBlank()) "# СЛУХИ\n$r\n\n" else "") +
                "# ТЫ\n${p.name} — ${p.look}. Роль: ${roleName(p.role)}. ${roleInfo(p.role)}" +
                (if (p.char.isNotBlank() || p.style.isNotBlank()) "\n\n# ХАРАКТЕР И СТИЛЬ (знаешь только ты)\n" + (if (p.char.isNotBlank()) "Характер: ${p.char}\n" else "") + (if (p.style.isNotBlank()) "Стиль: ${p.style}" else "") else "") +
                "\n\n# ПАРТИЯ\nРоли: $roleCountStr. Мафия побеждает, когда её не меньше остальных, мирные — когда мафии нет.\nУчастники:\n" +
                activeP.joinToString("\n") { "- ${it.name}${if (it == p) " (ты)" else ""} — ${it.look} — ${if (it.alive) "в игре" else "выбыл: ${it.dead}"}" } +
                "\nПорядок речей: $orderStr" +
                (if (p.known.isNotEmpty()) "\n\n# ТВОЁ ЛИЧНОЕ ЗНАНИЕ\n" + p.known.joinToString("\n") else "") +
                "\n\n# ХРОНИКА\n" + chronicleText(p) +
                "\n# ТВОИ ЗАМЕТКИ (блоки)\n" + formatNotes(p, need) +
                (if (extra.isNotBlank()) "\n\n$extra" else "") +
                "\n\n# ЗАДАЧА\n$task"
    }

    private fun parseJson(raw: String): AiResponse? {
        try {
            val clean = raw.replace(Regex("<think>[\\s\\S]*?</think>"), "").replace(Regex("```(?:json)?"), "").trim()
            val start = clean.indexOf("{")
            if (start < 0) return null
            var depth = 0
            var inStr = false
            var esc = false
            for (i in start until clean.length) {
                val c = clean[i]
                if (inStr) {
                    if (esc) esc = false
                    else if (c == '\\') esc = true
                    else if (c == '"') inStr = false
                } else {
                    if (c == '"') inStr = true
                    else if (c == '{') depth++
                    else if (c == '}' && --depth == 0) {
                        val jsonStr = clean.substring(start, i + 1)
                        return moshi.adapter(AiResponse::class.java).fromJson(jsonStr)
                    }
                }
            }
        } catch (e: Exception) {}
        return null
    }

    private fun parseAndApplyNotes(p: Player, r: AiResponse?) {
        if (r == null) return
        val A = mutableListOf<String>()
        try {
            r.diary?.let {
                val d = it.take(300)
                if (d.isNotBlank()) {
                    addLine(p, "diary", "[Д$day] $d")
                    A.add("📝 дневник: $d")
                }
            }
            r.suspicions?.forEach { (k, v) ->
                val target = findByName(k, _activePlayers.value)
                if (target != null && target != p) {
                    val comment = when (v) {
                        is Map<*, *> -> v["comment"]?.toString() ?: ""
                        else -> v.toString()
                    }.take(200)
                    setLine(p, "susp", target.name, "- ${target.name}: $comment")
                    A.add("🔎 ${target.name}: $comment")
                }
            }
            r.quotes?.take(2)?.forEach { q ->
                val target = findByName(q.who, _activePlayers.value)
                if (target != null && target != p && !q.quote.isNullOrBlank()) {
                    val line = "- ${target.name}: «${q.quote.take(200)}» — ${q.issue?.take(200) ?: ""}"
                    addLine(p, "quotes", line)
                    A.add("❝ цитата ${target.name}: «${q.quote.take(120)}»")
                }
            }
            r.roles?.forEach { (k, v) ->
                val target = findByName(k, _activePlayers.value)
                if (target != null && target != p) {
                    setLine(p, "guess", target.name, "- ${target.name}: ${v.take(30)}")
                    A.add("🎭 догадка: ${target.name} — ${v.take(30)}")
                }
            }
            r.notes_ops?.forEach { op ->
                val blockId = op.block?.replace(Regex("[^\\w]"), "")?.take(20) ?: return@forEach
                val b = p.blocks.find { it.id == blockId }
                val opName = op.op ?: return@forEach
                val text = op.text?.take(1500) ?: ""
                var ok = false
                if (opName == "create" && b == null && p.blocks.size < 8) {
                    p.blocks.add(GameBlock(blockId, op.title?.take(40) ?: blockId, text))
                    ok = true
                } else if (b != null) {
                    when (opName) {
                        "clear" -> { b.text = ""; ok = true }
                        "rewrite" -> { b.text = text; ok = true }
                        "append" -> { b.text += if (b.text.isNotBlank()) "\n$text" else text; ok = true }
                        "delete" -> {
                            if (!listOf("susp", "quotes", "diary", "guess").contains(blockId)) {
                                p.blocks.remove(b)
                                ok = true
                            }
                        }
                    }
                }
                if (ok) A.add("🧹 блок «$blockId» $opName")
            }
        } catch (e: Exception) {}
        p.lastInner = A
    }

    private fun addLine(p: Player, blockId: String, line: String) {
        val b = p.blocks.find { it.id == blockId } ?: return
        b.text += if (b.text.isNotBlank()) "\n$line" else line
        trimBlock(b)
    }

    private fun setLine(p: Player, blockId: String, key: String, line: String) {
        val b = p.blocks.find { it.id == blockId } ?: return
        val lines = b.text.split("\n").toMutableList()
        val idx = lines.indexOfFirst { it.startsWith("- $key:") }
        if (idx >= 0) lines[idx] = line else lines.add(line)
        b.text = lines.joinToString("\n")
        trimBlock(b)
    }

    private fun trimBlock(b: GameBlock) {
        val cap = blkCap.value.toIntOrNull() ?: 1500
        val lines = b.text.split("\n").toMutableList()
        while (lines.size > 1 && lines.joinToString("\n").length > cap) {
            lines.removeAt(0)
        }
        b.text = lines.joinToString("\n").takeLast(cap)
    }

    private fun formatNotes(p: Player, fullIds: List<String>): String {
        val lim = blkInline.value.toIntOrNull() ?: 700
        return p.blocks.joinToString("\n\n") { b ->
            val h = "[${b.id}] ${b.title}"
            if (b.text.isBlank()) "$h: пусто"
            else if (b.text.length <= lim || fullIds.contains(b.id)) "$h:\n${b.text}"
            else "$h (большой блок, ${b.text.length} симв.):\n…${b.text.takeLast(lim)}"
        }
    }

    private fun chronicleText(p: Player): String {
        val vis = _messages.value.filter { it.ph != "head" && (it.pub || it.to?.contains(p.id) == true) }
        if (vis.isEmpty()) return "Игра только начинается.\n"
        var out = ""
        var cur = ""
        vis.forEach { e ->
            val k = (if (e.ph == "night") "Ночь " else "День ") + e.d
            if (k != cur) {
                cur = k
                out += "\n## $k\n"
            }
            out += "- ${if (e.who != null) "${e.who}: " else ""}${e.t}\n"
        }
        if (out.length > 9000) {
            out = out.takeLast(9000)
            out = "(самые старые события опущены)\n" + out.substringAfter("\n")
        }
        return out
    }

    private fun rumorsText(p: Player): String {
        return _roster.value.filter { it.rumor.isNotBlank() }.joinToString("\n") { "- ${it.name}${if (it == p) " (это про тебя)" else ""}: ${it.rumor}" }
    }

    private fun findByName(name: String?, list: List<Player>): Player? {
        if (name.isNullOrBlank()) return null
        val q = name.lowercase().replace(Regex("[«»\"''().,!?:;*_`\\[\\]]"), " ").trim()
        return list.find { it.name.lowercase() == q }
            ?: list.filter { " $q ".contains(" ${it.name.lowercase()} ") }.maxByOrNull { it.name.length }
            ?: list.find { it.name.lowercase().startsWith(q) }
            ?: list.find { it.name.lowercase().contains(q) }
    }

    private fun roleName(role: String) = Roles.title(role, L.lang)

    /** Название роли для интерфейса и людей в комнате. */
    fun roleLabel(role: String) = Roles.title(role, L.lang)

    /** Описание роли для промпта. */
    fun roleDesc(role: String) = Roles.desc(role, L.lang)

    private fun roleInfo(role: String) = roleDesc(role)

    private fun speechTask(p: Player, r: Int, R: Int): String {
        val mf = Roles.isMafiaLike(p.role)
        val g = guess.value == "1"
        val roleHints = Roles.all.map { Roles.title(it.id, L.lang) }.distinct().joinToString("|")
        return "День $day, круг $r/$R. Твоя очередь говорить: 1–4 предложения." +
                (if (mf) " Ты за мафию: не ищи мафию среди своих. В suspicions пиши ошибки и противоречия других, кто похож на комиссара или доктора, и кого удобно подставить. Про напарника тоже можно: где выгодно его утопить или тащить." else " В suspicions оцени игроков: 0 — доверяю, 10 — точно мафия.") +
                "\nНеобязательно: цитата другого игрока и в чём проблема; чистка заметок через notes_ops, если блок разросся." +
                "\nФормат: {\"speech\":\"текст\",\"suspicions\":{\"Имя\":{\"score\":0,\"comment\":\"почему\"}},\"quotes\":[{\"who\":\"Имя\",\"quote\":\"цитата\",\"issue\":\"проблема\"}]," + (if (g) "\"roles\":{\"Имя\":\"$roleHints\"}," else "") + "\"notes_ops\":[{\"block\":\"id\",\"op\":\"rewrite|append|clear|create|delete\",\"title\":\"для create\",\"text\":\"текст\"}],\"diary\":\"заметка за день\"}"
    }

    private fun saySys(t: String, pub: Boolean = true) {
        val list = _messages.value.toMutableList()
        list.add(GameMessage(_i = list.size, ph = "day", d = day, t = t, pub = pub))
        _messages.value = list
    }

    private fun sayHead(t: String) {
        val list = _messages.value.toMutableList()
        list.add(GameMessage(_i = list.size, ph = "head", d = day, t = t, pub = true))
        _messages.value = list
    }

    private fun sayMsg(wid: Int, who: String, t: String, pub: Boolean) {
        val list = _messages.value.toMutableList()
        val player = _activePlayers.value.find { it.id == wid }
        list.add(GameMessage(_i = list.size, ph = if (day == 0) "head" else "day", d = day, t = t, pub = pub, wid = wid, who = who, th = player?.lastTh, inner = player?.lastInner))
        _messages.value = list
    }

    private fun sayPriv(to: List<Player>, t: String, who: String, ph: String) {
        val list = _messages.value.toMutableList()
        val player = _activePlayers.value.find { it.name == who }
        list.add(GameMessage(_i = list.size, ph = ph, d = day, t = t, pub = false, to = to.map { it.id }, wid = player?.id, who = who, th = player?.lastTh, inner = player?.lastInner))
        _messages.value = list
    }

    // ---------------------------------------------------------------- Локальный сервер и люди

    /** Поднимает локальный сервер, создаёт комнату и ссылку для друзей. */
    fun startServer() {
        if (server != null) return
        try {
            val port = (serverPort.value.toIntOrNull() ?: 8080).coerceIn(1024, 65535)
            val html = getApplication<Application>().assets.open("join.html").bufferedReader().use { it.readText() }
            roomCode = LanServer.makeRoomCode()
            val srv = LanServer({ html }, roomCode)
            srv.onState = { buildState() }
            srv.onJoin = { human ->
                _humans.value = srv.humanList()
                addLobby("", human.name + " — " + L.t("srv_running"), false)
                publishState()
            }
            srv.onLeave = {
                _humans.value = srv.humanList()
                publishState()
            }
            srv.onChat = { human, text -> addLobby(human.name, text, false) }
            srv.onSpeech = { human, text -> speechWait[human.id]?.complete(text) }
            srv.onVote = { human, target -> voteWait[human.id]?.complete(target) }

            val real = srv.start(port)
            server = srv
            realPort = real
            _serverOn.value = true
            refreshServerUrl()
            _serverMsg.value = if (publicUrl.value.isNotBlank()) L.t("pub_active")
            else if (NetUtil.lanIp() == null) L.t("srv_need_wifi") else L.t("srv_running")
            _humans.value = srv.humanList()
            publishState()
        } catch (e: Exception) {
            server = null
            _serverOn.value = false
            _serverMsg.value = L.t("srv_error") + (e.message ?: "")
        }
    }

    /** Пересобирает ссылку для игроков: публичный адрес, иначе локальный IP. */
    private fun refreshServerUrl() {
        if (!_serverOn.value || roomCode.isBlank()) { _serverUrl.value = ""; return }
        val pub = publicUrl.value.trim().trimEnd('/')
        _serverUrl.value = if (pub.isNotBlank()) "$pub/room/$roomCode"
        else NetUtil.lanIp()?.let { "http://$it:$realPort/room/$roomCode" } ?: ""
    }

    /** Публичный адрес из туннеля (https://…): включает подключение из других стран. */
    fun setPublicUrl(v: String) {
        var t = v.trim()
        if (t.isNotEmpty() && !t.startsWith("http://") && !t.startsWith("https://")) t = "https://$t"
        t = t.trimEnd('/')
        publicUrl.value = t
        saveSettings()
        refreshServerUrl()
        if (_serverOn.value) {
            _serverMsg.value = if (t.isNotBlank()) L.t("pub_active") else L.t("srv_running")
        }
    }

    fun stopServer() {
        try { server?.stop() } catch (e: Exception) { }
        server = null
        _serverOn.value = false
        _serverUrl.value = ""
        _serverMsg.value = L.t("srv_stopped")
        _humans.value = emptyList()
    }

    /** Пересоздаёт комнату: новая случайная ссылка, старая перестаёт работать. */
    fun newRoomLink() {
        stopServer()
        addLobby("", L.t("srv_new_link"), false)
        startServer()
        if (_serverOn.value && _serverUrl.value.isNotBlank()) {
            addLobby("", L.t("srv_link") + ": " + _serverUrl.value, false)
        }
    }

    val room: String get() = roomCode

    fun addLobby(who: String, text: String, mine: Boolean) {
        val time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val list = _lobby.value.toMutableList()
        list.add(ChatLine(time, who, text, mine))
        while (list.size > 200) list.removeAt(0)
        _lobby.value = list
    }

    /** Хост пишет в лобби-чат: сообщение уходит всем людям в комнате. */
    fun sendLobby(text: String) {
        if (text.isBlank()) return
        val who = nick
        addLobby(who, text, true)
        server?.broadcastChat(who, text)
    }

    /** Ждём ответа человека: речь или голос. Если молчит — автоход. */
    private suspend fun awaitHuman(humanId: String, kind: String, prompt: String, options: List<String>): String {
        val wait = CompletableDeferred<String>()
        if (kind == "vote") voteWait[humanId] = wait else speechWait[humanId] = wait
        server?.ask(humanId, kind, prompt, options, 45)
        _statusText.value = "⏳ " + L.t("wait_human")
        val res = withTimeoutOrNull(45_000L) { wait.await() }
        speechWait.remove(humanId)
        voteWait.remove(humanId)
        return res ?: ""
    }

    // ---------------------------------------------------------------- Язык, роли, состояние

    /** Ник игрока — как его видят люди в лобби и комнате. */
    val nick: String get() = _myNick.value.trim().ifBlank { L.t("me_host") }

    fun setMyNick(v: String) {
        if (_myNick.value == v.take(20)) return
        _myNick.value = v.take(20)
        saveSettings()
        publishState()
    }

    fun setLang(code: String) {
        lang.value = code
        L.lang = code
        saveSettings()
        publishState()
    }

    fun setDist(mode: String) {
        dist.value = mode
        saveSettings()
    }

    fun togglePickedRole(id: String) {
        val list = pickedRoles.value.toMutableList()
        if (list.contains(id)) list.remove(id) else list.add(id)
        pickedRoles.value = list
        saveSettings()
    }

    fun clearPickedRoles() {
        pickedRoles.value = emptyList()
        saveSettings()
    }

    fun publishState() {
        val srv = server ?: return
        try { srv.publish(buildState()) } catch (e: Exception) { }
        for (h in srv.humanList()) {
            if (h.roleId.isNotBlank() && h.seat >= 0) {
                srv.sendRole(h.id, h.roleId, roleLabel(h.roleId), h.seat)
            }
        }
    }

    /** Состояние партии в JSON — его читает страница людей. */
    private fun buildState(): String {
        val over = _gameOver.value
        val phase = if (over) "over" else if (_gameRunning.value) "running" else "lobby"
        val sb = StringBuilder()
        sb.append("{\"phase\":").append(LanServer.esc(phase))
        sb.append(",\"day\":").append(day)
        sb.append(",\"room\":").append(LanServer.esc(roomCode))
        sb.append(",\"host\":").append(LanServer.esc(nick))
        sb.append(",\"players\":[")
        sb.append(_activePlayers.value.joinToString(",") { p ->
            val showRole = over || (reveal.value == "1" && !p.alive)
            val team = when {
                Roles.isMafiaLike(p.role) -> "mafia"
                Roles.def(p.role).team == Team.NEUTRAL -> "neutral"
                else -> "city"
            }
            "{\"name\":" + LanServer.esc(p.name) +
                    ",\"alive\":" + p.alive +
                    ",\"role\":" + (if (showRole) LanServer.esc(roleLabel(p.role)) else "null") +
                    ",\"team\":" + LanServer.esc(team) + "}"
        })
        sb.append("]")

        val feed = _messages.value.filter { it.ph == "head" || it.pub || it.warn == true }.takeLast(60)
        sb.append(",\"feed\":[")
        sb.append(feed.joinToString(",") { m ->
            val kind = when {
                m.ph == "head" -> "head"
                m.wid == null -> "sys"
                else -> "msg"
            }
            val who = m.who
            "{\"who\":" + (if (who == null) "null" else LanServer.esc(who)) +
                    ",\"text\":" + LanServer.esc(m.t) +
                    ",\"kind\":" + LanServer.esc(kind) + "}"
        })
        sb.append("]}")
        return sb.toString()
    }

    override fun onCleared() {
        stopServer()
        super.onCleared()
    }
}
