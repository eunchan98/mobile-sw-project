package com.mobilesw.diet.domain

import com.mobilesw.diet.domain.model.Nutrition
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyReferenceTest {

    @Test
    fun 하루_섭취량을_식약처_1일_기준치로_나눈_비율을_구한다() {
        val p = DailyReference.progress(Nutrition(kcal = 1140.0, carbs = 162.0, protein = 27.5, fat = 13.5))

        assertEquals(0.57, p.kcal, 1e-9)
        assertEquals(0.5, p.carbs, 1e-9)
        assertEquals(0.5, p.protein, 1e-9)
        assertEquals(0.25, p.fat, 1e-9)
    }

    @Test
    fun 기준치를_넘게_먹으면_비율이_1보다_커진다() {
        val p = DailyReference.progress(Nutrition(kcal = 3000.0, carbs = 0.0, protein = 110.0, fat = 54.0))

        assertEquals(1.5, p.kcal, 1e-9)
        assertEquals(0.0, p.carbs, 1e-9)
        assertEquals(2.0, p.protein, 1e-9)
        assertEquals(1.0, p.fat, 1e-9)
    }
}
