package com.mobilesw.diet.ui.screens.record

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.data.local.entity.MealEntity
import com.mobilesw.diet.data.local.entity.MealItemEntity
import com.mobilesw.diet.domain.model.MealType
import com.mobilesw.diet.ui.theme.DietTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecordScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val foods = listOf(
        FoodEntity(1, "쌀밥", "밥류", 166.0, 37.3, 3.4, 0.3),
        FoodEntity(32, "제육볶음", "볶음류", 149.5, 9.7, 13.8, 6.0),
    )

    @Test
    fun 음식을_검색해_추가하고_끼니를_고르면_저장되어_상세로_이동한다() {
        val saved = mutableListOf<Pair<MealEntity, List<MealItemEntity>>>()
        var savedId: Long? = null
        val viewModel = RecordViewModel(
            searchFoods = { q -> foods.filter { q in it.name } },
            saveMeal = { meal, items -> saved += meal to items; 42L },
        )
        compose.setContent {
            DietTheme { RecordScreen(onBack = {}, onSaved = { savedId = it }, viewModel = viewModel) }
        }

        // 처음에는 끼니·음식이 없어 저장할 수 없다
        compose.onNodeWithText("저장하기").performScrollTo().assertIsNotEnabled()

        // 음식 검색 → 결과 선택 → 섭취량 입력 → 추가
        compose.onNodeWithTag(TAG_SEARCH).performTextInput("제육")
        compose.waitUntil(3_000) { compose.onAllNodesWithText("100g당 150kcal").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("100g당 150kcal").performClick()
        compose.onNodeWithTag(TAG_GRAMS).performTextInput("200")
        compose.onNodeWithText("추가").performClick()

        // 추가한 음식과 영양소 미리보기 (149.5kcal × 2 = 299kcal)
        compose.onNodeWithText("추가한 음식 1개").assertExists()
        compose.onNodeWithText("299kcal").assertExists()

        // 끼니를 고르면 저장 가능
        compose.onNodeWithText(MealType.DINNER.label).performClick()
        compose.onNodeWithText("저장하기").performScrollTo().assertIsEnabled().performClick()

        compose.waitUntil(3_000) { savedId != null }
        assertEquals(42L, savedId)
        val (meal, items) = saved.single()
        assertEquals(MealType.DINNER, meal.mealType)
        assertEquals(listOf(MealItemEntity(foodId = 32, grams = 200.0)), items)
    }
}
