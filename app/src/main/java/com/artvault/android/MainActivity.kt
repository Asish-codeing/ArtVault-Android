package com.artvault.android

import android.content.Context

import android.os.Bundle
import android.net.Uri
import android.content.ContentValues
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.graphics.Paint as NativePaint
import android.graphics.Path as NativePath
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.Slider
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import coil.compose.AsyncImage
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artvault.android.data.ApiClient
import com.artvault.android.data.FreeFireRegistrationRequest
import com.artvault.android.data.FreeFireRegistration
import com.artvault.android.data.LoginRequest
import com.artvault.android.data.PaymentRequestSubmission
import com.artvault.android.data.AiRequest
import com.artvault.android.data.Drawing
import com.artvault.android.data.CommentItem
import com.artvault.android.data.CommentRequest
import com.artvault.android.data.PaymentRequestItem
import com.artvault.android.data.AdminUser
import com.artvault.android.data.UserRoleUpdateRequest
import com.artvault.android.data.LikeStatus
import com.artvault.android.data.MembershipStatus
import com.artvault.android.data.MembershipSubmission
import com.artvault.android.data.MembershipPaymentRequestItem
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

private val Ink = Color(0xFF08080C)
private val Panel = Color(0xFF14141E)
private val Violet = Color(0xFF00F0FF)
private val Gold = Color(0xFFF4F4F5)
private val HomeCyan = Color(0xFF00F0FF)
private val ExploreBlue = Color(0xFFB8C0CC)
private val GalleryAmber = Color(0xFFFF5E3A)
private val TaskGreen = Color(0xFF00F0FF)
private val StudioPink = Color(0xFF00F0FF)
private val ProfileLilac = Color(0xFFF4F4F5)
private val Muted = Color(0xFF9999A2)

private data class MangaStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float
)

private data class MangaBubble(
    val centerX: Float,
    val centerY: Float,
    val text: String
)

// Chaikin corner-cutting smooths hand-drawn paths while preserving their endpoints.
private fun stabilizeMangaPoints(points: List<Offset>, strength: Float): List<Offset> {
    if (points.size < 3 || strength <= 0.02f) return points
    val passes = (strength * 3f).toInt().coerceIn(1, 3)
    var result = points
    repeat(passes) {
        if (result.size < 3) return@repeat
        val smoothed = ArrayList<Offset>(result.size * 2)
        smoothed.add(result.first())
        result.zipWithNext().forEach { (a, b) ->
            smoothed.add(Offset(a.x * 0.75f + b.x * 0.25f, a.y * 0.75f + b.y * 0.25f))
            smoothed.add(Offset(a.x * 0.25f + b.x * 0.75f, a.y * 0.25f + b.y * 0.75f))
        }
        smoothed.add(result.last())
        result = smoothed
    }
    return result
}

private fun mangaPanelRects(width: Float, height: Float, layout: Int): List<Rect> {
    val margin = 18f
    val gap = 12f
    val left = margin
    val right = width - margin
    val top = margin
    val bottom = height - margin
    val midX = (left + right) / 2f
    val midY = top + (bottom - top) * 0.48f
    return when (layout) {
        2 -> listOf(Rect(left, top, right, midY - gap / 2f), Rect(left, midY + gap / 2f, right, bottom))
        3 -> listOf(Rect(left, top, right, midY - gap / 2f), Rect(left, midY + gap / 2f, midX - gap / 2f, bottom), Rect(midX + gap / 2f, midY + gap / 2f, right, bottom))
        4 -> listOf(
            Rect(left, top, midX - gap / 2f, midY - gap / 2f),
            Rect(midX + gap / 2f, top, right, midY - gap / 2f),
            Rect(left, midY + gap / 2f, midX - gap / 2f, bottom),
            Rect(midX + gap / 2f, midY + gap / 2f, right, bottom)
        )
        5 -> listOf(Rect(left, top, midX - gap / 2f, bottom), Rect(midX + gap / 2f, top, right, bottom))
        6 -> {
            val one = top + (bottom - top) / 3f
            val two = top + (bottom - top) * 2f / 3f
            listOf(Rect(left, top, right, one - gap / 2f), Rect(left, one + gap / 2f, right, two - gap / 2f), Rect(left, two + gap / 2f, right, bottom))
        }
        else -> listOf(Rect(left, top, right, bottom))
    }
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Save the uncaught exception from a feature screen so the next launch can share it.
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val trace = java.io.StringWriter().also { writer ->
                    error.printStackTrace(java.io.PrintWriter(writer))
                }.toString()
                openFileOutput("last_crash.txt", MODE_PRIVATE).use { stream ->
                    stream.write(trace.toByteArray(Charsets.UTF_8))
                }
            } catch (_: Throwable) {
                // Never let diagnostic persistence replace the original crash.
            }
            previousHandler?.uncaughtException(thread, error)
        }

        ApiClient.initialize(applicationContext)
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
    // Keep update detection active for the full app session, not only during session restore.
    ArtVaultUpdateChecker()

    var screen by remember { mutableStateOf("welcome") }
    var username by remember { mutableStateOf("") }
    var accountRole by remember { mutableStateOf("USER") }
    var status by remember { mutableStateOf("") }
    var restoringSession by remember { mutableStateOf(true) }
    val context = LocalContext.current
    var pendingCrashReport by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val crashFile = java.io.File(context.filesDir, "last_crash.txt")
        if (crashFile.isFile) {
            pendingCrashReport = runCatching { crashFile.readText().take(12000) }.getOrNull()
        }
    }

    pendingCrashReport?.let { report ->
        AlertDialog(
            onDismissRequest = {
                java.io.File(context.filesDir, "last_crash.txt").delete()
                pendingCrashReport = null
            },
            title = { Text("ArtVault crash report") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState())
                ) {
                    Text("Manga Studio or another screen closed unexpectedly. Share this technical report so the crash can be traced. It contains the exception stack trace, not your artwork or password.")
                    Spacer(Modifier.height(10.dp))
                    Text(report, color = Muted, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "ArtVault Android crash report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(send, "Share crash report"))
                    java.io.File(context.filesDir, "last_crash.txt").delete()
                    pendingCrashReport = null
                }) { Text("SHARE REPORT") }
            },
            dismissButton = {
                TextButton(onClick = {
                    java.io.File(context.filesDir, "last_crash.txt").delete()
                    pendingCrashReport = null
                }) { Text("DISMISS") }
            }
        )
    }

    LaunchedEffect(Unit) {
        try {
            // Never let a sleeping backend block the app's startup indefinitely.
            val session = withTimeoutOrNull(15_000L) { ApiClient.api.currentUser() }
            if (!session?.username.isNullOrBlank()) {
                username = session!!.username!!
                accountRole = session.role ?: "USER"
                status = "Welcome back, $username!"
                screen = "home"
            } else if (session == null) {
                status = "Session restore timed out. Please sign in again."
            }
        } catch (_: Exception) {
            // No valid saved session: show the welcome screen.
        } finally {
            restoringSession = false
        }
    }

    if (restoringSession) {
        val introMotion = rememberInfiniteTransition(label = "artvault-intro-motion")
        val introPulse by introMotion.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(animation = tween(1500), repeatMode = RepeatMode.Reverse),
            label = "intro-logo-pulse"
        )
        Box(
            modifier = Modifier.fillMaxSize().background(Ink),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "✦",
                    color = Gold,
                    fontSize = 54.sp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = introPulse
                        scaleY = introPulse
                        shadowElevation = 24.dp.toPx()
                    }
                )
                Text("ART VAULT", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                Spacer(Modifier.height(18.dp))
                CircularProgressIndicator(color = Violet, strokeWidth = 2.dp)
                Spacer(Modifier.height(12.dp))
                Text("PREPARING YOUR CREATIVE WORLD", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
        }
    } else Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        Box(Modifier.fillMaxSize()) {
            SmokeBackdrop(Modifier.fillMaxSize())
            ArtVaultUpdateChecker()
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(180)) },
                label = "artvault-screen-transition"
            ) { targetScreen ->
            when (targetScreen) {
            "welcome" -> WelcomeScreen(
                notice = status,
                onLogin = { screen = "login" },
                onRegister = { screen = "register" }
            )
            "login" -> AuthScreen(
                register = false,
                onBack = { screen = "welcome" },
                onSuccess = { name, role -> username = name; accountRole = role; screen = "home"; status = "Welcome back, $name!" },
                onRegistrationSubmitted = { message -> status = message; screen = "welcome" },
                onMessage = { status = it }
            )
            "register" -> AuthScreen(
                register = true,
                onBack = { screen = "welcome" },
                onSuccess = { name, role -> username = name; accountRole = role; screen = "home"; status = "Welcome back, $name!" },
                onRegistrationSubmitted = { message -> status = message; screen = "welcome" },
                onMessage = { status = it }
            )
            else -> MainDashboard(username = username, role = accountRole, status = status, onLogout = { ApiClient.clearSession(); username = ""; accountRole = "USER"; status = "You have been logged out."; screen = "welcome" })
            }
            }
        }
    }
}


@Composable
private fun SmokeBackdrop(modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "midnight-blue-smoke-depth")
    val drift by motion.animateFloat(
        initialValue = -0.12f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(animation = tween(7200), repeatMode = RepeatMode.Reverse),
        label = "smoke-drift"
    )
    val rise by motion.animateFloat(
        initialValue = 0.08f,
        targetValue = -0.10f,
        animationSpec = infiniteRepeatable(animation = tween(9800), repeatMode = RepeatMode.Reverse),
        label = "smoke-rise"
    )
    Canvas(modifier = modifier) {
        drawRect(Color(0xFF070709))
        val w = size.width
        val h = size.height
        val puffs = listOf(
            Triple(0.12f, 0.20f, 0.34f),
            Triple(0.86f, 0.30f, 0.30f),
            Triple(0.20f, 0.70f, 0.38f),
            Triple(0.88f, 0.82f, 0.40f),
            Triple(0.52f, 0.48f, 0.26f),
            Triple(0.48f, 0.96f, 0.32f),
            Triple(0.02f, 0.48f, 0.25f),
            Triple(0.98f, 0.56f, 0.27f),
            Triple(0.52f, 0.08f, 0.22f)
        )
        puffs.forEachIndexed { index, puff ->
            val wave = if (index % 2 == 0) drift else -drift
            val cx = w * (puff.first + wave)
            val cy = h * (puff.second + rise * (if (index % 2 == 0) 1f else -1f))
            val radius = w * puff.third
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x55304A50),
                        Color(0x35313A42),
                        Color(0x16232C32),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x24405A60), Color(0x18303D42), Color.Transparent),
                    center = Offset(cx - radius * 0.18f, cy - radius * 0.22f),
                    radius = radius * 0.62f
                ),
                radius = radius * 0.62f,
                center = Offset(cx - radius * 0.18f, cy - radius * 0.22f)
            )
            // Offset shadow and highlight layers create a deeper, rolling smoke volume.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x28414B50), Color(0x12242D32), Color.Transparent),
                    center = Offset(cx + radius * 0.16f, cy + radius * 0.18f),
                    radius = radius * 0.78f
                ),
                radius = radius * 0.78f,
                center = Offset(cx + radius * 0.16f, cy + radius * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1E00F0FF), Color.Transparent),
                    center = Offset(cx - radius * 0.28f, cy - radius * 0.30f),
                    radius = radius * 0.30f
                ),
                radius = radius * 0.30f,
                center = Offset(cx - radius * 0.28f, cy - radius * 0.30f)
            )
        }
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x22000000), Color.Transparent, Color(0x55000000))
            )
        )
    }
}

@Composable
private fun WelcomeScreen(notice: String, onLogin: () -> Unit, onRegister: () -> Unit) {
    val motion = rememberInfiniteTransition(label = "welcome-3d-motion")
    val logoRotation by motion.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(animation = tween(2600), repeatMode = RepeatMode.Reverse),
        label = "logo-rotation"
    )
    val logoPulse by motion.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(animation = tween(2200), repeatMode = RepeatMode.Reverse),
        label = "logo-pulse"
    )
    Column(
        modifier = Modifier.fillMaxSize()
             .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("✦", color = Gold, fontSize = 48.sp, modifier = Modifier.graphicsLayer {
            rotationY = logoRotation
            scaleX = logoPulse
            scaleY = logoPulse
            shadowElevation = 18.dp.toPx()
        })
        Text("ART VAULT", fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, color = Color(0xFFF4F4F5))
        Text("YOUR ART. YOUR WORLD.", color = Gold, fontSize = 12.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(28.dp))
        Card(modifier = Modifier.shadow(24.dp, RoundedCornerShape(28.dp)).border(1.dp, Violet.copy(alpha = 0.38f), RoundedCornerShape(28.dp)), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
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
                if (notice.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text(notice, color = Gold, fontSize = 13.sp)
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
    onSuccess: (String, String) -> Unit,
    onRegistrationSubmitted: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var upiTransactionId by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("ART VAULT", color = Gold, fontSize = 13.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Text(if (register) "Join the community" else "Welcome back", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(if (register) "Registration requires a ₹20 payment and admin approval." else "Sign in with your ArtVault username or email.", color = Muted)
        Spacer(Modifier.height(26.dp))
        OutlinedTextField(
            value = username, onValueChange = { username = it },
            label = { Text(if (register) "Choose username" else "Username or email") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        if (register) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password (8+ characters)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        if (register) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = confirmPassword, onValueChange = { confirmPassword = it },
                label = { Text("Confirm password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17243A)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("REGISTRATION FEE · ₹20", color = Gold, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Pay ₹20 to the official ArtVault FamApp account, then enter the UPI transaction/reference ID below. Your account will be created only after an administrator verifies the payment.", color = Muted)
                    Spacer(Modifier.height(10.dp))
                    Text("Scan the ArtVault FamApp QR or pay to this UPI ID:", color = Muted, fontSize = 12.sp)
                    Text("9704576603@fam", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    val context = LocalContext.current
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("ArtVault UPI ID", "9704576603@fam"))
                                Toast.makeText(context, "ArtVault UPI ID copied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("COPY UPI ID") }
                        Button(
                            onClick = {
                                val paymentUri = Uri.parse("upi://pay?pa=9704576603%40fam&pn=Asish%20Babu&am=20.00&cu=INR&tn=ArtVault%20registration")
                                try {
                                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, paymentUri), "Pay ArtVault ₹20"))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "No UPI app found. Scan the ArtVault QR or copy the UPI ID.", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet)
                        ) { Text("PAY ₹20 NOW") }
                    }
                    Text("After paying, enter the UPI transaction/reference ID below. Your account is created only after an administrator verifies the payment.", color = Color(0xFFFFC078), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = upiTransactionId, onValueChange = { upiTransactionId = it.trim() },
                label = { Text("UPI transaction / reference ID") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val cleanName = username.trim()
                if (cleanName.isBlank() || password.isBlank() ||
                    (register && (email.isBlank() || confirmPassword.isBlank() || upiTransactionId.isBlank()))) {
                    onMessage("Please complete all required fields.")
                    return@Button
                }
                if (register && (cleanName.length < 3 || cleanName.length > 30)) {
                    onMessage("Username must contain 3–30 characters.")
                    return@Button
                }
                if (password.length < 8) {
                    onMessage("Password must contain at least 8 characters.")
                    return@Button
                }
                if (register && password != confirmPassword) {
                    onMessage("Passwords do not match.")
                    return@Button
                }
                busy = true
                scope.launch {
                    try {
                        if (register) {
                            val result = ApiClient.api.submitPaymentRequest(
                                PaymentRequestSubmission(cleanName, email.trim(), password, upiTransactionId.trim())
                            )
                            onRegistrationSubmitted(
                                "Payment request submitted. Status: ${result.status ?: "PENDING"}. ArtVault will create your account after an admin verifies the ₹20 payment."
                            )
                        } else {
                            val result = ApiClient.api.login(LoginRequest(cleanName, password))
                            onSuccess(result.username ?: cleanName, result.role ?: "USER")
                        }
                    } catch (e: HttpException) {
                        val serverMessage = e.response()?.errorBody()?.string()?.take(240)
                        onMessage(serverMessage?.takeIf { it.isNotBlank() }
                            ?: "Server returned HTTP ${e.code()}. Please check your login details.")
                    } catch (e: IOException) {
                        onMessage("Connection timed out. The ArtVault server may be waking up. Please wait a moment and try again.")
                    } catch (e: Exception) {
                        onMessage(e.message?.take(180) ?: "Login failed. Please try again.")
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Violet)
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.width(20.dp).height(20.dp), color = Color.White)
                Spacer(Modifier.width(10.dp))
                Text(if (register) "SUBMITTING PAYMENT..." else "CONNECTING TO SERVER...")
            } else Text(if (register) "SUBMIT ₹20 PAYMENT" else "LOG IN")
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("BACK") }
    }
}


@Composable
private fun MangaStudio(onSaved: () -> Unit = {}) {
    val context = LocalContext.current
    var strokes by remember { mutableStateOf<List<MangaStroke>>(emptyList()) }
    var redoStrokes by remember { mutableStateOf<List<MangaStroke>>(emptyList()) }
    var bubbles by remember { mutableStateOf<List<MangaBubble>>(emptyList()) }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var tool by remember { mutableStateOf("PEN") }
    var brushColor by remember { mutableStateOf(Color(0xFF17131F)) }
    var brushSize by remember { mutableStateOf(2.8f) }
    var pencilPreset by remember { mutableStateOf("HB") }
    var stabilizerStrength by remember { mutableStateOf(0.35f) }
    var symmetryEnabled by remember { mutableStateOf(false) }
    var canvasZoom by remember { mutableStateOf(1f) }
    var canvasPanX by remember { mutableStateOf(0f) }
    var canvasPanY by remember { mutableStateOf(0f) }
    var pageLayout by remember { mutableStateOf(1) }
    var expandedSheet by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(false) }
    var dialogue by remember { mutableStateOf("Write dialogue here") }
    var message by remember { mutableStateOf("Choose a layout, add dialogue and start drawing.") }
    var saving by remember { mutableStateOf(false) }
    var aiMode by remember { mutableStateOf("SKETCH_TO_ANIME") }
    var aiPrompt by remember { mutableStateOf("") }
    var aiImageBase64 by remember { mutableStateOf<String?>(null) }
    var aiMimeType by remember { mutableStateOf("image/jpeg") }
    var aiOutputBase64 by remember { mutableStateOf<String?>(null) }
    var aiOutputMime by remember { mutableStateOf("image/png") }
    var aiText by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    var aiMessage by remember { mutableStateOf("Choose an AI tool to get started.") }

    // Keep the zoomed page reachable: translations are bounded to the visible canvas size.
    fun setCanvasZoom(requested: Float) {
        val next = requested.coerceIn(1f, 3f)
        canvasZoom = next
        val maxX = canvasSize.width * (next - 1f) / 2f
        val maxY = canvasSize.height * (next - 1f) / 2f
        canvasPanX = if (next == 1f) 0f else canvasPanX.coerceIn(-maxX, maxX)
        canvasPanY = if (next == 1f) 0f else canvasPanY.coerceIn(-maxY, maxY)
    }
    fun panCanvas(dx: Float, dy: Float) {
        if (canvasZoom <= 1f) return
        val maxX = canvasSize.width * (canvasZoom - 1f) / 2f
        val maxY = canvasSize.height * (canvasZoom - 1f) / 2f
        canvasPanX = (canvasPanX + dx).coerceIn(-maxX, maxX)
        canvasPanY = (canvasPanY + dy).coerceIn(-maxY, maxY)
    }

    val aiScope = rememberCoroutineScope()
    val aiImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IOException("Could not read selected image.")
                if (bytes.size > 6 * 1024 * 1024) throw IOException("Please choose an image smaller than 6 MB.")
                aiImageBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                aiMimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                aiOutputBase64 = null
                aiMessage = "Image ready for AI processing."
            } catch (e: Exception) {
                aiImageBase64 = null
                aiMessage = e.message ?: "Could not load that image."
            }
        }
    }
    val aiOutputBitmap = remember(aiOutputBase64) {
        aiOutputBase64?.let {
            try {
                val bytes = Base64.decode(it, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) { null }
        }
    }
    val palette = listOf(Color(0xFF17131F), Color(0xFFEF4444), Color(0xFF2563EB), Color(0xFF16A34A), Color(0xFF9333EA), Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF6B7280))

    fun runAi() {
        if (aiPrompt.isBlank()) { aiMessage = "Describe what you want the AI to create."; return }
        if ((aiMode == "SKETCH_TO_ANIME" || aiMode == "AI_COLORING") && aiImageBase64 == null) {
            aiMessage = "Choose a sketch or line-art image first."; return
        }
        aiBusy = true
        aiMessage = "ArtVault AI is working…"
        aiText = ""
        aiOutputBase64 = null
        aiScope.launch {
            try {
                val result = ApiClient.api.generateAi(
                    AiRequest(aiMode, aiPrompt.trim(), aiImageBase64, aiMimeType)
                )
                aiText = result.text.orEmpty()
                aiOutputBase64 = result.imageBase64
                aiOutputMime = result.mimeType ?: "image/png"
                aiMessage = if (result.imageBase64 != null) "AI artwork generated. Review it below." else "AI response ready."
            } catch (e: HttpException) {
                val detail = e.response()?.errorBody()?.string()?.take(260)
                aiMessage = detail?.takeIf { it.isNotBlank() } ?: "AI request failed (HTTP ${e.code()})."
            } catch (e: IOException) {
                aiMessage = "Could not connect to ArtVault AI. Check your internet connection."
            } catch (e: Exception) {
                aiMessage = e.message?.take(180) ?: "AI request failed."
            } finally {
                aiBusy = false
            }
        }
    }

    fun saveArtwork() {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) { message = "Drawing page is not ready yet."; return }
        if (strokes.isEmpty() && activePoints.isEmpty() && bubbles.isEmpty()) { message = "Add a drawing or dialogue before saving."; return }
        saving = true
        try {
            val bitmapWidth = 1240
            val bitmapHeight = (bitmapWidth.toFloat() * canvasSize.height / canvasSize.width).toInt().coerceAtLeast(1600)
            val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
            try {
                val c = android.graphics.Canvas(bitmap)
                c.drawColor(android.graphics.Color.WHITE)
                c.save()
                c.scale(bitmapWidth.toFloat() / canvasSize.width, bitmapHeight.toFloat() / canvasSize.height)
                val density = context.resources.displayMetrics.density
                val panelPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(34, 34, 34)
                    style = NativePaint.Style.STROKE
                    strokeWidth = 3f * density
                }
                mangaPanelRects(canvasSize.width.toFloat(), canvasSize.height.toFloat(), pageLayout).forEach {
                    c.drawRect(it.left, it.top, it.right, it.bottom, panelPaint)
                }
                val all = strokes + if (activePoints.isNotEmpty()) listOf(MangaStroke(activePoints, if (tool == "ERASER") Color.White else brushColor, if (tool == "ERASER") brushSize * 3f else brushSize)) else emptyList()
                all.forEach { stroke ->
                    val p = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                        color = stroke.color.toArgb()
                        style = NativePaint.Style.STROKE
                        strokeWidth = stroke.width * density
                        strokeCap = NativePaint.Cap.ROUND
                        strokeJoin = NativePaint.Join.ROUND
                    }
                    if (stroke.points.size == 1) c.drawCircle(stroke.points[0].x, stroke.points[0].y, p.strokeWidth / 2f, p)
                    else {
                        val path = NativePath()
                        path.moveTo(stroke.points.first().x, stroke.points.first().y)
                        stroke.points.drop(1).forEach { path.lineTo(it.x, it.y) }
                        c.drawPath(path, p)
                    }
                }
                bubbles.forEach { bubble ->
                    val cx = bubble.centerX * canvasSize.width
                    val cy = bubble.centerY * canvasSize.height
                    val rx = canvasSize.width * 0.22f
                    val ry = canvasSize.height * 0.085f
                    val fill = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = NativePaint.Style.FILL }
                    val outline = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK; style = NativePaint.Style.STROKE; strokeWidth = 3f * density }
                    c.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, fill)
                    c.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, outline)
                    val tail = NativePath().apply { moveTo(cx - rx * 0.45f, cy + ry * 0.78f); lineTo(cx - rx * 0.72f, cy + ry * 1.48f); lineTo(cx - rx * 0.05f, cy + ry * 0.98f) }
                    c.drawPath(tail, outline)
                    val textPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.BLACK
                        textSize = 17f * density
                        textAlign = NativePaint.Align.CENTER
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    }
                    val words = bubble.text.trim().split(Regex("\\s+"))
                    val lines = mutableListOf<String>()
                    var line = ""
                    words.forEach { word ->
                        val candidate = if (line.isEmpty()) word else "$line $word"
                        if (textPaint.measureText(candidate) > rx * 1.55f && line.isNotEmpty()) { lines.add(line); line = word } else line = candidate
                    }
                    if (line.isNotEmpty()) lines.add(line)
                    val lineHeight = textPaint.textSize * 1.15f
                    val firstY = cy - (lines.size - 1) * lineHeight / 2f
                    lines.take(3).forEachIndexed { index, value -> c.drawText(value, cx, firstY + index * lineHeight, textPaint) }
                }
                c.restore()
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "ArtVault-Manga-${System.currentTimeMillis()}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ArtVault")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: throw IOException("Could not create the gallery image.")
                try {
                    resolver.openOutputStream(uri)?.use {
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) throw IOException("PNG export failed.")
                    } ?: throw IOException("Could not open the gallery image.")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                    message = "Saved to Pictures/ArtVault in your phone gallery!"
                    onSaved()
                } catch (e: Exception) { resolver.delete(uri, null, null); throw e }
            } finally { bitmap.recycle() }
        } catch (e: Exception) {
            message = e.message?.take(140) ?: "Could not save artwork. Please try again."
        } finally { saving = false }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("MANGA STUDIO", color = StudioPink, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text("A creator's desk: build panels, ink your scene and give characters a voice.", color = Muted, fontSize = 13.sp)
        Card(modifier = Modifier.fillMaxWidth().border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(16.dp)), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF111E32))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("✦ AI MANGA STUDIO", color = Gold, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Sketch-to-anime · Character creator · Manga assistant · AI colouring", color = Muted, fontSize = 12.sp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SKETCH_TO_ANIME" to "SKETCH → ANIME", "CHARACTER_CREATOR" to "CHARACTER", "MANGA_ASSISTANT" to "STORY ASSISTANT", "AI_COLORING" to "AI COLOURING").chunked(2).forEach { group ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            group.forEach { (key, label) ->
                                if (aiMode == key) Button(onClick = { aiMode = key }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text(label, fontSize = 9.sp) }
                                else OutlinedButton(onClick = { aiMode = key }, modifier = Modifier.weight(1f)) { Text(label, fontSize = 9.sp) }
                            }
                        }
                    }
                }
                if (aiMode == "SKETCH_TO_ANIME" || aiMode == "AI_COLORING") {
                    OutlinedButton(onClick = { aiImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (aiImageBase64 == null) "SELECT SKETCH / LINE ART" else "CHANGE SELECTED IMAGE")
                    }
                    Text(if (aiImageBase64 == null) "An image is required for this tool." else "Image selected and ready.", color = Muted, fontSize = 11.sp)
                }
                OutlinedTextField(
                    value = aiPrompt, onValueChange = { aiPrompt = it.take(3000) },
                    label = { Text(when (aiMode) {
                        "SKETCH_TO_ANIME" -> "Describe the anime finish you want"
                        "CHARACTER_CREATOR" -> "Describe your original character"
                        "AI_COLORING" -> "Describe the colours and mood"
                        else -> "Describe your story, scene or dialogue request"
                    }) },
                    minLines = 2, modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { runAi() }, enabled = !aiBusy, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    if (aiBusy) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White) else Text("GENERATE WITH AI")
                }
                Text(aiMessage, color = Muted, fontSize = 11.sp)
                if (aiOutputBitmap != null) {
                    Image(bitmap = aiOutputBitmap!!.asImageBitmap(), contentDescription = "Generated ArtVault AI artwork", modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp), contentScale = ContentScale.Fit)
                }
                if (aiText.isNotBlank()) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1424)), modifier = Modifier.fillMaxWidth()) {
                        Text(aiText, color = Color.White, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                    }
                }
            }
        }
        Text("PAGE TEMPLATES", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(listOf(1, 2, 3), listOf(4, 5, 6)).forEach { group ->
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                    group.forEach { layout ->
                        val label = when (layout) { 1 -> "ONE"; 2 -> "STACK"; 3 -> "HERO"; 4 -> "GRID"; 5 -> "DUO"; else -> "STRIPS" }
                        if (pageLayout == layout) Button(onClick = { pageLayout = layout }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text(label, fontSize = 10.sp) }
                        else OutlinedButton(onClick = { pageLayout = layout }, modifier = Modifier.weight(1f)) { Text(label, fontSize = 10.sp) }
                    }
                }
            }
        }
        Text("CANVAS ZOOM & NAVIGATION", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { setCanvasZoom(canvasZoom - 0.2f) }, modifier = Modifier.weight(1f), enabled = canvasZoom > 1f) { Text("− ZOOM OUT") }
            Text("${(canvasZoom * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { setCanvasZoom(canvasZoom + 0.2f) }, modifier = Modifier.weight(1f), enabled = canvasZoom < 3f) { Text("+ ZOOM IN") }
            TextButton(onClick = { setCanvasZoom(1f) }) { Text("FIT") }
        }
        Slider(value = canvasZoom, onValueChange = { setCanvasZoom(it) }, valueRange = 1f..3f)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("PAN", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { panCanvas(0f, -48f) }, enabled = canvasZoom > 1f && canvasPanY > -(canvasSize.height * (canvasZoom - 1f) / 2f)) { Text("↑") }
            OutlinedButton(onClick = { panCanvas(-48f, 0f) }, enabled = canvasZoom > 1f && canvasPanX > -(canvasSize.width * (canvasZoom - 1f) / 2f)) { Text("←") }
            OutlinedButton(onClick = { panCanvas(48f, 0f) }, enabled = canvasZoom > 1f && canvasPanX < (canvasSize.width * (canvasZoom - 1f) / 2f)) { Text("→") }
            OutlinedButton(onClick = { panCanvas(0f, 48f) }, enabled = canvasZoom > 1f && canvasPanY < (canvasSize.height * (canvasZoom - 1f) / 2f)) { Text("↓") }
        }
        Text("Zoom up to 300% for detail work. Use the arrows to move around the enlarged page; FIT resets the view.", color = Muted, fontSize = 11.sp)
        Text("SHEET WORKSPACE", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { expandedSheet = !expandedSheet }, modifier = Modifier.weight(1f)) { Text(if (expandedSheet) "COMPACT SHEET" else "ENLARGE SHEET") }
            OutlinedButton(onClick = { showGrid = !showGrid }, modifier = Modifier.weight(1f)) { Text(if (showGrid) "HIDE GRID" else "SHOW GRID") }
        }
        Text(if (expandedSheet) "Large drawing sheet · more room for detailed linework" else "Standard sheet · enlarge it whenever you need more room", color = Muted, fontSize = 11.sp)
        Card(modifier = Modifier.fillMaxWidth().border(1.dp, Violet.copy(alpha = 0.45f), RoundedCornerShape(12.dp)), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Canvas(modifier = Modifier.fillMaxWidth().height(if (expandedSheet) 680.dp else 440.dp).background(Color.White).graphicsLayer { scaleX = canvasZoom; scaleY = canvasZoom; translationX = canvasPanX; translationY = canvasPanY }.onSizeChanged { canvasSize = it }.pointerInput(tool, brushColor, brushSize, canvasZoom, canvasPanX, canvasPanY) {
                detectDragGestures(
                    onDragStart = { position ->
                        // PointerInput coordinates are already mapped into this Canvas' local space
                        // by Compose, including the graphicsLayer scale and translation.
                        activePoints = listOf(position)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        activePoints = activePoints + change.position
                    },
                    onDragEnd = {
                        if (activePoints.isNotEmpty()) {
                            val finishedPoints = stabilizeMangaPoints(activePoints, stabilizerStrength)
                            val strokeColor = if (tool == "ERASER") Color.White else brushColor
                            val strokeWidth = if (tool == "ERASER") brushSize * 3f else brushSize
                            val completed = mutableListOf(MangaStroke(finishedPoints, strokeColor, strokeWidth))
                            if (symmetryEnabled && canvasSize.width > 0) {
                                completed.add(MangaStroke(finishedPoints.map { Offset(canvasSize.width - it.x, it.y) }, strokeColor, strokeWidth))
                            }
                            strokes = strokes + completed
                            redoStrokes = emptyList()
                        }
                        activePoints = emptyList()
                    },
                    onDragCancel = { activePoints = emptyList() }
                )
            }) {
                if (showGrid) {
                    val step = 32.dp.toPx()
                    var gx = 0f
                    while (gx <= size.width) { drawLine(Color(0x1A6688AA), Offset(gx, 0f), Offset(gx, size.height), 0.7.dp.toPx()); gx += step }
                    var gy = 0f
                    while (gy <= size.height) { drawLine(Color(0x1A6688AA), Offset(0f, gy), Offset(size.width, gy), 0.7.dp.toPx()); gy += step }
                }
                mangaPanelRects(size.width, size.height, pageLayout).forEach { drawRect(Color(0xFF222222), Offset(it.left, it.top), androidx.compose.ui.geometry.Size(it.width, it.height), style = Stroke(width = 3.dp.toPx())) }
                (strokes + if (activePoints.isNotEmpty()) listOf(MangaStroke(activePoints, if (tool == "ERASER") Color.White else brushColor, if (tool == "ERASER") brushSize * 3f else brushSize)) else emptyList()).forEach { stroke ->
                    stroke.points.zipWithNext().forEach { (from, to) -> drawLine(stroke.color, from, to, stroke.width.dp.toPx(), cap = StrokeCap.Round) }
                    if (stroke.points.size == 1) drawCircle(stroke.color, radius = stroke.width.dp.toPx() / 2f, center = stroke.points.first())
                }
                bubbles.forEach { bubble ->
                    val cx = bubble.centerX * size.width
                    val cy = bubble.centerY * size.height
                    val rx = size.width * 0.22f
                    val ry = size.height * 0.085f
                    drawOval(Color.White, Offset(cx - rx, cy - ry), androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f))
                    drawOval(Color.Black, Offset(cx - rx, cy - ry), androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f), style = Stroke(width = 2.5.dp.toPx()))
                    drawLine(Color.Black, Offset(cx - rx * 0.45f, cy + ry * 0.78f), Offset(cx - rx * 0.72f, cy + ry * 1.48f), 2.5.dp.toPx())
                    drawLine(Color.Black, Offset(cx - rx * 0.72f, cy + ry * 1.48f), Offset(cx - rx * 0.05f, cy + ry * 0.98f), 2.5.dp.toPx())
                    drawContext.canvas.nativeCanvas.drawText(bubble.text.take(28), cx, cy + 4.dp.toPx(), NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.BLACK
                        textSize = 12.dp.toPx()
                        textAlign = NativePaint.Align.CENTER
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    })
                }
            }
        }
        Text("DIALOGUE & EFFECTS", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = dialogue, onValueChange = { dialogue = it.take(90) }, label = { Text("Character dialogue") }, supportingText = { Text("Keep it short for a clean manga bubble · 90 characters max") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = {
                if (canvasSize.width > 0 && canvasSize.height > 0 && dialogue.isNotBlank()) {
                    val nextY = 0.22f + (bubbles.size % 4) * 0.16f
                    bubbles = bubbles + MangaBubble(0.5f, nextY.coerceAtMost(0.78f), dialogue.trim())
                    dialogue = ""
                    message = "Speech bubble and dialogue added to your page."
                } else message = "Enter dialogue after the page has loaded."
            }, modifier = Modifier.weight(1f)) { Text("ADD DIALOGUE BUBBLE", fontSize = 9.sp) }
            OutlinedButton(onClick = {
                if (canvasSize.width > 0 && canvasSize.height > 0) {
                    val cx = canvasSize.width / 2f; val cy = canvasSize.height / 2f
                    val lines = (0 until 16).map { i ->
                        val a = (i / 16f) * 2f * Math.PI
                        val dx = kotlin.math.cos(a).toFloat(); val dy = kotlin.math.sin(a).toFloat()
                        MangaStroke(listOf(Offset(cx + dx * canvasSize.width * 0.42f, cy + dy * canvasSize.height * 0.42f), Offset(cx + dx * canvasSize.width * 0.18f, cy + dy * canvasSize.height * 0.18f)), brushColor, brushSize)
                    }
                    strokes = strokes + lines; redoStrokes = emptyList(); message = "Manga speed-line effect added."
                } else message = "Wait for the page to load."
            }, modifier = Modifier.weight(1f)) { Text("SPEED LINES", fontSize = 10.sp) }
        }
        if (bubbles.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${bubbles.size} dialogue bubble(s)", color = Muted, fontSize = 12.sp)
                TextButton(onClick = { bubbles = bubbles.dropLast(1); message = "Last dialogue bubble removed." }) { Text("REMOVE LAST") }
            }
        }
        Text("PRO TOOLKIT", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("PENCIL", "G-PEN", "BRUSH", "ERASER").forEach { name ->
                if (tool == name) Button(onClick = { tool = name }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text(name, fontSize = 9.sp) }
                else OutlinedButton(onClick = {
                    tool = name
                    if (name == "G-PEN") brushSize = 2.2f
                    if (name == "BRUSH") brushSize = 8f
                    if (name == "PENCIL") { pencilPreset = "HB"; brushColor = Color(0xFF444444); brushSize = 2.8f }
                }, modifier = Modifier.weight(1f)) { Text(name, fontSize = 9.sp) }
            }
        }
        Text("GRAPHITE PENCILS · H / HB / B / 2B / 4B / 6B", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        listOf(
            "H" to (Color(0xFF777777) to 1.3f),
            "HB" to (Color(0xFF444444) to 2.0f),
            "B" to (Color(0xFF333333) to 2.7f),
            "2B" to (Color(0xFF242424) to 3.4f),
            "4B" to (Color(0xFF171717) to 4.3f),
            "6B" to (Color(0xFF0B0B0B) to 5.2f),
            "8B" to (Color(0xFF050505) to 6.4f)
        ).chunked(3).forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                group.forEach { (name, preset) ->
                    val selected = pencilPreset == name && tool == "PENCIL"
                    if (selected) Button(onClick = { pencilPreset = name; brushColor = preset.first; brushSize = preset.second; tool = "PENCIL" }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text(name, fontSize = 11.sp) }
                    else OutlinedButton(onClick = { pencilPreset = name; brushColor = preset.first; brushSize = preset.second; tool = "PENCIL" }, modifier = Modifier.weight(1f)) { Text(name, fontSize = 11.sp) }
                }
            }
        }
        Text("GRAPHITE SHADING", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { pencilPreset = "SOFT SHADE"; brushColor = Color(0x44333333); brushSize = 18f; tool = "BRUSH" }, modifier = Modifier.weight(1f)) { Text("SOFT SHADE", fontSize = 9.sp) }
            OutlinedButton(onClick = { pencilPreset = "DENSE SHADE"; brushColor = Color(0x88303030); brushSize = 10f; tool = "BRUSH" }, modifier = Modifier.weight(1f)) { Text("DENSE SHADE", fontSize = 9.sp) }
        }
        Text("BRUSH SIZE · ${brushSize.toInt()}", color = Muted, fontSize = 12.sp)
        Slider(value = brushSize, onValueChange = { brushSize = it }, valueRange = 1f..16f)
        Text("LINE STABILIZER · ${(stabilizerStrength * 100).toInt()}%", color = Muted, fontSize = 12.sp)
        Slider(value = stabilizerStrength, onValueChange = { stabilizerStrength = it }, valueRange = 0f..1f)
        OutlinedButton(onClick = { symmetryEnabled = !symmetryEnabled }, modifier = Modifier.fillMaxWidth()) {
            Text(if (symmetryEnabled) "MIRROR DRAWING · ON" else "ENABLE MIRROR DRAWING")
        }
        Text("COLOURS", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
            palette.forEach { shade -> Box(modifier = Modifier.size(29.dp).background(shade, RoundedCornerShape(50)).border(if (brushColor == shade) 3.dp else 1.dp, if (brushColor == shade) Gold else Muted, RoundedCornerShape(50)).clickable { brushColor = shade; tool = "PEN" }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = {
                if (strokes.isNotEmpty()) { redoStrokes = redoStrokes + strokes.last(); strokes = strokes.dropLast(1); message = "Last stroke undone." }
                else if (bubbles.isNotEmpty()) { bubbles = bubbles.dropLast(1); message = "Last dialogue bubble undone." }
            }, modifier = Modifier.weight(1f)) { Text("UNDO") }
            OutlinedButton(onClick = {
                if (redoStrokes.isNotEmpty()) { strokes = strokes + redoStrokes.last(); redoStrokes = redoStrokes.dropLast(1); message = "Stroke restored." }
            }, modifier = Modifier.weight(1f), enabled = redoStrokes.isNotEmpty()) { Text("REDO") }
            OutlinedButton(onClick = { strokes = emptyList(); redoStrokes = emptyList(); bubbles = emptyList(); activePoints = emptyList(); message = "Page cleared." }, modifier = Modifier.weight(1f)) { Text("CLEAR") }
        }
        Button(onClick = { saveArtwork() }, enabled = !saving, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
            if (saving) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White) else Text("SAVE TO PHONE GALLERY · PNG")
        }
        Text(message, color = Muted, fontSize = 12.sp)
        Text("Exported pages are saved in Pictures/ArtVault.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun TaskBoard(username: String) {
    val tasks = listOf(
        Triple("explore-community", "Explore the community", "Open Explore Art and discover 3 artists."),
        Triple("create-manga", "Create something new", "Draw a manga page in Manga Studio and save it."),
        Triple("publish-artwork", "Share your creativity", "Publish an original artwork in My Gallery."),
        Triple("comment-artwork", "Support another artist", "Post a thoughtful comment on an artwork."),
        Triple("view-artwork", "Discover an artwork", "Open an artwork using the VIEW ART option."),
        Triple("publish-two-artworks", "Build your art collection", "Publish at least 2 original artworks to your gallery.")
    )
    val xpRewards = mapOf("explore-community" to 25, "create-manga" to 50, "publish-artwork" to 50, "comment-artwork" to 25, "view-artwork" to 10, "publish-two-artworks" to 40)
    val scope = rememberCoroutineScope()
    var completed by remember(username) { mutableStateOf<Set<String>>(emptySet()) }
    var weeklyXp by remember(username) { mutableStateOf(0) }
    var lifetimeXp by remember(username) { mutableStateOf(0) }
    var leaderboard by remember(username) { mutableStateOf<List<com.artvault.android.data.LeaderboardEntry>>(emptyList()) }
    var loading by remember(username) { mutableStateOf(true) }
    var busyTask by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("Loading your ArtVault progress…") }

    fun refresh() {
        scope.launch {
            loading = true
            try {
                val progress = ApiClient.api.myChallengeProgress()
                completed = progress.completedTaskKeys.toSet()
                weeklyXp = progress.weeklyXp
                lifetimeXp = progress.lifetimeXp.takeIf { it > 0 } ?: progress.totalXp
                leaderboard = ApiClient.api.challengeLeaderboard()
                notice = "Your progress is synced with the ArtVault server."
            } catch (e: Exception) {
                notice = "Could not sync progress. Please check your login session and try again."
            } finally { loading = false }
        }
    }
    LaunchedEffect(username) { refresh() }

    Column {
        Spacer(Modifier.height(18.dp))
        Text("TASKS & XP", color = TaskGreen, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, TaskGreen.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("THIS WEEK’S EXP", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("$weeklyXp XP", color = Gold, fontSize = 32.sp, fontWeight = FontWeight.Black)
                Text("Lifetime EXP: $lifetimeXp XP", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("${completed.size} of ${tasks.size} weekly challenges completed", color = Muted, fontSize = 12.sp)
                Text("Weekly tasks reset every Monday. Lifetime EXP is never reset.", color = TaskGreen, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("XP REWARD TABLE", color = Gold, fontWeight = FontWeight.Bold)
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp)) {
                tasks.forEach { task ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(task.second, color = Color.White, fontSize = 12.sp)
                        Text("+${xpRewards[task.first] ?: 0} XP", color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Text("Up to 200 EXP each week · tasks can be completed again next week.", color = Muted, fontSize = 11.sp)
            }
        }
        Text("COMMUNITY CHALLENGES", color = Gold, fontWeight = FontWeight.Bold)
        Text("Complete these activities to earn this week’s EXP. The same challenges become available again every Monday.", color = Muted, fontSize = 12.sp)
        tasks.forEach { task ->
            val isDone = task.first in completed
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).border(
                    1.dp, if (isDone) Gold.copy(alpha = 0.55f) else Violet.copy(alpha = 0.18f),
                    RoundedCornerShape(14.dp)
                ),
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isDone) "DONE" else "○",
                        color = if (isDone) TaskGreen else Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Column(Modifier.weight(1f).padding(start = 6.dp)) {
                        Text(task.second, fontWeight = FontWeight.SemiBold)
                        Text(task.third, color = Muted, fontSize = 12.sp)
                    }
                    Text(
                        if (busyTask == task.first) "AWARDING..." else if (isDone) "EARNED" else "+${xpRewards[task.first] ?: 0} XP",
                        color = if (isDone) TaskGreen else Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(notice, color = Muted, fontSize = 11.sp)
        OutlinedButton(onClick = { refresh() }, modifier = Modifier.fillMaxWidth(), enabled = !loading) {
            Text(if (loading) "SYNCING…" else "REFRESH XP & LEADERBOARD")
        }
        Spacer(Modifier.height(14.dp))
        Text("LIFETIME EXP LEADERBOARD", color = Gold, fontWeight = FontWeight.Bold)
        if (leaderboard.isEmpty()) {
            Text("No creator scores yet. Complete a challenge to appear here.", color = Muted, fontSize = 12.sp)
        } else {
            leaderboard.take(20).forEachIndexed { index, entry ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("#${index + 1}  ${entry.username}", fontWeight = FontWeight.SemiBold)
                            Text("${entry.completedChallenges} challenges", color = Muted, fontSize = 11.sp)
                        }
                        Text("${entry.totalXp} EXP", color = Gold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


@Composable
private fun FreeFireTournamentScreen(isAdmin: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var leader by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var member2 by remember { mutableStateOf("") }
    var member3 by remember { mutableStateOf("") }
    var member4 by remember { mutableStateOf("") }
    var transaction by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var registrations by remember { mutableStateOf<List<FreeFireRegistration>>(emptyList()) }
    val fire = Color(0xFFFF783E)
    fun refresh() { scope.launch { try { registrations = ApiClient.api.freeFireRegistrations() } catch (_: Exception) { message = "Could not load tournament requests." } } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(Modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(20.dp)).border(1.dp, fire.copy(alpha=.75f), RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF201015)), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🔥 FF 🔥", color = fire, fontSize = 34.sp, fontWeight = FontWeight.Black)
                Text("FREE FIRE TOURNAMENT", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text("SQUAD REGISTRATION · 4 PLAYERS", color = Color(0xFFFFC7A6), fontSize = 11.sp)
            }
        }
        if (isAdmin) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TEAM APPROVALS", color = fire, fontWeight = FontWeight.Bold)
                TextButton(onClick = { refresh() }) { Text("REFRESH") }
            }
            LaunchedEffect(Unit) { refresh() }
            registrations.forEach { team ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(team.leaderGameName, color = fire, fontWeight = FontWeight.Bold)
                        Text("Gmail: ${team.leaderEmail}", color = Color.White)
                        Text("Players: ${team.memberTwoId} · ${team.memberThreeId} · ${team.memberFourId}", color = Muted, fontSize = 12.sp)
                        Text("₹${team.amount ?: 120.0} · UPI: ${team.upiTransactionId}", color = Gold, fontSize = 12.sp)
                        Text("Status: ${team.status}", color = Muted)
                        if (team.status == "PENDING") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { scope.launch { try { ApiClient.api.approveFreeFireTeam(team.id); message = "Approved. Confirmation email sent to team leader."; refresh() } catch (_: Exception) { message = "Approval was saved or attempted, but email delivery failed. Use RESEND EMAIL after checking the mail service."; refresh() } } }, colors = ButtonDefaults.buttonColors(containerColor = fire)) { Text("APPROVE + EMAIL") }
                            OutlinedButton(onClick = { scope.launch { try { ApiClient.api.rejectFreeFireTeam(team.id); message = "Team rejected."; refresh() } catch (_: Exception) { message = "Could not reject team." } } }) { Text("REJECT") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (team.status == "APPROVED") {
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        try {
                                            ApiClient.api.resendFreeFireConfirmation(team.id)
                                            message = "Confirmation email request accepted for ${team.leaderEmail}. Check the recipient inbox and Render logs."
                                            refresh()
                                        } catch (error: Exception) {
                                            message = "Email resend failed. Check the mail service and try again."
                                        }
                                    }
                                }) { Text("RESEND EMAIL") }
                            }
                            var confirmDelete by remember(team.id) { mutableStateOf(false) }
                            OutlinedButton(onClick = { confirmDelete = true }) { Text("DELETE REGISTRATION") }
                            if (confirmDelete) {
                                AlertDialog(
                                    onDismissRequest = { confirmDelete = false },
                                    title = { Text("Delete tournament registration?") },
                                    text = { Text("Permanently delete registration #${team.id} for ${team.leaderGameName}? This cannot be undone. It will not delete the ArtVault member account or payment record.") },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            confirmDelete = false
                                            scope.launch {
                                                try {
                                                    ApiClient.api.deleteFreeFireRegistration(team.id)
                                                    message = "Free Fire registration #${team.id} deleted."
                                                    refresh()
                                                } catch (error: Exception) {
                                                    message = "Could not delete this tournament registration. Check admin access and try again."
                                                }
                                            }
                                        }) { Text("DELETE") }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { confirmDelete = false }) { Text("CANCEL") }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Text("TEAM LEADER", color = fire, fontWeight = FontWeight.Bold)
            OutlinedTextField(leader, { leader = it }, label = { Text("Free Fire account name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(email, { email = it }, label = { Text("Team leader Gmail address") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("SQUAD MEMBERS", color = fire, fontWeight = FontWeight.Bold)
            OutlinedTextField(member2, { member2 = it }, label = { Text("Player 2 — Free Fire ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(member3, { member3 = it }, label = { Text("Player 3 — Free Fire ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(member4, { member4 = it }, label = { Text("Player 4 — Free Fire ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF24140F))) {
                Column(Modifier.padding(14.dp)) {
                    Text("TOURNAMENT ENTRY PAYMENT", color = fire, fontWeight = FontWeight.Bold)
                    Text("₹30 × 4 players = ₹120", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Pay ₹120 using the UPI app's mobile-number option. Enter 9493950616 and confirm the recipient name in your UPI app before paying. Admin verifies the transaction manually.", color = Muted, fontSize = 12.sp)
                    Button(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Free Fire payment mobile number", "9493950616"))
                        message = "Payment number copied. Open your UPI app, choose mobile number, and verify the recipient before paying."
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = fire)) { Text("COPY PAYMENT NUMBER") }
                }
            }
            OutlinedTextField(transaction, { transaction = it }, label = { Text("UPI transaction ID / reference") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(enabled = !busy, onClick = {
                if (listOf(leader,email,member2,member3,member4,transaction).any { it.isBlank() }) { message = "Complete all four player details and payment reference."; return@Button }
                if (!email.trim().lowercase().endsWith("@gmail.com")) { message = "Enter the team leader's Gmail address."; return@Button }
                busy = true
                scope.launch {
                    try {
                        ApiClient.api.registerFreeFireTeam(FreeFireRegistrationRequest(leader.trim(),email.trim(),member2.trim(),member3.trim(),member4.trim(),transaction.trim()))
                        message = "Team submitted! Your registration is pending admin payment verification. Email will arrive after approval."
                        leader=""; email=""; member2=""; member3=""; member4=""; transaction=""
                    } catch (e: Exception) { message = "Registration failed. Check your payment reference and connection, then try again." }
                    finally { busy = false }
                }
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = fire)) {
                Text(if (busy) "SUBMITTING…" else "SUBMIT TEAM REGISTRATION")
            }
        }
        if (message.isNotBlank()) Text(message, color = Gold, fontSize = 12.sp)
    }
}


@Composable
private fun AdminPremiumDashboard(
    requests: List<MembershipPaymentRequestItem>,
    onRefresh: () -> Unit,
    onApprove: (Long) -> Unit,
    onReject: (Long) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        Text("ADMIN DASHBOARD", color = Gold, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
        Text("Premium payment verification", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Review ₹20/year membership requests. Verify the payment reference before approving.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) { Text("REFRESH PREMIUM REQUESTS") }
        if (requests.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("No premium requests found.", color = Muted)
        }
        requests.sortedByDescending { it.submittedAt ?: "" }.forEach { request ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(request.username, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("₹${request.amount} · ${request.plan} · ${request.status}", color = Muted, fontSize = 12.sp)
                    Text("Transaction reference: ${request.transactionId}", color = Gold, fontSize = 12.sp)
                    if (request.status.equals("PENDING", true)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onApprove(request.id) }, colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("APPROVE") }
                            OutlinedButton(onClick = { onReject(request.id) }) { Text("REJECT") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainDashboard(username: String, role: String, status: String, onLogout: () -> Unit) {
    val dashboardMotion = rememberInfiniteTransition(label = "dashboard-depth")
    val heroTilt by dashboardMotion.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(animation = tween(3200), repeatMode = RepeatMode.Reverse),
        label = "hero-tilt"
    )
    val heroFloat by dashboardMotion.animateFloat(
        initialValue = 0f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(animation = tween(2400), repeatMode = RepeatMode.Reverse),
        label = "hero-float"
    )
    var selected by remember { mutableStateOf("Home") }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var workspaceExpanded by remember { mutableStateOf(false) }
    val workspaceShift by animateDpAsState(targetValue = if (workspaceExpanded) 30.dp else 0.dp, animationSpec = tween(520), label = "workspace-scroll-shift")
    var drawings by remember { mutableStateOf<List<Drawing>>(emptyList()) }
    var likeStates by remember { mutableStateOf<Map<Long, LikeStatus>>(emptyMap()) }
    var likingDrawings by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var loading by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var awardingTasks by remember { mutableStateOf<Set<String>>(emptySet()) }
    var artworkTitle by remember { mutableStateOf("") }
    var artworkDescription by remember { mutableStateOf("") }
    var selectedImage by remember { mutableStateOf<Uri?>(null) }
    var uploading by remember { mutableStateOf(false) }
    var activeDrawing by remember { mutableStateOf<Drawing?>(null) }
    var viewingDrawing by remember { mutableStateOf<Drawing?>(null) }
    var pendingDeleteDrawing by remember { mutableStateOf<Drawing?>(null) }
    var deletingDrawing by remember { mutableStateOf(false) }
    var comments by remember { mutableStateOf<List<CommentItem>>(emptyList()) }
    var newComment by remember { mutableStateOf("") }
    var commentBusy by remember { mutableStateOf(false) }
    var paymentRequests by remember { mutableStateOf<List<PaymentRequestItem>>(emptyList()) }
    var membershipStatus by remember { mutableStateOf(MembershipStatus()) }
    var membershipRequests by remember { mutableStateOf<List<MembershipPaymentRequestItem>>(emptyList()) }
    var membershipTransactionId by remember { mutableStateOf("") }
    var membershipBusy by remember { mutableStateOf(false) }
    var adminUsers by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var isSuperAdmin by remember { mutableStateOf(false) }
    var pendingDeleteMember by remember { mutableStateOf<AdminUser?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> selectedImage = uri }

    fun refreshArtwork() {
        scope.launch {
            loading = true
            try {
                drawings = ApiClient.api.drawings()
                val refreshedLikes = mutableMapOf<Long, LikeStatus>()
                drawings.forEach { artwork ->
                    try { refreshedLikes[artwork.id] = ApiClient.api.likeStatus(artwork.id) }
                    catch (_: Exception) { refreshedLikes[artwork.id] = likeStates[artwork.id] ?: LikeStatus() }
                }
                likeStates = refreshedLikes
                notice = ""
            } catch (e: Exception) {
                notice = "Artwork could not be loaded. Please check your connection and sign-in session."
            } finally { loading = false }
        }
    }
    fun toggleArtworkLike(drawingId: Long) {
        if (drawingId in likingDrawings) return
        likingDrawings = likingDrawings + drawingId
        scope.launch {
            try {
                likeStates = likeStates + (drawingId to ApiClient.api.toggleLike(drawingId))
            } catch (_: Exception) {
                notice = "Like could not be updated. Check your connection and sign-in session."
            } finally {
                likingDrawings = likingDrawings - drawingId
            }
        }
    }

    fun awardChallenge(taskKey: String) {
        if (taskKey in awardingTasks) return
        awardingTasks = awardingTasks + taskKey
        scope.launch {
            try {
                val progress = ApiClient.api.myChallengeProgress()
                if (taskKey !in progress.completedTaskKeys) {
                    val result = ApiClient.api.completeChallenge(
                        com.artvault.android.data.ChallengeCompleteRequest(taskKey)
                    )
                    notice = "Challenge completed! +${result.xpAwarded} XP awarded automatically."
                }
            } catch (e: Exception) {
                notice = "Task completed, but XP could not sync. Open Tasks and refresh."
            } finally {
                awardingTasks = awardingTasks - taskKey
            }
        }
    }
    fun refreshPaymentRequests() {
        if (!role.equals("ADMIN", ignoreCase = true)) return
        scope.launch {
            try { paymentRequests = ApiClient.api.paymentRequests() }
            catch (e: Exception) { notice = "Admin requests could not be loaded. Please check the admin session." }
        }
    }

    fun refreshMembership() {
        scope.launch {
            try {
                membershipStatus = ApiClient.api.membershipStatus()
                if (role.equals("ADMIN", ignoreCase = true)) {
                    membershipRequests = ApiClient.api.membershipPaymentRequests()
                }
            } catch (_: Exception) {
                notice = "Premium membership details could not be loaded. Check your sign-in session."
            }
        }
    }
    fun refreshAdminUsers() {
        if (!role.equals("ADMIN", ignoreCase = true)) return
        scope.launch {
            try {
                val status = ApiClient.api.adminStatus()
                isSuperAdmin = status.isOwner
                adminUsers = ApiClient.api.adminUsers()
            } catch (e: Exception) { notice = "Admin user list could not be loaded. Please check the admin session." }
        }
    }
    LaunchedEffect(Unit) { refreshArtwork() }
    LaunchedEffect(selected, drawings, loading) {
        if (selected == "Explore" && !loading &&
            drawings.map { it.artistUsername }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.size >= 3
        ) {
            awardChallenge("explore-community")
        }
    }
    LaunchedEffect(role) { refreshPaymentRequests(); refreshAdminUsers(); refreshMembership() }

    if (pendingDeleteMember != null) {
        val member = pendingDeleteMember!!
        AlertDialog(
            onDismissRequest = { pendingDeleteMember = null },
            title = { Text("Delete ${member.username}?") },
            text = { Text("This permanently deletes this account and its associated drawings and activity. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteMember = null
                    scope.launch {
                        try {
                            ApiClient.api.deleteUserAccount(member.id)
                            notice = "Account deleted."
                            refreshAdminUsers()
                        } catch (e: Exception) {
                            notice = "Account deletion failed. Check owner access and connection."
                        }
                    }
                }) { Text("DELETE") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteMember = null }) { Text("CANCEL") } }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF111114),
                drawerContentColor = Color.White,
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier.size(52.dp).background(Color(0xFF29292E), RoundedCornerShape(18.dp)).border(1.dp, Color(0xFF77777F), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) { Text("A", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("ARTVAULT", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Text("CREATOR COMMUNITY", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
                        }
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            androidx.compose.material3.Icon(Icons.Filled.Menu, contentDescription = "Close menu", tint = Color(0xFFD8D8DC))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF202024))
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).background(Color(0xFF3A3A40), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                                androidx.compose.material3.Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFFE2E2E5))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(username, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(if (role.equals("ADMIN", true)) "ADMIN ACCOUNT" else "ARTVAULT MEMBER", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("WORKSPACE", color = Color(0xFF929298), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
                    val menuItems = listOf(
                        Triple("Home", Icons.Filled.Home, "Home"),
                        Triple("Explore Art", Icons.Filled.Explore, "Explore"),
                        Triple("My Gallery", Icons.Filled.PhotoLibrary, "Gallery"),
                        Triple("Tasks", Icons.Filled.TaskAlt, "Tasks"),
                        Triple("Manga Studio", Icons.Filled.PhotoLibrary, "Studio")
                    ) + listOf(
                        Triple("Teams", Icons.Filled.Groups, "Teams"),
                        Triple("FF Tournament", Icons.Filled.LocalFireDepartment, "FF Tournament")
                    ) + (if (role.equals("ADMIN", ignoreCase = true)) listOf(Triple("Admin Dashboard", Icons.Filled.Groups, "Admin")) else emptyList()) +
                        listOf(Triple("My Profile & Premium", Icons.Filled.Person, "Profile"))
                    menuItems.forEach { (label, icon, route) ->
                        val active = selected == route
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .background(if (active) Color(0xFF303035) else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable {
                                    selected = route
                                    if (route == "Explore" || route == "Gallery") refreshArtwork()
                                    scope.launch { drawerState.close() }
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Icon(icon, contentDescription = label, tint = if (active) Color.White else Color(0xFFBFC0C5), modifier = Modifier.size(21.dp))
                            Spacer(Modifier.width(16.dp))
                            Text(label, color = if (active) Color.White else Color(0xFFD0D0D4), fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp)
                            if (active) {
                                Spacer(Modifier.weight(1f))
                                Box(Modifier.size(6.dp).background(Color(0xFFD8D8DC), RoundedCornerShape(3.dp)))
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    androidx.compose.material3.HorizontalDivider(color = Color(0xFF34343A))
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            scope.launch {
                                try {
                                    ApiClient.api.logout()
                                    ApiClient.clearSession()
                                    drawerState.close()
                                    onLogout()
                                } catch (_: Exception) { notice = "Logout could not be confirmed. Please try again." }
                            }
                        }.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("↪", color = Color(0xFFD8D8DC), fontSize = 20.sp)
                        Spacer(Modifier.width(16.dp))
                        Text("Log out", color = Color(0xFFD8D8DC), fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("ARTVAULT · CREATE. CONNECT. INSPIRE.", color = Color(0xFF77777F), fontSize = 9.sp, letterSpacing = 0.8.sp)
                }
            }
        }
    ) {
    Column(Modifier.fillMaxSize().background(Color.Transparent)) {
        Column(Modifier.weight(1f).then(if (selected == "Studio") Modifier else Modifier.verticalScroll(rememberScrollState())).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    androidx.compose.material3.Icon(Icons.Filled.Menu, contentDescription = "Open navigation menu", tint = Color(0xFFD8D8DC))
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text("ART VAULT", color = Color(0xFFE4E4E7), fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                    Text("CREATE. CONNECT. INSPIRE.", color = Muted, fontSize = 9.sp, letterSpacing = 1.1.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Welcome, $username", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(status, color = Muted)
            if (notice.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(notice, color = Gold, fontSize = 12.sp)
            }
            when (selected) {
                "Teams" -> TeamScreen(username = username, role = role, isSuperAdmin = isSuperAdmin, onNotice = { notice = it })
                "Home" -> {
                    Spacer(Modifier.height(22.dp))
                    Card(modifier = Modifier.graphicsLayer { rotationX = heroTilt; translationY = -heroFloat; cameraDistance = 22f * density }.shadow(26.dp, RoundedCornerShape(22.dp)).border(1.dp, HomeCyan.copy(alpha = 0.55f), RoundedCornerShape(22.dp)), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(20.dp)) {
                            Text("Your creative journey", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("Explore artwork shared by the community and build your own gallery.", color = Muted)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { selected = "Explore"; refreshArtwork() },
                                colors = ButtonDefaults.buttonColors(containerColor = ExploreBlue)) { Text("EXPLORE ART") }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("YOUR WORKSPACE", color = Gold, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    listOf(
                        Triple("Explore Art", "Discover drawings from the community", "Explore"),
                        Triple("Manga Studio", "Tap to open your creative workspace", "Studio"),
                        Triple("My Gallery", "Your uploaded artwork", "Gallery"),
                        Triple("Tasks & XP", "Community challenges and rankings", "Tasks"),
                        Triple("Team Management", "Build and manage your team", "Teams")
                    ).forEachIndexed { index, item ->
                        val isStudio = item.third == "Studio"
                        val workspaceAccent = when (item.third) { "Explore" -> ExploreBlue; "Gallery" -> GalleryAmber; "Tasks" -> TaskGreen; "Teams" -> Color(0xFF9CCBFF); else -> StudioPink }
                        val slideDown = if (workspaceExpanded && !isStudio) workspaceShift else 0.dp
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp).graphicsLayer {
                                translationY = slideDown.toPx()
                                rotationX = if (isStudio) -2.5f else 1.2f
                                scaleX = if (isStudio && workspaceExpanded) 1.035f else 1f
                                scaleY = if (isStudio && workspaceExpanded) 1.035f else 1f
                                cameraDistance = 22f * density
                            }.shadow(if (isStudio) 22.dp else 14.dp, RoundedCornerShape(16.dp))
                                .border(if (isStudio) 2.dp else 1.dp, workspaceAccent.copy(alpha = if (isStudio) 0.85f else 0.48f), RoundedCornerShape(16.dp)),
                            colors = CardDefaults.cardColors(containerColor = if (isStudio) Color(0xFF142B4A) else Panel),
                            shape = RoundedCornerShape(16.dp),
                            onClick = {
                                if (isStudio) workspaceExpanded = !workspaceExpanded
                                selected = item.third
                            }
                        ) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(item.first, color = workspaceAccent, fontWeight = FontWeight.Bold)
                                Text(item.second, color = Muted, fontSize = 13.sp)
                                if (isStudio && workspaceExpanded) {
                                    Spacer(Modifier.height(7.dp))
                                    Text("✦  3D WORKSPACE OPEN  ·  TAP AGAIN TO FOLD", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                "Explore", "Gallery" -> {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        if (selected == "Explore") "COMMUNITY ARTWORK" else "MY GALLERY",
                        color = if (selected == "Explore") ExploreBlue else GalleryAmber,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        if (selected == "Explore") "A curated space for fresh ideas and original creations."
                        else "Your creative collection, all in one place.",
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(top = 5.dp, bottom = 4.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    if (selected == "Gallery") {
                        OutlinedTextField(
                            value = artworkTitle, onValueChange = { artworkTitle = it },
                            label = { Text("Artwork title") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = artworkDescription, onValueChange = { artworkDescription = it },
                            label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (selectedImage == null) "CHOOSE DRAWING" else "IMAGE SELECTED")
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val uri = selectedImage
                                if (artworkTitle.isBlank() || uri == null) {
                                    notice = "Enter a title and choose an image."
                                    return@Button
                                }
                                uploading = true
                                scope.launch {
                                    try {
                                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                            ?: throw IllegalStateException("Unable to read selected image")
                                        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                                        val extension = if (mime == "image/png") "png" else "jpg"
                                        val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
                                        val part = MultipartBody.Part.createFormData(
                                            "file", "artvault-" + System.currentTimeMillis() + "." + extension, body
                                        )
                                        ApiClient.api.uploadDrawing(
                                            artworkTitle.trim().toRequestBody("text/plain".toMediaTypeOrNull()),
                                            artworkDescription.trim().toRequestBody("text/plain".toMediaTypeOrNull()),
                                            part
                                        )
                                        artworkTitle = ""
                                        artworkDescription = ""
                                        selectedImage = null
                                        drawings = ApiClient.api.drawings()
                                        notice = "Artwork uploaded successfully!"
                                        awardChallenge("publish-artwork")
                                        if (drawings.count { it.artistUsername.equals(username, ignoreCase = true) } >= 2) {
                                            awardChallenge("publish-two-artworks")
                                        }
                                    } catch (e: Exception) {
                                        notice = "Upload failed. Check the image and your connection, then try again."
                                    } finally { uploading = false }
                                }
                            },
                            enabled = !uploading,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet)
                        ) {
                            if (uploading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White)
                            else Text("PUBLISH ARTWORK")
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    if (loading) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Violet)
                        }
                    } else {
                        val visible = if (selected == "Gallery") {
                            drawings.filter { it.artistUsername.equals(username, ignoreCase = true) }
                        } else drawings
                        if (visible.isEmpty()) {
                            Text(
                                if (selected == "Gallery") "Your gallery is waiting for its first artwork."
                                else "No community artwork is available yet.",
                                color = Muted, modifier = Modifier.padding(vertical = 22.dp)
                            )
                        }
                        visible.forEach { drawing ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp).graphicsLayer { rotationX = 0.8f; cameraDistance = 26f * density }.shadow(14.dp, RoundedCornerShape(18.dp)).border(1.dp, Violet.copy(alpha = 0.18f), RoundedCornerShape(18.dp)),
                                colors = CardDefaults.cardColors(containerColor = Panel),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    AsyncImage(
                                        model = drawing.imageUrl,
                                        contentDescription = drawing.title,
                                        modifier = Modifier.fillMaxWidth().height(240.dp).clickable { viewingDrawing = drawing; awardChallenge("view-artwork") },
                                        contentScale = ContentScale.Fit
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(drawing.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text("by ${drawing.artistUsername}", color = Gold, fontSize = 12.sp)
                                    if (!drawing.description.isNullOrBlank()) {
                                        Spacer(Modifier.height(5.dp))
                                        Text(drawing.description!!, color = Muted)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val likeStatus = likeStates[drawing.id] ?: LikeStatus()
                                        TextButton(
                                            enabled = drawing.id !in likingDrawings,
                                            onClick = { toggleArtworkLike(drawing.id) }
                                        ) { Text((if (likeStatus.liked) "♥ LIKED" else "♡ LIKE") + " · ${likeStatus.count}") }
                                        TextButton(onClick = { viewingDrawing = drawing; awardChallenge("view-artwork") }) {
                                            Text("VIEW ART")
                                        }
                                        TextButton(onClick = {
                                            activeDrawing = drawing
                                            newComment = ""
                                            scope.launch {
                                                try { comments = ApiClient.api.comments(drawing.id) }
                                                catch (e: Exception) { notice = "Comments could not be loaded." }
                                            }
                                        }) { Text("COMMENTS") }
                                    }
                                    if (role.equals("ADMIN", ignoreCase = true) ||
                                        drawing.artistUsername.equals(username, ignoreCase = true)) {
                                        Spacer(Modifier.height(6.dp))
                                        OutlinedButton(
                                            enabled = !deletingDrawing,
                                            onClick = { pendingDeleteDrawing = drawing },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF7777))
                                        ) {
                                            Text("DELETE THIS ARTWORK")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { refreshArtwork() }, modifier = Modifier.fillMaxWidth()) {
                        Text("REFRESH ARTWORK")
                    }
                }
                "Tasks" -> {
                    TaskBoard(username = username)
                }
                "FF Tournament" -> {
                    FreeFireTournamentScreen(isAdmin = role.equals("ADMIN", ignoreCase = true))
                }
                "Studio" -> {
                    MangaStudioPro(onSaved = { awardChallenge("create-manga") })
                }
                "Admin" -> {
                    AdminPremiumDashboard(
                        requests = membershipRequests,
                        onRefresh = { refreshMembership() },
                        onApprove = { requestId ->
                            scope.launch {
                                try {
                                    ApiClient.api.approveMembershipRequest(requestId)
                                    notice = "Premium request approved."
                                    refreshMembership()
                                } catch (e: Exception) {
                                    notice = "Approval failed. Check admin access and verify the payment reference."
                                }
                            }
                        },
                        onReject = { requestId ->
                            scope.launch {
                                try {
                                    ApiClient.api.rejectMembershipRequest(requestId)
                                    notice = "Premium request rejected."
                                    refreshMembership()
                                } catch (e: Exception) {
                                    notice = "Rejection failed. Check admin access and connection."
                                }
                            }
                        }
                    )
                }
                "Profile" -> {
                    Spacer(Modifier.height(18.dp))
                    Text("MY PROFILE", color = ProfileLilac, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Username: $username", color = Muted)
                    Text("Account role: $role", color = Muted)
                    Spacer(Modifier.height(16.dp))
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("ARTVAULT PREMIUM", color = Gold, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            Spacer(Modifier.height(6.dp))
                            Text("₹20 / year", color = Violet, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(if (membershipStatus.active) "ACTIVE · Expires ${membershipStatus.expiresAt ?: "date unavailable"}" else "NOT ACTIVE · Payment verification required", color = if (membershipStatus.active) Color(0xFF9DDBB0) else Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Includes Manga Studio, Artist Profile, Creator Cloud and Team Tools. Team Leader status is separate.", color = Muted, fontSize = 12.sp)
                            if (!membershipStatus.active) {
                                Spacer(Modifier.height(12.dp))
                                Text("After paying through the official ArtVault payment channel, enter your transaction reference for manual admin verification.", color = Muted, fontSize = 12.sp)
                                OutlinedTextField(value = membershipTransactionId, onValueChange = { membershipTransactionId = it }, label = { Text("UPI transaction / reference ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))
                                Button(enabled = !membershipBusy && membershipTransactionId.trim().length >= 5, onClick = {
                                    membershipBusy = true
                                    scope.launch {
                                        try {
                                            val result = ApiClient.api.submitMembershipRequest(MembershipSubmission(membershipTransactionId.trim()))
                                            notice = "Premium request submitted: ${result.status}. It will activate after admin verification."
                                            membershipTransactionId = ""
                                            refreshMembership()
                                        } catch (e: HttpException) {
                                            notice = e.response()?.errorBody()?.string()?.take(180) ?: "Membership request failed (HTTP ${e.code()})."
                                        } catch (_: Exception) {
                                            notice = "Membership request could not be submitted. Check your connection."
                                        } finally { membershipBusy = false }
                                    }
                                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                                    Text(if (membershipBusy) "SUBMITTING..." else "REQUEST PREMIUM")
                                }
                            }
                            TextButton(onClick = { refreshMembership() }) { Text("REFRESH MEMBERSHIP STATUS") }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                try {
                                    ApiClient.api.logout()
                                    ApiClient.clearSession()
                                    onLogout()
                                } catch (e: Exception) {
                                    notice = "Logout could not be confirmed. Please check your connection and try again."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("LOG OUT") }
                    if (role.equals("ADMIN", ignoreCase = true)) {
                        Spacer(Modifier.height(18.dp))
                        Text("MEMBERSHIP REQUESTS", color = Gold, fontWeight = FontWeight.Bold)
                        paymentRequests.sortedByDescending { it.submittedAt ?: "" }.take(3).forEach { request ->
                            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = Panel),
                                shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(request.username, fontWeight = FontWeight.Bold)
                                    Text(request.email, color = Muted, fontSize = 12.sp)
                                    Text("UPI reference: " + request.upiTransactionId, color = Gold, fontSize = 12.sp)
                                    Text("Status: " + request.status + " · Amount: ₹" + (request.amount ?: 20.0), color = Muted, fontSize = 12.sp)
                                    if (request.status.equals("PENDING", ignoreCase = true)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = {
                                                scope.launch {
                                                    try { ApiClient.api.approvePayment(request.id); refreshPaymentRequests(); notice = "Membership approved and account created." }
                                                    catch (e: Exception) { notice = "Approval failed. Verify the payment before approving." }
                                                }
                                            }, colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("APPROVE") }
                                            OutlinedButton(onClick = {
                                                scope.launch {
                                                    try { ApiClient.api.rejectPayment(request.id); refreshPaymentRequests() }
                                                    catch (e: Exception) { notice = "Could not reject this request." }
                                                }
                                            }) { Text("REJECT") }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text("PREMIUM PAYMENT REVIEWS", color = Gold, fontWeight = FontWeight.Bold)
                        membershipRequests.sortedByDescending { it.submittedAt ?: "" }.forEach { request ->
                            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(request.username, fontWeight = FontWeight.Bold)
                                    Text("₹${request.amount} · ${request.plan} · ${request.status}", color = Muted, fontSize = 12.sp)
                                    Text("Reference: ${request.transactionId}", color = Gold, fontSize = 12.sp)
                                    if (request.status.equals("PENDING", true)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = {
                                                scope.launch {
                                                    try {
                                                        ApiClient.api.approveMembershipRequest(request.id)
                                                        notice = "Premium activated for ${request.username}."
                                                        refreshMembership()
                                                    } catch (_: Exception) { notice = "Approval failed. Verify the payment before approving." }
                                                }
                                            }, colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("APPROVE") }
                                            OutlinedButton(onClick = {
                                                scope.launch {
                                                    try { ApiClient.api.rejectMembershipRequest(request.id); refreshMembership(); notice = "Membership request rejected." }
                                                    catch (_: Exception) { notice = "Could not reject membership request." }
                                                }
                                            }) { Text("REJECT") }
                                        }
                                    }
                                }
                            }
                        }
                        TextButton(onClick = { refreshMembership() }) { Text("REFRESH PREMIUM REQUESTS") }
                        Spacer(Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MEMBERS", color = Gold, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { refreshAdminUsers() }) { Text("REFRESH") }
                        }
                        Text("${adminUsers.size} registered accounts", color = Muted, fontSize = 12.sp)
                        adminUsers.forEach { user ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = Panel),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(user.username, fontWeight = FontWeight.SemiBold)
                                    Text(user.email, color = Muted, fontSize = 12.sp)
                                    Text("Role: ${user.role}", color = Gold, fontSize = 12.sp)
                                    if (isSuperAdmin && !user.isOwner) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = {
                                                    val nextRole = if (user.role.equals("ADMIN", true)) "USER" else "ADMIN"
                                                    scope.launch {
                                                        try {
                                                            ApiClient.api.updateUserRole(user.id, UserRoleUpdateRequest(nextRole))
                                                            notice = "${user.username} is now $nextRole."
                                                            refreshAdminUsers()
                                                        } catch (e: Exception) {
                                                            notice = "Role update failed. Check owner access and connection."
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) { Text(if (user.role.equals("ADMIN", true)) "MAKE USER" else "MAKE ADMIN", fontSize = 10.sp) }
                                            OutlinedButton(
                                                onClick = { pendingDeleteMember = user },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("DELETE ACCOUNT", fontSize = 10.sp) }
                                        }
                                    } else if (user.isOwner) {
                                        Text("PROTECTED SUPER ADMIN OWNER", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
        AiCompanionOverlay()
    }
    pendingDeleteDrawing?.let { drawing ->
        AlertDialog(
            onDismissRequest = { if (!deletingDrawing) pendingDeleteDrawing = null },
            title = { Text("Delete artwork?") },
            text = { Text("“${drawing.title}” will be permanently removed from ArtVault. This cannot be undone.") },
            confirmButton = {
                TextButton(enabled = !deletingDrawing, onClick = {
                    deletingDrawing = true
                    scope.launch {
                        try {
                            ApiClient.api.deleteDrawing(drawing.id)
                            drawings = ApiClient.api.drawings()
                            if (activeDrawing?.id == drawing.id) activeDrawing = null
                            notice = "Artwork deleted successfully."
                            pendingDeleteDrawing = null
                        } catch (e: Exception) {
                            notice = "Could not delete artwork. Check your login session and try again."
                        } finally {
                            deletingDrawing = false
                        }
                    }
                }) { Text(if (deletingDrawing) "DELETING…" else "DELETE", color = Color(0xFFFF7777)) }
            },
            dismissButton = {
                TextButton(enabled = !deletingDrawing, onClick = { pendingDeleteDrawing = null }) { Text("CANCEL") }
            }
        )
    }
    viewingDrawing?.let { drawing ->
        Dialog(
            onDismissRequest = { viewingDrawing = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF10090D)) {
                Column(Modifier.fillMaxSize().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(drawing.title, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewingDrawing = null }) { Text("CLOSE", color = HomeCyan) }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = drawing.imageUrl,
                            contentDescription = drawing.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Text("by ${drawing.artistUsername}", color = Gold, fontWeight = FontWeight.SemiBold)
                    if (!drawing.description.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(drawing.description!!, color = Muted, maxLines = 3)
                    }
                    Button(
                        onClick = {
                            viewingDrawing = null
                            activeDrawing = drawing
                            newComment = ""
                            scope.launch {
                                try { comments = ApiClient.api.comments(drawing.id) }
                                catch (e: Exception) { notice = "Comments could not be loaded." }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet)
                    ) { Text("COMMENTS") }
                }
            }
        }
    }
    activeDrawing?.let { drawing ->
        AlertDialog(
            onDismissRequest = { activeDrawing = null },
            title = { Text("Comments · " + drawing.title) },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                    if (comments.isEmpty()) Text("No comments yet.", color = Muted)
                    comments.forEach { item ->
                        Text(item.commentText, color = Color.White, modifier = Modifier.padding(vertical = 5.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newComment, onValueChange = { newComment = it },
                        label = { Text("Write a comment") }, modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = !commentBusy && newComment.isNotBlank(), onClick = {
                    commentBusy = true
                    scope.launch {
                        try {
                            ApiClient.api.addComment(drawing.id, CommentRequest(newComment.trim()))
                            comments = ApiClient.api.comments(drawing.id)
                            newComment = ""
                            awardChallenge("comment-artwork")
                        } catch (e: Exception) { notice = "Comment could not be posted." }
                        finally { commentBusy = false }
                    }
                }) { Text("POST") }
            },
            dismissButton = { TextButton(onClick = { activeDrawing = null }) { Text("CLOSE") } }
        )
    }
}
