package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

object PhoneAuthHelper {
    private const val TAG = "PhoneAuth"

    fun normalizeBangladeshOrE164(raw: String): String? {
        val cleaned = raw.trim().replace(Regex("[\\s\\-()]"), "")
        if (cleaned.isEmpty()) return null

        val normalized = when {
            cleaned.startsWith("+") -> cleaned
            cleaned.startsWith("880") && cleaned.length == 13 -> "+$cleaned"
            cleaned.startsWith("01") && cleaned.length == 11 -> "+88$cleaned"
            cleaned.startsWith("1") && cleaned.length == 10 -> "+880$cleaned"
            else -> "+880$cleaned"
        }

        return if (Regex("^\\+[1-9]\\d{7,14}$").matches(normalized)) normalized else null
    }

    fun sendOtpCode(
        context: Context,
        phoneNumberE164: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
        onAutoVerified: (PhoneAuthCredential) -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = context as? Activity
        if (activity == null) {
            onError("OTP পাঠানোর জন্য অ্যাক্টিভিটি কনটেক্সট পাওয়া যায়নি")
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.d(TAG, "Phone verification auto-completed")
                onAutoVerified(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e(TAG, "Phone verification failed", e)
                val friendlyMsg = when (e) {
                    is FirebaseAuthInvalidCredentialsException ->
                        "মোবাইল নম্বরটি সঠিক নয় অথবা Phone Authentication Firebase Console-এ চালু নেই।"
                    is FirebaseTooManyRequestsException ->
                        "এই নম্বর থেকে অনেকবার চেষ্টা করা হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
                    else -> e.localizedMessage ?: "SMS যাচাই ব্যর্থ হয়েছে, আবার চেষ্টা করুন।"
                }
                onError(friendlyMsg)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.d(TAG, "OTP code sent successfully")
                onCodeSent(verificationId, token)
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(phoneNumberE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }

        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    suspend fun signInWithOtp(
        verificationId: String,
        otpCode: String
    ): Result<Boolean> {
        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, otpCode.trim())
            val authResult = Firebase.auth.signInWithCredential(credential).await()
            val isNewUser = authResult.additionalUserInfo?.isNewUser ?: false
            Result.success(isNewUser)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Log.w(TAG, "Invalid OTP code", e)
            Result.failure(IllegalArgumentException("ভুল OTP কোড দেওয়া হয়েছে। অনুগ্রহ করে সঠিক কোড লিখুন।"))
        } catch (e: Exception) {
            Log.e(TAG, "OTP sign-in failed", e)
            Result.failure(e)
        }
    }

    suspend fun signInWithPhoneCredential(credential: PhoneAuthCredential): Result<Boolean> {
        return try {
            val authResult = Firebase.auth.signInWithCredential(credential).await()
            val isNewUser = authResult.additionalUserInfo?.isNewUser ?: false
            Result.success(isNewUser)
        } catch (e: Exception) {
            Log.e(TAG, "Auto credential sign-in failed", e)
            Result.failure(e)
        }
    }
}
