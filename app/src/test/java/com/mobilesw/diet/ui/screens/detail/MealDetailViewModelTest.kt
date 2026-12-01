package com.mobilesw.diet.ui.screens.detail

import com.mobilesw.diet.data.local.dao.MealDao
import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.data.local.entity.MealItemWithFood
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.data.repository.MealRepository
import com.mobilesw.diet.domain.model.MealType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MealDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val pork = FoodEntity(32, "제육볶음", "볶음류", 149.5, 9.7, 13.8, 6.0)
    private val lunch = MealWithItems(
        meal = MealEntity(id = 1L, eatenAt = 0L, mealType = MealType.LUNCH),
        items = listOf(MealItemWithFood(MealItemEntity(id = 1L, mealId = 1L, foodId = 32L, grams = 150.0), pork)),
    )

    /** id 1번 끼니만 있는 가짜 DAO. */
    private class FakeMealDao(private val meal: MealWithItems) : MealDao {
        override suspend fun insertMeal(meal: MealEntity): Long = 1L
        override suspend fun insertItems(items: List<MealItemEntity>) {}
        override fun observeMealsBetween(startMillis: Long, endMillis: Long): Flow<List<MealWithItems>> = flowOf(emptyList())
        override fun observeMeal(mealId: Long): Flow<MealWithItems?> = flowOf(meal.takeIf { it.meal.id == mealId })
        override suspend fun deleteMeal(mealId: Long) {}
    }

    private val mealRepository = MealRepository(FakeMealDao(lunch))

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun 저장된_끼니를_조회하면_그_끼니와_음식을_보여준다() = runTest(dispatcher) {
        val viewModel = MealDetailViewModel(mealId = 1L, mealRepository = mealRepository)
        backgroundScope.launch { viewModel.mealState.collect {} }
        advanceUntilIdle()

        assertEquals(MealType.LUNCH, viewModel.mealState.value?.meal?.mealType)
        assertEquals("제육볶음", viewModel.mealState.value?.items?.single()?.food?.name)
    }

    @Test
    fun 없는_끼니를_조회하면_null이다() = runTest(dispatcher) {
        val viewModel = MealDetailViewModel(mealId = 99L, mealRepository = mealRepository)
        backgroundScope.launch { viewModel.mealState.collect {} }
        advanceUntilIdle()

        assertNull(viewModel.mealState.value)
    }
}
