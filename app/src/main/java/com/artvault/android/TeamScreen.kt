package com.artvault.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artvault.android.data.*
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

@Composable
internal fun TeamScreen(username: String, role: String, isSuperAdmin: Boolean, onNotice: (String) -> Unit) {
    val scope=rememberCoroutineScope()
    var teams by remember { mutableStateOf<List<TeamItem>>(emptyList()) }
    var invites by remember { mutableStateOf<List<TeamInvitationItem>>(emptyList()) }
    var eligibleUsers by remember { mutableStateOf<List<TeamEligibleUser>>(emptyList()) }
    var userSearch by remember { mutableStateOf("") }
    var ranking by remember { mutableStateOf<List<TeamLeaderboardItem>>(emptyList()) }
    var messages by remember { mutableStateOf<List<TeamMessageItem>>(emptyList()) }
    var matches by remember { mutableStateOf<List<TeamMatchItem>>(emptyList()) }
    var logs by remember { mutableStateOf<List<TeamActivityItem>>(emptyList()) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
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
            if(id!=null){messages=try{ApiClient.api.teamMessages(id)}catch(e:Exception){emptyList()};matches=ApiClient.api.teamMatches(id);logs=ApiClient.api.teamActivity(id)}
            else {messages=emptyList();matches=emptyList();logs=emptyList()}
        } catch(e:Exception){onNotice("Team data could not be loaded. Check your connection and session.")}
        finally{busy=false}
    } }
    LaunchedEffect(Unit){refresh()}

    Column(Modifier.fillMaxWidth().padding(bottom=20.dp)) {
        Text("TEAM COMMAND",color=Color(0xFFC9B6E8),fontWeight=FontWeight.ExtraBold,letterSpacing=2.sp)
        Text("Your squad. Your legacy.",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
        Text("15 members + 1 Team Leader · One active team per user",color=Color(0xFFA8A4AE),fontSize=11.sp)
        OutlinedButton(onClick={refresh()},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text(if(busy)"SYNCING…" else "REFRESH")}
        if(invites.isNotEmpty()){
            Text("INVITATIONS",color=Color(0xFFE2D8F0),fontWeight=FontWeight.Bold)
            invites.forEach { item ->
                Card(Modifier.fillMaxWidth().padding(vertical=4.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF19171E))){
                        Text(item.teamName,color=Color.White,fontWeight=FontWeight.Bold)
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            Button(onClick={scope.launch{try{ApiClient.api.respondToTeamInvitation(item.id,TeamInvitationResponse(true));onNotice("Joined team.");refresh()}catch(e:Exception){onNotice("Cannot accept: you may already belong to a team.")}}}){Text("ACCEPT")}
                            OutlinedButton(onClick={scope.launch{try{ApiClient.api.respondToTeamInvitation(item.id,TeamInvitationResponse(false));refresh()}catch(e:Exception){onNotice("Could not decline invitation.")}}}){Text("DECLINE")}
                        }
                    }
                }
            }
        if(teams.isEmpty() && role.equals("TEAM_LEADER",true)){
            Text("CREATE YOUR TEAM",color=Color(0xFFE2D8F0),fontWeight=FontWeight.Bold)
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
            Text(if(admin)"ALL TEAMS" else "YOUR TEAM",color=Color(0xFFE2D8F0),fontWeight=FontWeight.Bold)
            teams.forEach { team ->
                Card(onClick={selectedId=team.id;scope.launch{messages=try{ApiClient.api.teamMessages(team.id)}catch(e:Exception){emptyList()};try{matches=ApiClient.api.teamMatches(team.id);logs=ApiClient.api.teamActivity(team.id)}catch(e:Exception){onNotice("Could not load team match history and activity.")}}},modifier=Modifier.fillMaxWidth().padding(vertical=4.dp),colors=CardDefaults.cardColors(containerColor=if(team.id==selectedId)Color(0xFF30243D) else Color(0xFF151519))){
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
                    Text("CAPACITY: ${selected.memberCount}/15 MEMBERS + 1 LEADER",color=Color(0xFFE2D8F0),fontSize=11.sp)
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
                    Text("MEMBERS",color=Color(0xFFE2D8F0),fontWeight=FontWeight.Bold)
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                Text("TEAM CHAT",color=Color(0xFFE2D8F0),fontWeight=FontWeight.Bold,fontSize=17.sp)
                TextButton(onClick={scope.launch{try{messages=ApiClient.api.teamMessages(selected.id)}catch(e:Exception){onNotice("Team chat could not be refreshed.")}}}) { Text("OPEN / REFRESH") }
            }
            Text("${selected.name} · Private group conversation", color=Color(0xFFA8A4AE), fontSize=11.sp)
            if (messages.isEmpty()) Text("No messages yet. Start the conversation below if you are a team member.", color=Color(0xFFA8A4AE), fontSize=12.sp)
            messages.takeLast(40).forEach{ message ->
                val mine=message.sender.equals(username,true)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=if(mine)Arrangement.End else Arrangement.Start) {
                    Card(
                        modifier=Modifier.widthIn(max=300.dp).padding(vertical=3.dp),
                        shape=RoundedCornerShape(topStart=16.dp,topEnd=16.dp,bottomStart=if(mine)16.dp else 4.dp,bottomEnd=if(mine)4.dp else 16.dp),
                        colors=CardDefaults.cardColors(containerColor=if(mine)Color(0xFF332644) else Color(0xFF242329))
                    ) {
                        Column(Modifier.padding(horizontal=12.dp,vertical=8.dp)) {
                            if(!mine) Text(message.sender,color=Color(0xFFD1B8F4),fontSize=10.sp,fontWeight=FontWeight.Bold)
                            Text(message.body,color=Color.White,fontSize=13.sp)
                            Text(message.createdAt?.replace("T"," ")?.take(16) ?: "",color=Color(0xFFAAA5B0),fontSize=9.sp,modifier=Modifier.align(Alignment.End))
                        }
                    }
                }
            }
            val canSendTeamMessage = isSuperAdmin ||
                selected.leader.equals(username, true) ||
                selected.members.any { it.username.equals(username, true) }
            if (canSendTeamMessage) {
                OutlinedTextField(chat,{chat=it},label={Text("Message")},modifier=Modifier.fillMaxWidth())
                Button(onClick={scope.launch{try{ApiClient.api.sendTeamMessage(selected.id,TeamMessageRequest(chat));chat="";messages=ApiClient.api.teamMessages(selected.id)}catch(e:Exception){onNotice("Message could not be sent.")}}},enabled=chat.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("SEND")}
            } else {
                Text("ADMIN READ-ONLY · You can review this team chat but cannot send messages.",color=Color(0xFFA8A4AE),fontSize=11.sp)
            }
            Text("MATCH HISTORY",color=Color(0xFFE2D8F0),fontWeight=FontWeight.Bold)
            matches.forEach{Text("${it.result} vs ${it.opponent} · ${it.points} pts",color=Color.White,fontSize=12.sp)}
            if(manager){
                OutlinedTextField(opponent,{opponent=it},label={Text("Opponent / event")},modifier=Modifier.fillMaxWidth())
                Row{listOf("WIN","LOSS","DRAW").forEach{v->FilterChip(selected=result==v,onClick={result=v},label={Text(v)})}}
                OutlinedTextField(points,{points=it.filter(Char::isDigit)},label={Text("Points")},modifier=Modifier.fillMaxWidth())
                Button(onClick={scope.launch{try{ApiClient.api.addTeamMatch(selected.id,TeamMatchRequest(opponent,result,points.toIntOrNull()?:0));opponent="";matches=ApiClient.api.teamMatches(selected.id);ranking=ApiClient.api.teamLeaderboard();onNotice("Match recorded.")}catch(e:Exception){onNotice("Match could not be saved.")}}},enabled=opponent.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("ADD MATCH RESULT")}
            }
            Text("ACTIVITY LOG",color=Color(0xFFE2D8F0),fontWeight=FontWeight.Bold)
            logs.take(25).forEach{Text("${it.actor}: ${it.details}",color=Color(0xFFA8A4AE),fontSize=11.sp)}
        }
        Spacer(Modifier.height(16.dp))
        Text("TEAM LEADERBOARD",color=Color(0xFFE2D8F0),fontWeight=FontWeight.Bold)
        ranking.forEachIndexed{index,item->
            Text("#${index+1} ${item.teamName} — ${item.points} pts · ${item.wins} wins",color=Color.White,fontSize=13.sp,modifier=Modifier.padding(vertical=4.dp))
        }
    }
}
