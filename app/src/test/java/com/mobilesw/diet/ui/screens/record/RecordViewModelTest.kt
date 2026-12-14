package com.mobilesw.diet.ui.screens.record

import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.domain.model.MealType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class RecordViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("Asia/Seoul")
    /** 지금: 2026-11-30 13:05:42 */
    private val now = LocalDateTime.of(2026, 11, 30, 13, 5, 42)
    private val clock = Clock.fixed(now.atZone(zone).toInstant(), zone)

    private val foods = listOf(
        FoodEntity(1, "쌀밥", "밥류", 166.0, 37.3, 3.4, 0.3),
        FoodEntity(32, "제육볶음", "볶음류", 149.5, 9.7, 13.8, 6.0),
    )
    private val saved = mutableListOf<Pair<MealEntity, List<MealItemEntity>>>()

    private fun viewModel() = RecordViewModel(
        searchFoods = { q -> foods.filter { q in it.name } },
        saveMeal = { meal, items -> saved += meal to items; 7L },
        clock = clock,
    )

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit) = runTest(dispatcher) { block() }

    @Test
    fun 처음에는_오늘_지금_시각이고_끼니가_선택되지_않아_저장할_수_없다() {
        val state = viewModel().state.value

        assertEquals(LocalDate.of(2026, 11, 30), state.date)
        assertEquals(LocalTime.of(13, 5), state.time)
        assertNull(state.mealType)
        assertFalse(state.canSave)
        assertFalse(state.hasInput)
    }

    @Test
    fun 지금보다_이른_시각은_고를_수_있고_늦은_시각은_거부한다() {
        val vm = viewModel()

        // 시간 선택 창의 확인 버튼: 지금(13:05)까지는 켜지고, 그 뒤로는 꺼진다
        assertTrue(vm.isTimeAllowed(LocalTime.of(0, 0)))
        assertTrue(vm.isTimeAllowed(LocalTime.of(13, 5)))
        assertFalse(vm.isTimeAllowed(LocalTime.of(13, 6)))

        assertTrue(vm.onTimeChange(LocalTime.of(12, 0)))
        assertEquals(LocalTime.of(12, 0), vm.state.value.time)

        assertFalse(vm.onTimeChange(LocalTime.of(13, 6)))
        assertEquals(LocalTime.of(12, 0), vm.state.value.time)
        assertEquals(RecordViewModel.FUTURE_TIME_MESSAGE, vm.state.value.message)
    }

    @Test
    fun 날짜는_오늘을_포함한_최근_7일_안에서만_고를_수_있다() {
        val vm = viewModel()

        // 지금 2026-11-30 → 11/24 ~ 11/30
        assertEquals(LocalDate.of(2026, 11, 24), vm.minDate())
        assertTrue(vm.isDateAllowed(LocalDate.of(2026, 11, 24)))
        assertTrue(vm.isDateAllowed(LocalDate.of(2026, 11, 30)))
        assertFalse(vm.isDateAllowed(LocalDate.of(2026, 11, 23)))
        assertFalse(vm.isDateAllowed(LocalDate.of(2026, 12, 1)))

        assertTrue(vm.onDateChange(LocalDate.of(2026, 11, 27)))
        assertEquals(LocalDate.of(2026, 11, 27), vm.state.value.date)

        assertFalse(vm.onDateChange(LocalDate.of(2026, 11, 23)))
        assertEquals(LocalDate.of(2026, 11, 27), vm.state.value.date)
        assertEquals(RecordViewModel.DATE_RANGE_MESSAGE, vm.state.value.message)
    }

    @Test
    fun 지난_날짜는_지금보다_늦은_시각도_고를_수_있고_오늘로_돌아오면_시각을_지금으로_맞춘다() {
        val vm = viewModel()

        vm.onDateChange(LocalDate.of(2026, 11, 29))
        assertTrue(vm.isTimeAllowed(LocalTime.of(23, 59)))
        assertTrue(vm.onTimeChange(LocalTime.of(19, 30)))

        // 어제 19:30 → 오늘로 바꾸면 아직 오지 않은 시각이라 지금(13:05)으로 맞춘다
        vm.onDateChange(LocalDate.of(2026, 11, 30))
        assertEquals(LocalTime.of(13, 5), vm.state.value.time)

        // 오늘 이전 시각은 날짜를 바꿔도 그대로 유지
        vm.onTimeChange(LocalTime.of(8, 0))
        vm.onDateChange(LocalDate.of(2026, 11, 28))
        assertEquals(LocalTime.of(8, 0), vm.state.value.time)
    }

    @Test
    fun 지난_날짜로_저장하면_그_날짜와_시각으로_저장된다() = test {
        val vm = viewModel()
        vm.onDateChange(LocalDate.of(2026, 11, 28))
        vm.onTimeChange(LocalTime.of(19, 30))
        vm.onMealTypeSelect(MealType.DINNER)
        vm.onFoodSelect(foods[0])
        vm.onGramsChange("200")
        vm.onAddFood()

        vm.onSave()
        advanceUntilIdle()

        val meal = saved.single().first
        assertEquals(LocalDateTime.of(2026, 11, 28, 19, 30).atZone(zone).toInstant().toEpochMilli(), meal.eatenAt)
    }

    @Test
    fun 검색해서_고른_음식과_섭취량을_추가하면_목록과_합계에_반영된다() = test {
        val vm = viewModel()

        vm.onQueryChange("제육")
        advanceUntilIdle()
        assertEquals(listOf("제육볶음"), vm.state.value.searchResults.map { it.name })

        vm.onFoodSelect(vm.state.value.searchResults.first())
        vm.onGramsChange("200")
        assertTrue(vm.state.value.canAdd)
        vm.onAddFood()

        val state = vm.state.value
        assertEquals(listOf(200.0), state.items.map { it.grams })
        assertEquals(299.0, state.total.kcal, 1e-9)
        assertEquals("", state.query)
        assertNull(state.selectedFood)
    }

    @Test
    fun 섭취량이_규칙에_맞지_않으면_추가할_수_없다() {
        val vm = viewModel()
        vm.onFoodSelect(foods[0])

        vm.onGramsChange("0")
        assertTrue(vm.state.value.gramsError)
        assertFalse(vm.state.value.canAdd)

        vm.onGramsChange("12.34")
        assertFalse(vm.state.value.canAdd)

        vm.onGramsChange("abc")
        assertEquals("12.34", vm.state.value.gramsText)
    }

    @Test
    fun 끼니와_음식을_넣고_저장하면_고른_시각과_항목이_저장된다() = test {
        val vm = viewModel()
        vm.onTimeChange(LocalTime.of(12, 0))
        vm.onMealTypeSelect(MealType.LUNCH)
        vm.onFoodSelect(foods[0])
        vm.onGramsChange("210")
        vm.onAddFood()
        assertTrue(vm.state.value.canSave)

        vm.onSave()
        advanceUntilIdle()

        val (meal, items) = saved.single()
        assertEquals(LocalDateTime.of(2026, 11, 30, 12, 0).atZone(zone).toInstant().toEpochMilli(), meal.eatenAt)
        assertEquals(MealType.LUNCH, meal.mealType)
        assertEquals(listOf(MealItemEntity(foodId = 1, grams = 210.0)), items)
        assertEquals(7L, vm.state.value.savedMealId)
    }
}
