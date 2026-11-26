package com.example.pantrypulse

import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.util.UUID

const val DAY = 86_400_000L

data class Food(
    val id: String = UUID.randomUUID().toString(),
    val name: String, val quantity: String = "1 portion",
    val added: Long = System.currentTimeMillis(),
    val expiry: Long = System.currentTimeMillis() + 3 * DAY,
    val confidence: Double = 1.0, val cue: String = "Manual estimate",
    val value: Double = 0.0, val demo: Boolean = false,
    val x: Float = .5f, val y: Float = .5f
) {
    fun remaining(now: Long = System.currentTimeMillis()) = expiry - now
    fun json() = JSONObject().put("id", id).put("name", name).put("quantity", quantity)
        .put("added", added).put("expiry", expiry).put("confidence", confidence)
        .put("cue", cue).put("value", value).put("demo", demo).put("x", x).put("y", y)
    companion object {
        fun from(j: JSONObject) = Food(j.getString("id"), j.getString("name"),
            j.optString("quantity", "1 portion"), j.getLong("added"), j.getLong("expiry"),
            j.optDouble("confidence", 1.0), j.optString("cue"), j.optDouble("value"),
            j.optBoolean("demo"), j.optDouble("x", .5).toFloat(), j.optDouble("y", .5).toFloat())
    }
}
data class Meal(val title: String, val minutes: Int, val ids: List<String>, val steps: List<String>, val source: String)

object MealPlanner {
    fun eligible(items: List<Food>, now: Long = System.currentTimeMillis()) =
        items.filter { it.expiry > now }.sortedBy { it.expiry }.take(3)
    fun local(items: List<Food>): Meal? {
        // Avoid invented cook times for raw meat: offline meals use vegetables only.
        val safe = eligible(items.filter {
            it.name.lowercase().let { n -> n in setOf("spinach","baby spinach","pepper","bell pepper","bell peppers","tomato","tomatoes","cherry tomatoes","broccoli","carrot","carrots","zucchini","mushroom","mushrooms","onion","onions") }
        })
        if (safe.isEmpty()) return null
        return Meal("Quick garden skillet", 15, safe.map { it.id }, listOf(
            "Wash and chop the vegetables. Discard anything spoiled; check package dates.",
            "Warm a little oil in a skillet over medium heat. Add chopped garlic if you have it.",
            "Add the vegetables, firm ones first. Stir for 8–10 minutes until tender.",
            "Season with salt and pepper. Divide into portions and serve immediately."
        ), "Offline recipe")
    }
}

class PantryStore(context: Context, scope: String = AuthRepository(context).userId ?: "demo") {
    val prefs = context.getSharedPreferences("pantry_$scope", Context.MODE_PRIVATE)
    fun load(): List<Food> = runCatching {
        val a = JSONArray(prefs.getString("inventory", "[]"))
        List(a.length()) { Food.from(a.getJSONObject(it)) }
    }.getOrDefault(emptyList())
    fun save(items: List<Food>, saved: Float, cooked: Int) {
        prefs.edit().putString("inventory", JSONArray(items.map { it.json() }).toString())
            .putFloat("saved", saved).putInt("cooked", cooked).apply()
    }
}

class PantryViewModel(app: Application, scope: String) : AndroidViewModel(app) {
    private val store = PantryStore(app, scope)
    private val auth = AuthRepository(app)
    var items by mutableStateOf(store.load()); private set
    var saved by mutableFloatStateOf(store.prefs.getFloat("saved", 0f)); private set
    var cooked by mutableIntStateOf(store.prefs.getInt("cooked", 0)); private set
    var review by mutableStateOf<List<Food>>(emptyList())
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)
    var meal by mutableStateOf<Meal?>(null); private set
    var reminders by mutableStateOf(store.prefs.getBoolean("reminders", false)); private set
    val configured get() = auth.configured && auth.userId != null
    private fun persist() { store.save(items, saved, cooked); meal = null }
    fun reminders(enabled: Boolean) {
        reminders = enabled
        store.prefs.edit().putBoolean("reminders", enabled).apply()
        ReminderWorker.schedule(getApplication(), enabled)
    }
    fun demo() {
        val now = System.currentTimeMillis()
        review = listOf(
            Food(name="Baby spinach", quantity="1 bag", expiry=now+20*3_600_000, value=2.5, confidence=.96, cue="Sample data", demo=true, x=.3f,y=.3f),
            Food(name="Cherry tomatoes", quantity="1 box", expiry=now+40*3_600_000, value=3.0, confidence=.91, cue="Sample data", demo=true,x=.7f,y=.5f),
            Food(name="Bell pepper", quantity="2 peppers", expiry=now+5*DAY, value=1.8, confidence=.94, cue="Sample data", demo=true,x=.4f,y=.7f))
    }
    fun add(food: Food) { items = (items.filterNot { it.id == food.id } + food).sortedBy { it.expiry }; persist() }
    fun confirmReview() {
        val names = items.map { it.name.trim().lowercase() }.toMutableSet()
        val additions = review.filter { names.add(it.name.trim().lowercase()) }
        items = (items + additions).sortedBy { it.expiry }
        message = if (additions.size < review.size) getApplication<Application>().localizedText("Added %1\$d items. Existing names kept; adjust quantities in your fridge.", additions.size) else getApplication<Application>().localizedText("Added %1\$d items to your fridge.", additions.size)
        review = emptyList(); persist()
    }
    fun remove(food: Food, consumed: Boolean) {
        if (items.none { it.id == food.id }) return
        items = items.filterNot { it.id == food.id }
        if (consumed && !food.demo && food.expiry > System.currentTimeMillis()) saved += food.value.toFloat()
        persist()
        message = if (consumed) getApplication<Application>().localizedText("%1\$s marked consumed.", food.name) else getApplication<Application>().localizedText("%1\$s removed.", food.name)
    }
    fun cook() {
        val selected = meal ?: return
        val used = items.filter { it.id in selected.ids }
        if (used.size != selected.ids.size || used.any { it.remaining() <= 0 }) {
            meal = null; message = "Inventory changed. Please generate a fresh meal."; return
        }
        saved += used.filterNot { it.demo }.sumOf { it.value }.toFloat()
        if (used.none { it.demo }) cooked++
        items = items.filterNot { it.id in selected.ids }
        persist(); message = "Nicely done! Ingredients used have left your fridge."
    }
    fun generateMeal() {
        if (busy) return
        val eligible = MealPlanner.eligible(items)
        if (eligible.isEmpty()) { message = "Add fresh ingredients first."; return }
        if (!configured || eligible.any { it.demo }) {
            meal = MealPlanner.local(items)
            if (meal == null) message = "Sign in to create a dinner plan with these ingredients."
            return
        }
        busy = true
        viewModelScope.launch {
            runCatching {
                val data = request(JSONObject().put("mode","meal").put("items",JSONArray(eligible.map { it.json() })))
                val ids = data.getJSONArray("ids").let { a -> List(a.length()) { a.getString(it) } }
                require(ids.isNotEmpty() && ids.distinct().size == ids.size && ids.all { id -> eligible.any { it.id == id } })
                val steps = data.getJSONArray("steps").let { a -> List(a.length()) { a.getString(it) } }
                require(steps.size == 4)
                Meal(data.getString("title"), data.getInt("minutes").coerceIn(1,15), ids, steps, "OpenRouter · free model")
            }.onSuccess { meal = it }.onFailure { message = it.message ?: "Meal generation failed. Please retry." }
            busy = false
        }
    }
    fun scan(base64: String, mode: String) {
        if (busy) return
        if (!configured) { message = "Please sign in to scan your ingredients."; return }
        busy = true
        viewModelScope.launch {
            runCatching {
                val data = request(JSONObject().put("mode","scan").put("image",base64).put("source",mode))
                val a = data.getJSONArray("items")
                List(a.length().coerceAtMost(30)) {
                    val j = a.getJSONObject(it)
                    val box = j.optJSONObject("bounding_box")
                    Food(name=j.getString("name").take(80), quantity=j.optString("quantity","1 portion").take(60),
                        expiry=System.currentTimeMillis()+j.getInt("shelf_life_days").coerceIn(1,30)*DAY,
                        confidence=j.optDouble("confidence_score",.5).coerceIn(0.0,1.0),
                        cue=j.optString("freshness_cues","Check package date").take(160),
                        x=(box?.optDouble("x",.5) ?: .5).toFloat().coerceIn(0f,1f),
                        y=(box?.optDouble("y",.5) ?: .5).toFloat().coerceIn(0f,1f))
                }
            }.onSuccess { review = it; if(it.isEmpty()) message = "No clear food items found. Try a brighter photo." }
                .onFailure { message = it.message ?: "Scan failed. Please retry." }
            busy = false
        }
    }
    private suspend fun request(body: JSONObject): JSONObject = auth.ai(body.put("language", getApplication<Application>().localizedContext().resources.configuration.locales[0].language))
}
