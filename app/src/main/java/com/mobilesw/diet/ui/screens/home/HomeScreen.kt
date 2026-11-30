package com.mobilesw.diet.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mobilesw.diet.domain.DailyReference
import com.mobilesw.diet.domain.NutritionFormatter
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.ui.components.AppCard
import com.mobilesw.diet.ui.components.LegendLabel
import com.mobilesw.diet.ui.components.MealCard
import com.mobilesw.diet.ui.components.PrimaryButton
import com.mobilesw.diet.ui.theme.CarbColor
import com.mobilesw.diet.ui.theme.DietTheme
import com.mobilesw.diet.ui.theme.FatColor
import com.mobilesw.diet.ui.theme.ProteinColor
import androidx.compose.ui.text.font.FontWeight
import java.time.LocalDate
import kotlin.math.roundToInt

/** 홈 화면 (담당: 팀원 1). Figma "01 홈". */
@Composable
fun HomeScreen(
    onAddMeal: () -> Unit,
    onMealClick: (mealId: Long) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(state = state, onAddMeal = onAddMeal, onMealClick = onMealClick)
}

@Composable
internal fun HomeContent(
    state: HomeUiState,
    onAddMeal: () -> Unit,
    onMealClick: (mealId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                state.date.format(HomeViewModel.headerDateFormat),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("오늘의 식단", style = MaterialTheme.typography.headlineLarge)
        }

        TodayIntakeCard(total = state.total)

        PrimaryButton(text = "+  식사 기록하기", onClick = onAddMeal)

        Row(verticalAlignment = Alignment.Bottom) {
            Text("오늘 먹은 끼니", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                "${state.meals.size}끼",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.isEmpty) {
            Text(
                "아직 오늘 기록한 끼니가 없어요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.meals.forEach { meal ->
                    MealCard(
                        mealTypeLabel = meal.mealTypeLabel,
                        time = meal.time,
                        foods = meal.foods,
                        macros = meal.macros,
                        kcal = meal.kcal,
                        photoUri = meal.photoUri,
                        onClick = { onMealClick(meal.mealId) },
                    )
                }
            }
        }
    }
}

/** 오늘 섭취 열량 카드: 진행률 링 + 탄·단·지 (오늘 먹은 양 / 1일 기준치). */
@Composable
private fun TodayIntakeCard(total: Nutrition) {
    val reference = DailyReference.VALUES
    AppCard {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("오늘 섭취 열량", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                "식약처 1일 기준치 대비",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IntakeRings(total = total)
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MacroLegendRow("탄수화물", CarbColor, total.carbs, reference.carbs)
                MacroLegendRow("단백질", ProteinColor, total.protein, reference.protein)
                MacroLegendRow("지방", FatColor, total.fat, reference.fat)
            }
        }
    }
}

@Composable
private fun MacroLegendRow(label: String, color: Color, eaten: Double, reference: Double) {
    Column {
        LegendLabel(color = color, label = label)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(NutritionFormatter.grams(eaten).removeSuffix("g"), style = MaterialTheme.typography.titleMedium)
            Text(
                " / ${NutritionFormatter.grams(reference)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // 기준치를 넘으면 링의 두 바퀴째와 같은 진한 색으로 비율을 강조
            if (eaten > reference) {
                Text(
                    " · ${(eaten / reference * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = overflowColor(color),
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun HomePreview() {
    DietTheme {
        HomeContent(
            state = HomeUiState(
                date = LocalDate.of(2026, 11, 26),
                meals = listOf(
                    HomeMealCard(1, "조식", "08:10", "토스트, 우유", "탄 52g · 단 18g · 지 15g", "420", null),
                    HomeMealCard(2, "중식", "12:30", "제육볶음, 쌀밥, 미역국", "탄 98g · 단 34g · 지 21g", "720", null),
                ),
                total = Nutrition(1140.0, 150.0, 52.0, 36.0),
            ),
            onAddMeal = {},
            onMealClick = {},
        )
    }
}
