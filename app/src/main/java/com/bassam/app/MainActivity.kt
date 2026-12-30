package com.bassam.app

import android.content.Context
import android.Manifest
import android.content.Intent
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.app.DownloadManager
import android.graphics.BitmapFactory
import android.os.Environment
import android.os.Build
import android.util.Base64
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.IconButton
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.util.Locale
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
private enum class ThemeChoice(
    val title: String,
    val accent: Color,
    val background: Color,
    val panel: Color,
    val userBubble: Color
) {
    Blue("أزرق", Color(0xFF7AA7FF), Color(0xFF101522), Color(0xFF192235), Color(0xFF263D65)),
    Purple("بنفسجي", Color(0xFFC09BFF), Color(0xFF15121D), Color(0xFF241D30), Color(0xFF493566)),
    Green("أخضر", Color(0xFF75D6A0), Color(0xFF101A18), Color(0xFF1A2925), Color(0xFF245C49)),
    Orange("برتقالي", Color(0xFFFFB36B), Color(0xFF1D1611), Color(0xFF2D241D), Color(0xFF68472E))
}

private data class ChatMessage(val role: String, val text: String)
private data class InstalledApp(val name: String, val packageName: String)

private enum class PetMood(val title: String) {
    Happy("سعيد"),
    Curious("فضولي"),
    Sleepy("نعسان"),
    Excited("متحمس")
}

private data class PetState(
    val happiness: Int = 82,
    val hunger: Int = 68,
    val energy: Int = 74,
    val mood: PetMood = PetMood.Curious
)

private data class ChatSettings(
    val endpoint: String = "",
    val model: String = "",
    val modelUrl: String = ""
)

private data class ChatAttachment(
    val uri: Uri,
    val name: String,
    val mimeType: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("bassam_ai", MODE_PRIVATE)
        setContent {
            BassamApp(
                loadMessages = { readMessages(preferences.getString("messages", "[]").orEmpty()) },
                saveMessages = { preferences.edit().putString("messages", writeMessages(it)).apply() },
                loadModelName = { preferences.getString("model_file_name", "").orEmpty() },
                saveModelName = { preferences.edit().putString("model_file_name", it).apply() },
                loadTheme = {
                    ThemeChoice.values().firstOrNull {
                        it.name == preferences.getString("theme", ThemeChoice.Blue.name)
                    } ?: ThemeChoice.Blue
                },
                saveTheme = { preferences.edit().putString("theme", it.name).apply() },
                loadSettings = {
                    ChatSettings(
                        endpoint = preferences.getString("endpoint", "").orEmpty(),
                        model = preferences.getString("model", "").orEmpty(),
                        modelUrl = preferences.getString("model_url", "").orEmpty()
                    )
                },
                saveSettings = { settings ->
                    preferences.edit()
                        .putString("endpoint", settings.endpoint)
                        .putString("model", settings.model)
                        .putString("model_url", settings.modelUrl)
                        .apply()
                }
            )
        }
    }
}

@Composable
private fun BassamApp(
    loadMessages: () -> List<ChatMessage>,
    saveMessages: (List<ChatMessage>) -> Unit,
    loadModelName: () -> String,
    saveModelName: (String) -> Unit,
    loadTheme: () -> ThemeChoice,
    saveTheme: (ThemeChoice) -> Unit,
    loadSettings: () -> ChatSettings,
    saveSettings: (ChatSettings) -> Unit
) {
    var themeChoice by remember { mutableStateOf(loadTheme()) }
    val colors: ColorScheme = darkColorScheme(
        primary = themeChoice.accent,
        background = themeChoice.background,
        surface = themeChoice.panel,
        onPrimary = Color(0xFF081326),
        onBackground = Color.White,
        onSurface = Color.White
    )
    MaterialTheme(colorScheme = colors) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl
        ) {
            ChatScreen(
                loadMessages = loadMessages,
                saveMessages = saveMessages,
                loadModelName = loadModelName,
                saveModelName = saveModelName,
                settings = loadSettings(),
                saveSettings = saveSettings,
                themeChoice = themeChoice,
                saveTheme = {
                    themeChoice = it
                    saveTheme(it)
                }
            )
        }
    }
}

@Composable
private fun ChatScreen(
    loadMessages: () -> List<ChatMessage>,
    saveMessages: (List<ChatMessage>) -> Unit,
    loadModelName: () -> String,
    saveModelName: (String) -> Unit,
    settings: ChatSettings,
    saveSettings: (ChatSettings) -> Unit,
    themeChoice: ThemeChoice,
    saveTheme: (ThemeChoice) -> Unit
) {
    var messages by remember { mutableStateOf(loadMessages()) }
    var settings by remember { mutableStateOf(settings) }
    var modelFileName by remember { mutableStateOf(loadModelName()) }
    var draft by rememberSaveable { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showAppsScreen by remember { mutableStateOf(false) }
    var showPetScreen by remember { mutableStateOf(false) }
    var attachments by remember { mutableStateOf(emptyList<ChatAttachment>()) }
    var installedApps by remember { mutableStateOf(emptyList<InstalledApp>()) }
    var infoDialog by remember { mutableStateOf<String?>(null) }
    var petState by remember { mutableStateOf(PetState()) }
    var petSpeech by remember { mutableStateOf("مرحبًا! أنا كسبر، رفيقك الذكي.") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val textToSpeech = remember(context) { TextToSpeech(context, null) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { textToSpeech.shutdown() }
    }
    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spokenText = matches?.firstOrNull()?.trim()
        if (!spokenText.isNullOrBlank()) {
            petSpeech = spokenText
            textToSpeech.language = Locale("ar")
            textToSpeech.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "pet-repeat")
            submitMessage(
                spokenText,
                messages,
                settings,
                isSending,
                onDraft = { draft = it },
                onMessages = { updated ->
                    messages = updated
                    saveMessages(updated)
                },
                onSending = { isSending = it },
                onError = { error = it },
                scope = scope,
                context = context,
                attachments = attachments,
                onAssistantText = { reply ->
                    petSpeech = reply
                    textToSpeech.language = Locale("ar")
                    textToSpeech.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "pet-ai")
                }
            )
        }
    }
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث مع كسبر...")
            }
            speechLauncher.launch(intent)
        } else {
            infoDialog = "لتفعيل صوت كسبر، اسمح للتطبيق باستخدام الميكروفون."
        }
    }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val listState = rememberLazyListState()
    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val permissionSaved = try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                true
            } catch (_: SecurityException) {
                false
            }
            modelFileName = getDisplayName(context, uri)
            saveModelName(modelFileName)
            infoDialog = if (permissionSaved) {
                "تم اختيار الملف \"$modelFileName\". تشغيل النموذج محليًا يتطلب إضافة محرك متوافق مع صيغة الملف."
            } else {
                "تم اختيار الملف \"$modelFileName\" لكن تعذر حفظ إذن الوصول إليه بعد إغلاق التطبيق."
            }
        }
    }
    val shareFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) shareFile(context, uri)
    }
    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val picked = uris.mapNotNull { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Some document providers do not offer persistable grants.
            }
            val mime = context.contentResolver.getType(uri) ?: "*/*"
            if (!mime.startsWith("image/") && !mime.startsWith("video/")) null
            else ChatAttachment(
                uri = uri,
                name = getDisplayName(context, uri),
                mimeType = mime
            )
        }
        attachments = (attachments + picked).distinctBy { it.uri }
    }
    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) {
            mediaPicker.launch(arrayOf("image/*", "video/*"))
        } else {
            infoDialog = "إذن عرض الصور والفيديو ليس متاحًا؛ يمكنك اختيار مرفقات أخرى من تطبيق الملفات."
        }
    }

    LaunchedEffect(messages.size, isSending) {
        val lastIndex = messages.lastIndex + if (isSending) 1 else 0
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.fillMaxWidth(0.88f),
                drawerContainerColor = themeChoice.panel
            ) {
                Text(
                    "BASSAM AI",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                    color = Color.White,
                    fontSize = 22.sp
                )
                DrawerAction.values().forEach { action ->
                    NavigationDrawerItem(
                        label = { Text(action.title) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            when (action) {
                                DrawerAction.Pet -> showPetScreen = true
                                DrawerAction.Connection -> showSettings = true
                                DrawerAction.ModelFile -> modelPicker.launch(arrayOf("*/*"))
                                DrawerAction.Internet -> infoDialog =
                                    if (isInternetAvailable(context)) "الاتصال بالإنترنت متاح."
                                    else "لا يوجد اتصال إنترنت حاليًا."
                                DrawerAction.Phone -> infoDialog =
                                    "ربط الهاتف يحتاج خادم مزامنة وطريقة اقتران آمنة. هذه الوظيفة غير مفعّلة في النموذج الأولي."
                                DrawerAction.Email -> infoDialog =
                                    "ربط حساب بريد يحتاج اختيار مزوّد تسجيل الدخول وإعداد OAuth على الخادم."
                                DrawerAction.Colors -> showThemePicker = true
                                DrawerAction.ShareText -> shareConversation(context, messages)
                                DrawerAction.ShareFile -> shareFilePicker.launch(arrayOf("*/*"))
                                DrawerAction.Media -> {
                                    val permissions = if (Build.VERSION.SDK_INT >= 33)
                                        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                                    else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                                    val allGranted = permissions.all {
                                        context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
                                    }
                                    if (allGranted) mediaPicker.launch(arrayOf("image/*", "video/*"))
                                    else mediaPermissionLauncher.launch(permissions)
                                }
                                DrawerAction.DownloadModel ->
                                    downloadModel(context, settings.modelUrl)
                                        ?.let { infoDialog = "بدأ تنزيل النموذج إلى مجلد التنزيلات." }
                                        ?: run { infoDialog = "أدخل رابط تحميل صحيحًا في إعدادات النموذج." }
                                DrawerAction.Apps -> {
                                    installedApps = loadInstalledApps(context)
                                    showAppsScreen = true
                                }
                                DrawerAction.Updates -> infoDialog =
                                    "سيتم تفعيل التحديثات بعد نشر التطبيق في متجر أو إعداد خادم تحديثات."
                            }
                        },
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }
    ) {
    Surface(modifier = Modifier.fillMaxSize(), color = themeChoice.background) {
        if (showAppsScreen) {
            AppsScreen(
                apps = installedApps,
                themeChoice = themeChoice,
                onBack = { showAppsScreen = false },
                onRefresh = { installedApps = loadInstalledApps(context) },
                onOpenApp = { app ->
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                    if (launchIntent == null) {
                        infoDialog = "تعذر فتح ${app.name}."
                    } else {
                        try {
                            context.startActivity(launchIntent)
                        } catch (_: ActivityNotFoundException) {
                            infoDialog = "التطبيق ${app.name} غير متاح حاليًا."
                        }
                    }
                }
            )
        } else if (showPetScreen) {
            PetWorldScreen(
                petState = petState,
                petSpeech = petSpeech,
                themeChoice = themeChoice,
                onBack = { showPetScreen = false },
                onPetChange = { petState = it },
                onSpeak = { text ->
                    petSpeech = text
                    textToSpeech.language = Locale("ar")
                    textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pet-manual")
                },
                onListen = {
                    if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث مع كسبر...")
                        }
                        speechLauncher.launch(intent)
                    } else {
                        recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            )
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(WindowInsets.statusBars.asPaddingValues())
                .padding(WindowInsets.navigationBars.asPaddingValues())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Text("☰", fontSize = 22.sp, color = Color.White)
                    }
                    Column {
                        Text("BASSAM AI", color = Color.White, fontSize = 23.sp)
                        Text(
                            if (settings.endpoint.isBlank()) "المساعد الذكي" else settings.model.ifBlank { "المساعد الذكي" },
                            color = Color(0xFFAFBBD0),
                            fontSize = 13.sp
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showClearConfirmation = true }) {
                        Text("محادثة جديدة")
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Text("⚙", fontSize = 22.sp, color = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        WelcomeCard(themeChoice)
                    }
                }
                itemsIndexed(messages, key = { index, item -> "$index-${item.role}" }) { _, item ->
                    MessageBubble(item, themeChoice)
                }
                if (isSending) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = themeChoice.accent
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("يفكر...", color = Color(0xFFAFBBD0))
                        }
                    }
                }
            }

            error?.let { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    color = Color(0xFF4A2530),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(message, color = Color.White, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                }
            }

            if (modelFileName.isNotBlank()) {
                Text(
                    "ملف النموذج المختار: $modelFileName",
                    color = Color(0xFFAFBBD0),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            if (attachments.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(attachments, key = { it.uri.toString() }) { attachment ->
                        AttachmentChip(
                            attachment = attachment,
                            onRemove = {
                                attachments = attachments.filterNot { it.uri == attachment.uri }
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                TextButton(
                    onClick = {
                        val permissions = if (Build.VERSION.SDK_INT >= 33)
                            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        val allGranted = permissions.all {
                            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
                        }
                        if (allGranted) mediaPicker.launch(arrayOf("image/*", "video/*"))
                        else mediaPermissionLauncher.launch(permissions)
                    },
                    modifier = Modifier.height(54.dp)
                ) {
                    Text("مرفق")
                }
                Spacer(Modifier.width(4.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("اكتب رسالتك...") },
                    shape = RoundedCornerShape(18.dp),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        val accepted = submitMessage(
                            draft, messages, settings, isSending,
                            onDraft = { draft = it },
                            onMessages = { messages = it; saveMessages(it) },
                            onSending = { isSending = it },
                            onError = { error = it },
                            scope = scope,
                            context = context,
                            attachments = attachments
                        )
                        if (accepted) attachments = emptyList()
                    })
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val accepted = submitMessage(
                            draft, messages, settings, isSending,
                            onDraft = { draft = it },
                            onMessages = { messages = it; saveMessages(it) },
                            onSending = { isSending = it },
                            onError = { error = it },
                            scope = scope,
                            context = context,
                            attachments = attachments
                        )
                        if (accepted) attachments = emptyList()
                    },
                    enabled = (draft.isNotBlank() || attachments.isNotEmpty()) && !isSending,
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("إرسال")
                }
            }
        }
    }
    }

    if (showSettings) {
        SettingsDialog(
            current = settings,
            onDismiss = { showSettings = false },
            onSave = {
                settings = it
                saveSettings(it)
                error = null
                showSettings = false
            }
        )
    }

    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            title = { Text("ألوان التطبيق") },
            text = {
                Column {
                    ThemeChoice.values().forEach { choice ->
                        TextButton(
                            onClick = {
                                saveTheme(choice)
                                showThemePicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (choice == themeChoice) "✓  ${choice.title}" else choice.title,
                                color = choice.accent
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemePicker = false }) { Text("إغلاق") }
            }
        )
    }

    infoDialog?.let { text ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { infoDialog = null }) { Text("حسنًا") }
            }
        )
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("بدء محادثة جديدة") },
            text = { Text("سيتم حذف سجل المحادثة المحفوظ على هذا الجهاز.") },
            confirmButton = {
                TextButton(onClick = {
                    messages = emptyList()
                    saveMessages(messages)
                    error = null
                    showClearConfirmation = false
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) { Text("إلغاء") }
            }
        )
    }
}
}

@Composable
private fun WelcomeCard(themeChoice: ThemeChoice) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(92.dp).background(themeChoice.userBubble, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("🤖", fontSize = 46.sp)
        }
        Spacer(Modifier.height(20.dp))
        Text("مرحباً بك في BASSAM", color = Color.White, fontSize = 21.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "ابدأ محادثة جديدة واكتب ما تريد المساعدة فيه.",
            color = Color(0xFFAFBBD0),
            textAlign = TextAlign.Center,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, themeChoice: ThemeChoice) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f),
            color = if (isUser) themeChoice.userBubble else themeChoice.panel,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 5.dp else 18.dp,
                bottomEnd = if (isUser) 18.dp else 5.dp
            )
        ) {
            Text(
                text = message.text,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                fontSize = 15.sp
            )
        }
    }
}

private enum class DrawerAction(val title: String) {
        Pet("كسبر - الروبوت الذكي"),
        Connection("إعدادات الاتصال والنموذج"),
        Media("صور وفيديو للدردشة"),
        DownloadModel("تحميل نموذج ذكاء اصطناعي"),
        Updates("التحديثات"),
        Internet("حالة الإنترنت"),
        ModelFile("ملفات نماذج الذكاء الاصطناعي"),
        Phone("ربط الهاتف"),
        Email("ربط حساب بريد"),
        Colors("تغيير ألوان التطبيق"),
        ShareText("مشاركة محادثة أو كود"),
        ShareFile("إرسال ملف"),
        Apps("تطبيقاتي وفتح التطبيقات")
}

@Composable
private fun AttachmentChip(
    attachment: ChatAttachment,
    onRemove: () -> Unit
) {
    Surface(
        color = Color(0xFF263D65),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (attachment.mimeType.startsWith("video/")) "فيديو · " else "صورة · ",
                color = Color(0xFFAFBBD0),
                fontSize = 11.sp
            )
            Text(
                text = attachment.name,
                color = Color.White,
                maxLines = 1,
                fontSize = 12.sp,
                modifier = Modifier.widthIn(max = 150.dp)
            )
            TextButton(onClick = onRemove) { Text("×") }
        }
    }
}

@Composable
private fun PetWorldScreen(
    petState: PetState,
    petSpeech: String,
    themeChoice: ThemeChoice,
    onBack: () -> Unit,
    onPetChange: (PetState) -> Unit,
    onSpeak: (String) -> Unit,
    onListen: () -> Unit
) {
    var actionMessage by remember(petState) {
        mutableStateOf(
            when (petState.mood) {
                PetMood.Happy -> "أنا سعيد جدًا وأفهمك!"
                PetMood.Curious -> "ماذا تريد أن نستكشف؟"
                PetMood.Sleepy -> "حان وقت الطاقة الهادئة..."
                PetMood.Excited -> "لنبدأ مغامرة جديدة!"
            }
        )
    }
    var tapPulse by remember { mutableStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "pet-motion")
    val bounce by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pet-bounce"
    )
    val glow by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pet-glow"
    )

    fun changePet(nextMood: PetMood, happinessDelta: Int = 0, hungerDelta: Int = 0, energyDelta: Int = 0) {
        onPetChange(
            PetState(
                happiness = (petState.happiness + happinessDelta).coerceIn(0, 100),
                hunger = (petState.hunger + hungerDelta).coerceIn(0, 100),
                energy = (petState.energy + energyDelta).coerceIn(0, 100),
                mood = nextMood
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(WindowInsets.statusBars.asPaddingValues())
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("رجوع") }
            Column(horizontalAlignment = Alignment.End) {
                Text("كسبر", color = Color.White, fontSize = 22.sp)
                Text(
                    "المزاج: ${petState.mood.title}",
                    color = themeChoice.accent,
                    fontSize = 12.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 4.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            tapPulse = 1f
                            actionMessage = "أحسست بلمسك — هذه لفتة جميلة!"
                            changePet(PetMood.Happy, happinessDelta = 3)
                            onSpeak(actionMessage)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                drawRect(
                    color = Color(0xFF10243A),
                    size = size
                )
                drawRect(
                    color = Color(0xFF173650),
                    topLeft = Offset(0f, h * 0.68f),
                    size = Size(w, h * 0.32f)
                )
                drawCircle(
                    color = Color(0xFF9DC8FF).copy(alpha = glow * 0.18f),
                    radius = w * 0.22f,
                    center = Offset(w * 0.5f, h * 0.34f)
                )

                for (index in 0 until 5) {
                    val starX = w * (0.12f + index * 0.19f)
                    val starY = h * (0.09f + (index % 2) * 0.13f)
                    drawCircle(
                        color = Color(0xFFFFF8C9).copy(alpha = 0.55f + glow * 0.35f),
                        radius = 3.dp.toPx(),
                        center = Offset(starX, starY)
                    )
                }

                val cx = w * 0.5f
                val groundY = h * 0.72f
                val bodyY = groundY - 130.dp.toPx() + bounce

                drawOval(
                    color = Color.Black.copy(alpha = 0.30f),
                    topLeft = Offset(cx - 82.dp.toPx(), groundY - 5.dp.toPx()),
                    size = Size(164.dp.toPx(), 30.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF3A4B64),
                    topLeft = Offset(cx - 78.dp.toPx(), bodyY + 72.dp.toPx()),
                    size = Size(156.dp.toPx(), 118.dp.toPx()),
                    cornerRadius = CornerRadius(38.dp.toPx(), 38.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF7AA7FF),
                    topLeft = Offset(cx - 52.dp.toPx(), bodyY + 92.dp.toPx()),
                    size = Size(104.dp.toPx(), 78.dp.toPx()),
                    cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF5E718F),
                    topLeft = Offset(cx - 72.dp.toPx(), bodyY - 18.dp.toPx()),
                    size = Size(144.dp.toPx(), 112.dp.toPx()),
                    cornerRadius = CornerRadius(42.dp.toPx(), 42.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFFAFCBFA),
                    topLeft = Offset(cx - 54.dp.toPx(), bodyY),
                    size = Size(108.dp.toPx(), 76.dp.toPx()),
                    cornerRadius = CornerRadius(30.dp.toPx(), 30.dp.toPx())
                )

                val eyeY = bodyY + 31.dp.toPx()
                val eyeOffset = if (petState.mood == PetMood.Sleepy) 5.dp.toPx() else 0f
                drawCircle(
                    color = Color(0xFF07111F),
                    radius = 9.dp.toPx(),
                    center = Offset(cx - 24.dp.toPx(), eyeY)
                )
                drawCircle(
                    color = Color(0xFF07111F),
                    radius = 9.dp.toPx(),
                    center = Offset(cx + 24.dp.toPx(), eyeY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = Offset(cx - 21.dp.toPx(), eyeY - eyeOffset)
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = Offset(cx + 27.dp.toPx(), eyeY - eyeOffset)
                )

                drawCircle(
                    color = when (petState.mood) {
                        PetMood.Happy -> Color(0xFF75D6A0)
                        PetMood.Excited -> Color(0xFFFFB36B)
                        PetMood.Sleepy -> Color(0xFFAFBBD0)
                        PetMood.Curious -> themeChoice.accent
                    },
                    radius = 7.dp.toPx(),
                    center = Offset(cx, bodyY + 56.dp.toPx())
                )

                drawRoundRect(
                    color = Color(0xFF263D65),
                    topLeft = Offset(cx - 96.dp.toPx(), groundY - 6.dp.toPx()),
                    size = Size(192.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
                color = Color(0xF0202D44),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    text = actionMessage,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    fontSize = 14.sp
                )
            }
        }

        PetStatusBar("السعادة", petState.happiness, themeChoice.accent)
        PetStatusBar("الشبع", petState.hunger, Color(0xFFFFB36B))
        PetStatusBar("الطاقة", petState.energy, Color(0xFF75D6A0))

        Surface(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            color = Color(0xF0192233),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = petSpeech,
                color = Color.White,
                modifier = Modifier.padding(12.dp),
                maxLines = 3,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PetActionButton(
                text = "طعام",
                modifier = Modifier.weight(1f),
                onClick = {
                    actionMessage = "شكرا! أشعر أن طاقتي تعود."
                    changePet(PetMood.Happy, happinessDelta = 4, hungerDelta = 12, energyDelta = 3)
                    onSpeak(actionMessage)
                }
            )
            PetActionButton(
                text = "لعب",
                modifier = Modifier.weight(1f),
                onClick = {
                    actionMessage = "لنلعب! هذه هي الحركة المفضلة لدي."
                    changePet(PetMood.Excited, happinessDelta = 10, hungerDelta = -3, energyDelta = -6)
                    onSpeak(actionMessage)
                }
            )
            PetActionButton(
                text = "استمع",
                modifier = Modifier.weight(1f),
                onClick = onListen
            )
            PetActionButton(
                text = "كرر",
                modifier = Modifier.weight(1f),
                onClick = { onSpeak(petSpeech) }
            )
        }
    }
}

@Composable
private fun PetStatusBar(label: String, value: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFFD8E2F2), modifier = Modifier.width(62.dp), fontSize = 12.sp)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .background(Color(0xFF29374C), RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value / 100f)
                    .height(8.dp)
                    .background(color, RoundedCornerShape(4.dp))
            )
        }
        Text("$value%", color = Color.White, modifier = Modifier.width(42.dp), fontSize = 11.sp, textAlign = TextAlign.End)
    }
}

@Composable
private fun PetActionButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
    ) {
        Text(text, fontSize = 12.sp)
    }
}

@Composable
private fun AppsScreen(
    apps: List<InstalledApp>,
    themeChoice: ThemeChoice,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenApp: (InstalledApp) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("رجوع") }
                Text("تطبيقاتي", color = Color.White, fontSize = 22.sp)
            }
            TextButton(onClick = onRefresh) { Text("تحديث") }
        }
        Text(
            "افتح تطبيقات الهاتف من داخل BASSAM AI.",
            color = Color(0xFFAFBBD0),
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        if (apps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لم يتم العثور على تطبيقات قابلة للفتح.", color = Color(0xFFAFBBD0))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    AppTile(app, themeChoice, onClick = { onOpenApp(app) })
                }
            }
        }
    }
}

@Composable
private fun AppTile(
    app: InstalledApp,
    themeChoice: ThemeChoice,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = withContext(Dispatchers.IO) { loadAppIcon(context, app.packageName) }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(5.dp).clickable(onClick = onClick),
        color = themeChoice.panel,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val appIcon = icon
            if (appIcon != null) {
                Image(
                    bitmap = appIcon,
                    contentDescription = app.name,
                    modifier = Modifier.size(44.dp)
                )
            } else {
                Box(
                    modifier = Modifier.size(44.dp).background(themeChoice.userBubble, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(app.name.take(1), color = Color.White, fontSize = 20.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = app.name,
                color = Color.White,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Suppress("DEPRECATION")
private fun loadInstalledApps(context: Context): List<InstalledApp> {
    val packageManager = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return packageManager.queryIntentActivities(launcherIntent, 0)
        .mapNotNull { result ->
            val packageName = result.activityInfo?.packageName ?: return@mapNotNull null
            if (packageName == context.packageName) return@mapNotNull null
            InstalledApp(result.loadLabel(packageManager).toString(), packageName)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.name.lowercase() }
}

private fun loadAppIcon(context: Context, packageName: String): ImageBitmap? {
    val icon = try {
        context.packageManager.getApplicationIcon(packageName)
    } catch (_: PackageManager.NameNotFoundException) {
        return null
    }
    val width = icon.intrinsicWidth.coerceAtLeast(1)
    val height = icon.intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    icon.setBounds(0, 0, width, height)
    icon.draw(Canvas(bitmap))
    return bitmap.asImageBitmap()
}

@Composable
private fun SettingsDialog(
    current: ChatSettings,
    onDismiss: () -> Unit,
    onSave: (ChatSettings) -> Unit
) {
    var endpoint by remember(current) { mutableStateOf(current.endpoint) }
    var model by remember(current) { mutableStateOf(current.model) }
    var modelUrl by remember(current) { mutableStateOf(current.modelUrl) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إعداد الاتصال") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "تُرسل المحادثة إلى هذا الخادم. استخدم رابط HTTPS لخادمك المتوافق مع OpenAI، ولا تضع مفتاح API في التطبيق.",
                    color = Color(0xFFAFBBD0),
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it; validationError = null },
                    label = { Text("رابط الخادم") },
                    placeholder = { Text("https://example.com/v1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("اسم النموذج") },
                    placeholder = { Text("اسم النموذج على الخادم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = modelUrl,
                    onValueChange = { modelUrl = it },
                    label = { Text("رابط تحميل النموذج") },
                    placeholder = { Text("https://example.com/model.gguf") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                validationError?.let {
                    Text(it, color = Color(0xFFFF9A9A), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanEndpoint = endpoint.trim().trimEnd('/')
                if (cleanEndpoint.isNotEmpty() && !isSecureEndpoint(cleanEndpoint)) {
                    validationError = "استخدم رابط HTTPS صالحاً."
                } else if (cleanEndpoint.isNotEmpty() && model.isBlank()) {
                    validationError = "أدخل اسم النموذج."
                } else {
                    val cleanModelUrl = modelUrl.trim()
                    if (cleanModelUrl.isNotEmpty() && !isSecureEndpoint(cleanModelUrl)) {
                        validationError = "رابط تحميل النموذج يجب أن يستخدم HTTPS."
                    } else {
                        onSave(ChatSettings(cleanEndpoint, model.trim(), cleanModelUrl))
                    }
                }
            }) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

private fun isSecureEndpoint(value: String): Boolean = try {
    val uri = URI(value)
    uri.scheme.equals("https", ignoreCase = true) &&
        !uri.host.isNullOrBlank() &&
        uri.userInfo == null &&
        uri.query == null &&
        uri.fragment == null
} catch (_: URISyntaxException) {
    false
}

private fun isInternetAvailable(context: Context): Boolean {
    val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivity.activeNetwork ?: return false
    val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private fun getDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
    return uri.lastPathSegment ?: "model-file"
}

private fun shareConversation(context: Context, messages: List<ChatMessage>) {
    val content = messages.joinToString("\n\n") { message ->
        val speaker = if (message.role == "user") "أنا" else "BASSAM AI"
        "$speaker:\n${message.text}"
    }.ifBlank { "محادثة من BASSAM AI" }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(sendIntent, "مشاركة"))
}

private fun shareFile(context: Context, uri: Uri) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = context.contentResolver.getType(uri) ?: "*/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(sendIntent, "إرسال الملف"))
}

private fun encodeImageDataUrl(context: Context, attachment: ChatAttachment): String? {
    return try {
        context.contentResolver.openInputStream(attachment.uri)?.use { stream ->
            val limit = 8 * 1024 * 1024
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                if (total + count > limit) return null
                output.write(buffer, 0, count)
                total += count
            }
            val encoded = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
            "data:${attachment.mimeType};base64,$encoded"
        }
    } catch (_: Exception) {
        null
    }
}

private fun downloadModel(context: Context, modelUrl: String): Long? {
    val cleanUrl = modelUrl.trim()
    if (cleanUrl.isBlank()) return null
    val uri = Uri.parse(cleanUrl)
    if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) return null
    val name = uri.lastPathSegment
        ?.substringAfterLast('/')
        ?.takeIf { it.isNotBlank() }
        ?: "bassam-model.gguf"
    val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val request = DownloadManager.Request(uri)
        .setTitle("تنزيل $safeName")
        .setDescription("تنزيل نموذج ذكاء اصطناعي إلى جهازك")
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
        .setAllowedOverMetered(true)
        .setAllowedOverRoaming(false)
        .setMimeType("application/octet-stream")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    return try {
        manager.enqueue(request)
    } catch (_: Exception) {
        null
    }
}

private fun submitMessage(
    draft: String,
    messages: List<ChatMessage>,
    settings: ChatSettings,
    isSending: Boolean,
    onDraft: (String) -> Unit,
    onMessages: (List<ChatMessage>) -> Unit,
    onSending: (Boolean) -> Unit,
    onError: (String?) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context? = null,
    attachments: List<ChatAttachment> = emptyList(),
    onAssistantText: (String) -> Unit = {}
): Boolean {
    val text = draft.trim()
    if ((text.isEmpty() && attachments.isEmpty()) || isSending) return false
    if (settings.endpoint.isBlank() || settings.model.isBlank()) {
        onError("للاتصال بالمساعد، افتح الإعدادات وأدخل رابط الخادم واسم النموذج. احتفظنا بالمرفقات؛ أعد الإرسال بعد ضبط الاتصال.")
        return false
    }

    val attachmentLabel = if (attachments.isEmpty()) "" else
        "\n[مرفقات: " + attachments.joinToString { "${it.name} (${it.mimeType})" } + "]"

    val updated = messages + ChatMessage("user", text.ifBlank { "راجع المرفقات وأجب عليها." } + attachmentLabel)
    onMessages(updated)
    onDraft("")
    onError(null)
    onSending(true)
    scope.launch {
        try {
            val reply = withContext(Dispatchers.IO) {
                requestAssistantReply(updated, settings, context, attachments)
            }
            onMessages(updated + ChatMessage("assistant", reply))
            onAssistantText(reply)
        } catch (exception: IOException) {
            onError(exception.message ?: "تعذر الاتصال بالخادم. تحقق من الرابط والاتصال بالإنترنت.")
        } catch (exception: org.json.JSONException) {
            onError("استجابة الخادم غير مفهومة. تأكد من توافق واجهته مع OpenAI Chat Completions.")
        } finally {
            onSending(false)
        }
    }
    return true
}

private fun requestAssistantReply(
    messages: List<ChatMessage>,
    settings: ChatSettings,
    context: Context? = null,
    attachments: List<ChatAttachment> = emptyList()
): String {
    val endpoint = URL("${settings.endpoint}/chat/completions")
    val payload = JSONObject()
        .put("model", settings.model)
        .put("messages", JSONArray().apply {
            messages.forEachIndexed { index, message ->
                if (index == messages.lastIndex && message.role == "user" && attachments.isNotEmpty()) {
                    val content = JSONArray()
                    content.put(JSONObject()
                        .put("type", "text")
                        .put("text", message.text))
                    attachments.forEach { attachment ->
                        if (attachment.mimeType.startsWith("image/") && context != null) {
                            val dataUrl = encodeImageDataUrl(context, attachment)
                            if (dataUrl != null) {
                                content.put(JSONObject()
                                    .put("type", "image_url")
                                    .put("image_url", JSONObject().put("url", dataUrl)))
                            }
                        } else if (attachment.mimeType.startsWith("video/")) {
                            content.put(JSONObject()
                                .put("type", "text")
                                .put("text", "مرفق فيديو: ${attachment.name}"))
                        }
                    }
                    put(JSONObject().put("role", message.role).put("content", content))
                } else {
                    put(JSONObject().put("role", message.role).put("content", message.text))
                }
            }
        })

    val connection = endpoint.openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.setRequestProperty("Accept", "application/json")
        connection.outputStream.use { stream ->
            stream.write(payload.toString().toByteArray(Charsets.UTF_8))
        }

        val status = connection.responseCode
        if (status !in 200..299) {
            val details = connection.errorStream
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText().take(400) }
                .orEmpty()
            throw IOException(
                if (details.isBlank()) "أعاد الخادم رمز HTTP $status."
                else "أعاد الخادم HTTP $status: $details"
            )
        }

        val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val content = JSONObject(response)
            .getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .optString("content")
            .trim()
        if (content.isEmpty()) throw IOException("أعاد الخادم رداً فارغاً.")
        return content
    } finally {
        connection.disconnect()
    }
}

private fun readMessages(value: String): List<ChatMessage> = try {
    val stored = JSONArray(value)
    buildList {
        for (index in 0 until stored.length()) {
            val item = stored.optJSONObject(index) ?: continue
            val role = item.optString("role")
            val text = item.optString("text")
            if (role in setOf("user", "assistant") && text.isNotBlank()) {
                add(ChatMessage(role, text))
            }
        }
    }
} catch (_: org.json.JSONException) {
    emptyList()
}

private fun writeMessages(messages: List<ChatMessage>): String =
    JSONArray().apply {
        messages.forEach { item ->
            put(JSONObject().put("role", item.role).put("text", item.text))
        }
    }.toString()
