package com.example.pantrypulse

import android.Manifest
import android.app.Application
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pantrypulse.ui.theme.PantryPulseTheme
import java.util.Locale

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        setContent {
            val appearance: AppearanceViewModel = viewModel()
            val darkTheme = when (appearance.mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SideEffect {
                val style = if (darkTheme) {
                    androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
            }
            CompositionLocalProvider(LocalAppearance provides appearance) {
                PantryPulseTheme(darkTheme = darkTheme, visualTheme = appearance.visualTheme) {
                    val auth: AuthViewModel = viewModel()
                    AnimatedContent(auth.userId != null || auth.demo, label = "session") { signedIn ->
                        if (!signedIn) AuthScreen(auth) else {
                            val scope = if (auth.demo) "demo" else auth.userId ?: "demo"
                            val app = application
                            val vm: PantryViewModel = viewModel(key = scope, factory = viewModelFactory {
                                initializer { PantryViewModel(app, scope) }
                            })
                            key(scope) { PantryApp(vm, auth, intent.getBooleanExtra("meal", false)) }
                        }
                    }
                }
            }
        }
    }
}

fun freshnessStatus(food: Food): String = when {
    food.remaining() <= 0 -> "Past estimate"
    food.remaining() <= DAY -> "Use today"
    food.remaining() <= 3 * DAY -> "Next 3 days"
    else -> "Fresh"
}
@Composable
fun freshness(food: Food): Pair<String, Color> {
    val status = freshnessStatus(food)
    return L(status) to when (status) {
        "Past estimate", "Use today" -> Coral
        "Next 3 days" -> Amber
        else -> Lime
    }
}
fun foodEmoji(name: String): String = when {
    name.contains("spinach",true) || name.contains("lettuce",true) -> "🥬"
    name.contains("tomato",true) -> "🍅"
    name.contains("pepper",true) -> "🫑"
    name.contains("milk",true) -> "🥛"
    name.contains("egg",true) -> "🥚"
    name.contains("chicken",true) -> "🍗"
    name.contains("carrot",true) -> "🥕"
    else -> "🌱"
}
@Composable
fun Orb(food: Food, modifier: Modifier=Modifier) {
    val color=freshness(food).second
    val fraction=(food.remaining().toFloat()/(food.expiry-food.added).coerceAtLeast(1)).coerceIn(.05f,1f)
    val transition=rememberInfiniteTransition(label="freshness")
    val wave by transition.animateFloat(-8f,8f,infiniteRepeatable(tween(2200),RepeatMode.Reverse),label="liquid")
    val tilt=rememberDeviceTilt()
    Box(modifier,contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r=size.minDimension/2f
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha=.18f),Color.Transparent)),r)
            drawCircle(color.copy(alpha=.3f),r*.88f,style=Stroke(1.dp.toPx()))
            val circle=Path().apply { addOval(androidx.compose.ui.geometry.Rect(center-Offset(r*.78f,r*.78f),center+Offset(r*.78f,r*.78f))) }
            with(drawContext.canvas) {
                save(); clipPath(circle)
                val y=size.height*(1-fraction*.8f)
                val liquid=Path().apply {
                    moveTo(0f,y+tilt*12)
                    cubicTo(size.width*.3f,y+wave,size.width*.7f,y-wave,size.width,y-tilt*12)
                    lineTo(size.width,size.height); lineTo(0f,size.height); close()
                }
                drawPath(liquid,Brush.verticalGradient(listOf(color.copy(alpha=.15f),color.copy(alpha=.5f))))
                restore()
            }
            drawArc(color,-90f,360*fraction,false,topLeft=Offset(r*.12f,r*.12f),
                size=androidx.compose.ui.geometry.Size(r*1.76f,r*1.76f),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
        }
        Text(L(foodEmoji(food.name)),fontSize=28.sp)
    }
}
@Composable
fun PantryApp(vm: PantryViewModel, auth: AuthViewModel, openMeal: Boolean) {
    var tab by rememberSaveable { mutableIntStateOf(if(openMeal) 2 else 0) }
    var editor by remember { mutableStateOf<Food?>(null) }
    var adding by remember { mutableStateOf(false) }
    var reviewEditing by remember { mutableStateOf(false) }
    var action by remember { mutableStateOf<Food?>(null) }
    var cookConfirm by remember { mutableStateOf(false) }
    val snackbar=remember { SnackbarHostState() }
    val haptic=LocalHapticFeedback.current
    val context = LocalContext.current
    LaunchedEffect(vm.message) { vm.message?.let { snackbar.showSnackbar(context.localizedText(it));vm.message=null } }
    LaunchedEffect(Unit) {
        if(auth.demo && vm.items.isEmpty()) { vm.demo(); vm.confirmReview() }
        if(vm.reminders && !auth.demo) ReminderWorker.schedule(auth.getApplication(),true)
    }
    Scaffold(containerColor=Color.Transparent,snackbarHost={SnackbarHost(snackbar)},bottomBar={
        NavigationBar(containerColor=MaterialTheme.colorScheme.surface) {
            listOf("My fridge","Scan","Tonight","Settings").forEachIndexed { index,title ->
                NavigationBarItem(selected=tab==index,onClick={tab=index},
                    icon={Icon(when(index){0->Icons.Default.Home;1->Icons.Default.Add;2->Icons.Default.Star;else->Icons.Default.Settings},L(title))},
                    label={Text(L(title))},colors=NavigationBarItemDefaults.colors(indicatorColor=MaterialTheme.colorScheme.secondaryContainer))
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(tab,label="page",transitionSpec={fadeIn(tween(240))+slideInHorizontally { it/12 } togetherWith fadeOut(tween(120))}) { page ->
                when(page) {
                    0 -> FridgeScreen(vm,auth.demo,onScan={tab=1},onMeal={tab=2},onAdd={adding=true},
                        onEdit={editor=it;reviewEditing=false},onConsume={action=it})
                    1 -> if(vm.review.isEmpty()) ScanScreen(vm,auth.demo) else ReviewScreen(vm,
                        onEdit={editor=it;reviewEditing=true},onDone={vm.confirmReview();tab=0})
                    2 -> MealScreen(vm,onCook={cookConfirm=true},onScan={tab=1})
                    else -> AccountScreen(vm,auth)
                }
            }
        }
    }
    if(adding || editor!=null) FoodEditor(editor,onDismiss={adding=false;editor=null}) { food ->
        if(reviewEditing && editor!=null) vm.review=vm.review.map { if(it.id==food.id) food else it } else vm.add(food)
        editor=null;adding=false
    }
    action?.let { food ->
        AlertDialog(onDismissRequest={action=null},title={Text(if(food.demo) L(food.name) else food.name)},text={Text(L("Mark this whole quantity consumed, or remove it without adding savings."))},
            confirmButton={TextButton(onClick={vm.remove(food,true);haptic.performHapticFeedback(HapticFeedbackType.LongPress);action=null}){Text(L("Consumed"))}},
            dismissButton={Row {
                TextButton(onClick={vm.remove(food,false);action=null}){Text(L("Remove"))}
                TextButton(onClick={action=null}){Text(L("Cancel"))}
            }})
    }
    if(cookConfirm) AlertDialog(onDismissRequest={cookConfirm=false},title={Text(L("Dinner, done?"))},
        text={Text(L("This uses the full listed quantities and removes them from your fridge. Adjust quantities first if you used less."))},
        confirmButton={TextButton(onClick={vm.cook();haptic.performHapticFeedback(HapticFeedbackType.LongPress);cookConfirm=false}){Text(L("I cooked this"))}},
        dismissButton={TextButton(onClick={cookConfirm=false}){Text(L("Cancel"))}})
}

@Composable
fun PageTitle(eyebrow: String,title: String,subtitle: String) {
    Column(Modifier.padding(top=16.dp,bottom=8.dp)) {
        Text(L(eyebrow).uppercase(LocalConfiguration.current.locales[0]),color=Lime,fontSize=11.sp,letterSpacing=2.sp,fontWeight=FontWeight.Bold)
        Text(L(title),fontSize=34.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-1).sp,modifier=Modifier.padding(top=10.dp))
        Text(L(subtitle),color=Muted,fontSize=14.sp,modifier=Modifier.padding(top=6.dp))
    }
}
@Composable
fun FridgeScreen(vm: PantryViewModel,demo: Boolean,onScan:()->Unit,onMeal:()->Unit,onAdd:()->Unit,onEdit:(Food)->Unit,onConsume:(Food)->Unit) {
    var filter by rememberSaveable { mutableStateOf("All") }
    val urgent=vm.items.count { it.remaining() in 1..(2*DAY) }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        item { Row(verticalAlignment=Alignment.CenterVertically) {
            BrandLogo(Modifier.size(34.dp));Text(L("  PantryPulse"),fontWeight=FontWeight.Bold,fontSize=19.sp,modifier=Modifier.weight(1f))
            if(demo) Badge(containerColor=MaterialTheme.colorScheme.secondaryContainer,contentColor=Lime){Text(L(" DEMO "))}
        } }
        item { PageTitle("A little less waste","Fresh starts here.","Your ingredients. Their next chapter.") }
        item {
            Card(shape=RoundedCornerShape(28.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(22.dp)) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(L("YOUR FRIDGE PULSE"),color=Lime,fontSize=10.sp,letterSpacing=1.5.sp)
                            Text(L(if(urgent>0) L("%1\$d to rescue", urgent) else "Looking fresh"),fontSize=28.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=12.dp))
                            Text(L(if(urgent>0) "A quick dinner can make\na delicious difference." else "Make the most of\nwhat you already have."),color=Muted,modifier=Modifier.padding(top=8.dp))
                        }
                        if(vm.items.isEmpty()) PulseMark(Modifier.size(104.dp)) else Orb(vm.items.first(),Modifier.size(104.dp))
                    }
                    Button(onClick=onMeal,modifier=Modifier.fillMaxWidth().padding(top=18.dp),shape=RoundedCornerShape(14.dp)) { Text(L("Find tonight's dinner  →"),fontWeight=FontWeight.Bold) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                StatCard("${vm.items.size}","items in fridge",Modifier.weight(1f))
                val animated by animateFloatAsState(vm.saved,label="savings")
                StatCard(java.text.NumberFormat.getCurrencyInstance(LocalConfiguration.current.locales[0]).apply { currency=java.util.Currency.getInstance("USD") }.format(animated),"estimated USD saved",Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(L("Your ingredients"),fontSize=21.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                IconButton(onClick=onAdd){Icon(Icons.Default.Add,L("Add an ingredient"),tint=Lime)}
            }
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("All","Use today","Next 3 days","Fresh").forEach { label ->
                    FilterChip(selected=filter==label,onClick={filter=label},label={Text(L(label))})
                }
            }
        }
        if(vm.items.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical=20.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(L("Meet your smarter fridge"),fontSize=20.sp,fontWeight=FontWeight.Medium)
                Text(L("Scan a fridge or receipt to get started."),color=Muted,modifier=Modifier.padding(vertical=12.dp))
                Button(onClick=onScan){Text(L("Scan my first ingredients"))}
                TextButton(onClick={vm.demo() ; onScan()}){Text(L("Try sample ingredients"))}
            }
        }
        val visible=vm.items.filter { filter=="All" || freshnessStatus(it)==filter || (filter=="Use today" && it.remaining()<=0) }
        items(visible,key={it.id}) { food ->
            var drag by remember(food.id) { mutableFloatStateOf(0f) }
            FoodRow(food,Modifier.animateItem().pointerInput(food) {
                detectVerticalDragGestures(onVerticalDrag={_,amount->drag+=amount},
                    onDragEnd={if(drag < -80) onConsume(food);drag=0f},onDragCancel={drag=0f})
            },onEdit={onEdit(food)},onConsume={onConsume(food)})
        }
        if(vm.items.isNotEmpty() && visible.isEmpty()) item { Text(L("Nothing in this freshness group."),color=Muted) }
        item { Text(L("Shelf lives are estimates. Check labels and food condition. Swipe an item up to mark it consumed."),fontSize=12.sp,color=Muted) }
        item { OutlinedButton(onClick=onScan,modifier=Modifier.fillMaxWidth().height(52.dp)){Text(L("+  Scan more ingredients"))} }
    }
}
@Composable
fun StatCard(value: String,label: String,modifier: Modifier) {
    Column(modifier.background(MaterialTheme.colorScheme.surface,RoundedCornerShape(20.dp)).padding(16.dp)) {
        Text(L(value),fontSize=25.sp,fontWeight=FontWeight.Medium)
        Text(L(label),color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=6.dp))
    }
}
@Composable
fun FoodRow(food: Food,modifier: Modifier=Modifier,onEdit:()->Unit,onConsume:(()->Unit)?=null) {
    val (status,color)=freshness(food)
    Row(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface,RoundedCornerShape(22.dp)).clickable(onClick=onEdit).padding(12.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Orb(food,Modifier.size(64.dp))
        Column(Modifier.weight(1f).padding(start=12.dp)) {
            Text(if(food.demo) L(food.name) else food.name,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
            Text(if(food.demo) L(food.quantity) + " · " + L(" DEMO ").trim() else food.quantity,color=Muted,fontSize=12.sp,modifier=Modifier.padding(top=4.dp))
            Text(L(status),color=color,fontSize=12.sp,modifier=Modifier.padding(top=5.dp))
        }
        if(onConsume!=null) IconButton(onClick=onConsume){Icon(Icons.Default.Check,L("Mark %1\$s consumed", food.name),tint=color)}
    }
}
@Composable
fun ReviewScreen(vm: PantryViewModel,onEdit:(Food)->Unit,onDone:()->Unit) {
    LazyColumn(contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item { PageTitle("Scan review","A fresh look.","Check names and dates before adding anything.") }
        item { Text(L("AI cannot confirm food safety from an image. Existing item names are kept to avoid duplicates. Missing items are never removed automatically."),color=Muted,fontSize=13.sp) }
        items(vm.review,key={it.id}) { food ->
            Column {
                FoodRow(food,onEdit={onEdit(food)},onConsume={vm.review=vm.review.filterNot{it.id==food.id}})
                Text(L(L("%1\$d%% confidence · %2\$s", (food.confidence*100).toInt(), L(food.cue))),color=Muted,fontSize=12.sp,modifier=Modifier.padding(10.dp))
            }
        }
        item { Button(onClick=onDone,modifier=Modifier.fillMaxWidth().height(54.dp),enabled=vm.review.isNotEmpty()){Text(L("Confirm & add to fridge"))} }
        item { TextButton(onClick={vm.review=emptyList()}){Text(L("Discard this scan"))} }
    }
}
@Composable
fun MealScreen(vm: PantryViewModel,onCook:()->Unit,onScan:()->Unit) {
    val meal=vm.meal
    LazyColumn(contentPadding=PaddingValues(24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        item { PageTitle("One idea. Zero overwhelm.","Tonight, sorted.","Good things are already in your fridge.") }
        item {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center) {
                MealPlanner.eligible(vm.items).forEach { Orb(it,Modifier.size(90.dp)) }
            }
        }
        item {
            Card(shape=RoundedCornerShape(28.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(24.dp).fillMaxWidth()) {
                    Text(L("✦  PANTRY-FIRST DINNER"),color=Lime,letterSpacing=1.sp,fontSize=11.sp)
                    AnimatedContent(meal?.title ?: "A little kitchen magic",label="meal synthesis") { title ->
                        Text(L(title),fontSize=31.sp,lineHeight=36.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(vertical=18.dp))
                    }
                    Text(L(if(meal!=null) L("%1\$d min · 4 simple steps", meal.minutes) else "Good things are already in your fridge."),color=Muted)
                    if(meal==null) Button(onClick=vm::generateMeal,enabled=!vm.busy && vm.items.isNotEmpty(),
                        modifier=Modifier.fillMaxWidth().padding(top=24.dp)) {
                        if(vm.busy) CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp)
                        else Text(L("Make my dinner plan  →"))
                    }
                }
            }
        }
        if(meal!=null) {
            item { Text(L("ON THE MENU"),color=Muted,fontSize=11.sp,letterSpacing=2.sp) }
            items(vm.items.filter { it.id in meal.ids },key={it.id}) { Text("•  " + (if(it.demo) L(it.quantity) else it.quantity) + " " + (if(it.demo) L(it.name) else it.name),fontSize=16.sp) }
            item { Text(L("Plus basic staples: oil, salt, pepper, garlic."),color=Muted,fontSize=13.sp) }
            items(meal.steps.size) { index ->
                Row(horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                    Text(L("0${index+1}"),color=Lime,fontWeight=FontWeight.Bold)
                    Text(L(meal.steps[index]),lineHeight=24.sp,modifier=Modifier.weight(1f))
                }
            }
            item { Button(onClick=onCook,modifier=Modifier.fillMaxWidth().height(56.dp)){Text(L("✓  I cooked this"),fontWeight=FontWeight.Bold)} }
            item { Text(L(meal.source) + " " + L(" · Check food condition and cook raw proteins thoroughly. Timing depends on quantities."),color=Muted,fontSize=12.sp) }
        }
        if(vm.items.isEmpty()) item { OutlinedButton(onClick=onScan,modifier=Modifier.fillMaxWidth()){Text(L("Add ingredients first"))} }
    }
}
@Composable
fun AccountScreen(vm: PantryViewModel,auth: AuthViewModel) {
    val context = LocalContext.current
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.reminders(granted)
        if(!granted) vm.message=context.localizedText("Notifications are off. Enable them in Android Settings to receive reminders.")
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(20.dp)) {
        PageTitle("Make yourself at home","Settings","A little more mindful, one meal at a time.")
        AppearanceSettings()
        PulseMark(Modifier.size(160.dp).align(Alignment.CenterHorizontally))
        StatCard("${vm.cooked}","meals cooked with rescued ingredients",Modifier.fillMaxWidth())
        Text(L(if(auth.demo) "You're exploring demo mode." else auth.repo.email),color=Lime)
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L("Your 4:30 PM nudge"),fontWeight=FontWeight.SemiBold)
                Text(L("At most one per day, only for real items with less than 48 hours left. Android may delay delivery."),fontSize=12.sp,color=Muted)
            }
            Switch(checked=vm.reminders,onCheckedChange={enabled ->
                if(enabled && Build.VERSION.SDK_INT>=33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else vm.reminders(enabled)
            },enabled=!auth.demo)
        }
        HorizontalDivider()
        Text(L("Private by design"),fontSize=19.sp,fontWeight=FontWeight.SemiBold)
        Text(L("Inventory stays on this device, separated by account. Photos are sent securely for AI analysis only when you scan. Passwords are protected and sign-in details are encrypted on your device."),color=Muted,lineHeight=22.sp)
        Text(L("Savings are estimates based on item values you enter (USD). Demo items and items past their estimate never add savings."),fontSize=12.sp,color=Muted)
        OutlinedButton(onClick=auth::logout,enabled=!auth.busy,modifier=Modifier.fillMaxWidth()){Text(L(if(auth.demo) "Leave demo" else "Sign out"))}
    }
}
@Composable
fun FoodEditor(original: Food?,onDismiss:()->Unit,onSave:(Food)->Unit) {
    var name by remember(original) { mutableStateOf(original?.name ?: "") }
    val defaultQuantity = L("1 portion")
    var quantity by remember(original) { mutableStateOf(original?.quantity ?: defaultQuantity) }
    var days by remember(original) { mutableStateOf(original?.let { kotlin.math.ceil(it.remaining().toDouble()/DAY).toInt().toString() } ?: "3") }
    var value by remember(original) { mutableStateOf(original?.value?.toString() ?: "0") }
    val parsedValue=value.replace(',', '.').toDoubleOrNull()
    val valid=name.isNotBlank() && days.toIntOrNull() in 0..365 && parsedValue?.let { it.isFinite() && it>=0 && it<=10000 }==true
    AlertDialog(onDismissRequest=onDismiss,title={Text(L(if(original==null) "Add an ingredient" else "Check this ingredient"))},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name,{name=it.take(80)},label={Text(L("Name"))},singleLine=true)
            OutlinedTextField(quantity,{quantity=it.take(60)},label={Text(L("Quantity used as a whole"))},singleLine=true)
            OutlinedTextField(days,{days=it},label={Text(L("Estimated days left (0–365)"))},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(value,{value=it},label={Text(L("Estimated value, USD"))},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
            Text(L("Set 0 days for an item past its estimate. Always follow package instructions."),fontSize=12.sp,color=Muted)
        }},confirmButton={TextButton(enabled=valid,onClick={
            val old=original ?: Food(name=name)
            val expiry=if(original!=null && days==kotlin.math.ceil(original.remaining().toDouble()/DAY).toInt().toString()) original.expiry
                else System.currentTimeMillis()+days.toLong()*DAY
            onSave(old.copy(name=name.trim(),quantity=quantity.ifBlank{defaultQuantity},expiry=expiry,value=parsedValue!!))
        }){Text(L("Save"))}},dismissButton={TextButton(onClick=onDismiss){Text(L("Cancel"))}})
}
