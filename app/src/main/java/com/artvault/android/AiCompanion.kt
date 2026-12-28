package com.artvault.android

import android.content.Context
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.artvault.android.data.ApiClient
import com.artvault.android.data.CompanionChatMessage
import com.artvault.android.data.CompanionChatRequest
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

private data class CompanionLine(val role: String, val content: String)

private fun companionErrorMessage(code: Int): String = when (code) {
    401 -> "Please sign in again to chat with your companion."
    429, 503 -> "I’m a little busy right now. Please try again in a minute. 🤖"
    502, 504 -> "I couldn’t reach the AI service just now. Please try again shortly."
    else -> "Something went wrong while I was replying (HTTP $code). Please try again."
}

@Composable
internal fun AiCompanionOverlay() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("artvault_ai_companion", Context.MODE_PRIVATE)
    }
    var botName by remember { mutableStateOf(preferences.getString("bot_name", "Ava") ?: "Ava") }
    var messages by remember { mutableStateOf(readCompanionHistory(preferences.getString("history", null))) }
    var draft by remember { mutableStateOf("") }
    var isOpen by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(botName, messages) {
        preferences.edit()
            .putString("bot_name", botName)
            .putString("history", writeCompanionHistory(messages))
            .apply()
    }
    LaunchedEffect(messages.size, sending, isOpen) {
        if (isOpen && messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val pulse = rememberInfiniteTransition(label = "companion-robot-pulse")
    val robotScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "robot-scale"
    )

    Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 22.dp)
                .scale(robotScale)
                .size(62.dp)
                .clickable { isOpen = true },
            shape = CircleShape,
            color = Color(0xFF29292F),
            shadowElevation = 18.dp
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.border(1.dp, Color(0xFFD8D8DC), CircleShape)) {
                Image(painter = painterResource(id = R.drawable.artvault_ai_face), contentDescription = "ArtVault AI companion", modifier = Modifier.size(52.dp))
            }
        }

        if (isOpen) {
        Dialog(
            onDismissRequest = { if (!sending) isOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .heightIn(min = 420.dp, max = 680.dp)
                    .imePadding(),
                color = Color(0xFF111114),
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 28.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(Color(0xFF29292F), CircleShape)
                                .border(1.dp, Color(0xFF77777F), CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Image(painter = painterResource(id = R.drawable.artvault_ai_face), contentDescription = "ArtVault AI companion", modifier = Modifier.size(40.dp)) }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("YOUR AI COMPANION", color = Color(0xFF929298), fontSize = 9.sp, letterSpacing = 1.5.sp)
                            OutlinedTextField(
                                value = botName,
                                onValueChange = { botName = it.take(32) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Give your robot a name") },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                            )
                        }
                        IconButton(onClick = { if (!sending) isOpen = false }) {
                            Text("✕", color = Color(0xFFD8D8DC), fontSize = 20.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Ask about drawing, manga ideas, or using ArtVault.",
                        color = Color(0xFFA8A4AE),
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .fillMaxWidth()
                            .background(Color(0xFF19191E), RoundedCornerShape(18.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (messages.isEmpty()) {
                            item {
                                Text(
                                    "Hey! I'm ${botName.ifBlank { "Ava" }} ✨\nI'm here to help with your creative journey.",
                                    color = Color(0xFFE1E1E5),
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        items(messages) { line ->
                            val fromUser = line.role == "user"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (fromUser) Color(0xFF34343B) else Color(0xFF242429),
                                    shape = RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (fromUser) 16.dp else 4.dp,
                                        bottomEnd = if (fromUser) 4.dp else 16.dp
                                    )
                                ) {
                                    Text(
                                        line.content,
                                        color = Color(0xFFE8E8EC),
                                        fontSize = 13.sp,
                                        modifier = Modifier
                                            .widthInCompanion()
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                        if (sending) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        color = Color(0xFFD8D8DC),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("${botName.ifBlank { "Ava" }} is thinking…", color = Color(0xFFA8A4AE), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it.take(2000) },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Message your companion…") },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (draft.isNotBlank() && !sending) {
                                    val message = draft.trim()
                                    draft = ""
                                    sending = true
                                    val previous = messages.takeLast(12)
                                    messages = messages + CompanionLine("user", message)
                                    scope.launch {
                                        try {
                                            val reply = ApiClient.api.companionChat(
                                                CompanionChatRequest(
                                                    botName = botName.ifBlank { "ArtVault Companion" },
                                                    message = message,
                                                    history = previous.map { CompanionChatMessage(it.role, it.content) }
                                                )
                                            ).reply
                                            messages = messages + CompanionLine("assistant", reply)
                                        } catch (error: HttpException) {
                                            val detail = error.response()?.errorBody()?.string()?.take(180)
                                            messages = messages + CompanionLine(
                                                "assistant",
                                                companionErrorMessage(error.code())
                                            )
                                        } catch (_: IOException) {
                                            messages = messages + CompanionLine("assistant", "Connection issue. Please check your internet and try again.")
                                        } catch (_: Exception) {
                                            messages = messages + CompanionLine("assistant", "Something went wrong. Please try again in a moment.")
                                        } finally {
                                            sending = false
                                        }
                                    }
                                }
                            })
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            enabled = draft.isNotBlank() && !sending,
                            onClick = {
                                val message = draft.trim()
                                draft = ""
                                sending = true
                                val previous = messages.takeLast(12)
                                messages = messages + CompanionLine("user", message)
                                scope.launch {
                                    try {
                                        val reply = ApiClient.api.companionChat(
                                            CompanionChatRequest(
                                                botName = botName.ifBlank { "ArtVault Companion" },
                                                message = message,
                                                history = previous.map { CompanionChatMessage(it.role, it.content) }
                                            )
                                        ).reply
                                        messages = messages + CompanionLine("assistant", reply)
                                    } catch (error: HttpException) {
                                        val detail = error.response()?.errorBody()?.string()?.take(180)
                                        messages = messages + CompanionLine(
                                            "assistant",
                                            companionErrorMessage(error.code())
                                        )
                                    } catch (_: IOException) {
                                        messages = messages + CompanionLine("assistant", "Connection issue. Please check your internet and try again.")
                                    } catch (_: Exception) {
                                        messages = messages + CompanionLine("assistant", "Something went wrong. Please try again in a moment.")
                                    } finally {
                                        sending = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF55555E))
                        ) { Text("SEND") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = messages.isNotEmpty() && !sending,
                            onClick = { messages = emptyList() }
                        ) { Text("CLEAR CHAT", color = Color(0xFFA8A4AE), fontSize = 10.sp) }
                        Text("CHAT HISTORY SAVED ON THIS DEVICE", color = Color(0xFF77777F), fontSize = 8.sp)
                    }
                }
            }
        }
        }
    }
}

private fun readCompanionHistory(raw: String?): List<CompanionLine> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val role = item.optString("role")
                val content = item.optString("content")
                if ((role == "user" || role == "assistant") && content.isNotBlank()) {
                    add(CompanionLine(role, content))
                }
            }
        }.takeLast(60)
    } catch (_: Exception) {
        emptyList()
    }
}

private fun writeCompanionHistory(lines: List<CompanionLine>): String {
    val array = JSONArray()
    lines.takeLast(60).forEach { line ->
        array.put(JSONObject().put("role", line.role).put("content", line.content))
    }
    return array.toString()
}

private fun Modifier.widthInCompanion(): Modifier = this.then(
    Modifier.fillMaxWidth(0.88f)
)
