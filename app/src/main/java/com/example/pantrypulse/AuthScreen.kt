package com.example.pantrypulse

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import kotlin.math.*

val Lime: Color @Composable get() = MaterialTheme.colorScheme.primary
val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val Amber: Color @Composable get() = MaterialTheme.colorScheme.tertiary
val Coral: Color @Composable get() = MaterialTheme.colorScheme.error

@Composable
fun PulseMark(modifier: Modifier = Modifier) {
    MotionEmblem(modifier)
}

@Composable
fun AuthScreen(auth: AuthViewModel) {
    var register by rememberSaveable { mutableStateOf(false) }
    var recover by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    // Passwords deliberately stay out of saved instance state.
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var connection by remember { mutableStateOf(false) }
    val verification=auth.verifyType
    val mode=if(verification=="recovery") "reset" else if(verification=="signup") "verify" else if(recover) "recover" else if(register) "register" else "login"
    val title=when(mode) { "register"->"A fresher start."; "recover"->"Let's get you back."; "verify"->"Check your inbox."; "reset"->"Make it yours again."; else->"Good food.\nNothing wasted." }
    Column(Modifier.fillMaxSize().background(Color.Transparent)
        .safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=28.dp),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(top=12.dp),verticalAlignment=Alignment.CenterVertically) {
            BrandLogo(Modifier.size(32.dp))
            Text(L("  PantryPulse"),fontSize=19.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
            IconButton(onClick={connection=true}) { Icon(Icons.Default.Settings,L("Settings"),tint=Muted) }
        }
        PulseMark(Modifier.size(210.dp))
        AnimatedContent(targetState=title,label="welcome title") { text ->
            Text(L(text),fontSize=36.sp,lineHeight=41.sp,fontWeight=FontWeight.SemiBold,
                modifier=Modifier.fillMaxWidth(),letterSpacing=(-1).sp)
        }
        Text(L(when(mode) {
            "register"->"Less food waste. More dinner possibilities."
            "verify"->"Tap Confirm email address in your email, then return here to sign in."
            "reset"->"Long-press Reset password in your email, copy its link, and paste it below. Choose a new password."
            "recover"->"We’ll send a password-reset link to your email."
            else->"Your fridge, a little smarter. Sign in to keep it fresh."
        }),color=Muted,modifier=Modifier.fillMaxWidth().padding(top=12.dp,bottom=24.dp))
        Column(Modifier.fillMaxWidth().animateContentSize(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(register && verification==null && !recover)
                OutlinedTextField(name,{name=it},label={Text(L("Your name"))},singleLine=true,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp))
            OutlinedTextField(email,{email=it},label={Text(L("Email address"))},singleLine=true,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email),modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp))
            if(verification=="recovery") OutlinedTextField(code,{code=it.trim()},label={Text(L("Password reset link"))},singleLine=true,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Uri),modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp))
            if(mode !in listOf("recover","verify")) OutlinedTextField(password,{password=it},label={Text(L(if(mode=="reset") "New password" else "Password"))},
                singleLine=true,visualTransformation=if(visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
                trailingIcon={TextButton(onClick={visible=!visible}){Text(L(if(visible) "Hide" else "Show"))}},
                modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp))
            auth.message?.let {
                Text(L(it),color=Amber,style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(vertical=4.dp))
            }
            Button(onClick={
                if (mode == "verify") {
                    register=false; recover=false; password=""; auth.cancelVerification()
                } else auth.submit(mode,name.trim(),email.trim(),password,code)
            },enabled=!auth.busy,
                modifier=Modifier.fillMaxWidth().heightIn(min=56.dp),shape=RoundedCornerShape(16.dp)) {
                if(auth.busy) CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp,color=MaterialTheme.colorScheme.onPrimary)
                else Text(L(when(mode) {"register"->"Create account  →"; "recover"->"Send recovery email"; "verify"->"I’ve confirmed, sign in"; "reset"->"Reset password"; else->"Sign in  →"}),fontWeight=FontWeight.Bold)
            }
        }
        if(mode=="verify") TextButton(onClick={auth.resendConfirmation(email)},enabled=!auth.busy) {
            Text(L("Resend confirmation email"))
        }
        if(mode=="login") TextButton(onClick={recover=true;auth.message=null}){Text(L("Forgot password?"),color=Muted)}
        TextButton(onClick={register=mode=="login";recover=false;auth.cancelVerification();password="";code=""},enabled=!auth.busy) {
            Text(L(if(mode=="login") "New here? Create an account" else "Back to sign in"))
        }
        HorizontalDivider(Modifier.padding(vertical=14.dp),color=MaterialTheme.colorScheme.outlineVariant)
        OutlinedButton(onClick={auth.explore()},modifier=Modifier.fillMaxWidth().heightIn(min=50.dp),shape=RoundedCornerShape(16.dp)) {
            Text(L("Explore the demo"))
        }
        Text(L("A little less waste, every single day."),color=Muted,fontSize=12.sp,modifier=Modifier.padding(vertical=24.dp))
    }
    if(connection) AppearanceDialog { connection=false }
}
