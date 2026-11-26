package com.example.pantrypulse

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import java.util.Locale

/** Static interface copy only. User-entered and generated content passes through unchanged. */
private val translatedCopy = mapOf(
    "Mark this whole quantity consumed, or remove it without adding savings." to R.string.copy_mark_this_whole_quantity_consumed_or_remove_it_without_adding__0,
    "Consumed" to R.string.copy_consumed_1,
    "Remove" to R.string.copy_remove_2,
    "Cancel" to R.string.copy_cancel_3,
    "Dinner, done?" to R.string.copy_dinner_done_4,
    "This uses the full listed quantities and removes them from your fridge. Adjust quantities first if you used less." to R.string.copy_this_uses_the_full_listed_quantities_and_removes_them_from_you_5,
    "I cooked this" to R.string.copy_i_cooked_this_6,
    " DEMO " to R.string.copy_demo_7,
    "YOUR FRIDGE PULSE" to R.string.copy_your_fridge_pulse_8,
    "Find tonight's dinner  →" to R.string.copy_find_tonight_s_dinner_9,
    "Your ingredients" to R.string.copy_your_ingredients_10,
    "Meet your smarter fridge" to R.string.copy_meet_your_smarter_fridge_11,
    "Scan a fridge or receipt to get started." to R.string.copy_scan_a_fridge_or_receipt_to_get_started_12,
    "Scan my first ingredients" to R.string.copy_scan_my_first_ingredients_13,
    "Try sample ingredients" to R.string.copy_try_sample_ingredients_14,
    "Nothing in this freshness group." to R.string.copy_nothing_in_this_freshness_group_15,
    "Shelf lives are estimates. Check labels and food condition. Swipe an item up to mark it consumed." to R.string.copy_shelf_lives_are_estimates_check_labels_and_food_condition_swip_16,
    "+  Scan more ingredients" to R.string.copy_scan_more_ingredients_17,
    "AI cannot confirm food safety from an image. Existing item names are kept to avoid duplicates. Missing items are never removed automatically." to R.string.copy_ai_cannot_confirm_food_safety_from_an_image_existing_item_name_18,
    "Confirm & add to fridge" to R.string.copy_confirm_add_to_fridge_19,
    "Discard this scan" to R.string.copy_discard_this_scan_20,
    "✦  PANTRY-FIRST DINNER" to R.string.copy_pantry_first_dinner_21,
    "Make my dinner plan  →" to R.string.copy_make_my_dinner_plan_22,
    "ON THE MENU" to R.string.copy_on_the_menu_23,
    "Plus basic staples: oil, salt, pepper, garlic." to R.string.copy_plus_basic_staples_oil_salt_pepper_garlic_24,
    "✓  I cooked this" to R.string.copy_i_cooked_this_25,
    "Add ingredients first" to R.string.copy_add_ingredients_first_26,
    "Your 4:30 PM nudge" to R.string.copy_your_4_30_pm_nudge_27,
    "At most one per day, only for real items with less than 48 hours left. Android may delay delivery." to R.string.copy_at_most_one_per_day_only_for_real_items_with_less_than_48_hour_28,
    "Private by design" to R.string.copy_private_by_design_29,
    "Inventory stays on this device, separated by account. Photos are sent securely for AI analysis only when you scan. Passwords are protected and sign-in details are encrypted on your device." to R.string.copy_inventory_stays_on_this_device_separated_by_account_photos_are_30,
    "Savings are estimates based on item values you enter (USD). Demo items and items past their estimate never add savings." to R.string.copy_savings_are_estimates_based_on_item_values_you_enter_usd_demo__31,
    "Name" to R.string.copy_name_32,
    "Quantity used as a whole" to R.string.copy_quantity_used_as_a_whole_33,
    "Estimated days left (0–365)" to R.string.copy_estimated_days_left_0_365_34,
    "Estimated value, USD" to R.string.copy_estimated_value_usd_35,
    "Set 0 days for an item past its estimate. Always follow package instructions." to R.string.copy_set_0_days_for_an_item_past_its_estimate_always_follow_package_36,
    "Save" to R.string.copy_save_37,
    "A little less waste" to R.string.copy_a_little_less_waste_38,
    "Fresh starts here." to R.string.copy_fresh_starts_here_39,
    "Your ingredients. Their next chapter." to R.string.copy_your_ingredients_their_next_chapter_40,
    "Scan review" to R.string.copy_scan_review_41,
    "A fresh look." to R.string.copy_a_fresh_look_42,
    "Check names and dates before adding anything." to R.string.copy_check_names_and_dates_before_adding_anything_43,
    "One idea. Zero overwhelm." to R.string.copy_one_idea_zero_overwhelm_44,
    "Tonight, sorted." to R.string.copy_tonight_sorted_45,
    "Good things are already in your fridge." to R.string.copy_good_things_are_already_in_your_fridge_46,
    "Make yourself at home" to R.string.copy_make_yourself_at_home_47,
    "Settings" to R.string.copy_settings_48,
    "A little more mindful, one meal at a time." to R.string.copy_a_little_more_mindful_one_meal_at_a_time_49,
    "Your name" to R.string.copy_your_name_50,
    "Email address" to R.string.copy_email_address_51,
    "Password reset link" to R.string.copy_password_reset_link_52,
    "Resend confirmation email" to R.string.copy_resend_confirmation_email_53,
    "Forgot password?" to R.string.copy_forgot_password_54,
    "Explore the demo" to R.string.copy_explore_the_demo_55,
    "A little less waste, every single day." to R.string.copy_a_little_less_waste_every_single_day_56,
    "Appearance" to R.string.copy_appearance_57,
    "Light, dark, or your device’s setting." to R.string.copy_light_dark_or_your_device_s_setting_58,
    "Visual theme" to R.string.copy_visual_theme_59,
    "Five looks, each with its own living motion." to R.string.copy_five_looks_each_with_its_own_living_motion_60,
    "Make it yours" to R.string.copy_make_it_yours_61,
    "Done" to R.string.copy_done_62,
    "Open fridge" to R.string.copy_open_fridge_63,
    "Grocery receipt" to R.string.copy_grocery_receipt_64,
    "Enable camera" to R.string.copy_enable_camera_65,
    "Try with sample ingredients" to R.string.copy_try_with_sample_ingredients_66,
    "Spatial scan" to R.string.copy_spatial_scan_67,
    "Freshness in focus." to R.string.copy_freshness_in_focus_68,
    "One photo. A fridge full of possibilities." to R.string.copy_one_photo_a_fridge_full_of_possibilities_69,
    "Language" to R.string.copy_language_70,
    "Choose your app language" to R.string.copy_choose_your_app_language_71,
    "System" to R.string.copy_system_72,
    "Light" to R.string.copy_light_73,
    "Dark" to R.string.copy_dark_74,
    "My fridge" to R.string.copy_my_fridge_75,
    "Scan" to R.string.copy_scan_76,
    "Tonight" to R.string.copy_tonight_77,
    "All" to R.string.copy_all_78,
    "Past estimate" to R.string.copy_past_estimate_79,
    "Use today" to R.string.copy_use_today_80,
    "Next 3 days" to R.string.copy_next_3_days_81,
    "Fresh" to R.string.copy_fresh_82,
    "Looking fresh" to R.string.copy_looking_fresh_83,
    "A quick dinner can make\na delicious difference." to R.string.copy_a_quick_dinner_can_make_a_delicious_difference_84,
    "Make the most of\nwhat you already have." to R.string.copy_make_the_most_of_what_you_already_have_85,
    "A fresher start." to R.string.copy_a_fresher_start_86,
    "Let's get you back." to R.string.copy_let_s_get_you_back_87,
    "Check your inbox." to R.string.copy_check_your_inbox_88,
    "Make it yours again." to R.string.copy_make_it_yours_again_89,
    "Good food.\nNothing wasted." to R.string.copy_good_food_nothing_wasted_90,
    "Less food waste. More dinner possibilities." to R.string.copy_less_food_waste_more_dinner_possibilities_91,
    "Tap Confirm email address in your email, then return here to sign in." to R.string.copy_tap_confirm_email_address_in_your_email_then_return_here_to_si_92,
    "Long-press Reset password in your email, copy its link, and paste it below. Choose a new password." to R.string.copy_long_press_reset_password_in_your_email_copy_its_link_and_past_93,
    "We’ll send a password-reset link to your email." to R.string.copy_we_ll_send_a_password_reset_link_to_your_email_94,
    "Your fridge, a little smarter. Sign in to keep it fresh." to R.string.copy_your_fridge_a_little_smarter_sign_in_to_keep_it_fresh_95,
    "New password" to R.string.copy_new_password_96,
    "Password" to R.string.copy_password_97,
    "Hide" to R.string.copy_hide_98,
    "Show" to R.string.copy_show_99,
    "Create account  →" to R.string.copy_create_account_100,
    "Send recovery email" to R.string.copy_send_recovery_email_101,
    "I’ve confirmed, sign in" to R.string.copy_i_ve_confirmed_sign_in_102,
    "Reset password" to R.string.copy_reset_password_103,
    "Sign in  →" to R.string.copy_sign_in_104,
    "New here? Create an account" to R.string.copy_new_here_create_an_account_105,
    "Back to sign in" to R.string.copy_back_to_sign_in_106,
    "You're exploring demo mode." to R.string.copy_you_re_exploring_demo_mode_107,
    "Leave demo" to R.string.copy_leave_demo_108,
    "Sign out" to R.string.copy_sign_out_109,
    "Add an ingredient" to R.string.copy_add_an_ingredient_110,
    "Check this ingredient" to R.string.copy_check_this_ingredient_111,
    "DEMO SCAN" to R.string.copy_demo_scan_112,
    "Your camera, your control" to R.string.copy_your_camera_your_control_113,
    "ANALYZING YOUR PHOTO…" to R.string.copy_analyzing_your_photo_114,
    "PHOTO SCAN · TAP TO CAPTURE" to R.string.copy_photo_scan_tap_to_capture_115,
    "Keep the full receipt flat and well lit. Shelf lives are estimated from purchase day." to R.string.copy_keep_the_full_receipt_flat_and_well_lit_shelf_lives_are_estima_116,
    "Open your fridge, hold steady, and keep labels visible. Review every detection before saving." to R.string.copy_open_your_fridge_hold_steady_and_keep_labels_visible_review_ev_117,
    "Sample data only. No image is uploaded." to R.string.copy_sample_data_only_no_image_is_uploaded_118,
    "Scan sends one photo securely for AI analysis." to R.string.copy_scan_sends_one_photo_securely_for_ai_analysis_119,
    "Try a sample scan  →" to R.string.copy_try_a_sample_scan_120,
    "Capture & scan  →" to R.string.copy_capture_scan_121,
    "Use the recovery link for the email address entered above." to R.string.copy_use_the_recovery_link_for_the_email_address_entered_above_125,
    "Please sign in to continue." to R.string.copy_please_sign_in_to_continue_126,
    "We couldn’t connect. Please try again shortly." to R.string.copy_we_couldn_t_connect_please_try_again_shortly_128,
    "This link has expired or was already opened. Request a new email, then copy its link without opening it." to R.string.copy_this_link_has_expired_or_was_already_opened_request_a_new_emai_129,
    "Open the confirmation link in your email first, then sign in." to R.string.copy_open_the_confirmation_link_in_your_email_first_then_sign_in_130,
    "Request not accepted. Check your email, password, or confirmation or recovery link." to R.string.copy_request_not_accepted_check_your_email_password_or_confirmation_131,
    "Request limit reached. Please wait before trying again." to R.string.copy_request_limit_reached_please_wait_before_trying_again_132,
    "Enter a valid email address." to R.string.copy_enter_a_valid_email_address_133,
    "Use at least 8 characters for your password." to R.string.copy_use_at_least_8_characters_for_your_password_134,
    "If the account exists, a recovery email is on its way. Copy its Reset password link without opening it, then paste it below." to R.string.copy_if_the_account_exists_a_recovery_email_is_on_its_way_copy_its__135,
    "Unable to connect. Please retry." to R.string.copy_unable_to_connect_please_retry_136,
    "Enter the email address you used to register." to R.string.copy_enter_the_email_address_you_used_to_register_137,
    "If your account needs confirmation, a new email is on its way. Use the newest link." to R.string.copy_if_your_account_needs_confirmation_a_new_email_is_on_its_way_u_138,
    "Unable to resend. Please try again." to R.string.copy_unable_to_resend_please_try_again_139,
    "Manual estimate" to R.string.copy_manual_estimate_140,
    "Quick garden skillet" to R.string.copy_quick_garden_skillet_142,
    "Wash and chop the vegetables. Discard anything spoiled; check package dates." to R.string.copy_wash_and_chop_the_vegetables_discard_anything_spoiled_check_pa_143,
    "Warm a little oil in a skillet over medium heat. Add chopped garlic if you have it." to R.string.copy_warm_a_little_oil_in_a_skillet_over_medium_heat_add_chopped_ga_144,
    "Add the vegetables, firm ones first. Stir for 8–10 minutes until tender." to R.string.copy_add_the_vegetables_firm_ones_first_stir_for_8_10_minutes_until_145,
    "Season with salt and pepper. Divide into portions and serve immediately." to R.string.copy_season_with_salt_and_pepper_divide_into_portions_and_serve_imm_146,
    "Cherry tomatoes" to R.string.copy_cherry_tomatoes_147,
    "Inventory changed. Please generate a fresh meal." to R.string.copy_inventory_changed_please_generate_a_fresh_meal_148,
    "Nicely done! Ingredients used have left your fridge." to R.string.copy_nicely_done_ingredients_used_have_left_your_fridge_149,
    "Add fresh ingredients first." to R.string.copy_add_fresh_ingredients_first_150,
    "Sign in to create a dinner plan with these ingredients." to R.string.copy_sign_in_to_create_a_dinner_plan_with_these_ingredients_151,
    "OpenRouter · free model" to R.string.copy_openrouter_free_model_152,
    "Meal generation failed. Please retry." to R.string.copy_meal_generation_failed_please_retry_153,
    "Please sign in to scan your ingredients." to R.string.copy_please_sign_in_to_scan_your_ingredients_154,
    "Check package date" to R.string.copy_check_package_date_155,
    "No clear food items found. Try a brighter photo." to R.string.copy_no_clear_food_items_found_try_a_brighter_photo_156,
    "Scan failed. Please retry." to R.string.copy_scan_failed_please_retry_157,
    "Daily dinner idea" to R.string.copy_daily_dinner_idea_158,
    "Your fridge has dinner plans" to R.string.copy_your_fridge_has_dinner_plans_160,
    "Camera permission is off. Allow it in Android Settings, or try demo mode." to R.string.copy_camera_permission_is_off_allow_it_in_android_settings_or_try_d_161,
    "No compatible camera found." to R.string.copy_no_compatible_camera_found_162,
    "Photo couldn't be captured. Please retry." to R.string.copy_photo_couldn_t_be_captured_please_retry_163,
    "Unable to process this image. Try again." to R.string.copy_unable_to_process_this_image_try_again_164,
    "Camera is not ready. Wait a moment and retry." to R.string.copy_camera_is_not_ready_wait_a_moment_and_retry_165,
    "Pulse" to R.string.copy_pulse_166,
    "Fresh lime · breathing rings" to R.string.copy_fresh_lime_breathing_rings_167,
    "Garden" to R.string.copy_garden_168,
    "Vegetable greens · drifting leaves" to R.string.copy_vegetable_greens_drifting_leaves_169,
    "Citrus" to R.string.copy_citrus_170,
    "Golden orange · spinning sunbursts" to R.string.copy_golden_orange_spinning_sunbursts_171,
    "Aurora" to R.string.copy_aurora_172,
    "Mint and lilac · flowing ribbons" to R.string.copy_mint_and_lilac_flowing_ribbons_173,
    "Cosmic" to R.string.copy_cosmic_174,
    "Violet and blue · orbiting stars" to R.string.copy_violet_and_blue_orbiting_stars_175,
    "%1\$d to rescue" to R.string.copy_1_d_to_rescue_176,
    "%1\$d%% confidence · %2\$s" to R.string.copy_1_d_confidence_2_s_177,
    "%1\$d min · 4 simple steps" to R.string.copy_1_d_min_4_simple_steps_178,
    "Mark %1\$s consumed" to R.string.copy_mark_1_s_consumed_179,
    " · Demo" to R.string.copy_demo_180,
    " · Check food condition and cook raw proteins thoroughly. Timing depends on quantities." to R.string.copy_check_food_condition_and_cook_raw_proteins_thoroughly_timing_d_181,
    "items in fridge" to R.string.copy_items_in_fridge_182,
    "estimated USD saved" to R.string.copy_estimated_usd_saved_183,
    "meals cooked with rescued ingredients" to R.string.copy_meals_cooked_with_rescued_ingredients_184,
    "Notifications are off. Enable them in Android Settings to receive reminders." to R.string.copy_notifications_are_off_enable_them_in_android_settings_to_recei_185,
    "Added %1\$d items. Existing names kept; adjust quantities in your fridge." to R.string.copy_added_1_d_items_existing_names_kept_adjust_quantities_in_your__186,
    "Added %1\$d items to your fridge." to R.string.copy_added_1_d_items_to_your_fridge_187,
    "%1\$s marked consumed." to R.string.copy_1_s_marked_consumed_188,
    "%1\$s removed." to R.string.copy_1_s_removed_189,
    "Offline recipe" to R.string.copy_offline_recipe_190,
    "A little kitchen magic" to R.string.copy_a_little_kitchen_magic_191,
    "1 portion" to R.string.copy_1_portion_192,
    "Sample data" to R.string.copy_sample_data_193,
    "Baby spinach" to R.string.copy_baby_spinach_194,
    "Bell pepper" to R.string.copy_bell_pepper_195,
    "1 bag" to R.string.copy_1_bag_196,
    "1 box" to R.string.copy_1_box_197,
    "2 peppers" to R.string.copy_2_peppers_198,
    "See dinner" to R.string.copy_see_dinner_199,
    "%1\$s · %2\$d min. Use your ingredients while they’re fresh." to R.string.copy_1_s_2_d_min_use_your_ingredients_while_they_re_fresh_200,
    "Your ingredients may need using soon. Plan dinner." to R.string.copy_your_ingredients_may_need_using_soon_plan_dinner_201,
)

@Composable
fun L(source: String, vararg args: Any): String {
    val id = translatedCopy[source] ?: return source
    return stringResource(id, *args)
}

/** Application/worker contexts need an explicit configuration on Android 12 and earlier. */
fun Context.localizedContext(): Context {
    val chosen = if (Build.VERSION.SDK_INT >= 33)
        getSystemService(LocaleManager::class.java).applicationLocales[0]
    else AppCompatDelegate.getApplicationLocales()[0]
        ?: getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("language", null)?.let(Locale::forLanguageTag)
    if (chosen == null) return this
    return createConfigurationContext(Configuration(resources.configuration).apply {
        setLocales(LocaleList(chosen))
        setLayoutDirection(chosen)
    })
}

fun Context.localizedText(source: String, vararg args: Any): String {
    val id = translatedCopy[source] ?: return source
    return localizedContext().getString(id, *args)
}

data class AppLanguage(val tag: String, val nativeName: String)
val appLanguages = listOf(
    AppLanguage("en", "English"),
    AppLanguage("ta", "தமிழ்"),
    AppLanguage("hi", "हिन्दी"),
    AppLanguage("ar", "العربية"),
    AppLanguage("es", "Español"),
    AppLanguage("fr", "Français"),
    AppLanguage("de", "Deutsch"),
    AppLanguage("pt", "Português"),
    AppLanguage("zh", "中文"),
    AppLanguage("ja", "日本語")
)

@Composable
fun LanguageSettings() {
    val context = LocalContext.current
    val active = LocalConfiguration.current.locales[0].language
    val language = appLanguages.firstOrNull { it.tag == active } ?: appLanguages.first()
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(L("Language"), style = MaterialTheme.typography.titleMedium)
        Text(L("Choose your app language"), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(language.nativeName)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 380.dp)) {
                appLanguages.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.nativeName) },
                        trailingIcon = { if (option.tag == active) Text("✓") },
                        onClick = {
                            expanded = false
                            context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
                                .putString("language", option.tag).apply()
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(option.tag))
                        }
                    )
                }
            }
        }
    }
}
