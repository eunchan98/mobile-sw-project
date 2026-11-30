package com.mobilesw.diet.ui.screens.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import com.mobilesw.diet.R
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.domain.model.sum
import com.mobilesw.diet.ui.appContainer
import com.mobilesw.diet.ui.components.AppCard
import com.mobilesw.diet.ui.components.MealCard
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 식사 목록 화면 (담당: 팀원 2). Figma "02 식사 목록" 참고. */
@Composable
fun MealListScreen(
    onMealClick: (mealId: Long) -> Unit,
    viewModel: MealListViewModel = viewModel(
        factory = viewModelFactory {
            initializer { MealListViewModel(appContainer().mealRepository) }
        }
    ),
) {
    val currentMonth by viewModel.currentMonth.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val monthMeals by viewModel.monthMeals.collectAsState()
    val selectedDateMeals by viewModel.selectedDateMeals.collectAsState()

    val zone = ZoneId.systemDefault()
    val mealDates = monthMeals.map { meal ->
        Instant.ofEpochMilli(meal.meal.eatenAt)
            .atZone(zone)
            .toLocalDate()
    }.toSet()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 타이틀
        Text(
            text = "식사 목록",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        // 월간 달력 카드
        AppCard {
            // 월 이동 헤더
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = viewModel::onPreviousMonth) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = "이전 달")
                }
                Text(
                    text = currentMonth.format(DateTimeFormatter.ofPattern("yyyy년 M월", Locale.KOREAN)),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = viewModel::onNextMonth) {
                    Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = "다음 달")
                }
            }

            // 요일 헤더 (일 ~ 토)
            val weekDays = listOf("일", "월", "화", "수", "목", "금", "토")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                weekDays.forEachIndexed { index, day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // 날짜 그리드
            val firstDay = currentMonth.atDay(1)
            val daysInMonth = currentMonth.lengthOfMonth()
            val dayOfWeekValue = firstDay.dayOfWeek.value // 1(Mon)..7(Sun)
            val startOffset = if (dayOfWeekValue == 7) 0 else dayOfWeekValue
            val totalCells = startOffset + daysInMonth
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNumber = cellIndex - startOffset + 1
                            if (dayNumber in 1..daysInMonth) {
                                val date = currentMonth.atDay(dayNumber)
                                val isSelected = date == selectedDate
                                val hasMeal = mealDates.contains(date)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .wrapContentWidth(Alignment.CenterHorizontally)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                        .clickable { viewModel.onSelectDate(date) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            text = dayNumber.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (hasMeal && !isSelected) {
                                            Spacer(Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 선택된 날짜 요약 헤더 및 식사 카드 목록
        val dayNutrition = selectedDateMeals.map { meal ->
            meal.items.map { item ->
                val factor = item.item.grams / 100.0
                Nutrition(
                    item.food.kcalPer100g * factor,
                    item.food.carbsPer100g * factor,
                    item.food.proteinPer100g * factor,
                    item.food.fatPer100g * factor,
                )
            }.sum()
        }.sum()

        val totalKcal = dayNutrition.kcal.toInt()
        val mealCount = selectedDateMeals.size
        val dateHeaderStr = selectedDate.format(DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN))
        val summaryStr = "${NumberFormat.getNumberInstance().format(totalKcal)}kcal · ${mealCount}끼"

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dateHeaderStr,
                style = MaterialTheme.typography.titleMedium,
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = summaryStr,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (selectedDateMeals.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "기록된 식사가 없습니다",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(selectedDateMeals, key = { it.meal.id }) { mealWithItems ->
                    val meal = mealWithItems.meal
                    val items = mealWithItems.items
                    val nutrition = items.map { item ->
                        val factor = item.item.grams / 100.0
                        Nutrition(
                            item.food.kcalPer100g * factor,
                            item.food.carbsPer100g * factor,
                            item.food.proteinPer100g * factor,
                            item.food.fatPer100g * factor,
                        )
                    }.sum()

                    val foodNames = items.joinToString(", ") { it.food.name }
                    val macros = "탄 ${nutrition.carbs.toInt()}g · 단 ${nutrition.protein.toInt()}g · 지 ${nutrition.fat.toInt()}g"
                    val timeStr = Instant.ofEpochMilli(meal.eatenAt)
                        .atZone(zone)
                        .toLocalTime()
                        .format(DateTimeFormatter.ofPattern("HH:mm"))

                    MealCard(
                        mealTypeLabel = meal.mealType.label,
                        time = timeStr,
                        foods = foodNames.ifEmpty { "음식 없음" },
                        macros = macros,
                        kcal = nutrition.kcal.toInt().toString(),
                        photoUri = meal.photoUri,
                        onClick = { onMealClick(meal.id) },
                    )
                }
            }
        }
    }
}
