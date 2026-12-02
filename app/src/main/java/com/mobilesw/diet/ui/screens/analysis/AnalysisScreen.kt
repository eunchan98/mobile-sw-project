package com.mobilesw.diet.ui.screens.analysis

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mobilesw.diet.domain.NutritionFormatter
import com.mobilesw.diet.domain.model.MealType
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.ui.components.AppCard
import com.mobilesw.diet.ui.components.LegendLabel
import com.mobilesw.diet.ui.theme.DietTheme
import com.mobilesw.diet.ui.theme.LimeGreen
import com.mobilesw.diet.ui.theme.MintGreen
import com.mobilesw.diet.ui.theme.WatermelonPink
import com.mobilesw.diet.ui.theme.WatermelonPinkSoft
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 분석 화면 (담당: 팀원 2). Figma "05 분석" 참고. */
@Composable
fun AnalysisScreen(
    viewModel: AnalysisViewModel = viewModel(factory = AnalysisViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    AnalysisContent(state = state)
}

@Composable
internal fun AnalysisContent(
    state: AnalysisUiState,
    modifier: Modifier = Modifier,
) {
    val dateFormatter = DateTimeFormatter.ofPattern("M.d", Locale.KOREAN)
    val dateRangeStr = "최근 30일 · ${state.startDate.format(dateFormatter)} ~ ${state.endDate.format(dateFormatter)}"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 타이틀 및 기간 (분석이 가장 위)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "분석",
                style = MaterialTheme.typography.headlineLarge,
            )
            Text(
                text = dateRangeStr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // 요약 카드 (총 섭취 열량, 하루 평균, 기록 끼니 수)
        AppCard(containerColor = WatermelonPinkSoft) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "총 섭취 열량",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WatermelonPink,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = NutritionFormatter.kcal(state.totalKcal),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "kcal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Text(
                    text = "하루 평균 ${NutritionFormatter.kcal(state.dailyAverageKcal)}kcal · 기록 ${state.totalMealCount}끼",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // 일별 칼로리 막대 그래프
        AppCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("일별 칼로리", style = MaterialTheme.typography.titleMedium)
                LegendLabel(color = WatermelonPink, label = "오늘")
            }

            Spacer(Modifier.height(8.dp))

            // 바 차트 Canvas
            DailyBarChart(dailyCalories = state.dailyCalories)

            // X축 날짜 레이블 (시작, 중간, 끝)
            if (state.dailyCalories.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = state.startDate.format(dateFormatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val midIndex = state.dailyCalories.size / 2
                    Text(
                        text = state.dailyCalories.getOrNull(midIndex)?.date?.format(dateFormatter) ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = state.endDate.format(dateFormatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 끼니별 영양 분석 (도넛 차트 + 요약 표)
        AppCard {
            Text("끼니별 영양 분석", style = MaterialTheme.typography.titleMedium)

            Spacer(Modifier.height(8.dp))

            // 도넛 차트 및 범례 Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // 도넛 차트
                Box(
                    modifier = Modifier.size(150.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DonutChart(stats = state.mealTypeStats)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${state.totalMealCount}끼",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "열량 비율",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // 범례
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.mealTypeStats.forEach { stat ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LegendLabel(color = colorForMealType(stat.mealType), label = stat.mealType.label)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${stat.percentage.toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            // 끼니별 영양 분석 표
            NutrientTable(stats = state.mealTypeStats)
        }
    }
}

@Composable
private fun DailyBarChart(dailyCalories: List<DailyCalorie>) {
    val maxKcal = dailyCalories.maxOfOrNull { it.kcal }?.coerceAtLeast(100.0) ?: 100.0

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val count = dailyCalories.size.coerceAtLeast(1)
        val totalWidth = size.width
        val barWidth = (totalWidth / count) * 0.65f
        val spacing = (totalWidth / count) * 0.35f

        dailyCalories.forEachIndexed { index, day ->
            val ratio = (day.kcal / maxKcal).toFloat()
            val barHeight = (ratio * (size.height - 12.dp.toPx())).coerceAtLeast(4.dp.toPx())
            val x = index * (barWidth + spacing) + spacing / 2
            val y = size.height - barHeight

            drawRoundRect(
                color = if (day.isToday) WatermelonPink else LimeGreen,
                topLeft = Offset(x, y),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2),
            )
        }
    }
}

@Composable
private fun DonutChart(stats: List<MealTypeStat>) {
    val totalKcal = stats.sumOf { it.nutrition.kcal }.toFloat()
    val nonZeroStats = stats.filter { it.nutrition.kcal > 0.0 }

    Canvas(modifier = Modifier.size(150.dp)) {
        val strokeWidth = 20.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2
        val center = Offset(size.width / 2, size.height / 2)
        var startAngle = -90f

        if (totalKcal <= 0f) {
            drawCircle(
                color = Color.LightGray.copy(alpha = 0.3f),
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidth),
            )
        } else {
            val gapAngle = if (nonZeroStats.size > 1) 3f else 0f
            nonZeroStats.forEach { stat ->
                val rawSweepAngle = (stat.nutrition.kcal.toFloat() / totalKcal) * 360f
                val sweepAngle = (rawSweepAngle - gapAngle).coerceAtLeast(1f)
                if (sweepAngle > 0f) {
                    drawArc(
                        color = colorForMealType(stat.mealType),
                        startAngle = startAngle + (gapAngle / 2f),
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                    startAngle += rawSweepAngle
                }
            }
        }
    }
}

@Composable
private fun NutrientTable(stats: List<MealTypeStat>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Table Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("끼니", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.2f))
            Text("탄수화물", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
            Text("단백질", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
            Text("지방", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
            Text("열량", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Table Rows
        stats.forEach { stat ->
            val n = stat.nutrition
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stat.mealType.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f))
                Text(NutritionFormatter.grams(n.carbs), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
                Text(NutritionFormatter.grams(n.protein), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
                Text(NutritionFormatter.grams(n.fat), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
                Text(NutritionFormatter.kcal(n.kcal), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "열량 단위: kcal · 최근 30일 합계",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun colorForMealType(mealType: MealType): Color = when (mealType) {
    MealType.BREAKFAST -> MintGreen
    MealType.LUNCH -> WatermelonPink
    MealType.DINNER -> LimeGreen
    MealType.SNACK -> Color(0xFF555555)
}

@Preview(showBackground = true)
@Composable
private fun AnalysisScreenPreview() {
    DietTheme {
        AnalysisContent(
            state = AnalysisUiState(
                startDate = LocalDate.of(2026, 10, 28),
                endDate = LocalDate.of(2026, 11, 26),
                totalKcal = 48410.0,
                dailyAverageKcal = 1614.0,
                totalMealCount = 84,
                dailyCalories = (1..30).map { i ->
                    DailyCalorie(
                        date = LocalDate.of(2026, 10, 28).plusDays((i - 1).toLong()),
                        kcal = 1500.0 + (i * 30),
                        isToday = i == 30,
                    )
                },
                mealTypeStats = listOf(
                    MealTypeStat(MealType.BREAKFAST, Nutrition(10540.0, 1320.0, 460.0, 380.0), 22f),
                    MealTypeStat(MealType.LUNCH, Nutrition(18280.0, 2310.0, 820.0, 640.0), 38f),
                    MealTypeStat(MealType.DINNER, Nutrition(15640.0, 1890.0, 760.0, 560.0), 32f),
                    MealTypeStat(MealType.SNACK, Nutrition(3950.0, 560.0, 90.0, 150.0), 8f),
                ),
            )
        )
    }
}
