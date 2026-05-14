package com.arogyanidhi.project61

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.arogyanidhi.project61.data.AppDatabase
import com.arogyanidhi.project61.data.DataProvider
import com.arogyanidhi.project61.data.UserEntity
import com.arogyanidhi.project61.model.HealthScheme
import com.arogyanidhi.project61.model.Hospital
import com.arogyanidhi.project61.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Project61Theme {
                ArogyaNidhiApp()
            }
        }
    }
}

@Suppress("DEPRECATION")
fun updateLocale(context: Context, languageCode: String) {
    val locale = Locale(languageCode)
    Locale.setDefault(locale)
    val resources = context.resources
    val configuration = resources.configuration
    configuration.setLocale(locale)
    resources.updateConfiguration(configuration, resources.displayMetrics)
}

sealed class Screen {
    object Login : Screen()
    object Register : Screen()
    data class ForgotPassword(val step: ForgotPasswordStep = ForgotPasswordStep.EnterEmail) : Screen()
    object Settings : Screen()
    object Home : Screen()
    object Quiz : Screen()
    data class Results(val eligibleSchemes: List<HealthScheme>) : Screen()
    object Hospitals : Screen()
}

enum class ForgotPasswordStep { EnterEmail, ResetPassword }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArogyaNidhiApp() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Login) }
    var loggedInUser by remember { mutableStateOf<UserEntity?>(null) }
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val userDao = database.userDao()
    val scope = rememberCoroutineScope()

    // Apply locale when user logs in or starts app
    LaunchedEffect(loggedInUser?.languageCode) {
        loggedInUser?.let {
            updateLocale(context, it.languageCode)
        }
    }

    when (val screen = currentScreen) {
        is Screen.Login -> LoginScreen(
            onLoginSuccess = { user ->
                loggedInUser = user
                updateLocale(context, user.languageCode)
                currentScreen = Screen.Home
            },
            onNavigateToRegister = { currentScreen = Screen.Register },
            onNavigateToForgotPassword = { currentScreen = Screen.ForgotPassword() },
            userDao = userDao
        )
        is Screen.Register -> RegisterScreen(
            onRegisterSuccess = { newUser ->
                scope.launch {
                    try {
                        userDao.insertUser(newUser)
                        loggedInUser = newUser
                        currentScreen = Screen.Settings
                    } catch (e: Exception) {
                        Toast.makeText(context, "Registration failed", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onNavigateToLogin = { currentScreen = Screen.Login }
        )
        is Screen.ForgotPassword -> ForgotPasswordScreen(
            step = screen.step,
            onEmailSent = { email ->
                scope.launch {
                    val user = userDao.getUserByEmail(email)
                    if (user != null) {
                        currentScreen = Screen.ForgotPassword(ForgotPasswordStep.ResetPassword)
                    } else {
                        Toast.makeText(context, "Email not found", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onPasswordReset = { email, newPassword ->
                scope.launch {
                    val user = userDao.getUserByEmail(email)
                    if (user != null) {
                        userDao.updateUser(user.copy(password = newPassword))
                        Toast.makeText(context, "Password updated!", Toast.LENGTH_SHORT).show()
                        currentScreen = Screen.Login
                    }
                }
            },
            onNavigateToLogin = { currentScreen = Screen.Login }
        )
        is Screen.Settings -> SettingsScreen(
            user = loggedInUser!!,
            onSave = { updatedUser ->
                scope.launch {
                    userDao.updateUser(updatedUser)
                    loggedInUser = updatedUser
                    updateLocale(context, updatedUser.languageCode)
                    // Activity restart to apply new language everywhere
                    val intent = Intent(context, MainActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            }
        )
        else -> {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Favorite, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        actions = {
                            IconButton(onClick = { currentScreen = Screen.Settings }) {
                                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.language))
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentScreen is Screen.Home,
                            onClick = { currentScreen = Screen.Home },
                            icon = { Icon(Icons.Default.Home, null) },
                            label = { Text(stringResource(R.string.home)) }
                        )
                        NavigationBarItem(
                            selected = currentScreen is Screen.Quiz || currentScreen is Screen.Results,
                            onClick = { currentScreen = Screen.Quiz },
                            icon = { Icon(Icons.Default.Info, null) },
                            label = { Text(stringResource(R.string.eligibility)) }
                        )
                        NavigationBarItem(
                            selected = currentScreen is Screen.Hospitals,
                            onClick = { currentScreen = Screen.Hospitals },
                            icon = { Icon(Icons.Default.LocationOn, null) },
                            label = { Text(stringResource(R.string.hospitals)) }
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = { loggedInUser = null; currentScreen = Screen.Login },
                            icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) },
                            label = { Text(stringResource(R.string.logout)) }
                        )
                    }
                }
            ) { innerPadding ->
                Surface(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    when (val mainScreen = currentScreen) {
                        is Screen.Home -> DashboardScreen(
                            user = loggedInUser!!,
                            onNavigateToQuiz = { currentScreen = Screen.Quiz },
                            onNavigateToHospitals = { currentScreen = Screen.Hospitals }
                        )
                        is Screen.Quiz -> EligibilityQuiz(onResult = { currentScreen = Screen.Results(it) })
                        is Screen.Results -> SchemeResults(mainScreen.eligibleSchemes)
                        is Screen.Hospitals -> HospitalListScreen()
                        else -> {}
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardScreen(user: UserEntity, onNavigateToQuiz: () -> Unit, onNavigateToHospitals: () -> Unit) {
    val items = listOf(
        DashboardItem(stringResource(R.string.check_eligibility), Icons.Default.FactCheck, CardColor1, onNavigateToQuiz),
        DashboardItem(stringResource(R.string.nearby_hospitals), Icons.Default.LocalHospital, CardColor2, onNavigateToHospitals)
    )

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = stringResource(R.string.welcome, user.displayName.ifBlank { user.username }),
            color = Color.Black,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.quick_options), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(items) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.2f)
                        .clickable { item.onClick() },
                    colors = CardDefaults.cardColors(containerColor = item.color),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(item.icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Text(item.title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

data class DashboardItem(val title: String, val icon: ImageVector, val color: Color, val onClick: () -> Unit)

@Composable
fun SettingsScreen(user: UserEntity, onSave: (UserEntity) -> Unit) {
    var name by remember { mutableStateOf(user.displayName) }
    var imageUriStr by remember { mutableStateOf(user.profilePhotoUri) }
    var phone by remember { mutableStateOf(user.phoneNumber) }
    var gender by remember { mutableStateOf(user.gender) }
    var email by remember { mutableStateOf(user.email) }
    var languageCode by remember { mutableStateOf(user.languageCode) }
    
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        imageUriStr = uri?.toString()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.profile_settings), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(32.dp))

        Box(contentAlignment = Alignment.BottomEnd) {
            if (imageUriStr != null) {
                AsyncImage(
                    model = imageUriStr,
                    contentDescription = null,
                    modifier = Modifier.size(120.dp).clip(CircleShape).background(Color.Gray),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Default.AccountCircle, null, modifier = Modifier.size(120.dp), tint = MaterialTheme.colorScheme.primary)
            }
            FloatingActionButton(
                onClick = { launcher.launch("image/*") },
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Default.CameraAlt, null)
            }
        }

        Spacer(Modifier.height(32.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.display_name)) }, modifier = Modifier.fillMaxWidth(), textStyle = LocalTextStyle.current.copy(color = Color.Black), leadingIcon = { Icon(Icons.Default.Person, null) })
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(stringResource(R.string.email_id)) }, modifier = Modifier.fillMaxWidth(), textStyle = LocalTextStyle.current.copy(color = Color.Black), leadingIcon = { Icon(Icons.Default.Email, null) })
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(stringResource(R.string.phone_number)) }, modifier = Modifier.fillMaxWidth(), textStyle = LocalTextStyle.current.copy(color = Color.Black), leadingIcon = { Icon(Icons.Default.Phone, null) })
        Spacer(Modifier.height(16.dp))
        
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.gender), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = gender == "Male", onClick = { gender = "Male" })
                Text(stringResource(R.string.male), modifier = Modifier.clickable { gender = "Male" })
                Spacer(Modifier.width(16.dp))
                RadioButton(selected = gender == "Female", onClick = { gender = "Female" })
                Text(stringResource(R.string.female), modifier = Modifier.clickable { gender = "Female" })
                Spacer(Modifier.width(16.dp))
                RadioButton(selected = gender == "Other", onClick = { gender = "Other" })
                Text(stringResource(R.string.other), modifier = Modifier.clickable { gender = "Other" })
            }
        }

        Spacer(Modifier.height(16.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.language), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = languageCode == "en", onClick = { languageCode = "en" })
                Text("English", modifier = Modifier.clickable { languageCode = "en" })
                Spacer(Modifier.width(16.dp))
                RadioButton(selected = languageCode == "kn", onClick = { languageCode = "kn" })
                Text("ಕನ್ನಡ", modifier = Modifier.clickable { languageCode = "kn" })
                Spacer(Modifier.width(16.dp))
                RadioButton(selected = languageCode == "hi", onClick = { languageCode = "hi" })
                Text("हिन्दी", modifier = Modifier.clickable { languageCode = "hi" })
            }
        }

        Spacer(Modifier.height(32.dp))
        Button(onClick = { onSave(user.copy(displayName = name, profilePhotoUri = imageUriStr, phoneNumber = phone, gender = gender, email = email, languageCode = languageCode)) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.save_profile))
        }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: (UserEntity) -> Unit, onNavigateToRegister: () -> Unit, onNavigateToForgotPassword: () -> Unit, userDao: com.arogyanidhi.project61.data.UserDao) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    AuthBackground {
        Column(modifier = Modifier.widthIn(max = 400.dp).padding(horizontal = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painter = painterResource(id = R.drawable.logo_img), contentDescription = null, modifier = Modifier.size(120.dp).clip(CircleShape))
            Spacer(Modifier.height(24.dp))
            AuthTextField(identifier, { identifier = it }, stringResource(R.string.username_email), Icons.Default.Person)
            Spacer(Modifier.height(16.dp))
            AuthTextField(password, { password = it }, stringResource(R.string.password), Icons.Default.Lock, isPassword = true)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Text(stringResource(R.string.forgot_password_q), color = Color.White.copy(0.8f), fontSize = 12.sp, modifier = Modifier.clickable { onNavigateToForgotPassword() })
            }
            Spacer(Modifier.height(32.dp))
            Button(onClick = { scope.launch {
                val user = userDao.getUserByUsernameOrEmail(identifier)
                if (user != null && user.password == password) onLoginSuccess(user)
                else Toast.makeText(context, "Invalid credentials", Toast.LENGTH_SHORT).show()
            }}, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)), shape = RoundedCornerShape(26.dp)) { Text(stringResource(R.string.login), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
            Spacer(Modifier.height(24.dp))
            Row {
                Text(stringResource(R.string.no_account), color = Color.White.copy(0.7f), fontSize = 14.sp)
                Text(stringResource(R.string.register), color = Color.White, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, modifier = Modifier.clickable { onNavigateToRegister() })
            }
        }
    }
}

@Composable
fun RegisterScreen(onRegisterSuccess: (UserEntity) -> Unit, onNavigateToLogin: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    val context = LocalContext.current

    AuthBackground {
        Column(modifier = Modifier.widthIn(max = 400.dp).padding(horizontal = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.create_account), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(32.dp))
            AuthTextField(username, { username = it }, stringResource(R.string.username), Icons.Default.Person)
            Spacer(Modifier.height(16.dp))
            AuthTextField(email, { email = it }, stringResource(R.string.email_id), Icons.Default.Email)
            Spacer(Modifier.height(16.dp))
            AuthTextField(password, { password = it }, stringResource(R.string.password), Icons.Default.Lock, isPassword = true)
            Spacer(Modifier.height(16.dp))
            AuthTextField(confirmPassword, { confirmPassword = it }, stringResource(R.string.confirm_password), Icons.Default.Lock, isPassword = true)
            Spacer(Modifier.height(32.dp))
            Button(onClick = {
                if (username.isBlank() || email.isBlank() || password.isBlank()) Toast.makeText(context, "All fields are required", Toast.LENGTH_SHORT).show()
                else if (password != confirmPassword) Toast.makeText(context, "Passwords do not match", Toast.LENGTH_SHORT).show()
                else onRegisterSuccess(UserEntity(username, email, password))
            }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)), shape = RoundedCornerShape(26.dp)) { Text(stringResource(R.string.register_btn), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.back_to_login), color = Color.White, textDecoration = TextDecoration.Underline, modifier = Modifier.clickable { onNavigateToLogin() })
        }
    }
}

@Composable
fun ForgotPasswordScreen(step: ForgotPasswordStep, onEmailSent: (String) -> Unit, onPasswordReset: (String, String) -> Unit, onNavigateToLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    AuthBackground {
        Column(modifier = Modifier.widthIn(max = 400.dp).padding(horizontal = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (step == ForgotPasswordStep.EnterEmail) stringResource(R.string.forgot_password) else stringResource(R.string.reset_password), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(32.dp))
            if (step == ForgotPasswordStep.EnterEmail) {
                AuthTextField(email, { email = it }, stringResource(R.string.email_id), Icons.Default.Email)
                Spacer(Modifier.height(32.dp))
                Button(onClick = { onEmailSent(email) }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.2f)), shape = RoundedCornerShape(26.dp)) { Text(stringResource(R.string.verify_email), color = Color.White) }
            } else {
                AuthTextField(email, { email = it }, stringResource(R.string.email_id), Icons.Default.Email)
                Spacer(Modifier.height(16.dp))
                AuthTextField(newPassword, { newPassword = it }, stringResource(R.string.new_password), Icons.Default.Lock, isPassword = true)
                Spacer(Modifier.height(16.dp))
                AuthTextField(confirmNewPassword, { confirmNewPassword = it }, stringResource(R.string.confirm_new_password), Icons.Default.Lock, isPassword = true)
                Spacer(Modifier.height(32.dp))
                Button(onClick = { if (newPassword == confirmNewPassword) onPasswordReset(email, newPassword) }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.2f)), shape = RoundedCornerShape(26.dp)) { Text(stringResource(R.string.update_password), color = Color.White) }
            }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.back_to_login), color = Color.White, modifier = Modifier.clickable { onNavigateToLogin() })
        }
    }
}

@Composable
fun AuthBackground(content: @Composable () -> Unit) {
    val blueBackground = Brush.linearGradient(colors = listOf(Color(0xFF2196F3), Color(0xFF1976D2), Color(0xFF0D47A1)))
    Box(modifier = Modifier.fillMaxSize().background(blueBackground), contentAlignment = Alignment.Center) { content() }
}

@Composable
fun AuthTextField(value: String, onValueChange: (String) -> Unit, placeholder: String, icon: ImageVector, isPassword: Boolean = false) {
    TextField(value = value, onValueChange = onValueChange, placeholder = { Text(placeholder, color = Color.White.copy(alpha = 0.7f)) }, leadingIcon = { Icon(icon, null, tint = Color.White) }, visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None, colors = TextFieldDefaults.colors(focusedContainerColor = Color.White.copy(alpha = 0.15f), unfocusedContainerColor = Color.White.copy(0.1f), focusedIndicatorColor = Color.White, unfocusedIndicatorColor = Color.White.copy(0.5f), focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Color.White), modifier = Modifier.fillMaxWidth())
}

@Composable
fun EligibilityQuiz(onResult: (List<HealthScheme>) -> Unit) {
    var step by remember { mutableIntStateOf(1) }
    var income by remember { mutableStateOf("") }
    var isBpl by remember { mutableStateOf(false) }
    var occupation by remember { mutableStateOf("") }
    var familySize by remember { mutableStateOf("1") }
    var isDisabled by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(16.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        LinearProgressIndicator(progress = { step / 5f }, modifier = Modifier.fillMaxWidth())
        Text(text = stringResource(R.string.question_step, step), style = MaterialTheme.typography.labelLarge)
        when (step) {
            1 -> QuizStep(stringResource(R.string.q_income), { OutlinedTextField(value = income, onValueChange = { if (it.all { c -> c.isDigit() }) income = it }, label = { Text(stringResource(R.string.annual_income_label)) }, modifier = Modifier.fillMaxWidth()) })
            2 -> QuizStep(stringResource(R.string.q_bpl), { Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = isBpl, onCheckedChange = { isBpl = it }); Text(stringResource(R.string.yes_bpl)) } })
            3 -> QuizStep(stringResource(R.string.q_occupation), {
                val occupations = listOf(stringResource(R.string.occ_farmer), stringResource(R.string.occ_construction), stringResource(R.string.occ_laborer), stringResource(R.string.occ_self_employed), stringResource(R.string.occ_other))
                Column { occupations.forEach { occ -> Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = occupation == occ, onClick = { occupation = occ }); Text(occ) } } }
            })
            4 -> QuizStep(stringResource(R.string.q_family_size), { OutlinedTextField(value = familySize, onValueChange = { if (it.all { c -> c.isDigit() }) familySize = it }, label = { Text(stringResource(R.string.family_size_label)) }, modifier = Modifier.fillMaxWidth()) })
            5 -> QuizStep(stringResource(R.string.q_disability), { Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = isDisabled, onCheckedChange = { isDisabled = it }); Text(stringResource(R.string.yes_disability)) } })
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 1) Button(onClick = { step-- }) { Text(stringResource(R.string.previous)) } else Spacer(Modifier.width(1.dp))
            Button(onClick = { if (step < 5) step++ else onResult(calculateEligibility(income.toIntOrNull() ?: 0, isBpl, occupation, familySize.toIntOrNull() ?: 1, isDisabled)) }) { Text(if (step == 5) stringResource(R.string.check_eligibility) else stringResource(R.string.next)) }
        }
    }
}

@Composable
fun QuizStep(question: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = question, style = MaterialTheme.typography.headlineSmall)
        content()
    }
}

fun calculateEligibility(income: Int, isBpl: Boolean, occupation: String, familySize: Int, isDisabled: Boolean): List<HealthScheme> {
    return DataProvider.schemes.filter { scheme ->
        val criteria = scheme.eligibilityCriteria
        var eligible = true
        if (criteria.requiresBpl && !isBpl) eligible = false
        if (criteria.maxAnnualIncome != null && income > criteria.maxAnnualIncome) eligible = false
        if (criteria.requiresDisability && !isDisabled) eligible = false
        if (criteria.minFamilySize != null && familySize < criteria.minFamilySize) eligible = false
        eligible
    }
}

@Composable
fun SchemeResults(eligibleSchemes: List<HealthScheme>) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text(text = if (eligibleSchemes.isEmpty()) stringResource(R.string.no_schemes) else stringResource(R.string.eligible_schemes), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        items(eligibleSchemes) { scheme -> SchemeCard(scheme) }
    }
}

@Composable
fun SchemeCard(scheme: HealthScheme) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(id = scheme.nameResId), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp)); Text(text = stringResource(id = scheme.descriptionResId), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp)); Text(text = stringResource(R.string.required_documents), fontWeight = FontWeight.Bold)
            scheme.requiredDocumentsResIds.forEach { docId -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary); Text(text = stringResource(id = docId), modifier = Modifier.padding(start = 8.dp)) } }
        }
    }
}

@Composable
fun HospitalListScreen() {
    var searchQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    val filteredHospitals = DataProvider.hospitals.filter {
        context.getString(it.districtResId).contains(searchQuery, ignoreCase = true)
    }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, label = { Text(stringResource(R.string.search_district)) }, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(Icons.Default.Search, null) })
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) { items(filteredHospitals) { hospital -> HospitalCard(hospital) } }
    }
}

@Composable
fun HospitalCard(hospital: Hospital) {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(id = hospital.nameResId), style = MaterialTheme.typography.titleMedium)
            Text(text = stringResource(R.string.district_label, stringResource(id = hospital.districtResId)), style = MaterialTheme.typography.bodySmall)
            Text(text = stringResource(id = hospital.addressResId), style = MaterialTheme.typography.bodySmall)
            Text(text = stringResource(R.string.contact_label, hospital.contact), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val name = context.getString(hospital.nameResId)
                    val gmmIntentUri = Uri.parse("geo:${hospital.latitude},${hospital.longitude}?q=${Uri.encode(name)}")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                    mapIntent.setPackage("com.google.android.apps.maps")
                    context.startActivity(mapIntent)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Map, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.open_maps))
            }
        }
    }
}
