package com.mobilesw.diet.ui.screens.detail

import com.mobilesw.diet.data.local.dao.MealDao
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.data.repository.MealRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertNull
import org.junit.Test

class MealDetailViewModelTest {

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
    fun 뷰모델_상세데이터가_없으면_null을_반환한다() {
        val viewModel = MealDetailViewModel(mealId = 1L, mealRepository = mealRepository)
        val mealData = viewModel.mealState.value
        assertNull(mealData)
    }
}
