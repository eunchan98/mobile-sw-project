package com.mobilesw.diet.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mobilesw.diet.domain.DailyReference
import com.mobilesw.diet.domain.NutritionFormatter
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.ui.theme.Border
import com.mobilesw.diet.ui.theme.CarbColor
import com.mobilesw.diet.ui.theme.DarkGray
import com.mobilesw.diet.ui.theme.DietTheme
import com.mobilesw.diet.ui.theme.FatColor
import com.mobilesw.diet.ui.theme.ProteinColor
import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 탄·단·지 진행률 동심원 링 (바깥부터 탄수화물, 단백질, 지방).
 * 링 한 바퀴 = 1일 기준치. 넘으면 진한 색으로 한 바퀴 더 감긴다.
 * 가운데에는 오늘 열량과 기준 열량을 보여준다.
 */
@Composable
fun IntakeRings(
    total: Nutrition,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    strokeWidth: Dp = 10.dp,
    gap: Dp = 3.dp,
) {
    val progress = DailyReference.progress(total)
    val percent = (progress.kcal * 100).roundToInt()
    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "오늘 ${NutritionFormatter.kcal(total.kcal)}kcal, 1일 기준치의 $percent%"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val step = stroke + gap.toPx()
            listOf(
                CarbColor to progress.carbs,
                ProteinColor to progress.protein,
                FatColor to progress.fat,
            ).forEachIndexed { index, (color, value) ->
                drawProgressRing(inset = stroke / 2 + step * index, stroke = stroke, color = color, progress = value)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(NutritionFormatter.kcal(total.kcal), style = MaterialTheme.typography.titleLarge)
            Text(
                "/ ${NutritionFormatter.kcal(DailyReference.VALUES.kcal)}kcal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 기준치를 넘어 두 바퀴째 감기는 부분의 색: 같은 계열의 훨씬 진한 색. */
internal fun overflowColor(color: Color): Color = when (color) {
    CarbColor -> Color(0xFF3F8F0A)
    ProteinColor -> Color(0xFFB0244A)
    FatColor -> Color(0xFF2E9B48)
    else -> lerp(color, DarkGray, 0.6f)
}

/**
 * 링 하나: 회색 바탕 + 진행 호.
 * 1을 넘으면 진한 색으로 한 바퀴 더 그리고, 그 끝에 그림자를 깔아 링이 겹쳐 감긴 것처럼 보이게 한다.
 * 두 바퀴(200%)를 넘으면 두 바퀴째를 꽉 채운 것으로 표시한다.
 */
private fun DrawScope.drawProgressRing(inset: Float, stroke: Float, color: Color, progress: Double) {
    val topLeft = Offset(inset, inset)
    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    drawArc(Border, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
    if (progress <= 0.0) return

    val firstLap = progress.coerceAtMost(1.0).toFloat()
    drawArc(color, -90f, 360f * firstLap, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
    if (progress <= 1.0) return

    val secondLap = (progress - 1.0).coerceAtMost(1.0).toFloat()
    val endAngle = Math.toRadians(-90.0 + 360.0 * secondLap)
    val radius = arcSize.width / 2
    val center = Offset(size.width / 2, size.height / 2)
    // 끝부분 살짝 앞(시계 방향)에 흐린 그림자 → 진한 호가 그 위를 덮어 끝만 그림자가 보인다
    val ahead = stroke * 0.3f
    val tip = Offset(
        x = center.x + radius * cos(endAngle).toFloat() - ahead * sin(endAngle).toFloat(),
        y = center.y + radius * sin(endAngle).toFloat() + ahead * cos(endAngle).toFloat(),
    )
    drawIntoCanvas { canvas ->
        val paint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            this.color = android.graphics.Color.argb(110, 0, 0, 0)
            maskFilter = BlurMaskFilter(stroke * 0.35f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.nativeCanvas.drawCircle(tip.x, tip.y, stroke / 2, paint)
    }
    drawArc(overflowColor(color), -90f, 360f * secondLap, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
}

@Preview(showBackground = true)
@Composable
private fun IntakeRingsPreview() {
    DietTheme { IntakeRings(Nutrition(2400.0, 150.0, 70.0, 81.0)) }
}
