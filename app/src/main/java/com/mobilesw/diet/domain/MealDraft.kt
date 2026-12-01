package com.mobilesw.diet.domain

import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.domain.model.sum

/** 기록 화면에서 한 끼에 담은 음식 하나 (아직 저장 전). */
data class DraftItem(val food: FoodEntity, val grams: Double) {
    val nutrition: Nutrition get() = NutritionCalculator.forFood(food, grams)
}

/**
 * 기록 중인 한 끼의 음식 목록 규칙.
 * - 같은 음식을 다시 추가하면 섭취량을 합친다 (한 줄 유지, 처음 추가한 위치 유지).
 * - 한 음식의 합계는 [IntakeAmount.MAX_GRAMS]를 넘을 수 없다.
 */
object MealDraft {

    /** [food]를 [grams]만큼 추가한 새 목록. 합계가 최대량을 넘으면 null. */
    fun add(items: List<DraftItem>, food: FoodEntity, grams: Double): List<DraftItem>? {
        val index = items.indexOfFirst { it.food.id == food.id }
        if (index < 0) return items + DraftItem(food, grams)
        val merged = items[index].grams + grams
        if (merged > IntakeAmount.MAX_GRAMS + 1e-9) return null
        return items.toMutableList().apply { this[index] = items[index].copy(grams = merged) }
    }

    fun remove(items: List<DraftItem>, foodId: Long): List<DraftItem> = items.filterNot { it.food.id == foodId }

    fun total(items: List<DraftItem>): Nutrition = items.map { it.nutrition }.sum()
}
