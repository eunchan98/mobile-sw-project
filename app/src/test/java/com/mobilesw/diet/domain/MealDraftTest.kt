package com.mobilesw.diet.domain

import com.mobilesw.diet.data.local.entity.FoodEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MealDraftTest {

    private val rice = FoodEntity(1, "쌀밥", "밥류", 166.0, 37.3, 3.4, 0.3)
    private val pork = FoodEntity(32, "제육볶음", "볶음류", 149.5, 9.7, 13.8, 6.0)

    @Test
    fun 같은_음식을_다시_추가하면_섭취량을_합쳐_한_줄로_유지한다() {
        val items = MealDraft.add(emptyList(), rice, 150.0)!!
            .let { MealDraft.add(it, pork, 100.0)!! }
            .let { MealDraft.add(it, rice, 60.5)!! }

        assertEquals(listOf("쌀밥", "제육볶음"), items.map { it.food.name })
        assertEquals(210.5, items[0].grams, 1e-9)
    }

    @Test
    fun 합친_섭취량이_2000g을_넘으면_추가하지_않는다() {
        val items = MealDraft.add(emptyList(), rice, 1500.0)!!

        assertNull(MealDraft.add(items, rice, 500.1))
        assertEquals(2000.0, MealDraft.add(items, rice, 500.0)!![0].grams, 1e-9)
    }

    @Test
    fun 음식을_빼면_합계에서도_빠진다() {
        val items = MealDraft.add(MealDraft.add(emptyList(), rice, 200.0)!!, pork, 100.0)!!

        assertEquals(332.0 + 149.5, MealDraft.total(items).kcal, 1e-9)
        val removed = MealDraft.remove(items, rice.id)
        assertEquals(149.5, MealDraft.total(removed).kcal, 1e-9)
    }
}
