package com.bizflowai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF14251F)
private val Muted = Color(0xFF718078)
private val Green = Color(0xFF267A58)
private val Pale = Color(0xFFEAF4EE)
private val Canvas = Color(0xFFF7F9F7)
private val Border = Color(0xFFE7ECE8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BizFlowApp() }
    }
}

@Composable
fun BizFlowApp() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("bizflow_session", android.content.Context.MODE_PRIVATE) }
    var showSplash by remember { mutableStateOf(true) }
    var authPage by remember { mutableStateOf("login") }
    var previewMode by remember { mutableStateOf(preferences.getBoolean("demo_logged_in", false)) }
    var selected by remember { mutableStateOf("Home") }
    val enterApp = {
        preferences.edit().putBoolean("demo_logged_in", true).apply()
        previewMode = true
        selected = "Home"
    }
    val logout = {
        preferences.edit().remove("demo_logged_in").apply()
        previewMode = false
        authPage = "login"
    }
    LaunchedEffect(Unit) { delay(1800); showSplash = false }
    MaterialTheme(colorScheme = lightColorScheme(primary = Green, background = Canvas, surface = Color.White)) {
        when {
            showSplash -> SplashScreen()
            !previewMode -> AuthScreen(authPage, { authPage = it }, enterApp)
            else -> Scaffold(containerColor = Canvas, bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    listOf(Triple("Home", Icons.Default.Home, "Home"), Triple("Analyze", Icons.Default.AutoAwesome, "Analyze"), Triple("History", Icons.Default.History, "History")).forEach { (label, icon, route) ->
                        NavigationBarItem(selected = selected == route, onClick = { selected = route }, icon = { Icon(icon, contentDescription = label) }, label = { Text(label, fontSize = 11.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Green, selectedTextColor = Green, indicatorColor = Pale))
                    }
                }
            }) { padding ->
                when (selected) {
                    "Analyze" -> AnalyzeScreen(Modifier.padding(padding))
                    "History" -> HistoryScreen(Modifier.padding(padding))
                    else -> HomeScreen(Modifier.padding(padding), onAnalyze = { selected = "Analyze" }, onLogout = logout)
                }
            }
        }
    }
}

@Composable
private fun AuthScreen(page: String, onPageChange: (String) -> Unit, onPreview: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var otpRequested by remember { mutableStateOf(false) }
    val isSignup = page == "signup"

    Scaffold(containerColor = Canvas, snackbarHost = { SnackbarHost(snackbar) }) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                Image(painterResource(R.drawable.ic_bizflow_logo), "BizFlow symbol", Modifier.size(94.dp))
                Spacer(Modifier.height(6.dp))
                Text(if (otpRequested) "Verify your number" else if (isSignup) "Create your account" else "Welcome back", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (otpRequested) "Demo mode: use the test code 000000 for now."
                    else if (isSignup) "Set up your workspace in a few steps."
                    else "Sign in securely with your phone number.",
                    color = Muted, fontSize = 13.sp
                )
            }
            if (otpRequested) {
                item {
                    OutlinedTextField(
                        otp, { otp = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Demo verification code") },
                        leadingIcon = { Icon(Icons.Default.MarkEmailRead, null) },
                        placeholder = { Text("••••••") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        singleLine = true, shape = RoundedCornerShape(14.dp)
                    )
                }
                item {
                    Button(
                        onClick = {
                            scope.launch {
                                if (otp == "000000") {
                                    onPreview()
                                } else {
                                    snackbar.showSnackbar("Incorrect demo code. Enter 000000.")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(53.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Verify & continue", fontWeight = FontWeight.Bold) }
                }
                item {
                    TextButton(onClick = { otpRequested = false; otp = "" }) {
                        Text("Change phone number", color = Green)
                    }
                }
                item {
                    TextButton(onClick = { scope.launch { snackbar.showSnackbar("Resending codes will be available after Firebase setup.") } }) {
                        Text("Demo code: 000000", color = Green)
                    }
                }
            } else {
                if (isSignup) item {
                    OutlinedTextField(
                        name, { name = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Full name") }, leadingIcon = { Icon(Icons.Default.PersonOutline, null) },
                        singleLine = true, shape = RoundedCornerShape(14.dp)
                    )
                }
                item {
                    OutlinedTextField(
                        phone, { value -> phone = value.filter { it.isDigit() }.take(10) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Phone number") },
                        leadingIcon = { Icon(Icons.Default.Phone, null) },
                        prefix = { Text("+92 ", color = Ink, fontWeight = FontWeight.SemiBold) },
                        placeholder = { Text("3XX XXXXXXX") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
                        singleLine = true, shape = RoundedCornerShape(14.dp)
                    )
                    Text("Phone verification is in demo mode for now.", color = Muted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 5.dp))
                }
                if (isSignup) item {
                    OutlinedTextField(
                        email, { email = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Email address (optional)") },
                        leadingIcon = { Icon(Icons.Default.Email, null) },
                        singleLine = true, shape = RoundedCornerShape(14.dp)
                    )
                }
                item {
                    Button(
                        onClick = {
                            if (phone.length != 10) {
                                scope.launch { snackbar.showSnackbar("Enter a valid 10-digit Pakistani mobile number.") }
                            } else {
                                otpRequested = true
                                otp = ""
                                scope.launch { snackbar.showSnackbar("Demo mode: enter 000000 to continue. Real SMS will be added with Firebase.") }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(53.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Sms, null)
                        Spacer(Modifier.width(9.dp))
                        Text(if (isSignup) "Verify phone number" else "Continue with phone", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowForward, null, Modifier.size(18.dp))
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Divider(Modifier.weight(1f), color = Border)
                        Text("  OR CONTINUE WITH  ", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Divider(Modifier.weight(1f), color = Border)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { scope.launch { snackbar.showSnackbar("Google sign-in will be connected through Firebase.") } },
                        modifier = Modifier.fillMaxWidth().height(51.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("G", color = Green, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(10.dp))
                        Text("Continue with Google", fontWeight = FontWeight.SemiBold)
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isSignup) "Already have an account?" else "New to BizFlow AI?", color = Muted, fontSize = 12.sp)
                        TextButton(onClick = { onPageChange(if (isSignup) "login" else "signup") }) {
                            Text(if (isSignup) "Sign in" else "Create account", color = Green, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item { TextButton(onClick = onPreview) { Text("Explore app preview", color = Muted, fontSize = 11.sp) } }
            item { Text("By continuing, you agree to our Terms and Privacy Policy.", color = Muted, fontSize = 10.sp) }
        }
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(Green),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Image(painterResource(R.drawable.ic_bizflow_logo), "BizFlow symbol", Modifier.size(104.dp))
            Text("BizFlow AI", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            Text(
                "AI-POWERED BUSINESS PROCESS OPTIMIZATION",
                color = Color(0xFFD5EBDD),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(12.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color(0xFFB8E3C9),
                strokeWidth = 2.dp
            )
        }
        Text(
            "UNDERSTAND  ·  OPTIMIZE  ·  GROW",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 38.dp),
            color = Color(0xFFD5EBDD),
            fontSize = 10.sp,
            letterSpacing = 1.5.sp
        )
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier, onAnalyze: () -> Unit, onLogout: () -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_bizflow_logo), "BizFlow symbol", Modifier.size(42.dp))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("BizFlow AI", color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    Text("BUSINESS PROCESS INTELLIGENCE", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                }
                IconButton(onClick = onLogout) { Icon(Icons.Default.Logout, contentDescription = "Log out", tint = Ink) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Make work flow better.", fontSize = 29.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("Turn everyday processes into smarter, more efficient workflows.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Ink, RoundedCornerShape(22.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFF29483B), shape = RoundedCornerShape(8.dp)) { Text("AI PROCESS ANALYZER", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Color(0xFFB8E3C9), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFFB8E3C9))
                }
                Text("Find the friction.\nFix the flow.", color = Color.White, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                Text("Describe how your team works today. BizFlow will help uncover what can work better.", color = Color(0xFFC5D2CB), fontSize = 13.sp, lineHeight = 19.sp)
                Button(onClick = onAnalyze, modifier = Modifier.fillMaxWidth().height(49.dp), shape = RoundedCornerShape(13.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8ED2A8), contentColor = Ink)) {
                    Text("Analyze a process", fontWeight = FontWeight.Bold); Spacer(Modifier.width(8.dp)); Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(17.dp))
                }
            }
        }
        item {
            Text("YOUR WORKSPACE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("0", "Analyses", Icons.Default.Analytics, Modifier.weight(1f))
                MetricCard("0", "Workflows", Icons.Default.AccountTree, Modifier.weight(1f))
                MetricCard("0", "SOPs created", Icons.Default.Description, Modifier.weight(1f))
            }
        }
        item {
            Text("HOW IT WORKS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                StepRow("01", "Describe", "Explain a process in your own words.", Icons.Default.EditNote)
                StepRow("02", "Discover", "Spot bottlenecks and repetitive work.", Icons.Default.Search)
                StepRow("03", "Improve", "Get a clearer workflow and action plan.", Icons.Default.TrendingUp)
            }
        }
        item { Row(verticalAlignment = Alignment.CenterVertically) { Text("BUILT FOR REAL WORK", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp); Spacer(Modifier.weight(1f)); Text("Retail  ·  Clinics  ·  Teams", color = Muted, fontSize = 10.sp) } }
    }
}

@Composable
private fun MetricCard(value: String, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Column(modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Icon(icon, null, tint = Green, modifier = Modifier.size(18.dp))
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        Text(label, color = Muted, fontSize = 10.sp, lineHeight = 13.sp)
    }
}

@Composable
private fun StepRow(number: String, title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(15.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).background(Pale, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Green, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { Text("$number  $title", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp); Text(detail, color = Muted, fontSize = 11.sp) }
        Icon(Icons.Default.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun AnalyzeScreen(modifier: Modifier = Modifier) {
    var business by remember { mutableStateOf("Restaurant") }
    var process by remember { mutableStateOf("") }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(17.dp)) {
        item { Text("New analysis", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold); Text("Start with the way work happens today.", color = Muted, fontSize = 13.sp) }
        item {
            Text("BUSINESS TYPE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Restaurant", "Retail", "Clinic", "Other").forEach { type -> FilterChip(selected = business == type, onClick = { business = type }, label = { Text(type, fontSize = 11.sp) }, shape = RoundedCornerShape(12.dp)) }
            }
        }
        item {
            Text("DESCRIBE YOUR PROCESS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = process, onValueChange = { process = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp), placeholder = { Text("Example: Customers send orders on WhatsApp. The cashier writes each order in a notebook and passes it to the kitchen. Sometimes orders are missed...") }, shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, unfocusedBorderColor = Border))
            Text("${process.length} characters", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
        }
        item {
            Row(Modifier.fillMaxWidth().background(Pale, RoundedCornerShape(14.dp)).padding(13.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Lightbulb, null, tint = Green, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(9.dp))
                Text("Tip: Include who does each step, which tools they use, and where delays or mistakes happen.", color = Color(0xFF456454), fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        item {
            Button(onClick = { }, enabled = process.trim().length >= 20, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.AutoAwesome, null); Spacer(Modifier.width(8.dp)); Text("Analyze with AI", fontWeight = FontWeight.Bold)
            }
            Text("AI analysis will be connected in the next build.", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun HistoryScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Your analyses", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("A record of the processes you've improved.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(35.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(66.dp).background(Pale, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.FolderOpen, null, tint = Green, modifier = Modifier.size(28.dp)) }
                Text("Nothing here yet", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text("Your saved process analyses will appear here.", color = Muted, fontSize = 12.sp)
            }
        }
    }
}
