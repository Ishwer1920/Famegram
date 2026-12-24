package com.example

import com.example.data.PromoCodeLogic
import com.example.data.PromoCodeRecord
import com.example.data.PromoRedeemOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PromoCodeStoreTest {

    @Test
    fun famegramlife_unlocksLifetimePro_caseInsensitive() {
        val codes = listOf(PromoCodeLogic.defaultBuiltInPromo())
        val (outcome, updated) = PromoCodeLogic.evaluateRedemption(
            codes = codes,
            rawCode = "  famegramlife ",
            userId = "player_1",
            existingExpiresAtMs = 0L,
            nowMs = 1_700_000_000_000L
        )
        assertTrue(outcome is PromoRedeemOutcome.Success)
        val ok = outcome as PromoRedeemOutcome.Success
        assertEquals("FAMEGRAMLIFE", ok.code)
        assertEquals(0L, ok.expiresAtEpochMs)
        assertEquals(1, updated.first().usedCount)
    }

    @Test
    fun oneTimeCode_allowsFirstUser_blocksSecondUser() {
        val codes = listOf(
            PromoCodeRecord(
                code = "VIPONE",
                durationDays = 30,
                maxRedemptions = 1,
                perUserLimit = 1,
                active = true
            )
        )
        val now = 1_700_000_000_000L
        val (firstOutcome, afterFirst) = PromoCodeLogic.evaluateRedemption(
            codes = codes,
            rawCode = "vipone",
            userId = "user_a",
            existingExpiresAtMs = 0L,
            nowMs = now
        )
        assertTrue(firstOutcome is PromoRedeemOutcome.Success)
        assertEquals(now + 30L * 86_400_000L, (firstOutcome as PromoRedeemOutcome.Success).expiresAtEpochMs)

        val (secondOutcome, _) = PromoCodeLogic.evaluateRedemption(
            codes = afterFirst,
            rawCode = "VIPONE",
            userId = "user_b",
            existingExpiresAtMs = 0L,
            nowMs = now
        )
        assertTrue(secondOutcome is PromoRedeemOutcome.Failure)
    }

    @Test
    fun perUserLimit_blocksSameUser_allowsAnotherUserWhenUnlimited() {
        val codes = listOf(
            PromoCodeRecord(
                code = "WELCOME90",
                durationDays = 90,
                maxRedemptions = 0, // unlimited total
                perUserLimit = 1, // once per user
                active = true
            )
        )
        val (first, list1) = PromoCodeLogic.evaluateRedemption(codes, "WELCOME90", "user_1", 0L, 1_700_000_000_000L)
        assertTrue(first is PromoRedeemOutcome.Success)

        val (repeatSameUser, _) = PromoCodeLogic.evaluateRedemption(list1, "WELCOME90", "user_1", 0L, 1_700_000_000_000L)
        assertTrue(repeatSameUser is PromoRedeemOutcome.Failure)

        val (secondUser, list2) = PromoCodeLogic.evaluateRedemption(list1, "WELCOME90", "user_2", 0L, 1_700_000_000_000L)
        assertTrue(secondUser is PromoRedeemOutcome.Success)
        assertEquals(2, list2.first().usedCount)
    }

    @Test
    fun disabledCode_isRejected() {
        val codes = listOf(
            PromoCodeRecord(code = "OLDPRO", durationDays = 7, active = false)
        )
        val (outcome, _) = PromoCodeLogic.evaluateRedemption(codes, "OLDPRO", "user_1", 0L)
        assertTrue(outcome is PromoRedeemOutcome.Failure)
    }

    @Test
    fun saltedHashVerification_worksWithoutPlaintextStorage() {
        val salt = PromoCodeLogic.generateSaltHex()
        val digest = PromoCodeLogic.sha256SaltedHex(salt, "MySecret99")
        assertTrue(PromoCodeLogic.verifySaltedHash(salt, "MySecret99", digest))
        assertFalse(PromoCodeLogic.verifySaltedHash(salt, "WrongCode", digest))
    }

    @Test
    fun dobValidation_checksRealCalendarDates() {
        assertTrue(PromoCodeLogic.isValidDob(2000, 2, 29)) // leap year
        assertFalse(PromoCodeLogic.isValidDob(2001, 2, 29)) // non-leap year
        assertFalse(PromoCodeLogic.isValidDob(2099, 1, 1)) // future date
        assertEquals("1999-04-07", PromoCodeLogic.formatDobIso(1999, 4, 7))
        assertNotNull(PromoCodeLogic.validateCodeFormat("ab")) // too short
    }
}
