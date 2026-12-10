package com.tsitson.dontbait.ui

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tsitson.dontbait.BaitApp
import com.tsitson.dontbait.ui.feel.Feel
import com.tsitson.dontbait.data.AuthResult
import com.tsitson.dontbait.data.BaitRepository
import com.tsitson.dontbait.data.QuizOutcome
import com.tsitson.dontbait.data.Reward
import com.tsitson.dontbait.data.ThemeMode
import com.tsitson.dontbait.data.content.Choice
import com.tsitson.dontbait.data.content.Clue
import com.tsitson.dontbait.data.content.Guide
import com.tsitson.dontbait.data.content.FlagCase
import com.tsitson.dontbait.data.content.Line
import com.tsitson.dontbait.data.content.Outcome
import com.tsitson.dontbait.data.content.Question
import com.tsitson.dontbait.data.content.Scenario
import com.tsitson.dontbait.data.content.Scenarios
import com.tsitson.dontbait.data.content.Span
import com.tsitson.dontbait.data.content.Tactic
import com.tsitson.dontbait.data.content.Who
import com.tsitson.dontbait.data.db.AchievementEntity
import com.tsitson.dontbait.data.db.LessonProgressEntity
import com.tsitson.dontbait.data.db.QuizAttemptEntity
import com.tsitson.dontbait.data.db.TacticStatEntity
import com.tsitson.dontbait.data.db.UserEntity
import com.tsitson.dontbait.domain.Achievement
import com.tsitson.dontbait.domain.DialogueEngine
import com.tsitson.dontbait.domain.ShiftPlanner
import com.tsitson.dontbait.data.content.StoryDay
import com.tsitson.dontbait.domain.ShiftStep
import com.tsitson.dontbait.domain.StepResult
import com.tsitson.dontbait.domain.Turn
import com.tsitson.dontbait.domain.XpRules
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

object BaitViewModels {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { MainViewModel(repo()) }
        initializer { AuthViewModel(repo()) }
        initializer { ShiftViewModel(repo()) }
    }

    fun dialogue(scenarioId: String, standalone: Boolean): ViewModelProvider.Factory = viewModelFactory {
        initializer { DialogueViewModel(this[APPLICATION_KEY] as BaitApp, Scenarios.byId(scenarioId)!!, standalone) }
    }

    fun lesson(lessonId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer { LessonViewModel(repo(), lessonId) }
    }

    fun review(): ViewModelProvider.Factory = viewModelFactory { initializer { ReviewViewModel(repo()) } }

    private fun CreationExtras.repo(): BaitRepository = (this[APPLICATION_KEY] as BaitApp).repository
}

// ================================================================== главное

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(val repo: BaitRepository) : ViewModel() {

    val session: StateFlow<Long?> = repo.prefs.session
    val theme: StateFlow<ThemeMode> = repo.prefs.theme
    var onboardingDone: Boolean
        get() = repo.prefs.onboardingDone
        set(v) { repo.prefs.onboardingDone = v }

    private fun <T> perUser(empty: T, source: (Long) -> Flow<T>): StateFlow<T> =
        session.flatMapLatest { id -> if (id == null) flowOf(empty) else source(id) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, empty)

    val user: StateFlow<UserEntity?> = perUser(null) { repo.observeUser(it) }
    val progress: StateFlow<Map<String, LessonProgressEntity>> =
        perUser(emptyMap()) { id -> repo.observeProgress(id).map { list -> list.associateBy { it.lessonId } } }
    val achievements: StateFlow<List<AchievementEntity>> = perUser(emptyList()) { repo.observeAchievements(it) }
    val attempts: StateFlow<List<QuizAttemptEntity>> = perUser(emptyList()) { repo.observeAttempts(it) }
    val tactics: StateFlow<List<TacticStatEntity>> = perUser(emptyList()) { repo.observeTactics(it) }
    val dueCount: StateFlow<Int> = perUser(0) { repo.observeDueCount(it) }
    /** Найденные улики дела. Хранятся рядом с отметками паспорта с префиксом CLUE:. */
    val clues: StateFlow<Set<String>> = perUser(emptySet()) { id ->
        repo.observeAchievements(id).map { l -> l.map { it.achievementId }.filter { it.startsWith(BaitRepository.CLUE) }.map { it.removePrefix(BaitRepository.CLUE) }.toSet() }
    }
    val rushBest = MutableStateFlow(0)
    val leaderboard: StateFlow<List<UserEntity>> =
        repo.leaderboard().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events

    /** Текст, присланный в приложение через «Поделиться». */
    val shared = MutableStateFlow<String?>(null)
    /** Экран, который нужно открыть по ярлыку на иконке или из уведомления. */
    val jump = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch { repo.dropStaleSession(); repo.seedRivalsIfNeeded() }
        viewModelScope.launch { session.collect { rushBest.value = it?.let(repo.prefs::rushBest) ?: 0 } }
    }

    fun solveCase(suspectId: String, done: (Reward) -> Unit) {
        val id = session.value ?: return
        viewModelScope.launch { val r = repo.solveCase(id, suspectId); r.unlocked.forEach(::announce); done(r) }
    }

    fun finishRush(score: Int, done: (Reward, Boolean) -> Unit) {
        val id = session.value ?: return
        val record = score > rushBest.value
        if (record) { rushBest.value = score; repo.prefs.setRushBest(id, score) }
        viewModelScope.launch { val r = repo.finishRush(id, score); r.unlocked.forEach(::announce); done(r, record) }
    }

    fun notify(message: String) { _events.tryEmit(message) }
    fun announce(a: Achievement) = notify("Новая отметка в паспорте: ${a.title}")

    /** Выигранные сценарии (для отметок на карточках). */
    fun wonScenarios(attempts: List<QuizAttemptEntity>) =
        attempts.filter { it.lessonId.startsWith("dlg:") && it.correct == 1 }.map { it.lessonId.removePrefix("dlg:") }.toSet()

    fun setTheme(mode: ThemeMode) = repo.prefs.setTheme(mode)
    fun logout() = repo.logout()

    fun updateProfile(name: String, avatar: Int) {
        val id = session.value ?: return
        viewModelScope.launch { repo.updateProfile(id, name, avatar); notify("Профиль обновлён") }
    }

    fun resetProgress() {
        val id = session.value ?: return
        viewModelScope.launch { repo.resetProgress(id); notify("Прогресс сброшен") }
    }

    fun deleteAccount() {
        val id = session.value ?: return
        viewModelScope.launch { repo.deleteAccount(id) }
    }

    fun checked() {
        val id = session.value ?: return
        viewModelScope.launch { repo.markChecked(id)?.let(::announce) }
    }
}

// ================================================================== вход

data class AuthUiState(val loading: Boolean = false, val error: String? = null)

class AuthViewModel(private val repo: BaitRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(username: String, password: String) = run { repo.login(username, password) }
    fun register(username: String, name: String, password: String) = run { repo.register(username, name, password) }
    fun clearError() = _state.update { it.copy(error = null) }

    private fun run(block: suspend () -> AuthResult) {
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            _state.value = when (val r = block()) {
                is AuthResult.Success -> AuthUiState()
                is AuthResult.Error -> AuthUiState(error = r.message)
            }
        }
    }
}

// ================================================================== смена

/** Состояние разбора документа. */
data class DocState(
    val case: FlagCase,
    val marked: Set<Int> = emptySet(),
    /** Касания мимо флажков: за них штраф к очкам, чтобы не тыкали во всё подряд. */
    val misses: Int = 0,
    val verdict: Boolean? = null,
) {
    val spans: List<Span> = case.from + case.body
    val flagIdx: List<Int> = spans.indices.filter { spans[it].isFlag }
    val found get() = marked.count { it in flagIdx }
    val stamped get() = verdict != null
    val right get() = verdict == case.scam
}

/** Вопрос с перемешанными вариантами. */
data class AskState(val step: ShiftStep.Ask, val options: List<String>, val correct: Int, val picked: Int? = null, val confident: Boolean = true)

data class ShiftUi(
    val steps: List<ShiftStep> = emptyList(),
    val index: Int = 0,
    val doc: DocState? = null,
    val ask: AskState? = null,
    val results: List<StepResult> = emptyList(),
    val reward: Reward? = null,
    val finishing: Boolean = false,
    val loading: Boolean = true,
    val combo: Int = 0,
    /** Улика, найденная в текущем документе. */
    val clue: Clue? = null,
    /** День сюжета; null для свободной смены после кампании. */
    val day: StoryDay? = null,
    /** Вводная капитана прочитана. */
    val briefed: Boolean = true,
) {
    val current: ShiftStep? get() = steps.getOrNull(index)
    val done get() = reward != null
}

class ShiftViewModel(private val repo: BaitRepository) : ViewModel() {
    private val _ui = MutableStateFlow(ShiftUi())
    val ui: StateFlow<ShiftUi> = _ui.asStateFlow()
    private val uid get() = repo.prefs.session.value

    private val _unlocked = MutableSharedFlow<Achievement>(extraBufferCapacity = 8)
    val unlocked: SharedFlow<Achievement> = _unlocked

    fun start() {
        val id = uid ?: return
        if (_ui.value.steps.isNotEmpty() && !_ui.value.done) return
        _ui.value = ShiftUi(loading = true)
        viewModelScope.launch {
            val plan = repo.planShift(id)
            _ui.value = ShiftUi(steps = plan.steps, day = plan.day, briefed = plan.day == null, loading = false).enter(0)
        }
    }

    fun restart() { _ui.value = ShiftUi(); start() }

    fun briefed() = _ui.update { it.copy(briefed = true) }

    private fun ShiftUi.enter(i: Int): ShiftUi = when (val s = steps.getOrNull(i)) {
        is ShiftStep.Doc -> copy(index = i, doc = DocState(s.case), ask = null, clue = null)
        is ShiftStep.Ask -> {
            val order = s.question.options.indices.shuffled()
            copy(index = i, doc = null, ask = AskState(s, order.map { s.question.options[it] }, order.indexOf(s.question.correct)))
        }
        else -> copy(index = i, doc = null, ask = null, clue = null)
    }

    /** Касание куска документа. @return true, если это флажок. */
    fun tap(i: Int): Boolean? {
        val d = _ui.value.doc ?: return null
        if (d.stamped || i in d.marked) return null
        val flag = i in d.flagIdx
        _ui.update { it.copy(doc = if (flag) d.copy(marked = d.marked + i) else d.copy(misses = d.misses + 1)) }
        return flag
    }

    fun stamp(scam: Boolean) {
        val s = _ui.value
        val d = s.doc ?: return
        if (d.stamped) return
        val nd = d.copy(verdict = scam)
        val caught = nd.marked.filter { it in nd.flagIdx }.mapNotNull { nd.spans[it].tactic }
        val missed = nd.flagIdx.filter { it !in nd.marked }.mapNotNull { nd.spans[it].tactic }
        val right = nd.right
        val xp = (if (right) XpRules.VERDICT_RIGHT else 0) + caught.size * XpRules.FLAG_FOUND - nd.misses.coerceAtMost(caught.size) * 2
        val combo = if (right) s.combo + 1 else 0
        _ui.value = s.copy(doc = nd, combo = combo, results = s.results + StepResult(s.current!!, right, xp.coerceAtLeast(0), caught, missed))
        val all = missed.isEmpty()
        uid?.let { id ->
            viewModelScope.launch {
                repo.recordDoc(id, d.case.id, right, all, caught, missed).forEach { _unlocked.tryEmit(it) }
                if (right && all) repo.findClue(id, d.case.id)?.let { c -> _ui.update { if (it.doc?.case == d.case) it.copy(clue = c) else it } }
            }
        }
    }

    fun pick(option: Int, confident: Boolean) {
        val s = _ui.value
        val a = s.ask ?: return
        if (a.picked != null) return
        val right = option == a.correct
        val combo = if (right) s.combo + 1 else 0
        _ui.value = s.copy(
            ask = a.copy(picked = option, confident = confident), combo = combo,
            results = s.results + StepResult(s.current!!, right, if (right) XpRules.QUESTION_RIGHT else 0, confident = confident)
        )
        uid?.let { id -> viewModelScope.launch { repo.recordAnswer(id, a.step.cardId, right, confident).forEach { _unlocked.tryEmit(it) } } }
    }

    fun talkDone(won: Boolean, caught: List<Tactic>, fell: List<Tactic>) {
        val s = _ui.value
        if (s.results.size > s.index) return
        _ui.value = s.copy(
            combo = if (won) s.combo + 1 else 0,
            results = s.results + StepResult(s.current!!, won, if (won) XpRules.DIALOGUE_WON else XpRules.DIALOGUE_LOST, caught, fell)
        )
    }

    fun next() {
        val s = _ui.value
        if (s.index < s.steps.lastIndex) _ui.value = s.enter(s.index + 1)
        else finish()
    }

    private fun finish() {
        val id = uid ?: return
        val s = _ui.value
        if (s.finishing) return
        _ui.value = s.copy(finishing = true)
        viewModelScope.launch {
            val r = repo.finishShift(id, s.results, s.day)
            r.unlocked.forEach { _unlocked.tryEmit(it) }
            _ui.update { it.copy(reward = r, finishing = false) }
        }
    }
}

// ================================================================== разговор

data class ChatMsg(val who: Who, val text: String, val tactic: Tactic? = null, val id: Int)

data class DialogueUi(
    val messages: List<ChatMsg> = emptyList(),
    val choices: List<Choice> = emptyList(),
    val typing: Boolean = true,
    val outcome: Outcome? = null,
    val trust: Int? = null,
    val ai: Boolean = false,
    val aiFailed: Boolean = false,
    val reward: Reward? = null,
    /** Приёмы, которые игрок отметил долгим нажатием на сообщение. */
    val spotted: Set<Tactic> = emptySet(),
    val fell: List<Tactic> = emptyList(),
    val clue: Clue? = null,
)

class DialogueViewModel(private val app: BaitApp, val scenario: Scenario, private val standalone: Boolean) : AndroidViewModel(app) {
    private val repo = app.repository
    private val _ui = MutableStateFlow(DialogueUi())
    val ui: StateFlow<DialogueUi> = _ui.asStateFlow()
    private lateinit var engine: DialogueEngine
    private var counter = 0

    init { begin() }

    private fun begin() = viewModelScope.launch {
        engine = DialogueEngine.create(app, scenario, repo.prefs.aiEnabled)
        _ui.update { it.copy(ai = engine.isAi) }
        val turn = runCatching { engine.open() }.getOrElse { android.util.Log.w("AiGate", "ИИ не ответил", it); fallback(); engine.open() }
        play(turn)
    }

    /** ИИ недоступен: продолжаем по сценарию, игрок ничего не теряет. */
    private fun fallback() {
        engine = DialogueEngine.Scripted(scenario)
        _ui.update { it.copy(ai = false, aiFailed = true, messages = emptyList()) }
    }

    fun send(choice: Choice?, text: String) {
        val s = _ui.value
        if (s.typing || s.outcome != null) return
        val say = choice?.text ?: text.trim()
        if (say.isBlank()) return
        _ui.update { it.copy(messages = it.messages + ChatMsg(Who.ME, say, id = counter++), choices = emptyList(), typing = true, fell = it.fell + listOfNotNull(choice?.risky)) }
        app.feel.play(Feel.Cue.SEND)
        viewModelScope.launch {
            val turn = runCatching { engine.reply(choice, say) }.getOrElse {
                android.util.Log.w("AiGate", "ИИ не ответил", it)
                // на середине разговора ИИ отвалился: заканчиваем мирно, по безопасному пути
                Turn(listOf(Line(Who.NOTE, "Связь с собеседником прервалась. Засчитываем как прерванный разговор: это тоже правильный выход.")), emptyList(), Outcome.WON, 0)
            }
            play(turn)
        }
    }

    /** Реплики появляются по одной, с паузой «печатает…», как в настоящем мессенджере. */
    private suspend fun play(turn: Turn) {
        _ui.update { it.copy(typing = true) }
        turn.lines.forEachIndexed { i, line ->
            delay(if (i == 0) 600L else (350L + line.text.length * 18L).coerceAtMost(1500L))
            _ui.update { it.copy(messages = it.messages + ChatMsg(line.who, line.text, line.tactic, counter++)) }
            app.feel.play(if (line.who == Who.NOTE) Feel.Cue.PRINTER else Feel.Cue.POP)
        }
        _ui.update { it.copy(typing = false, choices = turn.choices, outcome = turn.outcome, trust = turn.trust ?: it.trust) }
        turn.outcome?.let { finish(it == Outcome.WON) }
    }

    /** Долгое нажатие на реплику: «вижу приём». Верно, если у реплики есть приём. */
    fun spot(msg: ChatMsg): Boolean {
        val t = msg.tactic ?: return false
        _ui.update { it.copy(spotted = it.spotted + t) }
        return true
    }

    private fun finish(won: Boolean) {
        app.feel.play(if (won) Feel.Cue.GOOD else Feel.Cue.BAD)
        val id = repo.prefs.session.value ?: return
        val s = _ui.value
        viewModelScope.launch {
            val r = repo.finishDialogue(id, scenario.id, won, s.spotted.toList(), s.fell, standalone)
            val clue = if (won) repo.findClue(id, scenario.id) else null
            _ui.update { it.copy(reward = r, clue = clue) }
        }
    }
}

// ================================================================== урок справочника

enum class LessonPhase { PRETEST, READ, QUIZ, DONE }

data class LessonUi(
    val phase: LessonPhase = LessonPhase.PRETEST,
    val pretest: AskOption? = null,
    val pretestPicked: Int? = null,
    val questions: List<AskOption> = emptyList(),
    val index: Int = 0,
    val picked: Int? = null,
    val confident: Boolean = true,
    val correct: Int = 0,
    val outcome: QuizOutcome? = null,
) {
    val current get() = questions.getOrNull(index)
}

data class AskOption(val source: Question, val sourceIndex: Int, val options: List<String>, val correct: Int)

private fun shuffle(q: Question, i: Int): AskOption {
    val order = q.options.indices.shuffled()
    return AskOption(q, i, order.map { q.options[it] }, order.indexOf(q.correct))
}

/**
 * Урок построен по «эффекту предварительного теста»: сначала вопрос до чтения
 * (ошибиться не страшно, зато мозг ищет ответ в тексте), потом чтение, потом самопроверка с отметкой уверенности.
 */
class LessonViewModel(private val repo: BaitRepository, val lessonId: String) : ViewModel() {
    val lesson = Guide.lesson(lessonId)!!
    private val _ui = MutableStateFlow(
        LessonUi(
            pretest = lesson.quiz.lastOrNull()?.let { shuffle(it, lesson.quiz.lastIndex) },
            questions = lesson.quiz.mapIndexed { i, q -> shuffle(q, i) }.shuffled()
        )
    )
    val ui: StateFlow<LessonUi> = _ui.asStateFlow()

    fun pretest(i: Int) = _ui.update { if (it.pretestPicked == null) it.copy(pretestPicked = i) else it }
    fun read() = _ui.update { it.copy(phase = LessonPhase.READ) }
    fun quiz() = _ui.update { it.copy(phase = LessonPhase.QUIZ) }
    fun again() = _ui.update { LessonUi(phase = LessonPhase.QUIZ, questions = lesson.quiz.mapIndexed { i, q -> shuffle(q, i) }.shuffled()) }

    fun pick(i: Int, confident: Boolean) {
        val s = _ui.value
        val q = s.current ?: return
        if (s.picked != null) return
        val right = i == q.correct
        _ui.value = s.copy(picked = i, confident = confident, correct = s.correct + if (right) 1 else 0)
        repo.prefs.session.value?.let { id -> viewModelScope.launch { repo.recordAnswer(id, "q:$lessonId:${q.sourceIndex}", right, confident) } }
    }

    fun next() {
        val s = _ui.value
        if (s.index < s.questions.lastIndex) { _ui.value = s.copy(index = s.index + 1, picked = null); return }
        val id = repo.prefs.session.value ?: return
        viewModelScope.launch {
            val o = repo.submitQuiz(id, lessonId, s.correct, s.questions.size)
            _ui.update { it.copy(phase = LessonPhase.DONE, outcome = o) }
        }
    }
}

// ================================================================== повторение

data class ReviewUi(
    val items: List<ShiftStep> = emptyList(),
    val index: Int = 0,
    val picked: Int? = null,
    val options: List<String> = emptyList(),
    val correctIdx: Int = 0,
    val correct: Int = 0,
    val loading: Boolean = true,
) {
    val current get() = items.getOrNull(index) as? ShiftStep.Ask
    val done get() = !loading && index >= items.size
}

/** Короткая сессия повторения: только вопросы, у которых подошёл срок. */
class ReviewViewModel(private val repo: BaitRepository) : ViewModel() {
    private val _ui = MutableStateFlow(ReviewUi())
    val ui: StateFlow<ReviewUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val id = repo.prefs.session.value ?: return@launch
            val steps = repo.dueAsks(id)
                .ifEmpty { Guide.lessons.flatMap { l -> l.quiz.indices.map { ShiftPlanner.parseAsk("q:${l.id}:$it", false)!! } }.shuffled().take(5) }
            _ui.value = ReviewUi(items = steps, loading = false).load(0)
        }
    }

    private fun ReviewUi.load(i: Int): ReviewUi {
        val a = items.getOrNull(i) as? ShiftStep.Ask ?: return copy(index = i)
        val order = a.question.options.indices.shuffled()
        return copy(index = i, picked = null, options = order.map { a.question.options[it] }, correctIdx = order.indexOf(a.question.correct))
    }

    fun pick(i: Int, confident: Boolean) {
        val s = _ui.value
        val a = s.current ?: return
        if (s.picked != null) return
        val right = i == s.correctIdx
        _ui.value = s.copy(picked = i, correct = s.correct + if (right) 1 else 0)
        repo.prefs.session.value?.let { id -> viewModelScope.launch { repo.recordAnswer(id, a.cardId, right, confident) } }
    }

    fun next() = _ui.update { it.load(it.index + 1) }
}
