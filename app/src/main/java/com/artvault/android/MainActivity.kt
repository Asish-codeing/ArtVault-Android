package com.artvault.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artvault.android.data.ApiClient
import com.artvault.android.data.LoginRequest
import com.artvault.android.data.RegisterRequest
import kotlinx.coroutines.launch

private val Ink = Color(0xFF10091F)
private val Panel = Color(0xFF211638)
private val Violet = Color(0xFF9A70FF)
private val Gold = Color(0xFFFFC66D)
private val Muted = Color(0xFFB9ADC9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Violet,
                secondary = Gold,
                background = Ink,
                surface = Panel,
                onPrimary = Color.White,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                ArtVaultApp()
            }
        }
    }
}

@Composable
private fun ArtVaultApp() {
    var screen by remember { mutableStateOf("welcome") }
    var username by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        when (screen) {
            "welcome" -> WelcomeScreen(
                onLogin = { screen = "login" },
                onRegister = { screen = "register" }
            )
            "login" -> AuthScreen(
                register = false,
                onBack = { screen = "welcome" },
                onSuccess = { name -> username = name; screen = "home"; status = "Welcome back, $name!" },
                onMessage = { status = it }
            )
            "register" -> AuthScreen(
                register = true,
                onBack = { screen = "welcome" },
                onSuccess = { name -> username = name; screen = "home"; status = "Welcome to ArtVault, $name!" },
                onMessage = { status = it }
            )
            else -> MainDashboard(username = username, status = status, onNavigate = { screen = it })
        }
    }
}

@Composable
private fun WelcomeScreen(onLogin: () -> Unit, onRegister: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF28164A), Ink, Color(0xFF090611))))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("✦", color = Gold, fontSize = 44.sp)
        Text("ARTVAULT", fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
        Text("YOUR ART. YOUR WORLD.", color = Gold, fontSize = 12.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(28.dp))
        Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Create beyond limits", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text("Discover artists, share your drawings and build your manga journey with the ArtVault community.",
                    color = Muted, lineHeight = 23.sp)
                Spacer(Modifier.height(24.dp))
                Button(onClick = onRegister, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Text("CREATE ACCOUNT")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                    Text("LOG IN")
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("A community built for creators", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun AuthScreen(
    register: Boolean,
    onBack: () -> Unit,
    onSuccess: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("ARTVAULT", color = Gold, fontSize = 13.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Text(if (register) "Join the community" else "Welcome back", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(if (register) "Create your creator account." else "Sign in to continue your journey.", color = Muted)
        Spacer(Modifier.height(26.dp))
        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (register) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val cleanName = username.trim()
                if (cleanName.isBlank() || password.isBlank() || (register && email.isBlank())) {
                    onMessage("Please complete all required fields.")
                    return@Button
                }
                busy = true
                scope.launch {
                    try {
                        if (register) ApiClient.api.register(RegisterRequest(cleanName, email.trim(), password))
                        else ApiClient.api.login(LoginRequest(cleanName, password))
                        onSuccess(cleanName)
                    } catch (e: Exception) {
                        onMessage("Could not connect or sign in. Check the backend and account details, then try again.")
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Violet)
        ) {
            if (busy) CircularProgressIndicator(modifier = Modifier.width(20.dp).height(20.dp), color = Color.White)
            else Text(if (register) "CREATE ACCOUNT" else "LOG IN")
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("BACK") }
    }
}

@Composable
private fun MainDashboard(username: String, status: String, onNavigate: (String) -> Unit) {
    var selected by remember { mutableStateOf("Home") }
    Column(Modifier.fillMaxSize().background(Ink)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text("ARTVAULT", color = Gold, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(18.dp))
            Text("Welcome, $username", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(status, color = Muted)
            Spacer(Modifier.height(22.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Text("Your creative journey", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Explore artwork, grow your gallery and take on community challenges.", color = Muted)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { selected = "Explore" }, colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                        Text("EXPLORE ART")
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("YOUR WORKSPACE", color = Gold, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(10.dp))
            listOf(
                Triple("My Gallery", "Your personal artwork collection", "Gallery"),
                Triple("Tasks & XP", "Task and points preview", "Tasks"),
                Triple("Manga Studio", "Creative workspace preview", "Studio"),
                Triple("My Profile", "Account and membership preview", "Profile")
            ).forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { selected = item.third }
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.first, fontWeight = FontWeight.SemiBold)
                        Text(item.second, color = Muted, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Preview build: community feeds, uploads, tasks and studio tools are not connected yet.", color = Gold, fontSize = 12.sp)
        }
        NavigationBar(containerColor = Panel) {
            val items = listOf(
                Triple("Home", Icons.Filled.Home, "Home"),
                Triple("Explore", Icons.Filled.Explore, "Explore"),
                Triple("Gallery", Icons.Filled.PhotoLibrary, "Gallery"),
                Triple("Tasks", Icons.Filled.TaskAlt, "Tasks"),
                Triple("Profile", Icons.Filled.Person, "Profile")
            )
            items.forEach { (label, icon, route) ->
                NavigationBarItem(
                    selected = selected == route,
                    onClick = { selected = route },
                    icon = { Icon(icon, contentDescription = label) },
                    label = { Text(label) }
                )
            }
        }
    }
}
