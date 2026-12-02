package com.mobilesw.diet.ui.screens.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.data.repository.MealRepository
import com.mobilesw.diet.domain.NutritionCalculator
import com.mobilesw.diet.domain.model.MealType
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.ui.appContainer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DailyCalorie(
    val date: LocalDate,
    val kcal: Double,
    val isToday: Boolean,
)

data class MealTypeStat(
    val mealType: MealType,
    val nutrition: Nutrition,
    val percentage: Float,
)

data class AnalysisUiState(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalKcal: Double = 0.0,
    val dailyAverageKcal: Double = 0.0,
    val totalMealCount: Int = 0,
    val dailyCalories: List<DailyCalorie> = emptyList(),
    val mealTypeStats: List<MealTypeStat> = emptyList(),
)

/** 분석 화면 ViewModel (담당: 팀원 2). */
class AnalysisViewModel(
    private val mealRepository: MealRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
    clockDate: LocalDate = LocalDate.now(zone),
) : ViewModel() {

    private val endDate: LocalDate = clockDate
    private val startDate: LocalDate = endDate.minusDays(29)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<AnalysisUiState> = mealRepository.observeMealsBetween(startDate, endDate)
        .map { meals ->
            computeState(meals, startDate, endDate)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = computeState(emptyList(), startDate, endDate),
        )

    private fun computeState(meals: List<MealWithItems>, start: LocalDate, end: LocalDate): AnalysisUiState {
        val zoneId = zone
        val mealsByDate = meals.groupBy { meal ->
            Instant.ofEpochMilli(meal.meal.eatenAt)
                .atZone(zoneId)
                .toLocalDate()
        }

        val dailyCalories = mutableListOf<DailyCalorie>()
        var curr = start
        while (!curr.isAfter(end)) {
            val dayMeals = mealsByDate[curr] ?: emptyList()
            val dayNutrition = NutritionCalculator.forMeals(dayMeals)
            dailyCalories.add(
                DailyCalorie(
                    date = curr,
                    kcal = dayNutrition.kcal,
                    isToday = curr == end,
                )
            )
            curr = curr.plusDays(1)
        }

        val totalKcal = dailyCalories.sumOf { it.kcal }
        val dailyAverageKcal = if (dailyCalories.isNotEmpty()) totalKcal / 30.0 else 0.0
        val totalMealCount = meals.size

        val mealsByType = meals.groupBy { it.meal.mealType }
        val mealTypeStats = MealType.entries.map { type ->
            val typeMeals = mealsByType[type] ?: emptyList()
            val nutrition = NutritionCalculator.forMeals(typeMeals)
            val percentage = if (totalKcal > 0.0) ((nutrition.kcal / totalKcal) * 100f).toFloat() else 0f
            MealTypeStat(
                mealType = type,
                nutrition = nutrition,
                percentage = percentage,
            )
        }

        return AnalysisUiState(
            startDate = start,
            endDate = end,
            totalKcal = totalKcal,
            dailyAverageKcal = dailyAverageKcal,
            totalMealCount = totalMealCount,
            dailyCalories = dailyCalories,
            mealTypeStats = mealTypeStats,
        )
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                AnalysisViewModel(container.mealRepository)
            }
        }
    }
}
