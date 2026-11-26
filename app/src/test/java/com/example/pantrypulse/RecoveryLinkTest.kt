package com.example.pantrypulse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class RecoveryLinkTest {
    private val hash = "a".repeat(64)
    private fun link(query: String) = BackendConfig.URL + "/auth/v1/verify?" + query

    @Test fun extractsOnlyTheRecoveryProof() {
        assertEquals(hash, RecoveryLink.tokenHash(link("token=$hash&type=recovery&redirect_to=https%3A%2F%2Fexample.com")))
    }
    @Test fun rejectsAnotherProjectAndUserInfo() {
        assertThrows(IllegalArgumentException::class.java) {
            RecoveryLink.tokenHash("https://other.supabase.co/auth/v1/verify?token=$hash&type=recovery")
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecoveryLink.tokenHash("https://attacker@" + java.net.URI(BackendConfig.URL).host + "/auth/v1/verify?token=$hash&type=recovery")
        }
    }
    @Test fun rejectsSignupProofDuplicateTypesAndFragments() {
        listOf("token=$hash&type=signup", "token=$hash&type=recovery&type=signup",
            "token=$hash&type=recovery&token_hash=$hash", "token=$hash&type=recovery#access_token=unsafe").forEach {
            assertThrows(IllegalArgumentException::class.java) { RecoveryLink.tokenHash(link(it)) }
        }
    }
    @Test fun rejectsNonHttpsMalformedAndArbitraryInput() {
        listOf("hello", "https://%", link("token=$hash&type=recovery").replace("https:", "http:")).forEach {
            assertThrows(IllegalArgumentException::class.java) { RecoveryLink.tokenHash(it) }
        }
    }
}
