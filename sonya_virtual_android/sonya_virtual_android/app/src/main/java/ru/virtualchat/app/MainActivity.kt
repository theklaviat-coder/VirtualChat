package ru.virtualchat.app

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class ChatMessage(
    val id: Long,
    val text: String,
    val fromMe: Boolean,
    val time: String
)

private val httpClient = OkHttpClient.Builder()
    .callTimeout(60, TimeUnit.SECONDS)
    .build()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VirtualChatApp(this) }
    }
}

@Composable
private fun VirtualChatApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("virtualchat", Context.MODE_PRIVATE) }
    var displayName by remember { mutableStateOf(prefs.getString("display_name", "Соня") ?: "Соня") }
    var avatarUri by remember { mutableStateOf(prefs.getString("avatar_uri", null)) }
    var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
    var wallpaper by remember { mutableIntStateOf(prefs.getInt("wallpaper", 0)) }
    var initiate by remember { mutableStateOf(prefs.getBoolean("initiate", true)) }
    var endpoint by remember { mutableStateOf(prefs.getString("ai_endpoint", "http://127.0.0.1:8080/v1/chat/completions") ?: "http://127.0.0.1:8080/v1/chat/completions") }
    var accessToken by remember { mutableStateOf(prefs.getString("app_token", "") ?: "") }
    var settingsOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var isTyping by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("ИИ не подключён") }
    val scope = rememberCoroutineScope()

    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            val saved = prefs.getString("chat_messages", "[]") ?: "[]"
            try {
                val arr = JSONArray(saved)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(ChatMessage(o.getLong("id"), o.getString("text"), o.getBoolean("fromMe"), o.getString("time")))
                }
            } catch (_: Exception) { clear() }
            if (isEmpty()) {
                add(ChatMessage(1, "Привет! Я виртуальный ИИ-персонаж. Подключи сервер в настройках, чтобы я могла отвечать.", false, nowTime()))
            }
        }
    }

    fun persistMessages() {
        val arr = JSONArray()
        messages.forEach { m ->
            arr.put(JSONObject().put("id", m.id).put("text", m.text).put("fromMe", m.fromMe).put("time", m.time))
        }
        prefs.edit().putString("chat_messages", arr.toString()).apply()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            avatarUri = uri.toString()
            prefs.edit().putString("avatar_uri", avatarUri).apply()
        }
    }

    val wallpaperColors = listOf(
        Color(0xFFE9EFF4), Color(0xFFF7E9ED), Color(0xFFE9F2E6),
        Color(0xFFF2EEDF), Color(0xFFE8E8F7)
    )
    val wallpaperColor = wallpaperColors[wallpaper.coerceIn(wallpaperColors.indices)]

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme(
            primary = Color(0xFF76B7E8),
            background = Color(0xFF111820),
            surface = Color(0xFF1B2733),
            onSurface = Color(0xFFE7EDF3)
        ) else lightColorScheme(
            primary = Color(0xFF287FC1),
            background = wallpaperColor,
            surface = Color.White
        )
    ) {
        if (settingsOpen) {
            SettingsScreen(
                displayName = displayName,
                onNameChange = {
                    displayName = it
                    prefs.edit().putString("display_name", it).apply()
                },
                avatarUri = avatarUri,
                onChooseAvatar = { picker.launch("image/*") },
                darkMode = darkMode,
                onDarkModeChange = {
                    darkMode = it
                    prefs.edit().putBoolean("dark_mode", it).apply()
                },
                wallpaper = wallpaper,
                onWallpaperChange = {
                    wallpaper = it
                    prefs.edit().putInt("wallpaper", it).apply()
                },
                initiate = initiate,
                onInitiateChange = {
                    initiate = it
                    prefs.edit().putBoolean("initiate", it).apply()
                },
                endpoint = endpoint,
                onEndpointChange = {
                    endpoint = it
                    prefs.edit().putString("ai_endpoint", it).apply()
                },
                accessToken = accessToken,
                onAccessTokenChange = {
                    accessToken = it
                    prefs.edit().putString("app_token", it).apply()
                },
                onBack = { settingsOpen = false }
            )
        } else {
            Column(Modifier.fillMaxSize().background(if (darkMode) Color(0xFF111820) else wallpaperColor)) {
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF287FC1)).padding(horizontal = 10.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Avatar(avatarUri, displayName, 42)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(displayName.ifBlank { "Виртуальный персонаж" }, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(if (endpoint.isBlank()) "ИИ не подключён" else "Виртуальный ИИ-персонаж", color = Color(0xFFDCEEFF), fontSize = 12.sp)
                    }
                    IconButton(onClick = { settingsOpen = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Настройки", tint = Color.White)
                    }
                }
                Surface(color = if (darkMode) Color(0xFF3B3422) else Color(0xFFFFF3D6)) {
                    Text(
                        "Это виртуальный персонаж, а не реальный человек.",
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        fontSize = 12.sp,
                        color = if (darkMode) Color(0xFFFFE4A8) else Color(0xFF70551B)
                    )
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.fromMe) Arrangement.End else Arrangement.Start) {
                            Column(
                                Modifier.widthIn(max = 300.dp).background(
                                    if (msg.fromMe) {
                                        if (darkMode) Color(0xFF244C3A) else Color(0xFFD8F4D0)
                                    } else {
                                        if (darkMode) Color(0xFF263442) else Color.White
                                    },
                                    RoundedCornerShape(16.dp)
                                ).padding(start = 12.dp, top = 8.dp, end = 10.dp, bottom = 6.dp)
                            ) {
                                Text(msg.text, color = if (darkMode) Color(0xFFE7EDF3) else Color(0xFF17212B), fontSize = 15.sp)
                                Text(msg.time, Modifier.align(Alignment.End).padding(top = 3.dp), color = Color.Gray, fontSize = 10.sp)
                            }
                        }
                    }
                    if (isTyping) {
                        item {
                            Text("$displayName печатает…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
                if (statusText.isNotBlank()) {
                    Text(statusText, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
                Row(
                    Modifier.fillMaxWidth().background(if (darkMode) Color(0xFF1B2733) else Color(0xFFE9EFF4)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        modifier = Modifier.weight(1f), placeholder = { Text("Сообщение") },
                        shape = RoundedCornerShape(24.dp), maxLines = 4
                    )
                    IconButton(
                        enabled = draft.isNotBlank() && !isTyping,
                        onClick = {
                            val value = draft.trim()
                            if (value.isNotEmpty()) {
                                messages.add(ChatMessage(System.currentTimeMillis(), value, true, nowTime()))
                                draft = ""
                                persistMessages()
                                val endpointSnapshot = endpoint.trim()
                                val tokenSnapshot = accessToken.trim()
                                if (endpointSnapshot.isBlank()) {
                                    statusText = "Укажи локальный адрес ИИ в настройках."
                                } else {
                                    isTyping = true
                                    statusText = "Отправляю сообщение…"
                                    scope.launch {
                                        val reply = withContext(Dispatchers.IO) {
                                            requestAiReply(endpointSnapshot, tokenSnapshot, displayName, messages.toList())
                                        }
                                        if (reply.isSuccess) {
                                            messages.add(ChatMessage(System.currentTimeMillis(), reply.getOrThrow(), false, nowTime()))
                                            statusText = "Ответ получен"
                                        } else {
                                            statusText = "Не удалось получить ответ: ${reply.exceptionOrNull()?.message ?: "ошибка соединения"}"
                                        }
                                        isTyping = false
                                        persistMessages()
                                    }
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Отправить", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

private fun nowTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun requestAiReply(
    endpoint: String,
    token: String,
    characterName: String,
    history: List<ChatMessage>
): Result<String> = runCatching {
    val input = JSONArray()
    input.put(
        JSONObject()
            .put("role", "system")
            .put("content", "Ты — виртуальный ИИ-персонаж по имени \"$characterName\". Ты не являешься реальным человеком. Общайся естественно и по-русски, тепло и ненавязчиво. Не выдумывай общие воспоминания; опирайся на переданную историю.")
    )
    history.takeLast(24).forEach { message ->
        input.put(JSONObject()
            .put("role", if (message.fromMe) "user" else "assistant")
            .put("content", message.text))
    }
    val payload = JSONObject()
        .put("messages", input)
        .put("temperature", 0.8)
        .put("max_tokens", 400)
    val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    val requestBuilder = Request.Builder()
        .url(endpoint)
        .addHeader("Content-Type", "application/json")
        .post(body)
    if (token.isNotBlank()) requestBuilder.addHeader("Authorization", "Bearer $token")
    httpClient.newCall(requestBuilder.build()).execute().use { response ->
        val responseText = response.body?.string().orEmpty()
        if (!response.isSuccessful) error("HTTP ${response.code}: ${responseText.take(180)}")
        val reply = JSONObject(responseText).optJSONArray("choices")
            ?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
        if (reply.isBlank()) error("Пустой ответ модели")
        reply.trim()
    }
}

@Composable
private fun Avatar(uri: String?, name: String, size: Int) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Color(0xFFD8EAF7)), contentAlignment = Alignment.Center) {
        if (uri != null) {
            AsyncImage(model = uri, contentDescription = "Аватар", modifier = Modifier.fillMaxSize())
        } else {
            Text(name.firstOrNull()?.uppercase() ?: "В", color = Color(0xFF246A9C), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingsScreen(
    displayName: String,
    onNameChange: (String) -> Unit,
    avatarUri: String?,
    onChooseAvatar: () -> Unit,
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    wallpaper: Int,
    onWallpaperChange: (Int) -> Unit,
    initiate: Boolean,
    onInitiateChange: (Boolean) -> Unit,
    endpoint: String,
    onEndpointChange: (String) -> Unit,
    accessToken: String,
    onAccessTokenChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val options = listOf(Color(0xFFE9EFF4), Color(0xFFF7E9ED), Color(0xFFE9F2E6), Color(0xFFF2EEDF), Color(0xFFE8E8F7))
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF287FC1)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = Color.White) }
            Text("Настройки чата", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(avatarUri, displayName, 60)
                Button(onClick = onChooseAvatar) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Выбрать аватар")
                }
            }
            Text("Имя персонажа", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = displayName, onValueChange = onNameChange, modifier = Modifier.fillMaxWidth(), singleLine = true)
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Тёмная тема")
                Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
            }
            Text("Обои чата")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { index, color ->
                    Box(Modifier.size(38.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                        RadioButton(selected = wallpaper == index, onClick = { onWallpaperChange(index) })
                    }
                }
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Виртуальный персонаж иногда пишет первым", fontWeight = FontWeight.SemiBold)
                    Text("Автоматические сообщения и уведомления добавим отдельным этапом.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = initiate, onCheckedChange = onInitiateChange)
            }
            HorizontalDivider()
            Text("Локальная ИИ-модель (Termux)", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = endpoint,
                onValueChange = onEndpointChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Адрес локальной модели") },
                placeholder = { Text("http://127.0.0.1:8080/v1/chat/completions") },
                singleLine = true
            )
            OutlinedTextField(
                value = accessToken,
                onValueChange = onAccessTokenChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Код доступа к серверу") },
                singleLine = true
            )
            Text(
                "Запусти llama-server в Termux. Код доступа для локальной модели не нужен.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }
}
