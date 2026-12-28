package ru.virtualchat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ChatMessage(
    val id: Long,
    val text: String,
    val fromMe: Boolean,
    val time: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VirtualChatApp() }
    }
}

@Composable
private fun VirtualChatApp() {
    val messages = remember {
        mutableStateListOf(
            ChatMessage(1, "Привет! Это демонстрационный виртуальный персонаж.", false, "12:04"),
            ChatMessage(2, "Пока здесь тестовый интерфейс?", true, "12:05"),
            ChatMessage(3, "Да. Позже подключим ИИ и отдельную память диалога.", false, "12:05")
        )
    }
    var draft by remember { mutableStateOf("") }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF287FC1),
            background = Color(0xFFE9EFF4),
            surface = Color.White
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFFE9EFF4))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF287FC1))
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = Color.White)
                Spacer(Modifier.width(14.dp))
                Box(
                    Modifier.size(42.dp).background(Color(0xFFD8EAF7), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("В", color = Color(0xFF246A9C), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Виртуальный собеседник", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("ИИ-персонаж · демонстрация", color = Color(0xFFDCEEFF), fontSize = 12.sp)
                }
                Icon(Icons.Default.MoreVert, contentDescription = "Меню", tint = Color.White)
            }

            Surface(
                color = Color(0xFFFFF3D6),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Это виртуальный персонаж, а не реальный человек.",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    fontSize = 12.sp,
                    color = Color(0xFF70551B)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageBubble(message)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFFE9EFF4))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { /* Media picker will be added in the next iteration. */ }) {
                    Icon(Icons.Default.AttachFile, contentDescription = "Вложения", tint = Color.Gray)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Сообщение") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4
                )
                IconButton(
                    onClick = {
                        val value = draft.trim()
                        if (value.isNotEmpty()) {
                            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                            messages.add(ChatMessage(System.currentTimeMillis(), value, true, time))
                            draft = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Отправить", tint = Color(0xFF287FC1))
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.widthIn(max = 300.dp)
                .background(
                    if (message.fromMe) Color(0xFFD8F4D0) else Color.White,
                    RoundedCornerShape(16.dp)
                )
                .padding(start = 12.dp, top = 8.dp, end = 10.dp, bottom = 6.dp)
        ) {
            Text(message.text, color = Color(0xFF17212B), fontSize = 15.sp)
            Text(
                message.time,
                modifier = Modifier.align(Alignment.End).padding(top = 3.dp),
                color = Color(0xFF71808D),
                fontSize = 10.sp
            )
        }
    }
}
