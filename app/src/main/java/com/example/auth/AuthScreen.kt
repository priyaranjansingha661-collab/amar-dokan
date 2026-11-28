package com.example.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldLeaf
import com.example.ui.theme.ForestGreenPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private enum class PhoneOtpStep {
    ENTER_PHONE,
    ENTER_OTP
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onPendingNameChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isGoogleLoading by remember { mutableStateOf(false) }
    var isPhoneLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var otpStep by remember { mutableStateOf(PhoneOtpStep.ENTER_PHONE) }
    var phoneInput by remember { mutableStateOf("") }
    var normalizedPhone by remember { mutableStateOf("") }
    var customerNameInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldownSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { },
            scope = scope
        )
    }

    LaunchedEffect(resendCooldownSeconds) {
        if (resendCooldownSeconds > 0) {
            delay(1000L)
            resendCooldownSeconds -= 1
        }
    }

    suspend fun finalizePhoneLogin(optionalName: String) {
        val cleanName = optionalName.trim()
        if (cleanName.isNotEmpty()) {
            val user = Firebase.auth.currentUser
            if (user != null && user.displayName.isNullOrBlank()) {
                try {
                    user.updateProfile(
                        userProfileChangeRequest { displayName = cleanName }
                    ).await()
                } catch (_: Exception) {
                }
            }
        }
        onAuthSuccess()
    }

    fun triggerSendOtp(isResend: Boolean) {
        errorMessage = null
        infoMessage = null
        val formatted = if (isResend && normalizedPhone.isNotEmpty()) {
            normalizedPhone
        } else {
            PhoneAuthHelper.normalizeBangladeshOrE164(phoneInput)
        }
        if (formatted == null) {
            errorMessage = "সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন (যেমন: 01712345678 অথবা +880...)"
            return
        }
        normalizedPhone = formatted
        isPhoneLoading = true

        PhoneAuthHelper.sendOtpCode(
            context = context,
            phoneNumberE164 = formatted,
            resendToken = if (isResend) resendToken else null,
            onCodeSent = { vId, token ->
                isPhoneLoading = false
                verificationId = vId
                resendToken = token
                otpStep = PhoneOtpStep.ENTER_OTP
                resendCooldownSeconds = 60
                infoMessage = "$formatted নম্বরে ৬ ডিজিটের OTP পাঠানো হয়েছে।"
            },
            onAutoVerified = { credential ->
                scope.launch {
                    val res = PhoneAuthHelper.signInWithPhoneCredential(credential)
                    isPhoneLoading = false
                    res.onSuccess {
                        finalizePhoneLogin(customerNameInput)
                    }.onFailure { err ->
                        errorMessage = err.localizedMessage ?: "স্বয়ংক্রিয় যাচাই ব্যর্থ হয়েছে"
                    }
                }
            },
            onError = { msg ->
                isPhoneLoading = false
                errorMessage = msg
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepForest, ForestGreenPrimary, EmeraldLeaf)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 480.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = DeepForest,
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(90.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_amar_dokan_logo),
                        contentDescription = "আমার দোকান লোগো",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "আমার দোকান",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "AMAR DOKAN • তাজা সবজি ও নিত্যপণ্য",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD8F3DC),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (otpStep == PhoneOtpStep.ENTER_PHONE) {
                            "মোবাইল নম্বর দিয়ে লগইন / নিবন্ধন"
                        } else {
                            "OTP কোড যাচাই করুন"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (otpStep == PhoneOtpStep.ENTER_PHONE) {
                            "নতুন ও পুরাতন উভয় গ্রাহক SMS OTP যাচাইয়ের মাধ্যমে সহজেই প্রবেশ করতে পারবেন।"
                        } else {
                            "$normalizedPhone নম্বরে পাঠানো ৬ ডিজিটের কোডটি লিখুন।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    AnimatedVisibility(visible = otpStep == PhoneOtpStep.ENTER_PHONE) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it },
                                label = { Text("মোবাইল নম্বর") },
                                placeholder = { Text("017XXXXXXXX অথবা +880...") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.PhoneAndroid,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary
                                    )
                                },
                                prefix = {
                                    if (!phoneInput.trim().startsWith("+")) {
                                        Text("+880 ", fontWeight = FontWeight.SemiBold)
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("phone_number_input")
                            )

                            OutlinedTextField(
                                value = customerNameInput,
                                onValueChange = {
                                    customerNameInput = it
                                    onPendingNameChange(it.trim())
                                },
                                label = { Text("আপনার নাম (ঐচ্ছিক / নতুন গ্রাহকের জন্য)") },
                                placeholder = { Text("যেমন: করিম আহমেদ") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("customer_name_input")
                            )

                            Button(
                                onClick = { triggerSendOtp(isResend = false) },
                                enabled = !isPhoneLoading && !isGoogleLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestGreenPrimary,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("send_otp_button")
                            ) {
                                if (isPhoneLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Sms,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "OTP কোড পাঠান",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = otpStep == PhoneOtpStep.ENTER_OTP) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { raw ->
                                    otpInput = raw.filter(Char::isDigit).take(6)
                                },
                                label = { Text("৬ ডিজিটের OTP কোড") },
                                placeholder = { Text("123456") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_code_input")
                            )

                            Button(
                                onClick = {
                                    val vId = verificationId
                                    if (vId.isNullOrBlank() || otpInput.length < 6) {
                                        errorMessage = "অনুগ্রহ করে ৬ ডিজিটের সঠিক OTP কোড লিখুন"
                                        return@Button
                                    }
                                    errorMessage = null
                                    isPhoneLoading = true
                                    scope.launch {
                                        val res = PhoneAuthHelper.signInWithOtp(vId, otpInput)
                                        isPhoneLoading = false
                                        res.onSuccess {
                                            finalizePhoneLogin(customerNameInput)
                                        }.onFailure { err ->
                                            errorMessage = err.localizedMessage ?: "OTP যাচাই ব্যর্থ হয়েছে"
                                        }
                                    }
                                },
                                enabled = !isPhoneLoading && otpInput.length == 6,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestGreenPrimary,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("verify_otp_button")
                            ) {
                                if (isPhoneLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Text(
                                        text = "যাচাই ও লগইন করুন",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        otpStep = PhoneOtpStep.ENTER_PHONE
                                        otpInput = ""
                                        errorMessage = null
                                        infoMessage = null
                                    }
                                ) {
                                    Text("নম্বর পরিবর্তন করুন")
                                }

                                TextButton(
                                    onClick = { triggerSendOtp(isResend = true) },
                                    enabled = resendCooldownSeconds == 0 && !isPhoneLoading,
                                    modifier = Modifier.testTag("resend_otp_button")
                                ) {
                                    Text(
                                        if (resendCooldownSeconds > 0) {
                                            "আবার পাঠান (${resendCooldownSeconds}s)"
                                        } else {
                                            "আবার OTP পাঠান"
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (infoMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = infoMessage ?: "",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = "  অথবা  ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            isGoogleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isGoogleLoading = false
                                }
                            )
                        },
                        enabled = !isGoogleLoading && !isPhoneLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Google দিয়ে সাইন ইন করুন",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    FeatureMiniRow(
                        icon = Icons.Filled.Eco,
                        text = "প্রতিদিন সকালের তাজা সবজি ও খাঁটি মুদি"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FeatureMiniRow(
                        icon = Icons.Filled.LocalShipping,
                        text = "৩৫ মিনিটে ডেলিভারি • লগইন স্থায়ী থাকবে"
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureMiniRow(
    icon: ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ForestGreenPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
