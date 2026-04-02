package com.memento.app.ui.calendar

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.memento.app.data.local.MementoDatabase
import com.memento.app.data.local.entity.NoteWithDetails
import com.memento.app.data.repository.AttachmentRepositoryImpl
import com.memento.app.data.repository.NoteRepositoryImpl
import com.memento.app.ui.components.NoteCard
import com.memento.app.ui.components.TimeDisplayMode
import com.memento.app.util.TimeUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.util.Calendar

data class CalendarUiState(
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH),
    val noteDays: Set<Int> = emptySet(),
    val dayThumbnails: Map<Int, String> = emptyMap(),
    val selectedDay: Int? = null,
    val selectedDayNotes: List<NoteWithDetails> = emptyList(),
    val selectedDayLabel: String = "",
    val showYearView: Boolean = false
)

class CalendarViewModel(context: Context) : ViewModel() {
    private val db = MementoDatabase.getInstance(context)
    private val noteRepo = NoteRepositoryImpl(db.noteDao())
    private val attachmentRepo = AttachmentRepositoryImpl(db.attachmentDao())

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var monthLoadJob: Job? = null
    private var thumbnailLoadJob: Job? = null

    init { loadMonth() }

    private fun loadMonth() {
        monthLoadJob?.cancel()
        thumbnailLoadJob?.cancel()

        val state = _uiState.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, state.year)
            set(Calendar.MONTH, state.month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthStart = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val monthEnd = cal.timeInMillis

        monthLoadJob = viewModelScope.launch {
            noteRepo.getNotesByDateRange(monthStart, monthEnd).collect { notes ->
                val days = notes.map {
                    Calendar.getInstance().apply { timeInMillis = it.note.createdAt }.get(Calendar.DAY_OF_MONTH)
                }.toSet()
                _uiState.value = _uiState.value.copy(noteDays = days)
            }
        }

        // 加载每日缩略图
        thumbnailLoadJob = viewModelScope.launch {
            try {
                val attachments = attachmentRepo.getFirstMediaInDateRange(monthStart, monthEnd).first()
                val thumbMap = mutableMapOf<Int, String>()
                attachments.forEach { att ->
                    // 需要找到对应笔记的创建日期
                    val note = noteRepo.getById(att.noteId)
                    if (note != null) {
                        val day = Calendar.getInstance().apply { timeInMillis = note.createdAt }.get(Calendar.DAY_OF_MONTH)
                        if (day !in thumbMap) {
                            thumbMap[day] = att.filePath
                        }
                    }
                }
                _uiState.value = _uiState.value.copy(dayThumbnails = thumbMap)
            } catch (_: Exception) { }
        }
    }

    fun navigateMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, _uiState.value.year)
            set(Calendar.MONTH, _uiState.value.month)
            add(Calendar.MONTH, delta)
        }
        _uiState.value = _uiState.value.copy(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH),
            selectedDay = null,
            selectedDayNotes = emptyList(),
            dayThumbnails = emptyMap()
        )
        loadMonth()
    }

    fun navigateToMonth(year: Int, month: Int) {
        _uiState.value = _uiState.value.copy(
            year = year,
            month = month,
            selectedDay = null,
            selectedDayNotes = emptyList(),
            dayThumbnails = emptyMap()
        )
        loadMonth()
    }

    fun selectDay(day: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, _uiState.value.year)
            set(Calendar.MONTH, _uiState.value.month)
            set(Calendar.DAY_OF_MONTH, day)
        }
        val dayStart = TimeUtils.getStartOfDay(cal.timeInMillis)
        val dayEnd = TimeUtils.getEndOfDay(cal.timeInMillis)
        val label = TimeUtils.formatDateHeader(cal.timeInMillis)

        _uiState.value = _uiState.value.copy(selectedDay = day, selectedDayLabel = label)

        viewModelScope.launch {
            noteRepo.getNotesByDateRange(dayStart, dayEnd).collect { notes ->
                _uiState.value = _uiState.value.copy(selectedDayNotes = notes)
            }
        }
    }

    fun toggleYearView() {
        _uiState.value = _uiState.value.copy(showYearView = !_uiState.value.showYearView)
    }

    // 年视图数据：加载全年每日是否有笔记
    suspend fun getYearNoteDays(year: Int): Map<Int, Set<Int>> {
        val result = mutableMapOf<Int, Set<Int>>()
        for (month in 0..11) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val end = cal.timeInMillis
            try {
                val notes = noteRepo.getNotesByDateRange(start, end).first()
                result[month] = notes.map {
                    Calendar.getInstance().apply { timeInMillis = it.note.createdAt }.get(Calendar.DAY_OF_MONTH)
                }.toSet()
            } catch (_: Exception) {
                result[month] = emptySet()
            }
        }
        return result
    }

    // 年视图数据：加载全年每日缩略图
    suspend fun getYearThumbnails(year: Int): Map<Int, Map<Int, String>> {
        val result = mutableMapOf<Int, Map<Int, String>>()
        for (month in 0..11) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val end = cal.timeInMillis
            try {
                val attachments = attachmentRepo.getFirstMediaInDateRange(start, end).first()
                val thumbMap = mutableMapOf<Int, String>()
                for (att in attachments) {
                    val note = noteRepo.getById(att.noteId)
                    if (note != null) {
                        val day = Calendar.getInstance().apply { timeInMillis = note.createdAt }.get(Calendar.DAY_OF_MONTH)
                        if (day !in thumbMap) {
                            thumbMap[day] = att.filePath
                        }
                    }
                }
                result[month] = thumbMap
                if (thumbMap.isNotEmpty()) {
                    Timber.d("YearThumbnails: month=$month thumbs=${thumbMap.size}")
                }
            } catch (e: Exception) {
                Timber.e(e, "YearThumbnails: failed month=$month")
                result[month] = emptyMap()
            }
        }
        return result
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CalendarViewModel(context) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNoteClick: (Long) -> Unit,
    onThumbnailClick: (Long, Int) -> Unit = { _, _ -> },
    onDayClick: (Long) -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory(context.applicationContext))
    val state by viewModel.uiState.collectAsState()

    val monthNames = arrayOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月")

    var showYearMonthPicker by remember { mutableStateOf(false) }

    // 年月选择器
    if (showYearMonthPicker) {
        YearMonthPickerDialog(
            currentYear = state.year,
            currentMonth = state.month,
            onDismiss = { showYearMonthPicker = false },
            onSelect = { year, month ->
                viewModel.navigateToMonth(year, month)
                showYearMonthPicker = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "${state.year}年 ${monthNames[state.month]}",
                        modifier = Modifier.clickable { showYearMonthPicker = true }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateMonth(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "上月")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.navigateMonth(1) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "下月")
                    }
                    IconButton(onClick = { viewModel.toggleYearView() }) {
                        Icon(Icons.Default.CalendarViewMonth, "年视图")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.showYearView) {
            YearView(
                viewModel = viewModel,
                year = state.year,
                onDayClick = { year, month, day ->
                    viewModel.navigateToMonth(year, month)
                    viewModel.toggleYearView()
                    viewModel.selectDay(day)
                    // 跳转到日笔记
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, day)
                    }
                    onDayClick(cal.timeInMillis)
                },
                onYearChange = { delta ->
                    viewModel.navigateToMonth(state.year + delta, 0)
                },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            MonthView(
                state = state,
                viewModel = viewModel,
                onNoteClick = onNoteClick,
                onThumbnailClick = onThumbnailClick,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun MonthView(
    state: CalendarUiState,
    viewModel: CalendarViewModel,
    onNoteClick: (Long) -> Unit,
    onThumbnailClick: (Long, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekHeaders = listOf("一", "二", "三", "四", "五", "六", "日")

    // 滑动手势切换月份
    var dragAmount by remember(state.year, state.month) { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp)
            .pointerInput(state.year, state.month) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAmount < -100f) {
                            viewModel.navigateMonth(1)
                        } else if (dragAmount > 100f) {
                            viewModel.navigateMonth(-1)
                        }
                        dragAmount = 0f
                    },
                    onHorizontalDrag = { _, delta ->
                        dragAmount += delta
                    }
                )
            }
    ) {
        // 星期标题行
        Row(modifier = Modifier.fillMaxWidth()) {
            weekHeaders.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // 月历网格（支持左右滑动）
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, state.year)
            set(Calendar.MONTH, state.month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = Calendar.getInstance()
        val isCurrentMonth = state.year == today.get(Calendar.YEAR) && state.month == today.get(Calendar.MONTH)
        val todayDay = if (isCurrentMonth) today.get(Calendar.DAY_OF_MONTH) else -1

        val totalCells = firstDayOfWeek + daysInMonth
        val rows = (totalCells + 6) / 7

        Box(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Column {
                for (row in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val day = cellIndex - firstDayOfWeek + 1
                            val thumbnailPath = state.dayThumbnails[day]

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(1.dp)
                                    .then(
                                        if (day == state.selectedDay) Modifier.background(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            RoundedCornerShape(4.dp)
                                        )
                                        else if (day == todayDay) Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(4.dp)
                                        )
                                        else Modifier
                                    )
                                    .clip(RoundedCornerShape(4.dp))
                                    .then(
                                        if (day in 1..daysInMonth) Modifier.clickable { viewModel.selectDay(day) }
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day in 1..daysInMonth) {
                                    if (thumbnailPath != null) {
                                        // 显示缩略图
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            AsyncImage(
                                                model = File(thumbnailPath),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            // 日期数字叠加在缩略图上
                                            Text(
                                                text = "$day",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(2.dp)
                                                    .background(
                                                        Color.Black.copy(alpha = 0.5f),
                                                        RoundedCornerShape(2.dp)
                                                    )
                                                    .padding(horizontal = 2.dp)
                                            )
                                        }
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$day",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (day in state.noteDays) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 1.dp)
                                                        .background(
                                                            MaterialTheme.colorScheme.primary,
                                                            RoundedCornerShape(2.dp)
                                                        )
                                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 选中日的笔记列表
        if (state.selectedDay != null) {
            Text(
                text = state.selectedDayLabel,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
            )

            if (state.selectedDayNotes.isEmpty()) {
                Text(
                    "该日暂无笔记",
                    modifier = Modifier.padding(horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    items(state.selectedDayNotes, key = { it.note.id }) { note ->
                        NoteCard(
                            noteWithDetails = note,
                            timeDisplayMode = TimeDisplayMode.TIME_ONLY,
                            onCardClick = onNoteClick,
                            onThumbnailClick = { index -> onThumbnailClick(note.note.id, index) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 年视图 - 12个mini月历
 */
@Composable
private fun YearView(
    viewModel: CalendarViewModel,
    year: Int,
    onDayClick: (Int, Int, Int) -> Unit,
    onYearChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var yearNoteDays by remember { mutableStateOf<Map<Int, Set<Int>>>(emptyMap()) }
    var yearThumbnails by remember { mutableStateOf<Map<Int, Map<Int, String>>>(emptyMap()) }
    var displayYear by remember { mutableIntStateOf(year) }
    val weekHeaders = listOf("一", "二", "三", "四", "五", "六", "日")

    androidx.compose.runtime.LaunchedEffect(displayYear) {
        yearNoteDays = viewModel.getYearNoteDays(displayYear)
        yearThumbnails = viewModel.getYearThumbnails(displayYear)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp)
    ) {
        // 年份导航
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { displayYear -= 1 }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "上一年")
            }
            Text(
                "${displayYear}年",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            IconButton(onClick = { displayYear += 1 }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, "下一年")
            }
        }

        Spacer(Modifier.height(8.dp))

        // 12个月的mini月历，2列排列
        val monthNames = arrayOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月")

        for (rowIndex in 0 until 6) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (colIndex in 0 until 2) {
                    val month = rowIndex * 2 + colIndex
                    val noteDays = yearNoteDays[month] ?: emptySet()
                    val monthThumbnails = yearThumbnails[month] ?: emptyMap()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = monthNames[month],
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )

                        // Mini星期标题
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekHeaders.forEach { h ->
                                Text(
                                    text = h,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp
                                )
                            }
                        }

                        // Mini月历
                        val cal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, displayYear)
                            set(Calendar.MONTH, month)
                            set(Calendar.DAY_OF_MONTH, 1)
                        }
                        val firstDow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
                        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                        val totalCells = firstDow + daysInMonth
                        val rows = (totalCells + 6) / 7

                        val todayCal = Calendar.getInstance()
                        val isCurrentMonth = displayYear == todayCal.get(Calendar.YEAR) && month == todayCal.get(Calendar.MONTH)
                        val todayDay = if (isCurrentMonth) todayCal.get(Calendar.DAY_OF_MONTH) else -1

                        for (row in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (col in 0 until 7) {
                                    val cellIndex = row * 7 + col
                                    val day = cellIndex - firstDow + 1
                                    if (day in 1..daysInMonth) {
                                        val hasNotes = day in noteDays
                                        val thumbnailPath = monthThumbnails[day]
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .then(
                                                    if (day == todayDay) Modifier.border(
                                                        0.5.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(2.dp)
                                                    )
                                                    else Modifier
                                                )
                                                .clip(RoundedCornerShape(2.dp))
                                                .then(
                                                    if (thumbnailPath == null && hasNotes) Modifier.background(
                                                        MaterialTheme.colorScheme.primaryContainer,
                                                        RoundedCornerShape(2.dp)
                                                    )
                                                    else Modifier
                                                )
                                                .clickable { onDayClick(displayYear, month, day) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (thumbnailPath != null) {
                                                AsyncImage(
                                                    model = File(thumbnailPath),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Text(
                                                    text = "$day",
                                                    fontSize = 6.sp,
                                                    color = Color.White,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .background(
                                                            Color.Black.copy(alpha = 0.5f),
                                                            RoundedCornerShape(1.dp)
                                                        )
                                                        .padding(horizontal = 1.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = "$day",
                                                    fontSize = 8.sp,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    } else {
                                        // 空白占位
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(80.dp))
    }
}

/**
 * 年月选择器对话框
 */
@Composable
private fun YearMonthPickerDialog(
    currentYear: Int,
    currentMonth: Int,
    onDismiss: () -> Unit,
    onSelect: (Int, Int) -> Unit
) {
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedMonth by remember { mutableIntStateOf(currentMonth) }
    val monthNames = arrayOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择年月") },
        text = {
            Column {
                // 年份选择
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedYear -= 1 }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "上一年")
                    }
                    Text(
                        "${selectedYear}年",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    IconButton(onClick = { selectedYear += 1 }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "下一年")
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 月份网格 (4行x3列)
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 3) {
                            val month = row * 3 + col
                            val isSelected = month == selectedMonth
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .clickable { selectedMonth = month }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = monthNames[month],
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelect(selectedYear, selectedMonth) }) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
