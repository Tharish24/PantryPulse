package com.example.pantrypulse

import android.app.Application
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection

/** Session credentials are encrypted with a device-bound Android Keystore key. */
class SessionVault(context: Context) {
    private val prefs = context.getSharedPreferences("session_vault",Context.MODE_PRIVATE)
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (ks.getKey("pantry_session",null) as? SecretKey) ?: KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("pantry_session",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    fun write(session: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE,key()) }
        val bytes = cipher.doFinal(session.toString().toByteArray())
        prefs.edit().putString("iv",Base64.encodeToString(cipher.iv,Base64.NO_WRAP))
            .putString("data",Base64.encodeToString(bytes,Base64.NO_WRAP)).apply()
    }
    fun read(): JSONObject? = runCatching {
        val bytes = Base64.decode(prefs.getString("data",null) ?: return null,Base64.NO_WRAP)
        val iv = Base64.decode(prefs.getString("iv",null),Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,iv)) }
        JSONObject(String(cipher.doFinal(bytes)))
    }.getOrNull()
    fun clear() { prefs.edit().clear().apply() }
}

class AuthRepository(context: Context) {
    private val vault = SessionVault(context)
    private val mutex = Mutex()
    val url get() = BackendConfig.URL
    val publicKey get() = BackendConfig.PUBLISHABLE_KEY
    val userId get() = vault.read()?.optJSONObject("user")?.optString("id")
    val email get() = vault.read()?.optJSONObject("user")?.optString("email") ?: ""
    val configured get() = url.startsWith("https://") && publicKey.isNotBlank()
    private fun save(j: JSONObject) {
        if(j.has("access_token") && j.has("refresh_token")) {
            j.put("expires_at_ms",System.currentTimeMillis()+(j.optLong("expires_in",3600)-60)*1000)
            vault.write(j)
        }
    }
    suspend fun login(email: String, password: String) = withContext(Dispatchers.IO) {
        save(call("/auth/v1/token?grant_type=password",JSONObject().put("email",email).put("password",password)))
    }
    suspend fun register(name: String, email: String, password: String): Boolean = withContext(Dispatchers.IO) {
        val j = call("/auth/v1/signup?redirect_to=" + java.net.URLEncoder.encode(BackendConfig.CONFIRMATION_URL, "UTF-8"),JSONObject().put("email",email).put("password",password)
            .put("data",JSONObject().put("display_name",name)))
        save(j); j.has("access_token")
    }
    suspend fun resendConfirmation(email: String) = withContext(Dispatchers.IO) {
        call("/auth/v1/resend?redirect_to=" + java.net.URLEncoder.encode(BackendConfig.CONFIRMATION_URL, "UTF-8"),
            JSONObject().put("type","signup").put("email",email))
        Unit
    }
    suspend fun recover(email: String) = withContext(Dispatchers.IO) {
        call("/auth/v1/recover",JSONObject().put("email",email)); Unit
    }
    suspend fun verify(email: String, code: String, recovery: Boolean, newPassword: String) = withContext(Dispatchers.IO) {
        val payload = if (recovery && !code.trim().matches(Regex("[0-9]{6,8}"))) {
            JSONObject().put("token_hash", RecoveryLink.tokenHash(code)).put("type", "recovery")
        } else {
            JSONObject().put("email", email).put("token", code)
                .put("type", if (recovery) "recovery" else "signup")
        }
        val j = call("/auth/v1/verify", payload)
        if (recovery) {
            require(j.getJSONObject("user").getString("email").equals(email.trim(), true)) {
                "Use the recovery link for the email address entered above."
            }
            call("/auth/v1/user",JSONObject().put("password",newPassword),j.getString("access_token"),"PUT")
        }
        save(j)
    }
    suspend fun token(): String = mutex.withLock { withContext(Dispatchers.IO) {
        var j = vault.read() ?: error("Please sign in to continue.")
        if(System.currentTimeMillis() >= j.optLong("expires_at_ms")) {
            j = call("/auth/v1/token?grant_type=refresh_token",JSONObject().put("refresh_token",j.getString("refresh_token")))
            save(j)
        }
        j.getString("access_token")
    } }
    suspend fun ai(body: JSONObject): JSONObject {
        val token = token()
        return withContext(Dispatchers.IO) { call("/functions/v1/pantry-ai",body,token) }
    }
    suspend fun logout() {
        try { val t = token(); withContext(Dispatchers.IO) { call("/auth/v1/logout",JSONObject(),t) } }
        finally { vault.clear() }
    }
    private fun call(path: String, body: JSONObject, token: String? = null, method: String = "POST"): JSONObject {
        require(configured) { "We couldn’t connect. Please try again shortly." }
        val c = URL(url+path).openConnection() as HttpsURLConnection
        try {
            c.requestMethod=method; c.connectTimeout=20_000; c.readTimeout=90_000
            c.instanceFollowRedirects=false; c.doOutput=true
            c.setRequestProperty("Content-Type","application/json"); c.setRequestProperty("apikey",publicKey)
            token?.let { c.setRequestProperty("Authorization","Bearer $it") }
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val status=c.responseCode
            if(status !in 200..299) {
                val errorCode = runCatching {
                    val body = JSONObject(c.errorStream?.bufferedReader()?.use { it.readText() } ?: "{}")
                    body.optString("error_code", body.optString("code"))
                }.getOrDefault("")
                if(errorCode == "otp_expired") error("This link has expired or was already opened. Request a new email, then copy its link without opening it.")
                if(errorCode == "email_not_confirmed") error("Open the confirmation link in your email first, then sign in.")
                error(when(status) {
                400,401,403,422 -> "Request not accepted. Check your email, password, or confirmation or recovery link."
                429 -> "Request limit reached. Please wait before trying again."
                else -> "Service unavailable ($status). Please try again."
                })
            }
            val text=c.inputStream.bufferedReader().use { it.readText() }
            return if(text.isBlank()) JSONObject() else JSONObject(text)
        } finally { c.disconnect() }
    }
}

class AuthViewModel(app: Application): AndroidViewModel(app) {
    val repo=AuthRepository(app)
    var userId by mutableStateOf(repo.userId); private set
    var demo by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)
    var verifyType by mutableStateOf<String?>(null); private set
    fun explore() { demo=true }
    fun submit(mode: String,name: String,email: String,password: String,code: String="") {
        if(busy) return
        if(!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) { message="Enter a valid email address."; return }
        if(mode in listOf("register","reset") && password.length<8) { message="Use at least 8 characters for your password."; return }
        busy=true; message=null
        viewModelScope.launch {
            runCatching {
                when(mode) {
                    "login" -> repo.login(email,password)
                    "register" -> if(!repo.register(name,email,password)) {
                        awaitSignupConfirmation()
                    }
                    "recover" -> { repo.recover(email); verifyType="recovery"; message="If the account exists, a recovery email is on its way. Copy its Reset password link without opening it, then paste it below." }
                    "verify","reset" -> { repo.verify(email,code,mode=="reset",password); verifyType=null }
                }
                userId=repo.userId
            }.onFailure { message=it.message ?: "Unable to connect. Please retry." }
            busy=false
        }
    }
    internal fun awaitSignupConfirmation() {
        verifyType = "signup"
        message = "Tap Confirm email address in your email, then return here to sign in."
    }
    fun resendConfirmation(email: String) {
        if (busy) return
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            message = "Enter the email address you used to register."
            return
        }
        busy = true
        viewModelScope.launch {
            runCatching { repo.resendConfirmation(email.trim()) }
                .onSuccess { message = "If your account needs confirmation, a new email is on its way. Use the newest link." }
                .onFailure { message = it.message ?: "Unable to resend. Please try again." }
            busy = false
        }
    }
    fun cancelVerification() { verifyType=null; message=null }
    fun logout() {
        if(demo) { demo=false; return }
        busy=true
        viewModelScope.launch {
            runCatching { repo.logout() }
            userId=null; demo=false; busy=false
            ReminderWorker.schedule(getApplication(),false)
        }
    }
}
