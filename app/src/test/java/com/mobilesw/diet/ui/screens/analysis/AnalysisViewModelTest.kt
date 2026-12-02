package com.mobilesw.diet.ui.screens.analysis

import com.mobilesw.diet.data.local.dao.MealDao
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.data.repository.MealRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AnalysisViewModelTest {

    private class FakeMealDao : MealDao {
        override suspend fun insertMeal(meal: MealEntity): Long = 1L
        override suspend fun insertItems(items: List<MealItemEntity>) {}
        override fun observeMealsBetween(startMillis: Long, endMillis: Long): Flow<List<MealWithItems>> = flowOf(emptyList())
        override fun observeMeal(mealId: Long): Flow<MealWithItems?> = flowOf(null)
        override suspend fun deleteMeal(mealId: Long) {}
    }

    private val fakeDao = FakeMealDao()
    private val mealRepository = MealRepository(fakeDao)

    @Test
    fun 분석_뷰모델_데이터가없으면_기본값0을_반환한다() {
        val clockDate = LocalDate.of(2026, 11, 26)
        val viewModel = AnalysisViewModel(mealRepository, clockDate = clockDate)
        val state = viewModel.uiState.value

        assertEquals(0.0, state.totalKcal, 0.01)
        assertEquals(0.0, state.dailyAverageKcal, 0.01)
        assertEquals(0, state.totalMealCount)
        assertEquals(30, state.dailyCalories.size)
    }
}
