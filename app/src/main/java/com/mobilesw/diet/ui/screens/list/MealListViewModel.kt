package com.mobilesw.diet.ui.screens.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobilesw.diet.data.local.entity.MealWithItems
import com.mobilesw.diet.data.repository.MealRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

/** 식사 목록 화면 ViewModel (담당: 팀원 2). */
class MealListViewModel(
    private val mealRepository: MealRepository,
    initialDate: LocalDate = LocalDate.now(),
) : ViewModel() {

    private val _currentMonth = MutableStateFlow(YearMonth.from(initialDate))
    val currentMonth: StateFlow<YearMonth> = _currentMonth.asStateFlow()

    private val _selectedDate = MutableStateFlow(initialDate)
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    /** 현재 조회 중인 월의 모든 식사 목록 (달력에 점 표시용). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val monthMeals: StateFlow<List<MealWithItems>> = _currentMonth
        .flatMapLatest { yearMonth ->
            val start = yearMonth.atDay(1)
            val end = yearMonth.atEndOfMonth()
            mealRepository.observeMealsBetween(start, end)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    /** 선택한 날짜의 끼니 목록. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedDateMeals: StateFlow<List<MealWithItems>> = _selectedDate
        .flatMapLatest { date ->
            mealRepository.observeMealsOn(date)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    fun onPreviousMonth() {
        _currentMonth.value = _currentMonth.value.minusMonths(1)
    }

    fun onNextMonth() {
        _currentMonth.value = _currentMonth.value.plusMonths(1)
    }

    fun onSelectDate(date: LocalDate) {
        _selectedDate.value = date
        val ym = YearMonth.from(date)
        if (ym != _currentMonth.value) {
            _currentMonth.value = ym
        }
    }
}
