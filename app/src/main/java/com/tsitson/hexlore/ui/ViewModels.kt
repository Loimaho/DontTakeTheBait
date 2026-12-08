package com.tsitson.hexlore.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tsitson.hexlore.HexloreApp
import com.tsitson.hexlore.data.AuthResult
import com.tsitson.hexlore.data.HexRepository
import com.tsitson.hexlore.data.QuizOutcome
import com.tsitson.hexlore.data.ThemeMode
import com.tsitson.hexlore.data.content.Course
import com.tsitson.hexlore.data.content.CourseCatalog
import com.tsitson.hexlore.data.content.Question
import com.tsitson.hexlore.data.db.AchievementEntity
import com.tsitson.hexlore.data.db.BookmarkEntity
import com.tsitson.hexlore.data.db.LessonProgressEntity
import com.tsitson.hexlore.data.db.QuizAttemptEntity
import com.tsitson.hexlore.data.db.UserEntity
import com.tsitson.hexlore.domain.Achievement
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

object HexViewModels {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { MainViewModel(repo()) }
        initializer { AuthViewModel(repo()) }
    }

    fun quiz(lessonId: String?): ViewModelProvider.Factory = viewModelFactory {
        initializer { QuizViewModel(repo(), lessonId) }
    }

    private fun androidx.lifecycle.viewmodel.CreationExtras.repo(): HexRepository =
        (this[APPLICATION_KEY] as HexloreApp).repository
}

// ------------------------------------------------------------------ Main

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(private val repo: HexRepository) : ViewModel() {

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
    val bookmarks: StateFlow<List<BookmarkEntity>> = perUser(emptyList()) { repo.observeBookmarks(it) }
    val attempts: StateFlow<List<QuizAttemptEntity>> = perUser(emptyList()) { repo.observeAttempts(it) }
    val leaderboard: StateFlow<List<UserEntity>> =
        repo.leaderboard().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    /** Короткие сообщения для Snackbar: открытые достижения и т. п. */
    val events: SharedFlow<String> = _events

    init {
        viewModelScope.launch { repo.seedRivalsIfNeeded() }
    }

    fun notify(message: String) { _events.tryEmit(message) }
    fun announce(a: Achievement) = notify("${a.emoji}  Достижение открыто: ${a.title}")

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

    fun toggleBookmark(lessonId: String) {
        val id = session.value ?: return
        viewModelScope.launch {
            val (added, ach) = repo.toggleBookmark(id, lessonId)
            notify(if (added) "Урок добавлен в закладки" else "Закладка удалена")
            ach?.let(::announce)
        }
    }

    fun labUsed() {
        val id = session.value ?: return
        viewModelScope.launch { repo.markLabUsed(id)?.let(::announce) }
    }

    fun dailyDoneToday(): Boolean = user.value?.dailyDoneDay == LocalDate.now().toEpochDay()
    fun dailyQuestion() = repo.dailyQuestion()

    // ---- вычисления по прогрессу ----

    fun completedCount(course: Course, p: Map<String, LessonProgressEntity>) =
        course.lessons.count { p[it.id]?.completed == true }

    /** Урок открыт, если это первый урок курса или предыдущий уже пройден. */
    fun isUnlocked(course: Course, index: Int, p: Map<String, LessonProgressEntity>) =
        index == 0 || p[course.lessons[index - 1].id]?.completed == true

    /** Следующий непройденный урок: для карточки «Продолжить обучение». */
    fun nextLesson(p: Map<String, LessonProgressEntity>): Pair<Course, Int>? {
        val started = CourseCatalog.courses.filter { c -> c.lessons.any { p[it.id] != null } }
        val candidates = started + CourseCatalog.courses
        for (c in candidates) {
            val i = c.lessons.indexOfFirst { p[it.id]?.completed != true }
            if (i >= 0) return c to i
        }
        return null
    }
}

// ------------------------------------------------------------------ Auth

data class AuthUiState(val loading: Boolean = false, val error: String? = null)

class AuthViewModel(private val repo: HexRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(username: String, password: String) = run { repo.login(username, password) }
    fun register(username: String, name: String, password: String, confirm: String) {
        if (password != confirm) { _state.value = AuthUiState(error = "Пароли не совпадают"); return }
        run { repo.register(username, name, password) }
    }
    fun clearError() = _state.update { it.copy(error = null) }

    private fun run(block: suspend () -> AuthResult) {
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            when (val r = block()) {
                is AuthResult.Success -> _state.value = AuthUiState()
                is AuthResult.Error -> _state.value = AuthUiState(error = r.message)
            }
        }
    }
}

// ------------------------------------------------------------------ Quiz

/** Вопрос с перемешанными вариантами ответа. */
data class ShuffledQuestion(val source: Question, val options: List<String>, val correct: Int)

data class QuizUiState(
    val questions: List<ShuffledQuestion> = emptyList(),
    val index: Int = 0,
    val selected: Int? = null,
    val answered: Boolean = false,
    val correctCount: Int = 0,
    val finished: Boolean = false,
    val saving: Boolean = false,
    val outcome: QuizOutcome? = null,
    val isDaily: Boolean = false,
    val alreadyDone: Boolean = false
) {
    val current: ShuffledQuestion? get() = questions.getOrNull(index)
}

/** Если lessonId == null, это «Задача дня». */
class QuizViewModel(private val repo: HexRepository, private val lessonId: String?) : ViewModel() {
    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    init { restart() }

    fun restart() {
        val source: List<Question> = if (lessonId == null) listOf(repo.dailyQuestion().second)
        else CourseCatalog.lesson(lessonId)?.quiz.orEmpty()
        val shuffled = source.shuffled().map { q ->
            val order = q.options.indices.shuffled()
            ShuffledQuestion(q, order.map { q.options[it] }, order.indexOf(q.correct))
        }
        _state.value = QuizUiState(questions = shuffled, isDaily = lessonId == null)
    }

    fun select(i: Int) = _state.update { if (it.answered) it else it.copy(selected = i) }

    fun check() = _state.update { s ->
        val q = s.current ?: return@update s
        val sel = s.selected ?: return@update s
        s.copy(answered = true, correctCount = s.correctCount + if (sel == q.correct) 1 else 0)
    }

    fun next() {
        val s = _state.value
        if (s.index < s.questions.lastIndex) {
            _state.value = s.copy(index = s.index + 1, selected = null, answered = false)
        } else finish()
    }

    private fun finish() {
        val userId = repo.prefs.session.value ?: return
        val s = _state.value
        _state.value = s.copy(saving = true)
        viewModelScope.launch {
            val outcome = if (lessonId == null) repo.submitDaily(userId, s.correctCount == 1)
            else repo.submitQuiz(userId, lessonId, s.correctCount, s.questions.size)
            _state.value = _state.value.copy(finished = true, saving = false, outcome = outcome)
        }
    }
}
