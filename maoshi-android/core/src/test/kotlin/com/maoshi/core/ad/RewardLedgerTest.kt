package com.maoshi.core.ad

import com.maoshi.core.storage.InMemoryKeyValueStore
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RewardLedgerTest {

    @Test
    fun `同一 callbackId 只发一次奖`() {
        val ledger = RewardLedger()

        assertTrue(ledger.grantOnce("cb-1"))
        assertFalse(ledger.grantOnce("cb-1"))
        assertTrue(ledger.hasGranted("cb-1"))
    }

    @Test
    fun `账本可持久化到存储`() {
        val store = InMemoryKeyValueStore()
        RewardLedger(store).grantOnce("cb-1")

        val reopened = RewardLedger(store)

        assertTrue(reopened.hasGranted("cb-1"))
        assertFalse(reopened.grantOnce("cb-1"))
    }
}
