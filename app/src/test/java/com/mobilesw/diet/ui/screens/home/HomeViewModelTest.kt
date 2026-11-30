package com.mobilesw.diet.ui.screens.home

import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.data.local.entity.MealItemWithFood
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.domain.model.MealType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("Asia/Seoul")
    private val nov30 = LocalDate.of(2026, 11, 30)
    private val dec1 = LocalDate.of(2026, 12, 1)

    private val rice = FoodEntity(1, "쌀밥", "밥류", 166.0, 37.3, 3.4, 0.3)
    private val pork = FoodEntity(32, "제육볶음", "볶음류", 149.5, 9.7, 13.8, 6.0)
    private val toast = FoodEntity(89, "토스트", "빵·간식", 84.0, 15.6, 2.5, 1.3)

    private fun meal(id: Long, at: LocalDateTime, type: MealType, vararg items: Pair<FoodEntity, Double>) = MealWithItems(
        meal = MealEntity(id = id, eatenAt = at.atZone(zone).toInstant().toEpochMilli(), mealType = type),
        items = items.map { (food, grams) -> MealItemWithFood(MealItemEntity(mealId = id, foodId = food.id, grams = grams), food) },
    )

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(today: Flow<LocalDate>, meals: (LocalDate) -> Flow<List<MealWithItems>>) =
        HomeViewModel(observeMealsOn = meals, today = today, zone = zone, initialDate = nov30)

    @Test
    fun 오늘_끼니를_시간_순으로_보여주고_하루_합계를_구한다() = runTest(dispatcher) {
        val lunch = meal(2, nov30.atTime(12, 30), MealType.LUNCH, pork to 200.0, rice to 210.0)
        val breakfast = meal(1, nov30.atTime(8, 10), MealType.BREAKFAST, toast to 100.0)
        val vm = viewModel(flowOf(nov30)) { flowOf(listOf(lunch, breakfast)) }
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(listOf("08:10", "12:30"), state.meals.map { it.time })
        assertEquals("제육볶음, 쌀밥", state.meals[1].foods)
        assertEquals("648", state.meals[1].kcal) // 299 + 348.6
        assertEquals(84.0 + 299.0 + 348.6, state.total.kcal, 1e-9)
        assertEquals(state.total.kcal / 2000.0, state.progress.kcal, 1e-9)
    }

    @Test
    fun 기록이_없으면_빈_상태이고_합계는_0이다() = runTest(dispatcher) {
        val vm = viewModel(flowOf(nov30)) { flowOf(emptyList()) }
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()

        assertTrue(vm.state.value.isEmpty)
        assertEquals(0.0, vm.state.value.total.kcal, 0.0)
    }

    @Test
    fun 자정이_지나_날짜가_바뀌면_새_날짜의_끼니로_바뀐다() = runTest(dispatcher) {
        val today = MutableStateFlow(nov30)
        val byDate = mapOf(
            nov30 to listOf(meal(1, nov30.atTime(8, 10), MealType.BREAKFAST, toast to 100.0)),
            dec1 to emptyList(),
        )
        val vm = viewModel(today) { date -> flowOf(byDate.getValue(date)) }
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()
        assertEquals(1, vm.state.value.meals.size)

        today.value = dec1
        advanceUntilIdle()

        assertEquals(dec1, vm.state.value.date)
        assertTrue(vm.state.value.isEmpty)
    }
}
