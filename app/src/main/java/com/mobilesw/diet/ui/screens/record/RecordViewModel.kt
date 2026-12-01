package com.mobilesw.diet.ui.screens.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.domain.DraftItem
import com.mobilesw.diet.domain.IntakeAmount
import com.mobilesw.diet.domain.MealDraft
import com.mobilesw.diet.domain.model.MealType
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.ui.appContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** 식사 기록 화면 상태. */
data class RecordUiState(
    /** 식사 날짜. 오늘로 고정된다. */
    val date: LocalDate,
    /** 식사 시간. 처음엔 지금 시각이고, 지금보다 앞선 시각으로만 바꿀 수 있다. */
    val time: LocalTime,
    val photoUri: String? = null,
    /** 처음엔 선택 없음. 직접 골라야 저장할 수 있다. */
    val mealType: MealType? = null,
    val query: String = "",
    val searchResults: List<FoodEntity> = emptyList(),
    /** 검색 결과에서 고른 음식 (섭취량 입력 대기). */
    val selectedFood: FoodEntity? = null,
    val gramsText: String = "",
    val items: List<DraftItem> = emptyList(),
    /** 한 번 보여줄 안내 문구 (스낵바). */
    val message: String? = null,
    val isSaving: Boolean = false,
    /** 저장이 끝나면 새 끼니 id가 들어온다. */
    val savedMealId: Long? = null,
) {
    val total: Nutrition get() = MealDraft.total(items)

    /** 섭취량 칸에 뭔가 입력했는데 규칙에 맞지 않음. */
    val gramsError: Boolean get() = gramsText.isNotBlank() && IntakeAmount.parse(gramsText) == null

    val canAdd: Boolean get() = selectedFood != null && IntakeAmount.parse(gramsText) != null

    val canSave: Boolean get() = mealType != null && items.isNotEmpty() && !isSaving && savedMealId == null

    /** 나갈 때 확인 창을 띄울지. */
    val hasInput: Boolean
        get() = photoUri != null || mealType != null || items.isNotEmpty() ||
            selectedFood != null || query.isNotBlank() || gramsText.isNotBlank()
}

/**
 * 식사 기록 화면 로직.
 *
 * @param searchFoods 음식 이름 검색 (자동완성)
 * @param saveMeal 끼니 저장, 새 id 반환
 * @param clock 지금 시각 (테스트에서 고정)
 */
class RecordViewModel(
    private val searchFoods: suspend (String) -> List<FoodEntity>,
    private val saveMeal: suspend (MealEntity, List<MealItemEntity>) -> Long,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val _state: MutableStateFlow<RecordUiState>
    val state: StateFlow<RecordUiState>

    private var searchJob: Job? = null

    init {
        val now = now()
        _state = MutableStateFlow(RecordUiState(date = now.toLocalDate(), time = now.toLocalTime()))
        state = _state.asStateFlow()
    }

    private fun now(): LocalDateTime = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES)

    fun onPhotoChange(uri: String?) = _state.update { it.copy(photoUri = uri) }

    /** 오늘 [time]이 지금 시각 이전(같은 분 포함)인지. 시간 선택 창의 확인 버튼 활성화에 쓴다. */
    fun isTimeAllowed(time: LocalTime): Boolean = LocalDateTime.of(_state.value.date, time) <= now()

    /** 지금보다 늦은 시각이면 바꾸지 않고 false를 돌려준다. */
    fun onTimeChange(time: LocalTime): Boolean {
        if (!isTimeAllowed(time)) {
            _state.update { it.copy(message = FUTURE_TIME_MESSAGE) }
            return false
        }
        _state.update { it.copy(time = time) }
        return true
    }

    fun onMealTypeSelect(type: MealType) = _state.update { it.copy(mealType = type) }

    fun onQueryChange(query: String) {
        _state.update {
            it.copy(
                query = query,
                selectedFood = it.selectedFood?.takeIf { food -> food.name == query },
                searchResults = if (query.isBlank()) emptyList() else it.searchResults,
            )
        }
        searchJob?.cancel()
        if (query.isBlank()) return
        searchJob = viewModelScope.launch {
            delay(SEARCH_DELAY_MS)
            val results = searchFoods(query.trim())
            _state.update { if (it.query == query && it.selectedFood == null) it.copy(searchResults = results) else it }
        }
    }

    fun onFoodSelect(food: FoodEntity) {
        searchJob?.cancel()
        _state.update { it.copy(selectedFood = food, query = food.name, searchResults = emptyList()) }
    }

    /** 숫자와 소수점만 받고, 너무 긴 입력은 막는다. 규칙 검사는 [IntakeAmount]가 한다. */
    fun onGramsChange(text: String) {
        if (text.length > 6 || text.any { !it.isDigit() && it != '.' }) return
        _state.update { it.copy(gramsText = text) }
    }

    fun onAddFood() {
        val current = _state.value
        val food = current.selectedFood ?: return
        val grams = IntakeAmount.parse(current.gramsText) ?: return
        val merged = MealDraft.add(current.items, food, grams)
        if (merged == null) {
            _state.update { it.copy(message = OVER_LIMIT_MESSAGE) }
            return
        }
        _state.update { it.copy(items = merged, selectedFood = null, query = "", gramsText = "", searchResults = emptyList()) }
    }

    fun onRemoveItem(foodId: Long) = _state.update { it.copy(items = MealDraft.remove(it.items, foodId)) }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    fun onSave() {
        val current = _state.value
        val mealType = current.mealType ?: return
        if (!current.canSave) return
        val eatenAt = LocalDateTime.of(current.date, current.time)
        if (eatenAt > now()) {
            _state.update { it.copy(message = FUTURE_TIME_MESSAGE) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val meal = MealEntity(
                eatenAt = eatenAt.atZone(clock.zone).toInstant().toEpochMilli(),
                mealType = mealType,
                photoUri = current.photoUri,
            )
            val items = current.items.map { MealItemEntity(foodId = it.food.id, grams = it.grams) }
            val id = runCatching { saveMeal(meal, items) }.getOrNull()
            _state.update {
                if (id == null) it.copy(isSaving = false, message = SAVE_FAILED_MESSAGE)
                else it.copy(isSaving = false, savedMealId = id)
            }
        }
    }

    companion object {
        const val SEARCH_DELAY_MS = 200L
        const val SEARCH_LIMIT = 8
        const val FUTURE_TIME_MESSAGE = "지금보다 늦은 시각은 고를 수 없어요"
        const val OVER_LIMIT_MESSAGE = "같은 음식은 합쳐서 최대 2,000g까지 기록할 수 있어요"
        const val SAVE_FAILED_MESSAGE = "저장하지 못했어요. 다시 시도해 주세요"

        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                RecordViewModel(
                    searchFoods = { query -> container.foodRepository.search(query, SEARCH_LIMIT) },
                    saveMeal = { meal, items -> container.mealRepository.saveMeal(meal, items) },
                )
            }
        }
    }
}
