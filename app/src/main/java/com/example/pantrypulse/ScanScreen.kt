package com.example.pantrypulse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.hardware.*
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun rememberDeviceTilt(): Float {
    val context=LocalContext.current
    val owner=LocalLifecycleOwner.current
    var tilt by remember { mutableFloatStateOf(0f) }
    DisposableEffect(context,owner) {
        val manager=context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor=manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val listener=object:SensorEventListener {
            override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int) {}
            override fun onSensorChanged(event:SensorEvent) { tilt=(event.values[0]/9.8f).coerceIn(-1f,1f) }
        }
        fun start() { sensor?.let{manager.registerListener(listener,it,100_000)} }
        val observer=LifecycleEventObserver { _,event ->
            if(event==Lifecycle.Event.ON_RESUME) start()
            if(event==Lifecycle.Event.ON_PAUSE) manager.unregisterListener(listener)
        }
        owner.lifecycle.addObserver(observer)
        if(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        onDispose { owner.lifecycle.removeObserver(observer);manager.unregisterListener(listener) }
    }
    return tilt
}

@Composable
fun ScanScreen(vm: PantryViewModel,demo:Boolean) {
    val context=LocalContext.current
    val lifecycle=LocalLifecycleOwner.current
    val scope=rememberCoroutineScope()
    var permission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var captureBusy by remember { mutableStateOf(false) }
    var source by rememberSaveable { mutableStateOf("fridge") }
    val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission=it
        if(!it) cameraError="Camera permission is off. Allow it in Android Settings, or try demo mode."
    }
    val controller=remember { LifecycleCameraController(context).apply { setEnabledUseCases(CameraController.IMAGE_CAPTURE) } }
    DisposableEffect(permission,lifecycle) {
        if(permission) runCatching { controller.bindToLifecycle(lifecycle) }.onFailure { cameraError="No compatible camera found." }
        onDispose { controller.unbind() }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        PageTitle("Spatial scan","Freshness in focus.","One photo. A fridge full of possibilities.")
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            FilterChip(selected=source=="fridge",onClick={source="fridge"},label={Text(L("Open fridge"))})
            FilterChip(selected=source=="receipt",onClick={source="receipt"},label={Text(L("Grocery receipt"))})
        }
        Box(Modifier.fillMaxWidth().height(330.dp).clip(RoundedCornerShape(28.dp)).background(if (permission && !demo) Color(0xFF17271E) else MaterialTheme.colorScheme.surfaceVariant)) {
            if(permission && !demo) AndroidView(factory={ ctx ->
                PreviewView(ctx).apply {
                    implementationMode=PreviewView.ImplementationMode.COMPATIBLE
                    this.controller=controller
                }
            },modifier=Modifier.fillMaxSize())
            val transition=rememberInfiniteTransition(label="laser")
            val progress by transition.animateFloat(.12f,.88f,infiniteRepeatable(tween(2600, easing=LinearEasing),RepeatMode.Reverse),label="sweep")
            val scanAccent = if (permission && !demo) Color(0xFFB5F477) else Lime
            Canvas(Modifier.fillMaxSize()) {
                val y=size.height*progress
                drawRect(Brush.verticalGradient(listOf(Color.Transparent,scanAccent.copy(alpha=.18f),Color.Transparent),y-45,y+15),
                    topLeft=Offset(0f,y-45),size=androidx.compose.ui.geometry.Size(size.width,60f))
                drawLine(scanAccent.copy(alpha=.8f),Offset(18f,y),Offset(size.width-18f,y),2f)
                val pad=30f;val len=32f
                listOf(Offset(pad,pad),Offset(size.width-pad,pad),Offset(pad,size.height-pad),Offset(size.width-pad,size.height-pad)).forEachIndexed { i,p ->
                    val dx=if(i%2==0) len else -len;val dy=if(i<2) len else -len
                    drawLine(scanAccent,p,p+Offset(dx,0f),3f);drawLine(scanAccent,p,p+Offset(0f,dy),3f)
                }
            }
            if(!permission || demo) Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally) {
                PulseMark(Modifier.size(150.dp))
                Text(L(if(demo) "DEMO SCAN" else "Your camera, your control"),color=Lime)
                if(!demo) TextButton(onClick={request.launch(Manifest.permission.CAMERA)}){Text(L("Enable camera"))}
            }
            Text(L(if(vm.busy) "ANALYZING YOUR PHOTO…" else "PHOTO SCAN · TAP TO CAPTURE"),color=Color(0xFFB5F477),fontSize=10.sp,
                modifier=Modifier.align(Alignment.BottomCenter).padding(20.dp).background(Color.Black.copy(alpha=.6f),RoundedCornerShape(8.dp)).padding(8.dp))
        }
        Text(L(if(source=="receipt") "Keep the full receipt flat and well lit. Shelf lives are estimated from purchase day."
            else "Open your fridge, hold steady, and keep labels visible. Review every detection before saving."),color=Muted,fontSize=13.sp)
        cameraError?.let { Text(L(it),color=Amber,fontSize=13.sp) }
        Text(L(if(demo) "Sample data only. No image is uploaded." else "Scan sends one photo securely for AI analysis."),color=Muted,fontSize=12.sp)
        Button(onClick={
            if(demo) { vm.demo();return@Button }
            if(!permission) { request.launch(Manifest.permission.CAMERA);return@Button }
            if(!vm.configured) { vm.message="Please sign in to scan your ingredients.";return@Button }
            captureBusy=true;cameraError=null
            val scanSource=source
            try { controller.takePicture(ContextCompat.getMainExecutor(context),object:ImageCapture.OnImageCapturedCallback() {
                override fun onError(exception:ImageCaptureException) {
                    captureBusy=false;cameraError="Photo couldn't be captured. Please retry."
                }
                override fun onCaptureSuccess(image:ImageProxy) {
                    scope.launch(start=CoroutineStart.UNDISPATCHED) {
                        try {
                            val encoded=withContext(Dispatchers.IO) {
                                val bitmap=image.toBitmap()
                                val rotated=Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,
                                    Matrix().apply { postRotate(image.imageInfo.rotationDegrees.toFloat()) },true)
                                val ratio=1280f/maxOf(rotated.width,rotated.height).coerceAtLeast(1280)
                                val scaled=Bitmap.createScaledBitmap(rotated,(rotated.width*ratio).toInt().coerceAtLeast(1),
                                    (rotated.height*ratio).toInt().coerceAtLeast(1),true)
                                val bytes=ByteArrayOutputStream().use { out -> scaled.compress(Bitmap.CompressFormat.JPEG,80,out);out.toByteArray() }
                                if(scaled!==rotated) scaled.recycle()
                                if(rotated!==bitmap) rotated.recycle()
                                bitmap.recycle()
                                Base64.encodeToString(bytes,Base64.NO_WRAP)
                            }
                            vm.scan(encoded,scanSource)
                        } catch(cancelled:CancellationException) {
                            throw cancelled
                        } catch(error:Exception) {
                            cameraError="Unable to process this image. Try again."
                        } finally {
                            image.close()
                            captureBusy=false
                        }
                    }
                }
            }) } catch(error:Exception) {
                captureBusy=false
                cameraError="Camera is not ready. Wait a moment and retry."
            }
        },enabled=!vm.busy && !captureBusy,modifier=Modifier.fillMaxWidth().height(56.dp),shape=RoundedCornerShape(16.dp)) {
            if(vm.busy || captureBusy) CircularProgressIndicator(Modifier.size(22.dp),strokeWidth=2.dp,color=MaterialTheme.colorScheme.onPrimary)
            else Text(L(if(demo) "Try a sample scan  →" else "Capture & scan  →"))
        }
        if(!demo) TextButton(onClick=vm::demo,modifier=Modifier.align(Alignment.CenterHorizontally)){Text(L("Try with sample ingredients"))}
    }
}
