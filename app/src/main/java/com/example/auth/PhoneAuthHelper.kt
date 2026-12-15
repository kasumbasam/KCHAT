package com.example.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalKchatPalette
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit

@Composable
fun PhoneSignInSection(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val palette = LocalKchatPalette.current
    val firebaseReady = remember(context) { isFirebaseConfigured(context) }
    var phoneNumber by remember { mutableStateOf("+256") }
    var verificationCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }

    fun completeSignIn(credential: PhoneAuthCredential) {
        Firebase.auth.signInWithCredential(credential)
            .addOnSuccessListener {
                isVerifying = false
                isSending = false
                onAuthSuccess()
            }
            .addOnFailureListener { error ->
                isVerifying = false
                isSending = false
                onAuthError(error.localizedMessage ?: "Phone sign-in failed")
            }
    }

    fun requestCode(resend: Boolean = false) {
        val normalized = phoneNumber.trim().replace(" ", "").replace("-", "")
        if (!normalized.matches(Regex("^\\+[1-9][0-9]{7,14}$"))) {
            onAuthError("Enter a valid phone number with country code, e.g. +2567XXXXXXXX")
            return
        }
        if (!firebaseReady) {
            verificationId = "local_demo_verification"
            isSending = false
            onAuthError("Local preview mode: enter any 6-digit code (e.g. 123456) to continue.")
            return
        }
        val host = activity
        if (host == null) {
            onAuthError("Unable to start phone verification from this screen")
            return
        }
        isSending = true
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                isVerifying = true
                completeSignIn(credential)
            }

            override fun onVerificationFailed(error: com.google.firebase.FirebaseException) {
                isSending = false
                isVerifying = false
                onAuthError(error.localizedMessage ?: "Could not send verification SMS")
            }

            override fun onCodeSent(
                id: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                verificationId = id
                resendToken = token
                isSending = false
                onAuthError("Verification code sent to $normalized")
            }
        }
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(normalized)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(host)
            .setCallbacks(callbacks)
        if (resend && resendToken != null) builder.setForceResendingToken(resendToken!!)
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "OR SIGN IN WITH PHONE",
            color = palette.muted,
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = phoneNumber,
            onValueChange = { phoneNumber = it },
            modifier = Modifier.fillMaxWidth().testTag("phone_number_input"),
            label = { Text("Phone number") },
            placeholder = { Text("+2567XXXXXXXX") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            enabled = verificationId == null && !isSending
        )
        if (verificationId == null) {
            Button(
                onClick = { requestCode() },
                enabled = !isSending,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_phone_otp_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.panel2, contentColor = palette.accent)
            ) {
                if (isSending) CircularProgressIndicator()
                else Text("Send SMS verification code", fontWeight = FontWeight.Bold)
            }
        } else {
            OutlinedTextField(
                value = verificationCode,
                onValueChange = { verificationCode = it.filter(Char::isDigit).take(6) },
                modifier = Modifier.fillMaxWidth().testTag("phone_otp_input"),
                label = { Text("6-digit SMS code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !isVerifying
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val id = verificationId
                        if (id.isNullOrBlank() || verificationCode.length != 6) {
                            onAuthError("Enter the 6-digit SMS verification code")
                        } else if (!firebaseReady) {
                            val normalized = phoneNumber.trim().replace(" ", "").replace("-", "")
                            LocalAuthSession.setLocalUser(
                                KchatAuthUser(
                                    uid = "local_phone_${normalized.filter(Char::isDigit)}",
                                    displayName = normalized,
                                    email = ""
                                )
                            )
                            onAuthSuccess()
                        } else {
                            isVerifying = true
                            completeSignIn(PhoneAuthProvider.getCredential(id, verificationCode))
                        }
                    },
                    enabled = !isVerifying,
                    modifier = Modifier.weight(1f).height(50.dp).testTag("verify_phone_otp_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue)
                ) {
                    if (isVerifying) CircularProgressIndicator()
                    else Text("Verify & Sign In", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { requestCode(resend = true) },
                    enabled = !isSending && !isVerifying,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.panel2, contentColor = palette.accent)
                ) {
                    Text("Resend code")
                }
            }
            Text(
                if (firebaseReady) {
                    "Code not arriving? Check the number and SMS access, then resend."
                } else {
                    "Local preview mode: enter any 6-digit code to sign in locally."
                },
                color = palette.muted,
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall
            )
        }
    }
}
