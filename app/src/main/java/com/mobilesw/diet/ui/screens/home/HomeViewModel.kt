package com.mobilesw.diet.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.domain.DailyReference
import com.mobilesw.diet.domain.NutritionCalculator
import com.mobilesw.diet.domain.NutritionFormatter
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.ui.appContainer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 홈 화면의 끼니 카드 한 장에 보여줄 값 (모두 화면에 그대로 쓰는 문자열). */
data class HomeMealCard(
    val mealId: Long,
    val mealTypeLabel: String,
    val time: String,
    val foods: String,
    val macros: String,
    val kcal: String,
    val photoUri: String?,
)

data class HomeUiState(
    val date: LocalDate,
    /** 오늘 먹은 끼니, 시간 순. */
    val meals: List<HomeMealCard> = emptyList(),
    /** 오늘 하루 합계. */
    val total: Nutrition = Nutrition.ZERO,
) {
    /** 1일 기준치 대비 비율 (진행률 링). */
    val progress: Nutrition get() = DailyReference.progress(total)
    val isEmpty: Boolean get() = meals.isEmpty()
}

/**
 * 홈 화면: 오늘 먹은 끼니와 하루 합계.
 *
 * @param observeMealsOn 날짜별 끼니 조회
 * @param today 오늘 날짜. 자정이 지나면 새 날짜를 내보낸다 (테스트에서 바꿔 끼움).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    observeMealsOn: (LocalDate) -> Flow<List<MealWithItems>>,
    today: Flow<LocalDate>,
    private val zone: ZoneId = ZoneId.systemDefault(),
    initialDate: LocalDate = LocalDate.now(zone),
) : ViewModel() {

    val state: StateFlow<HomeUiState> = today
        .distinctUntilChanged()
        .flatMapLatest { date -> observeMealsOn(date).map { meals -> toState(date, meals) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState(date = initialDate))

    private fun toState(date: LocalDate, meals: List<MealWithItems>): HomeUiState {
        val sorted = meals.sortedBy { it.meal.eatenAt }
        return HomeUiState(
            date = date,
            meals = sorted.map(::toCard),
            total = NutritionCalculator.forMeals(sorted),
        )
    }

    private fun toCard(meal: MealWithItems): HomeMealCard {
        val n = NutritionCalculator.forMeal(meal)
        return HomeMealCard(
            mealId = meal.meal.id,
            mealTypeLabel = meal.meal.mealType.label,
            time = Instant.ofEpochMilli(meal.meal.eatenAt).atZone(zone).toLocalTime().format(timeFormat),
            foods = meal.items.joinToString(", ") { it.food.name },
            macros = NutritionFormatter.macros(n),
            kcal = NutritionFormatter.kcal(n.kcal),
            photoUri = meal.meal.photoUri,
        )
    }

    companion object {
        private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

        /** 1분마다 오늘 날짜를 확인해 내보낸다 (앱을 켜 둔 채 자정이 지나도 홈이 새 날로 바뀜). */
        fun todayTicker(clock: Clock = Clock.systemDefaultZone()): Flow<LocalDate> = flow {
            while (true) {
                emit(LocalDate.now(clock))
                delay(60_000)
            }
        }

        val Factory = viewModelFactory {
            initializer {
                val repository = appContainer().mealRepository
                HomeViewModel(observeMealsOn = repository::observeMealsOn, today = todayTicker())
            }
        }

        /** 예: "11월 30일 월요일" */
        val headerDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)
    }
}
