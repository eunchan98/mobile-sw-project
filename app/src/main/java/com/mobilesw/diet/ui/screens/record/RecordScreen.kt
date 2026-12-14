package com.mobilesw.diet.ui.screens.record

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.mobilesw.diet.R
import com.mobilesw.diet.data.local.entity.FoodEntity
import com.mobilesw.diet.domain.DraftItem
import com.mobilesw.diet.domain.NutritionFormatter
import com.mobilesw.diet.domain.model.MealType
import com.mobilesw.diet.domain.model.Nutrition
import com.mobilesw.diet.ui.components.AppTopBar
import com.mobilesw.diet.ui.components.LegendLabel
import com.mobilesw.diet.ui.components.MealTypeSelector
import com.mobilesw.diet.ui.components.PrimaryButton
import com.mobilesw.diet.ui.theme.CarbColor
import com.mobilesw.diet.ui.theme.DarkGray
import com.mobilesw.diet.ui.theme.FatColor
import com.mobilesw.diet.ui.theme.MintGreen
import com.mobilesw.diet.ui.theme.MintSoft
import com.mobilesw.diet.ui.theme.ProteinColor
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** 식사 기록(입력) 화면 (담당: 팀원 1). Figma "04 식사 기록". */
@Composable
fun RecordScreen(
    onBack: () -> Unit,
    onSaved: (mealId: Long) -> Unit,
    viewModel: RecordViewModel = viewModel(factory = RecordViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showPhotoDialog by remember { mutableStateOf(false) }
    var showDateDialog by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    // 카메라가 사진을 쓰는 중인 파일 (화면 회전에도 유지)
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    fun replacePhoto(newUri: String?) {
        PhotoStorage.delete(context, state.photoUri)
        viewModel.onPhotoChange(newUri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingCameraPath?.let(::File)
        pendingCameraPath = null
        if (file == null) return@rememberLauncherForActivityResult
        if (success && file.length() > 0) replacePhoto(PhotoStorage.storedUri(file)) else file.delete()
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val stored = PhotoStorage.copyFromGallery(context, uri)
            if (stored != null) replacePhoto(stored) else snackbar.showSnackbar("사진을 불러오지 못했어요")
        }
    }

    val requestExit = { if (state.hasInput) showExitDialog = true else onBack() }
    BackHandler(enabled = state.hasInput && state.savedMealId == null) { showExitDialog = true }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(state.savedMealId) {
        state.savedMealId?.let(onSaved)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { AppTopBar(title = "식사 기록", onBack = requestExit) },
    ) { padding ->
        RecordContent(
            state = state,
            onPhotoClick = { showPhotoDialog = true },
            onDateClick = { showDateDialog = true },
            onTimeClick = { showTimeDialog = true },
            onMealTypeSelect = viewModel::onMealTypeSelect,
            onQueryChange = viewModel::onQueryChange,
            onFoodSelect = viewModel::onFoodSelect,
            onGramsChange = viewModel::onGramsChange,
            onAddFood = viewModel::onAddFood,
            onRemoveItem = viewModel::onRemoveItem,
            onSave = viewModel::onSave,
            modifier = Modifier.padding(padding),
        )
    }

    if (showPhotoDialog) {
        PhotoSourceDialog(
            hasPhoto = state.photoUri != null,
            onCamera = {
                showPhotoDialog = false
                val file = PhotoStorage.newFile(context)
                pendingCameraPath = file.absolutePath
                runCatching { cameraLauncher.launch(PhotoStorage.cameraUri(context, file)) }
                    .onFailure {
                        pendingCameraPath = null
                        scope.launch { snackbar.showSnackbar("카메라를 열 수 없어요") }
                    }
            },
            onGallery = {
                showPhotoDialog = false
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onRemove = {
                showPhotoDialog = false
                replacePhoto(null)
            },
            onDismiss = { showPhotoDialog = false },
        )
    }
    if (showDateDialog) {
        MealDateDialog(
            initial = state.date,
            isAllowed = viewModel::isDateAllowed,
            onConfirm = { if (viewModel.onDateChange(it)) showDateDialog = false },
            onDismiss = { showDateDialog = false },
        )
    }
    if (showTimeDialog) {
        MealTimeDialog(
            initial = state.time,
            isAllowed = viewModel::isTimeAllowed,
            onConfirm = { if (viewModel.onTimeChange(it)) showTimeDialog = false },
            onDismiss = { showTimeDialog = false },
        )
    }
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("기록을 그만둘까요?") },
            text = { Text("입력한 내용은 저장되지 않아요.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    PhotoStorage.delete(context, state.photoUri)
                    onBack()
                }) { Text("나가기", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text("계속 입력") } },
        )
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("yyyy.MM.dd")
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

/** 화면 내용. 상태만 받아 그린다. */
@Composable
internal fun RecordContent(
    state: RecordUiState,
    onPhotoClick: () -> Unit,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    onMealTypeSelect: (MealType) -> Unit,
    onQueryChange: (String) -> Unit,
    onFoodSelect: (FoodEntity) -> Unit,
    onGramsChange: (String) -> Unit,
    onAddFood: () -> Unit,
    onRemoveItem: (Long) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        PhotoBox(photoUri = state.photoUri, onClick = onPhotoClick)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Section("날짜", Modifier.weight(1f)) {
                FieldBox(icon = R.drawable.ic_calendar, text = state.date.format(dateFormat), onClick = onDateClick)
            }
            Section("시간", Modifier.weight(1f)) {
                FieldBox(icon = R.drawable.ic_clock, text = state.time.format(timeFormat), onClick = onTimeClick)
            }
        }

        Section(label = "끼니", hint = "· 직접 선택 (필수)") {
            MealTypeSelector(selected = state.mealType, onSelect = onMealTypeSelect)
        }

        Section("음식 검색") {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().testTag(TAG_SEARCH),
                placeholder = { Text("음식 이름 (예: 제육볶음)") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = fieldColors(),
            )
            if (state.searchResults.isNotEmpty()) {
                SearchResults(results = state.searchResults, onSelect = onFoodSelect)
            }
        }

        Section("섭취량 (g)") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                OutlinedTextField(
                    value = state.gramsText,
                    onValueChange = onGramsChange,
                    modifier = Modifier.weight(1f).testTag(TAG_GRAMS),
                    placeholder = { Text(if (state.selectedFood == null) "음식을 먼저 고르세요" else "예: 150") },
                    enabled = state.selectedFood != null,
                    isError = state.gramsError,
                    supportingText = if (state.gramsError) {
                        { Text("1~2000g, 소수점 한 자리까지") }
                    } else {
                        null
                    },
                    suffix = { Text("g") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors(),
                )
                Button(
                    onClick = onAddFood,
                    enabled = state.canAdd,
                    modifier = Modifier.height(56.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkGray, contentColor = Color.White),
                ) {
                    Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("추가")
                }
            }
        }

        if (state.items.isNotEmpty()) {
            Section("추가한 음식 ${state.items.size}개") {
                state.items.forEach { item -> AddedFoodRow(item = item, onRemove = { onRemoveItem(item.food.id) }) }
            }
        }

        NutritionPreview(total = state.total)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(text = if (state.isSaving) "저장 중…" else "저장하기", onClick = onSave, enabled = state.canSave)
            if (!state.canSave && !state.isSaving) {
                Text(
                    text = when {
                        state.mealType == null && state.items.isEmpty() -> "끼니를 고르고 음식을 하나 이상 추가하면 저장할 수 있어요"
                        state.mealType == null -> "끼니를 골라 주세요"
                        else -> "음식을 하나 이상 추가해 주세요"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Section(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (hint != null) {
                Spacer(Modifier.width(4.dp))
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        content()
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    disabledContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    disabledBorderColor = MaterialTheme.colorScheme.outline,
)

/** 사진 영역: 사진이 없으면 민트 점선 상자, 있으면 사진. */
@Composable
private fun PhotoBox(photoUri: String?, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "사진 추가", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (photoUri != null) {
            AsyncImage(
                model = photoUri,
                contentDescription = "식사 사진 (눌러서 변경)",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MintSoft)
                    .drawBehind {
                        drawRoundRect(
                            color = MintGreen,
                            style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))),
                            cornerRadius = CornerRadius(16.dp.toPx()),
                        )
                    },
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.ic_camera), contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(8.dp))
                Text("사진 추가 (카메라 / 갤러리)", style = MaterialTheme.typography.bodyLarge)
                Text("선택 사항", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** 아이콘 + 값 상자 (날짜·시간). [onClick]이 null이면 바꿀 수 없는 값. */
@Composable
private fun FieldBox(icon: Int, text: String, onClick: (() -> Unit)?) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun SearchResults(results: List<FoodEntity>, onSelect: (FoodEntity) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(6.dp)) {
            results.forEach { food ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(food) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(food.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(
                        "100g당 ${NutritionFormatter.kcal(food.kcalPer100g)}kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AddedFoodRow(item: DraftItem, onRemove: () -> Unit) {
    val n = item.nutrition
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.food.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${NutritionFormatter.grams(item.grams)} · ${NutritionFormatter.macros(n)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("${NutritionFormatter.kcal(n.kcal)}kcal", style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = onRemove) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = "${item.food.name} 빼기")
            }
        }
    }
}

@Composable
private fun NutritionPreview(total: Nutrition) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MintSoft,
        border = BorderStroke(1.dp, MintGreen),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("영양소 미리보기", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(NutritionFormatter.kcal(total.kcal), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(4.dp))
                Text("kcal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroBox("탄수화물", total.carbs, CarbColor, Modifier.weight(1f))
                MacroBox("단백질", total.protein, ProteinColor, Modifier.weight(1f))
                MacroBox("지방", total.fat, FatColor, Modifier.weight(1f))
            }
            Text(
                "출처: 식품의약품안전처 식품영양성분 데이터베이스",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MacroBox(label: String, grams: Double, color: Color, modifier: Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LegendLabel(color = color, label = label)
            Text(NutritionFormatter.grams(grams), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun PhotoSourceDialog(
    hasPhoto: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("식사 사진") },
        text = {
            Column {
                TextButton(onClick = onCamera, modifier = Modifier.fillMaxWidth()) { Text("카메라로 찍기") }
                TextButton(onClick = onGallery, modifier = Modifier.fillMaxWidth()) { Text("갤러리에서 고르기") }
                if (hasPhoto) {
                    TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                        Text("사진 삭제", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

/** DatePicker가 쓰는 UTC 자정 기준 밀리초 <-> LocalDate */
private fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toPickerDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** 식사 날짜 선택. 최근 7일(오늘 포함) 밖의 날짜는 흐리게 표시되어 고를 수 없다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealDateDialog(
    initial: LocalDate,
    isAllowed: (LocalDate) -> Boolean,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectableDates = remember {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = isAllowed(utcTimeMillis.toPickerDate())
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initial.toPickerMillis(),
        selectableDates = selectableDates,
    )
    val picked = pickerState.selectedDateMillis?.toPickerDate()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { picked?.let(onConfirm) }, enabled = picked != null) { Text("확인") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    ) {
        DatePicker(
            state = pickerState,
            title = { Text("식사 날짜", modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) },
            showModeToggle = false,
        )
    }
}

/** 식사 시간 선택. 지금보다 늦은 시각을 고르면 경고 문구가 뜨고 확인 버튼이 꺼진다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MealTimeDialog(
    initial: LocalTime,
    isAllowed: (LocalTime) -> Boolean,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    val picked = LocalTime.of(pickerState.hour, pickerState.minute)
    val allowed = isAllowed(picked)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("식사 시간") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TimePicker(state = pickerState)
                // 경고 문구 자리를 항상 잡아 두어 문구가 나타날 때 창 크기가 흔들리지 않게 한다
                Text(
                    text = if (allowed) "" else RecordViewModel.FUTURE_TIME_MESSAGE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(picked) }, enabled = allowed) { Text("확인") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

internal const val TAG_SEARCH = "record_search"
internal const val TAG_GRAMS = "record_grams"
