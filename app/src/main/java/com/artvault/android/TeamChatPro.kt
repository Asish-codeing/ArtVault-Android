package com.artvault.android

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import com.artvault.android.data.TeamItem
import com.artvault.android.data.TeamMessageItem
import kotlinx.coroutines.launch

private val ProBg = Color(0xFF0D0D0F)
private val ProPanel = Color(0xFF141417)
private val ProCard = Color(0xFF1B1B1F)
private val ProMuted = Color(0xFF9999A2)
private val ProText = Color(0xFFF4F4F5)
private val ProPurple = Color(0xFF00F0FF)

@Composable
internal fun TeamChatPro(
    team: TeamItem,
    username: String,
    messages: List<TeamMessageItem>,
    channel: String,
    onChannelChange: (String) -> Unit,
    canSend: Boolean,
    onSend: suspend (String) -> Unit,
    onUploadAttachment: suspend (android.net.Uri, String) -> Unit,
    onToggleReaction: suspend (Long, String) -> Unit,
    onLoadThread: suspend (Long) -> List<TeamMessageItem>,
    onSendThread: suspend (Long, String) -> Unit,
    onNotice: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf("") }
    var expandedMembers by remember { mutableStateOf(false) }
    var threadParent by remember { mutableStateOf<TeamMessageItem?>(null) }
    var threadDraft by remember { mutableStateOf("") }
    var threadReplies by remember { mutableStateOf<List<TeamMessageItem>>(emptyList()) }
    var imageUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var sending by remember { mutableStateOf(false) }
    val channels = listOf("general", "character-designs", "story-script", "wip-feedback", "references")
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { imageUri = it }

    Column(Modifier.fillMaxWidth().padding(top = 14.dp).background(ProBg, RoundedCornerShape(22.dp))) {
        Row(
            Modifier.fillMaxWidth().background(ProPanel, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("TEAM CHAT / STUDIO", color = ProPurple, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
                Text(team.name, color = ProText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Private creative workspace", color = ProMuted, fontSize = 11.sp)
            }
            Surface(color = Color(0xFF202B24), shape = CircleShape) {
                Text("● ACTIVE", color = Color(0xFFB8E3C2), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp))
            }
        }
        Text("CHANNELS", color = ProMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 13.dp, top = 12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            channels.forEach { item ->
                Surface(color = if (channel == item) Color(0xFF10343A) else ProPanel, shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.clickable { onChannelChange(item) }) {
                    Text("#" + item, color = if (channel == item) ProText else ProMuted, fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), maxLines = 1)
                }
            }
        }
        HorizontalDivider(color = Color(0xFF2B2B30))
        Row(Modifier.fillMaxWidth().clickable { expandedMembers = !expandedMembers }.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TEAM MEMBERS · " + (team.members.size + 1), color = ProMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(if (expandedMembers) "HIDE ⌃" else "VIEW ⌄", color = ProPurple, fontSize = 10.sp)
        }
        if (expandedMembers) {
            Text("★  " + team.leader + "  ·  TEAM LEADER", color = ProPurple, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            team.members.forEach { Text("●  " + it.username + "  ·  MEMBER", color = ProMuted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)) }
            Spacer(Modifier.height(7.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("# " + channel, color = ProText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Ideas, drafts and feedback from your squad", color = ProMuted, fontSize = 10.sp)
            }
            Text("⋯", color = ProText, fontSize = 20.sp)
        }
        if (messages.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("✦", color = ProPurple, fontSize = 28.sp)
                Text("A fresh page starts here", color = ProText, fontWeight = FontWeight.SemiBold)
                Text("Share an idea or WIP with your team.", color = ProMuted, fontSize = 11.sp)
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 420.dp).padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages.takeLast(60), key = { it.id }) { message ->
                    Surface(color = if (message.sender.equals(username, true)) Color(0xFF10282D) else ProCard,
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(11.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(message.sender, color = if (message.sender.equals(username, true)) ProPurple else ProText,
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                Text(message.createdAt?.replace("T", " ")?.take(16) ?: "", color = ProMuted, fontSize = 9.sp)
                            }
                            if (message.body.isNotBlank()) Text(message.body, color = ProText, fontSize = 13.sp, modifier = Modifier.padding(top = 5.dp))
                            message.imageUrl?.let { url ->
                                AsyncImage(model = url, contentDescription = "Team artwork attachment",
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).padding(top = 8.dp))
                            }
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf("❤️", "🔥", "👏", "😂").forEach { emoji ->
                                    val reaction = message.reactions.firstOrNull { it.emoji == emoji }
                                    Surface(color = if (reaction?.reactedByMe == true) Color(0xFF15515A) else Color(0xFF25252A),
                                        shape = RoundedCornerShape(7.dp), modifier = Modifier.padding(end = 5.dp).clickable {
                                            scope.launch {
                                                try { onToggleReaction(message.id, emoji) }
                                                catch (_: Exception) { onNotice("Reaction could not be saved. Please retry.") }
                                            }
                                        }) {
                                        Text(emoji + " " + (reaction?.count ?: 0), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Text("THREAD ↗", color = ProPurple, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { threadParent = message; scope.launch { threadReplies = try { onLoadThread(message.id) } catch (_: Exception) { emptyList() } } })
                            }
                            if (message.replyCount > 0) {
                                Text("↳ " + message.replyCount + " replies", color = ProMuted, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
        imageUri?.let { uri ->
            Surface(color = ProPanel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)) {
                Column(Modifier.padding(8.dp)) {
                    AsyncImage(model = uri, contentDescription = "Selected artwork preview",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ready to share with your team", color = ProMuted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { imageUri = null }) { Text("REMOVE", color = ProPurple) }
                    }
                }
            }
        }
        if (canSend) {
            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Surface(color = ProPanel, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(44.dp).clickable { picker.launch("image/*") }) {
                    Box(contentAlignment = Alignment.Center) { Text("＋", color = ProPurple, fontSize = 24.sp) }
                }
                OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.weight(1f),
                    placeholder = { Text("Message your team…", color = ProMuted, fontSize = 12.sp) }, maxLines = 4,
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = ProText, unfocusedTextColor = ProText,
                        focusedBorderColor = ProPurple, unfocusedBorderColor = Color(0xFF303036), cursorColor = ProPurple))
                Button(onClick = {
                    val body = draft.trim()
                    if ((body.isNotEmpty() || imageUri != null) && !sending) scope.launch {
                        sending = true
                        try {
                            val attachment = imageUri
                            if (attachment != null) onUploadAttachment(attachment, body) else onSend(body)
                            draft = ""; imageUri = null
                        } catch (_: Exception) { onNotice("Message could not be sent. Please retry.") }
                        finally { sending = false }
                    }
                }, enabled = (draft.isNotBlank() || imageUri != null) && !sending, shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProPurple, contentColor = Color(0xFF10171A))) {
                    Text(if (sending) "…" else "➤")
                }
            }
        } else {
            Text("ADMIN READ-ONLY · You can review this conversation but cannot send messages.", color = ProMuted, fontSize = 10.sp, modifier = Modifier.padding(14.dp))
        }
    }

    threadParent?.let { parent ->
        AlertDialog(onDismissRequest = { threadParent = null; threadDraft = "" }, containerColor = ProPanel,
            title = { Text("Thread · " + parent.sender, color = ProText) },
            text = {
                Column {
                    Text(parent.body, color = ProMuted, fontSize = 12.sp)
                    threadReplies.forEach { Text("↳ " + it.sender + ": " + it.body, color = ProText, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
                    OutlinedTextField(value = threadDraft, onValueChange = { threadDraft = it },
                        label = { Text("Thread reply") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = {
                if (threadDraft.isNotBlank()) {
                    val body = threadDraft.trim()
                    scope.launch {
                        try {
                            onSendThread(parent.id, body)
                            threadReplies = onLoadThread(parent.id)
                            threadDraft = ""; threadParent = null
                        } catch (_: Exception) { onNotice("Thread reply could not be saved. Please retry.") }
                    }
                }
            }) { Text("ADD REPLY", color = ProPurple) } },
            dismissButton = { TextButton(onClick = { threadParent = null }) { Text("CLOSE", color = ProMuted) } })
    }
}
