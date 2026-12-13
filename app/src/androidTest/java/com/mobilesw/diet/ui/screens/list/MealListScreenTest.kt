package com.mobilesw.diet.ui.screens.list

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mobilesw.diet.data.local.dao.MealDao
import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.data.local.entity.MealItemWithFood
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.data.repository.MealRepository
import com.mobilesw.diet.domain.model.MealType
import com.mobilesw.diet.ui.theme.DietTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class MealListScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sampleFood = FoodEntity(
        id = 1L,
        name = "제육볶음",
        category = "한식",
        kcalPer100g = 190.0,
        carbsPer100g = 8.0,
        proteinPer100g = 14.7,
        fatPer100g = 10.0,
    )

    private val sampleMeal = MealWithItems(
        meal = MealEntity(
            id = 10L,
            eatenAt = LocalDate.of(2026, 11, 26).atTime(12, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            mealType = MealType.LUNCH,
        ),
        items = listOf(
            MealItemWithFood(
                item = MealItemEntity(id = 1L, mealId = 10L, foodId = 1L, grams = 150.0),
                food = sampleFood,
            )
        )
    )

    private class TestMealDao(initialMeals: List<MealWithItems>) : MealDao {
        var meals = initialMeals
        override suspend fun insertMeal(meal: MealEntity): Long = 1L
        override suspend fun insertItems(items: List<MealItemEntity>) {}
        override fun observeMealsBetween(startMillis: Long, endMillis: Long): Flow<List<MealWithItems>> = flowOf(meals)
        override fun observeMeal(mealId: Long): Flow<MealWithItems?> = flowOf(meals.find { it.meal.id == mealId })
        override suspend fun deleteMeal(mealId: Long) { meals = emptyList() }
    }

    @Test
    fun 날짜를_선택하면_해당_날짜의_식사목록과_요약이_표시된다() {
        val testDao = TestMealDao(listOf(sampleMeal))
        val testRepository = MealRepository(testDao)
        val viewModel = MealListViewModel(testRepository, initialDate = LocalDate.of(2026, 11, 26))

        compose.setContent {
            DietTheme {
                MealListScreen(onMealClick = {}, viewModel = viewModel)
            }
        }

        // 11월 26일 선택된 상태에서 요약 및 음식 이름이 표시되는지 검증
        compose.onNodeWithText("제육볶음").assertExists()
        compose.onNodeWithText("285kcal · 1끼").assertExists()
    }
}
