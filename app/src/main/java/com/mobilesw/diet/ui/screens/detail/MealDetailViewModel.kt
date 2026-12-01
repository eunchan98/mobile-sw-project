package com.mobilesw.diet.ui.screens.detail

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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDateTime
import java.time.ZoneId

/** 식사 상세 화면 ViewModel (담당: 팀원 2). */
class MealDetailViewModel(
    mealId: Long,
    mealRepository: MealRepository,
) : ViewModel() {

    val mealState: StateFlow<MealWithItems?> = mealRepository.observeMeal(mealId)
        .map { meal ->
            if (meal == null && BuildConfig.DEBUG) {
                getSampleMealForTesting(mealId)
            } else {
                meal
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = if (BuildConfig.DEBUG) getSampleMealForTesting(mealId) else null,
        )

    private fun getSampleMealForTesting(id: Long): MealWithItems {
        val nowMillis = LocalDateTime.of(2026, 11, 26, 12, 30)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        return MealWithItems(
            meal = MealEntity(
                id = id,
                eatenAt = nowMillis,
                mealType = MealType.LUNCH,
                photoUri = null,
            ),
            items = listOf(
                MealItemWithFood(
                    item = MealItemEntity(id = 1L, mealId = id, foodId = 1L, grams = 150.0),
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
                    item = MealItemEntity(id = 2L, mealId = id, foodId = 2L, grams = 210.0),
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
                    item = MealItemEntity(id = 3L, mealId = id, foodId = 3L, grams = 250.0),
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
