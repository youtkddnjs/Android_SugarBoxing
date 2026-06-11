package app.dev.sugarboxing

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.dev.sugarboxing.data.CombinationEntity
import app.dev.sugarboxing.data.Member
import app.dev.sugarboxing.data.SugarRepository
import app.dev.sugarboxing.notify.ReminderScheduler
import app.dev.sugarboxing.ui.theme.SugarBoxingTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class MainActivity : ComponentActivity() {
    private val viewModel: SugarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        ReminderScheduler.scheduleDailyCheck(this)
        setContent {
            SugarBoxingTheme {
                SugarApp(viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
    }
}

class SugarViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SugarRepository(application)
    private val prefs = application.getSharedPreferences("sugar_settings", Context.MODE_PRIVATE)

    val members: StateFlow<List<Member>> = repository.members.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val combinations: StateFlow<List<CombinationEntity>> = repository.combinations
        .map { list -> list.map(repository::decryptCombination) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val message = MutableStateFlow("")
    val loadingMessage = MutableStateFlow("")

    fun saveMember(member: Member) {
        viewModelScope.launch {
            setLoading("회원 정보를 저장하는 중입니다.")
            runCatching {
                repository.saveMember(member)
                ReminderScheduler.scheduleDailyCheck(getApplication())
            }.onSuccess {
                clearLoading()
                showMessage("회원 등록 완료")
            }.onFailure { error ->
                clearLoading()
                showMessage("회원 등록 실패: ${error.message ?: "알 수 없는 오류"}")
            }
        }
    }

    suspend fun exportMembersCsv(): String {
        setLoading("백업 파일을 준비하는 중입니다.")
        return try {
            val currentMembers = members.value
            withContext(Dispatchers.Default) {
                buildMembersCsv(currentMembers)
            }
        } finally {
            clearLoading()
        }
    }

    suspend fun exportMemberTemplateCsv(): String {
        setLoading("대량 등록 양식을 준비하는 중입니다.")
        return try {
            withContext(Dispatchers.Default) {
                buildMembersCsv(emptyList())
            }
        } finally {
            clearLoading()
        }
    }

    fun importMembersCsv(csv: String, onResult: (Int) -> Unit) {
        viewModelScope.launch {
            setLoading("CSV 회원을 대량 등록하는 중입니다.")
            runCatching {
                val importedMembers = withContext(Dispatchers.Default) { parseMembersCsv(csv) }
                importedMembers.forEach { repository.saveMember(it.copy(id = 0)) }
                ReminderScheduler.scheduleDailyCheck(getApplication())
                importedMembers.size
            }.onSuccess { count ->
                clearLoading()
                showMessage("대량 등록 완료: ${count}명")
                onResult(count)
            }.onFailure { error ->
                clearLoading()
                showMessage("대량 등록 실패: ${error.message ?: "알 수 없는 오류"}")
                onResult(0)
            }
        }
    }

    fun setLoading(text: String) {
        loadingMessage.value = text
    }

    fun clearLoading() {
        loadingMessage.value = ""
    }

    fun addCombination(content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.addCombination(content)
            showMessage("운동 조합이 등록되었습니다.")
        }
    }

    fun verifyPassword(password: String): Boolean = passwordHash(password) == storedPasswordHash()

    fun changePassword(current: String, next: String): Boolean {
        if (!verifyPassword(current) || next.length < 4) return false
        prefs.edit().putString("password_hash", passwordHash(next)).apply()
        return true
    }

    fun expiryReminderDays(): Int = prefs.getInt("expiry_reminder_days", 7)

    fun saveExpiryReminderDays(days: Int): Boolean {
        if (days !in 0..365) return false
        prefs.edit().putInt("expiry_reminder_days", days).apply()
        ReminderScheduler.scheduleDailyCheck(getApplication())
        return true
    }

    fun recordImagePermissionDenied(): Int {
        val count = prefs.getInt("image_permission_denied_count", 0) + 1
        prefs.edit().putInt("image_permission_denied_count", count).apply()
        return count
    }

    fun resetImagePermissionDenied() {
        prefs.edit().putInt("image_permission_denied_count", 0).apply()
    }

    private fun storedPasswordHash(): String {
        val saved = prefs.getString("password_hash", null)
        if (saved != null) return saved
        val initial = passwordHash("0000")
        prefs.edit().putString("password_hash", initial).apply()
        return initial
    }

    private fun passwordHash(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private suspend fun showMessage(text: String) {
        message.value = text
        delay(2_000)
        message.value = ""
    }
}

private enum class Tab(val label: String) {
    Main("메인"), Register("등록"), Workout("운동"), Calendar("캘린더")
}

private fun Tab.iconRes(): Int = when (this) {
    Tab.Main -> R.drawable.baseline_home_24
    Tab.Register -> R.drawable.baseline_person_add_24
    Tab.Workout -> R.drawable.baseline_fitness_center_24
    Tab.Calendar -> R.drawable.baseline_calendar_month_24
}

private enum class MemberSort(val label: String) {
    Locker("락커번호"), Name("이름"), Start("등록일자"), End("만료일자")
}

@Composable
private fun SugarApp(viewModel: SugarViewModel) {
    var intro by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val imagePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            resetImagePermissionDenied(context)
        } else {
            val deniedCount = recordImagePermissionDenied(context)
            if (deniedCount >= 2) {
                Toast.makeText(context, "프로필 사진 등록을 위해 사진 접근 권한이 필요합니다.", Toast.LENGTH_LONG).show()
            }
        }
        intro = false
    }
    LaunchedEffect(Unit) {
        if (hasImagePermission(context) || imagePermission() == null) {
            delay(1_000)
            intro = false
        } else {
            requestImagePermissionIfNeeded(context, imagePermissionLauncher::launch)
        }
    }
    if (intro) {
        IntroScreen()
    } else {
        AppScaffold(viewModel)
    }
}

@Composable
private fun IntroScreen() {
    val transition = rememberInfiniteTransition(label = "intro")
    val logoScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoScale"
    )
    val contentAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "contentAlpha"
    )
    Surface(Modifier.fillMaxSize(), color = Color(0xFF0F0F0F)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Surface(
                color = Color(0xFF181612),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.sugar_boxing),
                        contentDescription = "슈가복싱",
                        modifier = Modifier.size(180.dp).scale(logoScale),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(Modifier.height(20.dp))
                    Text("SUGAR", modifier = Modifier.alpha(contentAlpha), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("BOXING", modifier = Modifier.alpha(contentAlpha), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text("PREMIUM", modifier = Modifier.alpha(contentAlpha), style = MaterialTheme.typography.labelLarge, color = Color(0xFFD6B25E))
                    Spacer(Modifier.height(14.dp))
                    Text("필요한 정보를 불러오는 중입니다.", style = MaterialTheme.typography.bodyLarge, color = Color(0xFFF4EFE5))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffold(viewModel: SugarViewModel) {
    var selectedTab by remember { mutableStateOf(Tab.Main) }
    var showSettings by remember { mutableStateOf(false) }
    var editingMemberOpen by remember { mutableStateOf(false) }
    var showUnsavedExitDialog by remember { mutableStateOf(false) }
    var pendingNavigation by remember { mutableStateOf<(() -> Unit)?>(null) }
    val message by viewModel.message.collectAsState()
    val loadingMessage by viewModel.loadingMessage.collectAsState()
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val context = LocalContext.current

    fun navigateWithUnsavedCheck(action: () -> Unit) {
        if (editingMemberOpen) {
            pendingNavigation = {
                editingMemberOpen = false
                action()
            }
            showUnsavedExitDialog = true
        } else {
            action()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(if (showSettings) "설정" else "슈가복싱", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = {
                            navigateWithUnsavedCheck { showSettings = !showSettings }
                        }) {
                            Icon(
                                painter = painterResource(R.drawable.baseline_settings_24),
                                contentDescription = "설정"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF111111),
                        titleContentColor = Color.White,
                        actionIconContentColor = Color(0xFFD6B25E)
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF111111), tonalElevation = 3.dp) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            modifier = Modifier.height(72.dp).padding(horizontal = 2.dp),
                            onClick = {
                                if (showSettings || selectedTab != tab) {
                                    navigateWithUnsavedCheck {
                                        showSettings = false
                                        selectedTab = tab
                                    }
                                }
                            },
                            label = { Text(tab.label) },
                            icon = {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selectedTab == tab) {
                                        Color(0xFFD6B25E)
                                    } else {
                                        Color(0xFF2A2824)
                                    },
                                    modifier = Modifier.size(width = 48.dp, height = 34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(tab.iconRes()),
                                            contentDescription = tab.label,
                                            tint = if (selectedTab == tab) Color(0xFF111111) else Color(0xFFF4EFE5),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = Color(0xFFD6B25E),
                                unselectedTextColor = Color(0xFFF4EFE5),
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            },
            floatingActionButton = {
                if (!showSettings && selectedTab == Tab.Workout) {
                    var showDialog by remember { mutableStateOf(false) }
                    FloatingActionButton(onClick = { showDialog = true }) { Text("+") }
                    if (showDialog) {
                        CombinationDialog(
                            onDismiss = { showDialog = false },
                            onSave = {
                                viewModel.addCombination(it)
                                showDialog = false
                            }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                if (message.isNotBlank()) {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(message, Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
                if (showSettings) {
                    SettingsScreen(viewModel)
                } else {
                    when (selectedTab) {
                        Tab.Main -> MainScreen(
                            viewModel = viewModel,
                            onEditingChanged = { editingMemberOpen = it }
                        )
                        Tab.Register -> MemberFormScreen(onSave = viewModel::saveMember)
                        Tab.Workout -> WorkoutScreen(viewModel)
                        Tab.Calendar -> CalendarScreen(viewModel)
                    }
                }
            }
        }
        if (loadingMessage.isNotBlank()) {
            LoadingOverlay(loadingMessage)
        }
        if (showUnsavedExitDialog) {
            UnsavedExitDialog(
                onConfirm = {
                    showUnsavedExitDialog = false
                    pendingNavigation?.invoke()
                    pendingNavigation = null
                },
                onDismiss = {
                    showUnsavedExitDialog = false
                    pendingNavigation = null
                }
            )
        }
    }
}

@Composable
private fun UnsavedExitDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("저장되지 않은 변경") },
        text = { Text("저장 되지 않습니다. 나가시겠습니까?") },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("확인")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

@Composable
private fun LoadingOverlay(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(8.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
                Text(message, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun MainScreen(
    viewModel: SugarViewModel,
    onEditingChanged: (Boolean) -> Unit
) {
    val members by viewModel.members.collectAsState()
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(MemberSort.Locker) }
    var ascending by remember { mutableStateOf(true) }
    var lockedMember by remember { mutableStateOf<Member?>(null) }
    var editingMember by remember { mutableStateOf<Member?>(null) }

    LaunchedEffect(editingMember != null) {
        onEditingChanged(editingMember != null)
    }

    val filtered = members.filter { member ->
        val q = query.trim()
        q.isBlank() ||
            member.name.contains(q, ignoreCase = true) ||
            member.lockerNumber.contains(q, ignoreCase = true) ||
            member.phone.takeLast(4).contains(q)
    }.let { list ->
        when (sort) {
            MemberSort.Locker -> list.sortedBy { it.lockerNumber.padStart(10, '0') }
            MemberSort.Name -> list.sortedBy { it.name }
            MemberSort.Start -> list.sortedBy { it.startDate }
            MemberSort.End -> list.sortedBy { it.endDate }
        }.let { if (ascending) it else it.reversed() }
    }

    if (editingMember != null) {
        MemberFormScreen(
            initial = editingMember,
            onSave = {
                viewModel.saveMember(it)
                editingMember = null
                onEditingChanged(false)
            },
            onCancel = {
                editingMember = null
                onEditingChanged(false)
            }
        )
        return
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeader("회원 목록")
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(8.dp),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("검색") },
                    placeholder = { Text("이름 / 락커번호 / 전화번호 뒷자리 입력") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
                Text("총 ${filtered.size}명", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortHeaderText("락커", 0.14f, MemberSort.Locker, sort, ascending) {
                    if (sort == MemberSort.Locker) ascending = !ascending else {
                        sort = MemberSort.Locker
                        ascending = true
                    }
                }
                SortHeaderText("이름", 0.22f, MemberSort.Name, sort, ascending) {
                    if (sort == MemberSort.Name) ascending = !ascending else {
                        sort = MemberSort.Name
                        ascending = true
                    }
                }
                SortHeaderText("등록일자", 0.22f, MemberSort.Start, sort, ascending) {
                    if (sort == MemberSort.Start) ascending = !ascending else {
                        sort = MemberSort.Start
                        ascending = true
                    }
                }
                SortHeaderText("만료일자", 0.22f, MemberSort.End, sort, ascending) {
                    if (sort == MemberSort.End) ascending = !ascending else {
                        sort = MemberSort.End
                        ascending = true
                    }
                }
                HeaderOnlyText("남은일", 0.20f)
            }
        }
        if (filtered.isEmpty()) {
            EmptyState("표시할 회원이 없습니다.", "등록 탭에서 새 회원을 추가하거나 검색어를 확인해주세요.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { member ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { lockedMember = member },
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = memberListBackground(member),
                            contentColor = memberListContentColor(member.endDate)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CellText(if (member.usesLocker) member.lockerNumber else "-", 0.14f)
                            CellText(member.name, 0.22f)
                            CellText(member.startDate, 0.22f)
                            CellText(member.endDate, 0.22f)
                            CellText(remainingDaysDisplay(member.endDate), 0.20f)
                        }
                    }
                }
            }
        }
    }

    lockedMember?.let { member ->
        PasswordDialog(
            viewModel = viewModel,
            onDismiss = { lockedMember = null },
            onSuccess = {
                lockedMember = null
                editingMember = member
                onEditingChanged(true)
            }
        )
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun RowScope.SortHeaderText(
    text: String,
    weight: Float,
    targetSort: MemberSort,
    currentSort: MemberSort,
    ascending: Boolean,
    onClick: () -> Unit
) {
    val suffix = if (targetSort == currentSort) {
        if (ascending) " ↑" else " ↓"
    } else {
        ""
    }
    Text(
        text = text + suffix,
        modifier = Modifier.weight(weight).clickable(onClick = onClick),
        fontWeight = FontWeight.Bold,
        color = if (targetSort == currentSort) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    )
}

@Composable
private fun RowScope.HeaderOnlyText(text: String, weight: Float) {
    Text(
        text = text,
        modifier = Modifier.weight(weight),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun RowScope.CellText(text: String, weight: Float) {
    Text(text, Modifier.weight(weight), maxLines = 2, style = MaterialTheme.typography.bodyLarge)
}

private fun remainingDaysDisplay(endDate: String): String {
    val end = runCatching { LocalDate.parse(endDate.trim()) }.getOrNull() ?: return endDate
    val days = ChronoUnit.DAYS.between(LocalDate.now(), end)
    return when {
        days > 0 -> "D-$days"
        days == 0L -> "오늘 만료"
        else -> "${-days}일 지남"
    }
}

private fun memberListBackground(member: Member): Color {
    val end = parseDateOrNull(member.endDate) ?: return genderBackground(member.gender)
    val days = ChronoUnit.DAYS.between(LocalDate.now(), end)
    return when {
        days < 0 -> Color(0xFFE8D9FF)
        days <= 7 -> Color(0xFF7F1D1D)
        days <= 15 -> Color(0xFFFFB86B)
        days <= 30 -> Color(0xFFFFF3A3)
        else -> genderBackground(member.gender)
    }
}

private fun genderBackground(gender: String): Color =
    if (gender == "녀") Color(0xFFFFEEF4) else Color(0xFFEAF4FF)

private fun memberListContentColor(endDate: String): Color {
    val end = parseDateOrNull(endDate) ?: return Color(0xFF1C1B18)
    val days = ChronoUnit.DAYS.between(LocalDate.now(), end)
    return if (days in 0..7) Color.White else Color(0xFF1C1B18)
}

@Composable
private fun MemberFormScreen(
    initial: Member? = null,
    onSave: (Member) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var member by remember(initial) {
        mutableStateOf(initial ?: newMember())
    }
    var showHoldDialog by remember { mutableStateOf(false) }
    var showExtraDaysDialog by remember { mutableStateOf(false) }
    var pendingPhotoPick by remember { mutableStateOf(false) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) member = member.copy(photoUri = uri.toString())
    }
    val imagePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            resetImagePermissionDenied(context)
            pendingPhotoPick = false
            photoPicker.launch("image/*")
        } else {
            val deniedCount = recordImagePermissionDenied(context)
            pendingPhotoPick = false
            val message = if (deniedCount >= 2) {
                "사진 권한이 여러 번 거절되었습니다. 프로필 사진 등록을 위해 권한이 필요합니다."
            } else {
                "프로필 사진 등록을 위해 사진 접근 권한이 필요합니다."
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(76.dp).clip(CircleShape).clickable {
                            if (hasImagePermission(context)) {
                                photoPicker.launch("image/*")
                            } else {
                                pendingPhotoPick = true
                                requestImagePermissionIfNeeded(
                                    context = context,
                                    launch = imagePermissionLauncher::launch,
                                    onPermissionAlreadyGranted = {
                                        pendingPhotoPick = false
                                        photoPicker.launch("image/*")
                                    },
                                    onPermissionUnavailable = {
                                        pendingPhotoPick = false
                                        Toast.makeText(context, "이 기기에서는 사진 권한 요청이 필요하지 않습니다.", Toast.LENGTH_SHORT).show()
                                        photoPicker.launch("image/*")
                                    }
                                )
                            }
                        },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ) {
                        ProfilePhoto(uri = member.photoUri)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (member.id == 0L) "회원 등록" else "회원 정보 수정", style = MaterialTheme.typography.titleLarge)
                        if (member.id != 0L) {
                            Text("고유번호: ${member.id}", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
        item {
            FormSection("기본 정보") {
                TextFieldLine("회원 이름", member.name) { member = member.copy(name = it) }
                DateFieldLine("년월일", member.birthDate) {
                    val calculatedAge = calculateAge(it)
                    member = member.copy(birthDate = it, age = calculatedAge ?: 0)
                }
                Text(
                    text = ageDisplay(member.birthDate, member.age),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                PhoneFieldLine("전화번호", member.phone) { member = member.copy(phone = it) }
                TextFieldLine("비상연락처 이름", member.emergencyName) { member = member.copy(emergencyName = it) }
                PhoneFieldLine("비상연락번호", member.emergencyPhone) { member = member.copy(emergencyPhone = it) }
                TextFieldLine("직업", member.job) { member = member.copy(job = it) }
                TextFieldLine("학생이면 학교 입력", member.school) { member = member.copy(school = it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("성별", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(12.dp))
                    listOf("남", "녀").forEach { gender ->
                        RadioButton(selected = member.gender == gender, onClick = { member = member.copy(gender = gender) })
                        Text(gender)
                        Spacer(Modifier.width(16.dp))
                    }
                }
            }
        }
        item {
            FormSection("이용 기간") {
                DateFieldLine("운동시작일 (=등록일)", member.startDate) { member = member.copy(startDate = it) }
                DateFieldLine("운동종료일 (=만료일)", member.endDate) { member = member.copy(endDate = it) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("등록 기간", fontWeight = FontWeight.SemiBold)
                    listOf(3, 6, 9, 12).forEach { months ->
                        OutlinedButton(
                            shape = RoundedCornerShape(8.dp),
                            onClick = {
                                val start = parseDateOrToday(member.startDate)
                                member = member.copy(
                                    startDate = start.toString(),
                                    endDate = start.plusMonths(months.toLong()).toString()
                                )
                            }
                        ) {
                            Text("${months}개월")
                        }
                    }
                }
                if (member.id != 0L) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showHoldDialog = true }, shape = RoundedCornerShape(8.dp)) {
                            Text("휴식 기간 적용")
                        }
                        OutlinedButton(onClick = { showExtraDaysDialog = true }, shape = RoundedCornerShape(8.dp)) {
                            Text("추가 기간 적용")
                        }
                    }
                }
            }
        }
        item {
            FormSection("락커") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("락커 사용 여부", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = member.usesLocker, onCheckedChange = { member = member.copy(usesLocker = it) })
                    Spacer(Modifier.width(8.dp))
                    Text(if (member.usesLocker) "Y" else "N")
                }
                if (member.usesLocker) {
                    TextFieldLine("락커번호", member.lockerNumber, keyboardType = KeyboardType.Number) {
                        member = member.copy(lockerNumber = it.filter { char -> char.isDigit() })
                    }
                }
            }
        }
        item {
            FormSection("상담 메모") {
                TextFieldLine("운동시작계기", member.motivation, minLines = 2) { member = member.copy(motivation = it) }
                TextFieldLine("운동하면서 바라는 점", member.goals, minLines = 2) { member = member.copy(goals = it) }
                TextFieldLine("특이사항", member.notes, minLines = 2) { member = member.copy(notes = it) }
                WorkoutTimeFieldLine("운동 시간대", member.workoutTime) { member = member.copy(workoutTime = it) }
                TextFieldLine("주소/기타 필요 정보", member.address, minLines = 2) { member = member.copy(address = it) }
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        enabled = member.name.isNotBlank(),
                        onClick = {
                            onSave(member)
                            if (initial == null) {
                                member = newMember()
                            }
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("저장") }
                    if (onCancel != null) {
                        OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(8.dp)) { Text("취소") }
                    }
                }
            }
        }
    }

    if (showHoldDialog) {
        HoldDialog(
            currentEndDate = member.endDate,
            onDismiss = { showHoldDialog = false },
            onApply = { extendedEndDate ->
                member = member.copy(endDate = extendedEndDate)
                showHoldDialog = false
            }
        )
    }
    if (showExtraDaysDialog) {
        ExtraDaysDialog(
            currentEndDate = member.endDate,
            onDismiss = { showExtraDaysDialog = false },
            onApply = { extendedEndDate ->
                member = member.copy(endDate = extendedEndDate)
                showExtraDaysDialog = false
            }
        )
    }
}

private fun newMember(): Member = Member(
    startDate = LocalDate.now().toString(),
    endDate = LocalDate.now().plusMonths(1).toString()
)

@Composable
private fun ProfilePhoto(uri: String) {
    val context = LocalContext.current
    val imageBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, uri) {
        value = if (uri.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
    }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap!!,
                contentDescription = "프로필 사진",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(if (uri.isBlank()) "사진" else "변경", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FormSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            content()
        }
    }
}

@Composable
private fun DateFieldLine(
    label: String,
    value: String,
    onChange: (String) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    var fieldValue by remember { mutableStateOf(TextFieldValue(value, selection = TextRange(value.length))) }
    LaunchedEffect(value) {
        if (fieldValue.text != value) {
            fieldValue = TextFieldValue(value, selection = TextRange(value.length))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = fieldValue,
            onValueChange = { input ->
                val formatted = formatDateInput(input.text)
                fieldValue = TextFieldValue(formatted, selection = TextRange(formatted.length))
                onChange(formatted)
            },
            label = { Text(label) },
            placeholder = { Text("YYYY-MM-DD") },
            modifier = Modifier.fillMaxWidth().clickable { showPicker = true },
            readOnly = false,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(8.dp),
            trailingIcon = {
                TextButton(onClick = { showPicker = true }) {
                    Text("선택")
                }
            }
        )
        Text(
            text = weekdayDisplay(value),
            style = MaterialTheme.typography.labelLarge,
            color = if (parseDateOrNull(value) == null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            }
        )
    }
    if (showPicker) {
        SugarDatePickerDialog(
            initialDate = defaultPickerDate(),
            onDismiss = { showPicker = false },
            onDateSelected = { selectedDate ->
                onChange(selectedDate.toString())
                showPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SugarDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val zoneId = ZoneId.systemDefault()
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toEpochMillis(zoneId),
        initialDisplayedMonthMillis = initialDate.withDayOfMonth(1).toEpochMillis(zoneId)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val selectedDate = pickerState.selectedDateMillis
                    ?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
                    ?: initialDate
                onDateSelected(selectedDate)
            }) {
                Text("확인")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun TextFieldLine(
    label: String,
    value: String,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    singleLine: Boolean = minLines == 1,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            onChange(if (singleLine) input.lineSequence().firstOrNull().orEmpty() else input)
        },
        label = { Text(label) },
        placeholder = if (placeholder.isBlank()) null else ({ Text(placeholder) }),
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(8.dp)
    )
}

@Composable
private fun WorkoutTimeFieldLine(
    label: String,
    value: String,
    onChange: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label) },
        placeholder = { Text("시간대 선택") },
        modifier = Modifier.fillMaxWidth().clickable { showDialog = true },
        readOnly = true,
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        trailingIcon = {
            TextButton(onClick = { showDialog = true }) {
                Text("선택")
            }
        }
    )
    if (showDialog) {
        WorkoutTimeDialog(
            selected = value,
            onDismiss = { showDialog = false },
            onSelect = {
                onChange(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun WorkoutTimeDialog(
    selected: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val options = listOf(
        "오전 6시", "오전 7시", "오전 8시", "오전 9시", "오전 10시", "오전 11시",
        "오후 12시", "오후 1시", "오후 2시", "오후 3시", "오후 4시", "오후 5시",
        "오후 6시", "오후 7시", "오후 8시", "오후 9시", "오후 10시"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("운동 시간대 선택") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                items(options) { option ->
                    Surface(
                        color = if (option == selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(option) }
                    ) {
                        Text(
                            option,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

private fun parseDateOrNull(value: String): LocalDate? =
    runCatching { LocalDate.parse(value.trim()) }.getOrNull()

private fun formatDateInput(value: String): String {
    val digits = value.filter { it.isDigit() }.take(8)
    return buildString {
        append(digits.take(4))
        if (digits.length > 4) {
            append("-")
            append(digits.drop(4).take(2))
        }
        if (digits.length > 6) {
            append("-")
            append(digits.drop(6).take(2))
        }
    }
}

private fun parseDateOrToday(value: String): LocalDate =
    parseDateOrNull(value) ?: LocalDate.now()

private fun defaultPickerDate(): LocalDate = LocalDate.of(2010, 1, 1)

private fun calculateAge(birthDate: String): Int? {
    val birth = parseDateOrNull(birthDate) ?: return null
    if (birth.isAfter(LocalDate.now())) return null
    return Period.between(birth, LocalDate.now()).years
}

private fun ageDisplay(birthDate: String, savedAge: Int): String {
    val age = calculateAge(birthDate) ?: savedAge.takeIf { it > 0 }
    return if (age != null) "만 ${age}세" else "생년월일을 선택하면 만 나이가 표시됩니다."
}

private fun LocalDate.toEpochMillis(zoneId: ZoneId): Long =
    atStartOfDay(zoneId).toInstant().toEpochMilli()

@Composable
private fun PhoneFieldLine(
    label: String,
    value: String,
    onChange: (String) -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    val secondFocus = remember { FocusRequester() }
    val thirdFocus = remember { FocusRequester() }
    val parts = phoneParts(value)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PhonePartField(
                value = parts[0],
                maxLength = 3,
                modifier = Modifier.weight(0.28f).focusRequester(firstFocus),
                onChange = { newValue ->
                    onChange(buildPhoneValue(newValue, parts[1], parts[2]))
                    if (newValue.length == 3) secondFocus.requestFocus()
                }
            )
            Text("-")
            PhonePartField(
                value = parts[1],
                maxLength = 4,
                modifier = Modifier.weight(0.36f).focusRequester(secondFocus),
                onChange = { newValue ->
                    onChange(buildPhoneValue(parts[0], newValue, parts[2]))
                    if (newValue.length == 4) thirdFocus.requestFocus()
                }
            )
            Text("-")
            PhonePartField(
                value = parts[2],
                maxLength = 4,
                modifier = Modifier.weight(0.36f).focusRequester(thirdFocus),
                onChange = { newValue ->
                    onChange(buildPhoneValue(parts[0], parts[1], newValue))
                }
            )
        }
    }
}

@Composable
private fun PhonePartField(
    value: String,
    maxLength: Int,
    modifier: Modifier,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            onChange(input.filter { it.isDigit() }.take(maxLength))
        },
        modifier = modifier,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        shape = RoundedCornerShape(8.dp)
    )
}

private fun phoneParts(value: String): List<String> {
    val digits = value.filter { it.isDigit() }.take(11)
    return listOf(
        digits.take(3),
        digits.drop(3).take(4),
        digits.drop(7).take(4)
    )
}

private fun buildPhoneValue(first: String, second: String, third: String): String =
    listOf(first, second, third).filter { it.isNotBlank() }.joinToString("-")

private fun imagePermission(): String? = when {
    Build.VERSION.SDK_INT >= 33 -> Manifest.permission.READ_MEDIA_IMAGES
    Build.VERSION.SDK_INT >= 23 -> Manifest.permission.READ_EXTERNAL_STORAGE
    else -> null
}

private fun hasImagePermission(context: Context): Boolean {
    val permission = imagePermission() ?: return true
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

private fun requestImagePermissionIfNeeded(
    context: Context,
    launch: (String) -> Unit,
    onPermissionAlreadyGranted: () -> Unit = {},
    onPermissionUnavailable: () -> Unit = {}
) {
    val permission = imagePermission()
    when {
        permission == null -> onPermissionUnavailable()
        hasImagePermission(context) -> onPermissionAlreadyGranted()
        else -> launch(permission)
    }
}

private fun recordImagePermissionDenied(context: Context): Int {
    val prefs = context.getSharedPreferences("sugar_settings", Context.MODE_PRIVATE)
    val count = prefs.getInt("image_permission_denied_count", 0) + 1
    prefs.edit().putInt("image_permission_denied_count", count).apply()
    return count
}

private fun resetImagePermissionDenied(context: Context) {
    context.getSharedPreferences("sugar_settings", Context.MODE_PRIVATE)
        .edit()
        .putInt("image_permission_denied_count", 0)
        .apply()
}

private fun weekdayDisplay(value: String): String {
    val date = parseDateOrNull(value) ?: return "날짜 형식: YYYY-MM-DD"
    return "${koreanWeekday(date.dayOfWeek)}요일"
}

private fun koreanWeekday(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "월"
    DayOfWeek.TUESDAY -> "화"
    DayOfWeek.WEDNESDAY -> "수"
    DayOfWeek.THURSDAY -> "목"
    DayOfWeek.FRIDAY -> "금"
    DayOfWeek.SATURDAY -> "토"
    DayOfWeek.SUNDAY -> "일"
}

private val memberCsvHeaders = listOf(
    "사진URI",
    "회원이름",
    "년월일",
    "만나이",
    "전화번호",
    "비상연락처이름",
    "비상연락번호",
    "직업",
    "학교",
    "성별",
    "운동시작일",
    "운동종료일",
    "락커사용여부",
    "락커번호",
    "운동시작계기",
    "운동하면서바라는점",
    "특이사항",
    "운동시간대",
    "주소기타정보"
)

private fun buildMembersCsv(members: List<Member>): String {
    val rows = mutableListOf(memberCsvHeaders)
    members.forEach { member ->
        rows += listOf(
            member.photoUri,
            member.name,
            member.birthDate,
            member.age.toString(),
            member.phone,
            member.emergencyName,
            member.emergencyPhone,
            member.job,
            member.school,
            member.gender,
            member.startDate,
            member.endDate,
            if (member.usesLocker) "Y" else "N",
            member.lockerNumber,
            member.motivation,
            member.goals,
            member.notes,
            member.workoutTime,
            member.address
        )
    }
    return rows.joinToString("\n") { row -> row.joinToString(",") { csvEscape(it) } }
}

private fun parseMembersCsv(csv: String): List<Member> {
    val rows = parseCsvRows(csv)
    val header = rows.firstOrNull().orEmpty()
    val hasAgeColumn = header.getOrNull(3) == "만나이"
    fun List<String>.cell(indexWithAge: Int, indexWithoutAge: Int): String =
        getOrElse(if (hasAgeColumn) indexWithAge else indexWithoutAge) { "" }
    return rows
        .drop(1)
        .filter { row -> row.any { it.isNotBlank() } }
        .map { row ->
            val birthDate = row.getOrElse(2) { "" }
            Member(
                photoUri = row.getOrElse(0) { "" },
                name = row.getOrElse(1) { "" },
                birthDate = birthDate,
                age = (if (hasAgeColumn) row.getOrElse(3) { "" }.toIntOrNull() else null)
                    ?: calculateAge(birthDate)
                    ?: 0,
                phone = row.cell(4, 3),
                emergencyName = row.cell(5, 4),
                emergencyPhone = row.cell(6, 5),
                job = row.cell(7, 6),
                school = row.cell(8, 7),
                gender = row.cell(9, 8).ifBlank { "남" },
                startDate = row.cell(10, 9),
                endDate = row.cell(11, 10),
                usesLocker = row.cell(12, 11).equals("Y", ignoreCase = true),
                lockerNumber = row.cell(13, 12),
                motivation = row.cell(14, 13),
                goals = row.cell(15, 14),
                notes = row.cell(16, 15),
                workoutTime = row.cell(17, 16),
                address = row.cell(18, 17)
            )
        }
}

private fun csvEscape(value: String): String {
    val escaped = value.replace("\"", "\"\"")
    return if (escaped.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"$escaped\""
    } else {
        escaped
    }
}

private fun parseCsvRows(csv: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val cell = StringBuilder()
    var inQuotes = false
    var index = 0
    while (index < csv.length) {
        val char = csv[index]
        when {
            char == '"' && inQuotes && index + 1 < csv.length && csv[index + 1] == '"' -> {
                cell.append('"')
                index++
            }
            char == '"' -> inQuotes = !inQuotes
            char == ',' && !inQuotes -> {
                row += cell.toString()
                cell.clear()
            }
            (char == '\n' || char == '\r') && !inQuotes -> {
                if (char == '\r' && index + 1 < csv.length && csv[index + 1] == '\n') index++
                row += cell.toString()
                cell.clear()
                rows += row.toList()
                row.clear()
            }
            else -> cell.append(char)
        }
        index++
    }
    row += cell.toString()
    if (row.any { it.isNotBlank() }) rows += row
    return rows
}

@Composable
private fun HoldDialog(
    currentEndDate: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var holdStart by remember { mutableStateOf(LocalDate.now().toString()) }
    var holdEnd by remember { mutableStateOf(LocalDate.now().toString()) }
    var error by remember { mutableStateOf("") }
    val holdPreview = holdExtensionPreview(holdStart, holdEnd)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("휴식 기간 입력") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("입력한 휴식 기간만큼 만료일자가 늘어납니다.")
                DateFieldLine("홀딩 시작일", holdStart) {
                    holdStart = it
                    error = ""
                }
                DateFieldLine("홀딩 종료일", holdEnd) {
                    holdEnd = it
                    error = ""
                }
                Text(
                    text = holdPreview,
                    fontWeight = FontWeight.SemiBold,
                    color = if (holdPreview.startsWith("총")) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val start = runCatching { LocalDate.parse(holdStart.trim()) }.getOrNull()
                val end = runCatching { LocalDate.parse(holdEnd.trim()) }.getOrNull()
                val membershipEnd = runCatching { LocalDate.parse(currentEndDate.trim()) }.getOrNull()
                error = when {
                    start == null || end == null || membershipEnd == null -> "날짜는 YYYY-MM-DD 형식으로 입력해주세요."
                    end.isBefore(start) -> "종료일은 시작일보다 빠를 수 없습니다."
                    else -> {
                        val holdDays = ChronoUnit.DAYS.between(start, end) + 1
                        onApply(membershipEnd.plusDays(holdDays).toString())
                        ""
                    }
                }
            }) {
                Text("적용")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

private fun holdExtensionPreview(startValue: String, endValue: String): String {
    val start = parseDateOrNull(startValue)
    val end = parseDateOrNull(endValue)
    return when {
        start == null || end == null -> "휴식 기간을 선택하면 연장 일수가 표시됩니다."
        end.isBefore(start) -> "종료일은 시작일보다 빠를 수 없습니다."
        else -> {
            val holdDays = ChronoUnit.DAYS.between(start, end) + 1
            "총 ${holdDays}일 연장됩니다."
        }
    }
}

@Composable
private fun ExtraDaysDialog(
    currentEndDate: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var daysText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val currentEnd = parseDateOrNull(currentEndDate)
    val days = daysText.toIntOrNull()
    val preview = when {
        currentEnd == null -> "현재 만료일이 올바르지 않습니다."
        days == null || days <= 0 -> "추가할 일수를 입력해주세요."
        else -> "만료일이 ${currentEnd.plusDays(days.toLong())}로 변경됩니다."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("추가 기간 적용") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("현재 만료일: $currentEndDate")
                OutlinedTextField(
                    value = daysText,
                    onValueChange = {
                        daysText = it.filter { char -> char.isDigit() }.take(4)
                        error = ""
                    },
                    label = { Text("추가 일수") },
                    suffix = { Text("일") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = preview,
                    fontWeight = FontWeight.SemiBold,
                    color = if (currentEnd != null && days != null && days > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                )
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val validEnd = parseDateOrNull(currentEndDate)
                val validDays = daysText.toIntOrNull()
                when {
                    validEnd == null -> error = "현재 만료일이 YYYY-MM-DD 형식이어야 합니다."
                    validDays == null || validDays <= 0 -> error = "추가 일수는 1일 이상 입력해주세요."
                    else -> onApply(validEnd.plusDays(validDays.toLong()).toString())
                }
            }) {
                Text("적용")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

@Composable
private fun PasswordDialog(
    viewModel: SugarViewModel,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("비밀번호 확인") },
        text = {
            Column {
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        error = false
                    },
                    label = { Text("비밀번호") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = error,
                    singleLine = true
                )
                if (error) Text("비밀번호가 일치하지 않습니다.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (viewModel.verifyPassword(password)) onSuccess() else error = true
            }) { Text("확인") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

@Composable
private fun WorkoutScreen(viewModel: SugarViewModel) {
    val combinations by viewModel.combinations.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            PageHeader("운동 콤비네이션", "오른쪽 아래 + 버튼으로 오늘의 조합을 기록합니다.")
        }
        if (combinations.isEmpty()) {
            item {
                EmptyState("등록한 콤비네이션이 없습니다.", "+ 버튼으로 첫 운동 조합을 등록해보세요.")
            }
        } else {
            items(combinations, key = { it.id }) { combination ->
                Card(
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(combination.date, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(combination.content)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarScreen(viewModel: SugarViewModel) {
    val members by viewModel.members.collectAsState()
    var visibleMonth by remember { mutableStateOf(YearMonth.now()) }
    val expiryDates = members.mapNotNull { parseDateOrNull(it.endDate) }.toSet()
    val today = LocalDate.now()
    val firstDay = visibleMonth.atDay(1)
    val leadingBlankCount = firstDay.dayOfWeek.value % 7
    val calendarCells = List(leadingBlankCount) { null } +
        (1..visibleMonth.lengthOfMonth()).map { visibleMonth.atDay(it) }
    val rows = calendarCells.chunked(7)

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PageHeader("캘린더", "간단한 날짜 확인용 달력입니다.")
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(8.dp),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("이전") }
                    Text(
                        "${visibleMonth.year}년 ${visibleMonth.monthValue}월",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("다음") }
                }
                Row(Modifier.fillMaxWidth()) {
                    listOf("일", "월", "화", "수", "목", "금", "토").forEach { day ->
                        Text(
                            day,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = if (day == "일") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                rows.forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        week.forEach { date ->
                            CalendarDayCell(
                                date = date,
                                isToday = date == today,
                                hasExpiry = date != null && expiryDates.contains(date),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(7 - week.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Text(
                    "골드 표시: 만료일이 등록된 날짜",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate?,
    isToday: Boolean,
    hasExpiry: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    val backgroundColor = when {
        date == null -> Color.Transparent
        hasExpiry -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent
    Surface(
        modifier = modifier.height(54.dp).border(1.dp, borderColor, shape),
        color = backgroundColor,
        shape = shape
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (date != null) {
                Text(
                    date.dayOfMonth.toString(),
                    textAlign = TextAlign.Center,
                    fontWeight = if (isToday || hasExpiry) FontWeight.Bold else FontWeight.Normal,
                    color = if (hasExpiry) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CombinationDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("콤비네이션 등록") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("텍스트 입력") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = { Button(onClick = { onSave(text) }, enabled = text.isNotBlank()) { Text("등록") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

@Composable
private fun SettingsScreen(viewModel: SugarViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var reminderDays by remember { mutableStateOf(viewModel.expiryReminderDays().toString()) }
    var reminderResult by remember { mutableStateOf("") }
    var pendingBackupCsv by remember { mutableStateOf("") }
    var pendingBackupFileName by remember { mutableStateOf("sugar_boxing_members.csv") }
    var backupResult by remember { mutableStateOf("") }
    var bulkImportDialogMessage by remember { mutableStateOf("") }
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null && pendingBackupCsv.isNotBlank()) {
            scope.launch {
                viewModel.setLoading("백업 파일을 저장하는 중입니다.")
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write("\uFEFF".toByteArray(Charsets.UTF_8))
                            stream.write(pendingBackupCsv.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    backupResult = "백업 CSV 파일을 생성했습니다."
                }.onFailure {
                    backupResult = "백업 파일 생성에 실패했습니다."
                }
                viewModel.clearLoading()
                pendingBackupCsv = ""
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                viewModel.setLoading("CSV 파일을 읽는 중입니다.")
                val csv = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.readBytes().toString(Charsets.UTF_8).removePrefix("\uFEFF")
                        }.orEmpty()
                    }
                }.getOrDefault("")
                viewModel.clearLoading()
                if (csv.isBlank()) {
                    backupResult = "CSV 파일을 읽지 못했습니다."
                    bulkImportDialogMessage = "CSV 파일을 읽지 못했습니다."
                } else {
                    viewModel.importMembersCsv(csv) { count ->
                        backupResult = if (count > 0) {
                            "${count}명의 회원을 대량 등록했습니다."
                        } else {
                            "대량 등록에 실패했거나 등록할 회원이 없습니다."
                        }
                        bulkImportDialogMessage = backupResult
                    }
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PageHeader("설정", "알림 기간과 회원 정보 열람 비밀번호를 관리합니다.")
        FormSection("백업 및 대량 등록") {
            Text("백업 CSV의 1행에는 회원 정보 항목명이 표시됩니다.", color = MaterialTheme.colorScheme.secondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    shape = RoundedCornerShape(8.dp),
                    onClick = {
                        scope.launch {
                            pendingBackupCsv = viewModel.exportMembersCsv()
                            pendingBackupFileName = "sugar_boxing_members.csv"
                            backupLauncher.launch(pendingBackupFileName)
                        }
                    }
                ) {
                    Text("백업 CSV 생성")
                }
                OutlinedButton(
                    shape = RoundedCornerShape(8.dp),
                    onClick = {
                        scope.launch {
                            pendingBackupCsv = viewModel.exportMemberTemplateCsv()
                            pendingBackupFileName = "sugar_boxing_member_template.csv"
                            backupLauncher.launch(pendingBackupFileName)
                        }
                    }
                ) {
                    Text("대량 등록 양식 생성")
                }
                OutlinedButton(
                    shape = RoundedCornerShape(8.dp),
                    onClick = { importLauncher.launch(arrayOf("text/*", "text/csv", "application/csv")) }
                ) {
                    Text("CSV 대량 등록")
                }
            }
            if (backupResult.isNotBlank()) Text(backupResult, fontWeight = FontWeight.SemiBold)
        }
        FormSection("만료 알림") {
            Text("만료일이 설정한 기간 안에 들어오면 로컬 알림으로 알려줍니다.", color = MaterialTheme.colorScheme.secondary)
            OutlinedTextField(
                value = reminderDays,
                onValueChange = { value ->
                    reminderDays = value.filter { it.isDigit() }.take(3)
                    reminderResult = ""
                },
                label = { Text("만료 알림 기간") },
                suffix = { Text("일 전") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 7, 14, 30).forEach { days ->
                    OutlinedButton(
                        shape = RoundedCornerShape(8.dp),
                        onClick = {
                            reminderDays = days.toString()
                            reminderResult = ""
                        }
                    ) {
                        Text("${days}일")
                    }
                }
            }
            Button(
                shape = RoundedCornerShape(8.dp),
                onClick = {
                    val days = reminderDays.toIntOrNull()
                    reminderResult = when {
                        days == null -> "알림 기간을 숫자로 입력해주세요."
                        viewModel.saveExpiryReminderDays(days) -> "${days}일 이내 만료 회원을 알림으로 받습니다."
                        else -> "알림 기간은 0일부터 365일 사이로 입력해주세요."
                    }
                }
            ) {
                Text("알림 기간 저장")
            }
            if (reminderResult.isNotBlank()) Text(reminderResult, fontWeight = FontWeight.SemiBold)
        }
        FormSection("비밀번호 변경") {
            Text("초기 비밀번호는 0000입니다.", color = MaterialTheme.colorScheme.secondary)
            OutlinedTextField(
                value = current,
                onValueChange = { current = it },
                label = { Text("현재 비밀번호") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = next,
                onValueChange = { next = it },
                label = { Text("새 비밀번호") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text("새 비밀번호 확인") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                shape = RoundedCornerShape(8.dp),
                onClick = {
                    result = when {
                        next != confirm -> "새 비밀번호가 서로 다릅니다."
                        viewModel.changePassword(current, next) -> {
                            current = ""
                            next = ""
                            confirm = ""
                            "비밀번호가 변경되었습니다."
                        }
                        else -> "현재 비밀번호를 확인하거나 4자리 이상으로 입력해주세요."
                    }
                }
            ) {
                Text("비밀번호 변경")
            }
            if (result.isNotBlank()) Text(result, fontWeight = FontWeight.SemiBold)
        }
    }
    if (bulkImportDialogMessage.isNotBlank()) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("대량 등록 결과") },
            text = { Text(bulkImportDialogMessage) },
            confirmButton = {
                Button(onClick = { bulkImportDialogMessage = "" }) {
                    Text("확인")
                }
            }
        )
    }
}
