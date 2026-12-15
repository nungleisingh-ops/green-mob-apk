package com.example

import com.example.model.GreenMobEconomy
import org.junit.Assert.assertEquals
import org.junit.Test

class GreenMobEconomyTest {

    @Test
    fun `currency conversions match exact 1 Rs and 1 Dollar rules`() {
        assertEquals(1.0, GreenMobEconomy.coinsToRupees(21.4), 0.0001)
        assertEquals(349.0, GreenMobEconomy.coinsToRupees(7468.6), 0.01)
        assertEquals(1.0, GreenMobEconomy.coinsToDollars(1862.0), 0.0001)
    }

    @Test
    fun `daily streak multiplies by 1_5x and resets to day 1 after day 14`() {
        assertEquals(2.0, GreenMobEconomy.dailyRewardForDay(1), 0.01)
        assertEquals(3.0, GreenMobEconomy.dailyRewardForDay(2), 0.01)
        assertEquals(4.5, GreenMobEconomy.dailyRewardForDay(3), 0.01)
        assertEquals(6.75, GreenMobEconomy.dailyRewardForDay(4), 0.01)

        val day15 = GreenMobEconomy.computeNextStreakDay(
            currentStreakDay = 14,
            lastCheckInDate = "2026-12-13",
            todayKey = "2026-12-14",
            yesterdayKey = "2026-12-13"
        )
        assertEquals(1, day15)
        assertEquals(2.0, GreenMobEconomy.dailyRewardForDay(day15), 0.01)
    }

    @Test
    fun `spin wheel probability boundaries match exact tiers`() {
        assertEquals(2.0, GreenMobEconomy.rollSpinReward(0.0).coins, 0.001)
        assertEquals(2.0, GreenMobEconomy.rollSpinReward(49.99).coins, 0.001)
        assertEquals(2.25, GreenMobEconomy.rollSpinReward(50.0).coins, 0.001)
        assertEquals(2.25, GreenMobEconomy.rollSpinReward(74.99).coins, 0.001)
        assertEquals(2.5, GreenMobEconomy.rollSpinReward(75.0).coins, 0.001)
        assertEquals(2.5, GreenMobEconomy.rollSpinReward(91.99).coins, 0.001)
        assertEquals(4.5, GreenMobEconomy.rollSpinReward(92.0).coins, 0.001)
        assertEquals(4.5, GreenMobEconomy.rollSpinReward(96.99).coins, 0.001)
        assertEquals(5.0, GreenMobEconomy.rollSpinReward(97.0).coins, 0.001)
        assertEquals(5.0, GreenMobEconomy.rollSpinReward(99.49).coins, 0.001)
    }

    @Test
    fun `unique security id is deterministic GM-prefixed 10-hex identifier`() {
        val id1 = GreenMobEconomy.generateUniqueSecurityId("uid-alpha-123")
        val id2 = GreenMobEconomy.generateUniqueSecurityId("uid-alpha-123")
        val id3 = GreenMobEconomy.generateUniqueSecurityId("uid-beta-456")

        assertEquals(id1, id2)
        assert(id1.startsWith("GM-"))
        assertEquals(13, id1.length)
        assert(id1 != id3)
    }

    @Test
    fun `withdrawal catalog matches exact coin pricing across all four categories`() {
        assertEquals(listOf(2144.0, 5360.0, 10720.0, 16080.0, 21440.0), com.example.model.WithdrawalCatalog.giftCardPacks.map { it.coinsCost })
        assertEquals(listOf(2144.0, 5360.0, 10720.0, 16080.0, 21440.0), com.example.model.WithdrawalCatalog.upiPacks.map { it.coinsCost })
        assertEquals(listOf(471.0, 707.0, 7468.0, 8539.0), com.example.model.WithdrawalCatalog.mobileRechargePacks.map { it.coinsCost })
        assertEquals(listOf(322.0, 494.0, 536.0, 3645.0), com.example.model.WithdrawalCatalog.mlbbPacks.map { it.coinsCost })
    }

    @Test
    fun `referral code and 1_5x per-friend 1-day proportional boost calculations work accurately`() {
        val code1 = GreenMobEconomy.generateReferralCode("uid-alice")
        val code2 = GreenMobEconomy.generateReferralCode("uid-alice")
        val codeBob = GreenMobEconomy.generateReferralCode("uid-bob")
        assertEquals(code1, code2)
        assert(code1.startsWith("GM"))
        assertEquals(8, code1.length)
        assert(code1 != codeBob)

        assertEquals(7.5, GreenMobEconomy.applyReferralMultiplier(5.0, boostActive = true), 0.001)
        assertEquals(5.0, GreenMobEconomy.applyReferralMultiplier(5.0, boostActive = false), 0.001)

        val now = 1_700_000_000_000L
        val after1Friend = GreenMobEconomy.computeExtendedReferralExpiryMs(0L, now, newFriendCount = 1)
        assertEquals(1, GreenMobEconomy.remainingBonusDays(after1Friend, now))

        val after3Friends = GreenMobEconomy.computeExtendedReferralExpiryMs(after1Friend, now, newFriendCount = 2)
        assertEquals(3, GreenMobEconomy.remainingBonusDays(after3Friends, now))

        assertEquals("SR-000001", GreenMobEconomy.formatSerialId(1L))
        assertEquals("SR-000042", GreenMobEconomy.formatSerialId(42L))
    }
}
