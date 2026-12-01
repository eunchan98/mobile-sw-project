package com.mobilesw.diet.ui.screens.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import coil3.compose.AsyncImage
import com.mobilesw.diet.R
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.domain.model.sum
import com.mobilesw.diet.ui.appContainer
import com.mobilesw.diet.ui.components.AppCard
import com.mobilesw.diet.ui.components.LegendLabel
import com.mobilesw.diet.ui.theme.DietTheme
import com.mobilesw.diet.ui.theme.LimeGreen
import com.mobilesw.diet.ui.theme.MintGreen
import com.mobilesw.diet.ui.theme.WatermelonPink
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 식사 상세 화면 (담당: 팀원 2). Figma "03 식사 상세" 참고. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealDetailScreen(
    mealId: Long,
    onBack: () -> Unit,
    viewModel: MealDetailViewModel = viewModel(
        key = "meal_$mealId",
        factory = viewModelFactory {
            initializer { MealDetailViewModel(mealId, appContainer().mealRepository) }
        }
    ),
) {
    val mealWithItems by viewModel.mealState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("식사 상세", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = "뒤로 가기")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (mealWithItems == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("식사 정보를 찾을 수 없습니다.", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        val meal = mealWithItems!!.meal
        val items = mealWithItems!!.items
        val zone = ZoneId.systemDefault()
        val eatenAtDate = Instant.ofEpochMilli(meal.eatenAt)
            .atZone(zone)
            .format(DateTimeFormatter.ofPattern("M월 d일 (E) HH:mm", Locale.KOREAN))

        // 총 영양소 계산
        val totalNutrition = items.map { item ->
            val factor = item.item.grams / 100.0
            Nutrition(
                item.food.kcalPer100g * factor,
                item.food.carbsPer100g * factor,
                item.food.proteinPer100g * factor,
                item.food.fatPer100g * factor,
            )
        }.sum()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                // 식사 사진 영역 (Figma: 연한 민트 배경 #ADEBB3, 둥근 모서리 24.dp, 사진 없으면 그릇 아이콘 + "식사 사진" 텍스트)
                val photoShape = RoundedCornerShape(24.dp)
                if (meal.photoUri != null) {
                    AsyncImage(
                        model = meal.photoUri,
                        contentDescription = "식사 사진",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(photoShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(photoShape)
                            .background(MintGreen),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_bowl),
                                contentDescription = "사진 없음",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "식사 사진",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            item {
                // 끼니 유형 태그 (Figma 스타일: WatermelonPink 배경, 흰색 글자, 적절한 여백) 및 날짜/시간
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WatermelonPink,
                    ) {
                        Text(
                            text = meal.mealType.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                    Text(
                        text = eatenAtDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                // 총 열량 및 탄단지 요약 카드
                AppCard {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold)) {
                                append("${totalNutrition.kcal.toInt()} ")
                            }
                            withStyle(SpanStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                append("kcal 섭취")
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MacroSummaryBox(
                            label = "탄수화물",
                            value = "${totalNutrition.carbs.toInt()}g",
                            dotColor = LimeGreen,
                            modifier = Modifier.weight(1f),
                        )
                        MacroSummaryBox(
                            label = "단백질",
                            value = "${totalNutrition.protein.toInt()}g",
                            dotColor = WatermelonPink,
                            modifier = Modifier.weight(1f),
                        )
                        MacroSummaryBox(
                            label = "지방",
                            value = "${totalNutrition.fat.toInt()}g",
                            dotColor = MintGreen,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                // 음식 목록 헤더 ("음식 N개")
                Text(
                    text = "음식 ${items.size}개",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(items, key = { it.item.id }) { itemWithFood ->
                val food = itemWithFood.food
                val grams = itemWithFood.item.grams
                val factor = grams / 100.0
                val itemKcal = (food.kcalPer100g * factor).toInt()
                val itemCarbs = (food.carbsPer100g * factor).toInt()
                val itemProtein = (food.proteinPer100g * factor).toInt()
                val itemFat = (food.fatPer100g * factor).toInt()

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = food.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${grams.toInt()}g · 탄 ${itemCarbs}g 단 ${itemProtein}g 지 ${itemFat}g",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${itemKcal}kcal",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun MacroSummaryBox(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LegendLabel(color = dotColor, label = label)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MealDetailScreenPreview() {
    DietTheme {
        MealDetailScreen(mealId = 1L, onBack = {})
    }
}
