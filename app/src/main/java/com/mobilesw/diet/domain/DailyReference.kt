package com.mobilesw.diet.domain

import com.mobilesw.diet.domain.model.Nutrition

/**
 * 하루 섭취 기준량: 식품의약품안전처 「1일 영양성분 기준치」
 * (식품등의 표시기준, 2,000kcal 기준: 탄수화물 324g, 단백질 55g, 지방 54g).
 * 홈 화면의 진행률 링에서 100%에 해당하는 값이다.
 */
object DailyReference {
    val VALUES = Nutrition(kcal = 2000.0, carbs = 324.0, protein = 55.0, fat = 54.0)

    /** 기준량 대비 비율 (1.0 = 100%). 기준량을 넘으면 1보다 커진다. */
    fun progress(intake: Nutrition): Nutrition = Nutrition(
        kcal = intake.kcal / VALUES.kcal,
        carbs = intake.carbs / VALUES.carbs,
        protein = intake.protein / VALUES.protein,
        fat = intake.fat / VALUES.fat,
    )
}
