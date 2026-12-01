package com.mobilesw.diet.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.data.repository.MealRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** 식사 상세 화면 ViewModel (담당: 팀원 2). */
class MealDetailViewModel(
    mealId: Long,
    mealRepository: MealRepository,
) : ViewModel() {

    val mealState: StateFlow<MealWithItems?> = mealRepository.observeMeal(mealId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )
}
