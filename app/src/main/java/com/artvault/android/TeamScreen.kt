package com.artvault.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artvault.android.data.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException

@Composable
internal fun TeamScreen(username: String, role: String, isSuperAdmin: Boolean, onNotice: (String) -> Unit) {
    val scope=rememberCoroutineScope()
    val context=LocalContext.current
    var teams by remember { mutableStateOf<List<TeamItem>>(emptyList()) }
    var invites by remember { mutableStateOf<List<TeamInvitationItem>>(emptyList()) }
    var eligibleUsers by remember { mutableStateOf<List<TeamEligibleUser>>(emptyList()) }
    var userSearch by remember { mutableStateOf("") }
    var ranking by remember { mutableStateOf<List<TeamLeaderboardItem>>(emptyList()) }
    var messages by remember { mutableStateOf<List<TeamMessageItem>>(emptyList()) }
    var matches by remember { mutableStateOf<List<TeamMatchItem>>(emptyList()) }
    var logs by remember { mutableStateOf<List<TeamActivityItem>>(emptyList()) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var selectedChannel by remember(selectedId) { mutableStateOf("general") }
    var name by remember { mutableStateOf("") }; var description by remember { mutableStateOf("") }
    var inviteId by remember { mutableStateOf("") }; var chat by remember { mutableStateOf("") }
    var opponent by remember { mutableStateOf("") }; var result by remember { mutableStateOf("WIN") }
    var points by remember { mutableStateOf("0") }; var busy by remember { mutableStateOf(false) }; var creatingTeam by remember { mutableStateOf(false) }
    val selected=teams.firstOrNull { it.id==selectedId }
    val admin=role.equals("ADMIN",true)||isSuperAdmin
    val manager=selected!=null&&(admin||selected.leader.equals(username,true))

    fun refresh() { scope.launch {
        busy=true
        try {
            teams=ApiClient.api.teams(); invites=ApiClient.api.myTeamInvitations(); ranking=ApiClient.api.teamLeaderboard()
            if(selectedId==null||teams.none{it.id==selectedId}) selectedId=teams.firstOrNull()?.id
            val id=selectedId ?: teams.firstOrNull()?.id
            val activeTeam=teams.firstOrNull{it.id==id}
            if(id!=null && (admin || activeTeam?.leader.equals(username,true))) eligibleUsers=ApiClient.api.eligibleTeamUsers(id)
            else eligibleUsers=emptyList()
            if(id!=null){messages=try{ApiClient.api.teamMessages(id, selectedChannel)}catch(e:Exception){emptyList()};matches=ApiClient.api.teamMatches(id);logs=ApiClient.api.teamActivity(id)}
            else {messages=emptyList();matches=emptyList();logs=emptyList()}
        } catch(e:Exception){onNotice("Team data could not be loaded. Check your connection and session.")}
        finally{busy=false}
    } }
    LaunchedEffect(Unit){refresh()}

    // SSE provides near-live updates; periodic polling remains as a fallback.
    DisposableEffect(selectedId, selectedChannel) {
        val teamId = selectedId
        if (teamId == null) {
            onDispose { }
        } else {
            val stream = ApiClient.observeTeamMessages(teamId, selectedChannel) {
                scope.launch {
                    delay(250)
                    if (selectedId == teamId) {
                        try {
                            messages = ApiClient.api.teamMessages(teamId, selectedChannel)
                        } catch (_: Exception) {
                            // Keep the last visible messages during temporary network interruptions.
                        }
                    }
                }
            }
            onDispose { stream.cancel() }
        }
    }

    LaunchedEffect(selectedId, selectedChannel) {
        val teamId = selectedId ?: return@LaunchedEffect
        // Load the newly selected channel immediately, then keep a polling fallback.
        try {
            messages = ApiClient.api.teamMessages(teamId, selectedChannel)
        } catch (_: Exception) {
            // Keep the last visible messages during temporary network interruptions.
        }
        while (true) {
            delay(4_000)
            try {
                val latest = ApiClient.api.teamMessages(teamId, selectedChannel)
                if (selectedId == teamId && latest != messages) messages = latest
            } catch (_: Exception) {
                // Keep the last visible messages during temporary network interruptions.
            }
        }
    }

    Column(Modifier.fillMaxWidth().padding(bottom=20.dp)) {
        Text("TEAM COMMAND",color=Color(0xFF00F0FF),fontWeight=FontWeight.ExtraBold,letterSpacing=2.sp)
        Text("Your squad. Your legacy.",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
        Text("15 members + 1 Team Leader · One active team per user",color=Color(0xFFA8A4AE),fontSize=11.sp)
        OutlinedButton(onClick={refresh()},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text(if(busy)"SYNCING…" else "REFRESH")}
        if(invites.isNotEmpty()){
            Text("INVITATIONS",color=Color(0xFFB8F7FF),fontWeight=FontWeight.Bold)
            invites.forEach { item ->
                Card(Modifier.fillMaxWidth().padding(vertical=4.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF14141E))){
                        Text(item.teamName,color=Color.White,fontWeight=FontWeight.Bold)
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Button(onClick={scope.launch{try{ApiClient.api.respondToTeamInvitation(item.id,TeamInvitationResponse(true));onNotice("Joined team.");refresh()}catch(e:Exception){onNotice("Cannot accept: you may already belong to a team.")}}}){Text("ACCEPT")}
                            OutlinedButton(onClick={scope.launch{try{ApiClient.api.respondToTeamInvitation(item.id,TeamInvitationResponse(false));refresh()}catch(e:Exception){onNotice("Could not decline invitation.")}}}){Text("DECLINE")}
                        }
                    }
                }
            }
        if(teams.isEmpty() && role.equals("TEAM_LEADER",true)){
            Text("CREATE YOUR TEAM",color=Color(0xFFB8F7FF),fontWeight=FontWeight.Bold)
            Text("Your Admin-assigned Team Leader role lets you create one team.", color=Color(0xFFA8A4AE),fontSize=11.sp)
            OutlinedTextField(name,{name=it},label={Text("Team name")},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(description,{description=it},label={Text("Description")},modifier=Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (creatingTeam) return@Button
                    scope.launch {
                        creatingTeam = true
                        try {
                            val created = ApiClient.api.createTeam(
                                TeamRequest(name.trim(), description.trim())
                            )
                            name = ""
                            description = ""
                            selectedId = created.id
                            onNotice("Team created successfully. You are the Team Leader.")
                            refresh()
                        } catch (e: HttpException) {
                            val serverMessage = try {
                                e.response()?.errorBody()?.string()
                                    ?.replace(Regex("[\\r\\n\\t]+"), " ")
                                    ?.take(220)
                            } catch (_: Exception) { null }
                            onNotice(
                                if (serverMessage.isNullOrBlank()) {
                                    "Team creation failed (HTTP ${e.code()}). Please sign in again and retry."
                                } else {
                                    "Team creation failed (HTTP ${e.code()}): $serverMessage"
                                }
                            )
                        } catch (e: IOException) {
                            onNotice("Team creation could not reach the server. Check your internet connection and retry.")
                        } catch (e: Exception) {
                            onNotice("Team creation failed: ${e.message?.take(180) ?: "Unexpected app error"}.")
                        } finally {
                            creatingTeam = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && !creatingTeam
            ) { Text(if (creatingTeam) "CREATING TEAM…" else "CREATE TEAM") }
        }
        if(teams.isNotEmpty()){
            Text(if(admin)"ALL TEAMS" else "YOUR TEAM",color=Color(0xFFB8F7FF),fontWeight=FontWeight.Bold)
            teams.forEach { team ->
                Card(onClick={selectedId=team.id;scope.launch{messages=try{ApiClient.api.teamMessages(team.id, selectedChannel)}catch(e:Exception){emptyList()};try{matches=ApiClient.api.teamMatches(team.id);logs=ApiClient.api.teamActivity(team.id)}catch(e:Exception){onNotice("Could not load team match history and activity.")}}},modifier=Modifier.fillMaxWidth().padding(vertical=4.dp),colors=CardDefaults.cardColors(containerColor=if(team.id==selectedId)Color(0xFF10343A) else Color(0xFF151519))){
                    Column(Modifier.padding(12.dp)){Text(team.name,color=Color.White,fontWeight=FontWeight.Bold);Text("Leader: ${team.leader} · ${team.memberCount}/15 members",color=Color(0xFFA8A4AE),fontSize=12.sp)}
                }
            }
        }
        if(selected!=null){
            Spacer(Modifier.height(10.dp))
            Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF151519))){
                Column(Modifier.padding(12.dp)){
                    Text(selected.name,color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Bold)
                    Text(selected.description,color=Color(0xFFA8A4AE))
                    Text("CAPACITY: ${selected.memberCount}/15 MEMBERS + 1 LEADER",color=Color(0xFFB8F7FF),fontSize=11.sp)
                    if(manager){
                        OutlinedTextField(name,{name=it},label={Text("Team name")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(description,{description=it},label={Text("Description")},modifier=Modifier.fillMaxWidth())
                        Button(onClick={scope.launch{try{ApiClient.api.updateTeam(selected.id,TeamRequest(name.ifBlank{selected.name},description));name="";description="";onNotice("Team details saved.");refresh()}catch(e:Exception){onNotice("Update failed.")}}},modifier=Modifier.fillMaxWidth()){Text("SAVE TEAM DETAILS")}
                        OutlinedTextField(userSearch,{userSearch=it},label={Text("Search eligible members")},modifier=Modifier.fillMaxWidth())
                        eligibleUsers.filter{userSearch.isBlank()||it.username.contains(userSearch,true)}.take(15).forEach { candidate ->
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                                Text(candidate.username,color=Color.White,modifier=Modifier.weight(1f))
                                TextButton(onClick={scope.launch{try{ApiClient.api.inviteToTeam(selected.id,candidate.id);eligibleUsers=eligibleUsers.filterNot{it.id==candidate.id};onNotice("Invitation sent to ${candidate.username}.")}catch(e:Exception){onNotice("Invite failed: check team capacity.")}}}) { Text("INVITE") }
                            }
                        }
                        if(eligibleUsers.isEmpty()) Text("No eligible users found.",color=Color(0xFFA8A4AE),fontSize=12.sp)
                    }
                    Text("MEMBERS",color=Color(0xFFB8F7FF),fontWeight=FontWeight.Bold)
                    Text("★ ${selected.leader} — TEAM LEADER",color=Color.White)
                    selected.members.forEach{member->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                            Text(member.username,color=Color.White)
                            if(manager)TextButton(onClick={scope.launch{try{ApiClient.api.removeTeamMember(selected.id,member.userId);refresh()}catch(e:Exception){onNotice("Member removal failed.")}}}){Text("REMOVE")}
                        }
                    }
                    if(!manager&&!admin)OutlinedButton(onClick={scope.launch{try{ApiClient.api.leaveTeam(selected.id);selectedId=null;refresh();onNotice("You left the team.")}catch(e:Exception){onNotice("Could not leave team.")}}},modifier=Modifier.fillMaxWidth()){Text("LEAVE TEAM")}
                    if(admin)OutlinedButton(onClick={scope.launch{try{ApiClient.api.deleteTeam(selected.id);selectedId=null;refresh();onNotice("Team deleted.")}catch(e:Exception){onNotice("Team deletion failed.")}}},modifier=Modifier.fillMaxWidth()){Text("DELETE TEAM")}
                }
            }
            val canSendTeamMessage = isSuperAdmin ||
                selected.leader.equals(username, true) ||
                selected.members.any { it.username.equals(username, true) }
            TeamChatPro(
                team = selected,
                username = username,
                messages = messages,
                channel = selectedChannel,
                onChannelChange = { next ->
                    selectedChannel = next
                    scope.launch { messages = try { ApiClient.api.teamMessages(selected.id, next) } catch (_: Exception) { emptyList() } }
                },
                canSend = canSendTeamMessage,
                onSend = { body ->
                    ApiClient.api.sendTeamMessage(selected.id, TeamMessageRequest(body, selectedChannel))
                    messages = ApiClient.api.teamMessages(selected.id, selectedChannel)
                },
                onUploadAttachment = { uri, caption ->
                    val resolver = context.contentResolver
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IOException("Cannot read selected image.")
                    val mime = resolver.getType(uri) ?: "image/jpeg"
                    val fileBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
                    val part = MultipartBody.Part.createFormData("file", "team-artwork", fileBody)
                    ApiClient.api.uploadTeamMessageAttachment(
                        selected.id, part,
                        selectedChannel.toRequestBody("text/plain".toMediaTypeOrNull()),
                        caption.toRequestBody("text/plain".toMediaTypeOrNull())
                    )
                    messages = ApiClient.api.teamMessages(selected.id, selectedChannel)
                },
                onToggleReaction = { messageId, emoji ->
                    ApiClient.api.toggleTeamMessageReaction(selected.id, messageId, TeamReactionRequest(emoji))
                    messages = ApiClient.api.teamMessages(selected.id, selectedChannel)
                },
                onLoadThread = { parentId -> ApiClient.api.teamMessages(selected.id, selectedChannel, parentId) },
                onSendThread = { parentId, body ->
                    ApiClient.api.sendTeamMessage(selected.id, TeamMessageRequest(body, selectedChannel, parentId))
                    messages = ApiClient.api.teamMessages(selected.id, selectedChannel)
                },
                onNotice = onNotice
            )
            Text("MATCH HISTORY",color=Color(0xFFB8F7FF),fontWeight=FontWeight.Bold)
            matches.forEach{Text("${it.result} vs ${it.opponent} · ${it.points} pts",color=Color.White,fontSize=12.sp)}
            if(manager){
                OutlinedTextField(opponent,{opponent=it},label={Text("Opponent / event")},modifier=Modifier.fillMaxWidth())
                Row{listOf("WIN","LOSS","DRAW").forEach{v->FilterChip(selected=result==v,onClick={result=v},label={Text(v)})}}
                OutlinedTextField(points,{points=it.filter(Char::isDigit)},label={Text("Points")},modifier=Modifier.fillMaxWidth())
                Button(onClick={scope.launch{try{ApiClient.api.addTeamMatch(selected.id,TeamMatchRequest(opponent,result,points.toIntOrNull()?:0));opponent="";matches=ApiClient.api.teamMatches(selected.id);ranking=ApiClient.api.teamLeaderboard();onNotice("Match recorded.")}catch(e:Exception){onNotice("Match could not be saved.")}}},enabled=opponent.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("ADD MATCH RESULT")}
            }
            Text("ACTIVITY LOG",color=Color(0xFFB8F7FF),fontWeight=FontWeight.Bold)
            logs.take(25).forEach{Text("${it.actor}: ${it.details}",color=Color(0xFFA8A4AE),fontSize=11.sp)}
        }
        Spacer(Modifier.height(16.dp))
        Text("TEAM LEADERBOARD",color=Color(0xFFB8F7FF),fontWeight=FontWeight.Bold)
        ranking.forEachIndexed{index,item->
            Text("#${index+1} ${item.teamName} — ${item.points} pts · ${item.wins} wins",color=Color.White,fontSize=13.sp,modifier=Modifier.padding(vertical=4.dp))
        }
    }
}
