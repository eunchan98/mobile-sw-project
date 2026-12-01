package com.mobilesw.diet.ui.screens.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobilesw.diet.BuildConfig
import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.data.local.entity.MealItemWithFood
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.data.repository.MealRepository
import com.mobilesw.diet.domain.model.MealType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

/** 식사 목록 화면 ViewModel (담당: 팀원 2). */
class MealListViewModel(
    private val mealRepository: MealRepository,
    initialDate: LocalDate = LocalDate.now(),
) : ViewModel() {

    private val _currentMonth = MutableStateFlow(YearMonth.from(initialDate))
    val currentMonth: StateFlow<YearMonth> = _currentMonth.asStateFlow()

    private val _selectedDate = MutableStateFlow(initialDate)
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    /** 현재 조회 중인 월의 모든 식사 목록 (달력에 점 표시용). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val monthMeals: StateFlow<List<MealWithItems>> = _currentMonth
        .flatMapLatest { yearMonth ->
            val start = yearMonth.atDay(1)
            val end = yearMonth.atEndOfMonth()
            mealRepository.observeMealsBetween(start, end)
        }
        .map { meals ->
            if (meals.isEmpty() && BuildConfig.DEBUG) {
                // 디버그 환경에서 데이터가 없을 경우 11월 26일에 샘플 데이터 제공 (Figma "02 식사 목록" 기준)
                listOf(getSampleMealForDebug())
            } else {
                meals
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    /** 선택한 날짜의 끼니 목록. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedDateMeals: StateFlow<List<MealWithItems>> = _selectedDate
        .flatMapLatest { date ->
            mealRepository.observeMealsOn(date)
        }
        .map { meals ->
            val targetDate = LocalDate.of(2026, 11, 26)
            if (meals.isEmpty() && BuildConfig.DEBUG && _selectedDate.value == targetDate) {
                listOf(getSampleMealForDebug())
            } else {
                meals
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    fun onPreviousMonth() {
        _currentMonth.value = _currentMonth.value.minusMonths(1)
    }

    fun onNextMonth() {
        _currentMonth.value = _currentMonth.value.plusMonths(1)
    }

    fun onSelectDate(date: LocalDate) {
        _selectedDate.value = date
        val ym = YearMonth.from(date)
        if (ym != _currentMonth.value) {
            _currentMonth.value = ym
        }
    }

    private fun getSampleMealForDebug(): MealWithItems {
        val nowMillis = LocalDateTime.of(2026, 11, 26, 12, 30)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        return MealWithItems(
            meal = MealEntity(
                id = 1L,
                eatenAt = nowMillis,
                mealType = MealType.LUNCH,
                photoUri = null,
            ),
            items = listOf(
                MealItemWithFood(
                    item = MealItemEntity(id = 1L, mealId = 1L, foodId = 1L, grams = 150.0),
                    food = FoodEntity(
                        id = 1L,
                        name = "제육볶음",
                        category = "한식",
                        kcalPer100g = 190.0,
                        carbsPer100g = 8.0,
                        proteinPer100g = 14.7,
                        fatPer100g = 10.0,
                    )
                ),
                MealItemWithFood(
                    item = MealItemEntity(id = 2L, mealId = 1L, foodId = 2L, grams = 210.0),
                    food = FoodEntity(
                        id = 2L,
                        name = "쌀밥",
                        category = "곡류",
                        kcalPer100g = 150.0,
                        carbsPer100g = 32.4,
                        proteinPer100g = 2.8,
                        fatPer100g = 0.3,
                    )
                ),
                MealItemWithFood(
                    item = MealItemEntity(id = 3L, mealId = 1L, foodId = 3L, grams = 250.0),
                    food = FoodEntity(
                        id = 3L,
                        name = "미역국",
                        category = "국/탕",
                        kcalPer100g = 48.0,
                        carbsPer100g = 7.2,
                        proteinPer100g = 2.4,
                        fatPer100g = 2.0,
                    )
                ),
            )
        )
    }
}
