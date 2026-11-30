package com.mobilesw.diet.ui.screens.list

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
import java.time.YearMonth

class MealListViewModelTest {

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
    fun 뷰모델_초기화시_오늘날짜와_해당월이_설정된다() {
        val today = LocalDate.of(2026, 11, 26)
        val viewModel = MealListViewModel(mealRepository, initialDate = today)

        assertEquals(today, viewModel.selectedDate.value)
        assertEquals(YearMonth.from(today), viewModel.currentMonth.value)
    }

    @Test
    fun 이전달_다음달_이동이_정상적으로_동작한다() {
        val today = LocalDate.of(2026, 11, 26)
        val viewModel = MealListViewModel(mealRepository, initialDate = today)

        viewModel.onPreviousMonth()
        assertEquals(YearMonth.of(2026, 10), viewModel.currentMonth.value)

        viewModel.onNextMonth()
        assertEquals(YearMonth.of(2026, 11), viewModel.currentMonth.value)

        viewModel.onNextMonth()
        assertEquals(YearMonth.of(2026, 12), viewModel.currentMonth.value)
    }

    @Test
    fun 날짜선택시_선택된날짜와_월이_갱신된다() {
        val today = LocalDate.of(2026, 11, 26)
        val viewModel = MealListViewModel(mealRepository, initialDate = today)

        val newDate = LocalDate.of(2026, 12, 5)
        viewModel.onSelectDate(newDate)

        assertEquals(newDate, viewModel.selectedDate.value)
        assertEquals(YearMonth.of(2026, 12), viewModel.currentMonth.value)
    }
}
