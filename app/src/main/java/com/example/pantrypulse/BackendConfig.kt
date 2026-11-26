package com.example.pantrypulse

/** Public application configuration. Server secrets never belong in the Android app. */
internal object BackendConfig {
    const val URL = "https://mzdaluqmsjqeybzkuodq.supabase.co"
    const val CONFIRMATION_URL = "$URL/functions/v1/auth-confirmed"
    const val PUBLISHABLE_KEY = "sb_publishable_CAx4ePx0qWu_bbSZ1YcJIQ_oGG_gPAV"
}
