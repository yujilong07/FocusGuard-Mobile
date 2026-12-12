package com.example.focusguardmobile.domain

import com.example.focusguardmobile.data.local.entity.AccessEvent
import com.example.focusguardmobile.data.local.entity.AccessState
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.digest.DigestScheduler
import com.example.focusguardmobile.domain.ForegroundEvent.Type.PAUSED
import com.example.focusguardmobile.domain.ForegroundEvent.Type.RESUMED
import com.example.focusguardmobile.domain.ForegroundEvent.Type.SCREEN_OFF
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class UsageMathTest {
    private fun e(pkg: String, type: ForegroundEvent.Type, t: Long) = ForegroundEvent(pkg, type, t)

    @Test fun `resume then pause gives one interval`() {
        val result = UsageMath.intervals(listOf(e("a", RESUMED, 10), e("a", PAUSED, 50)), from = 0, now = 100)
        assertEquals(listOf(ForegroundInterval("a", 10, 50)), result)
    }

    @Test fun `app open before the query starts counts from the query start`() {
        val result = UsageMath.intervals(listOf(e("a", PAUSED, 30)), from = 0, now = 100)
        assertEquals(listOf(ForegroundInterval("a", 0, 30)), result)
    }

    @Test fun `app still open counts until now`() {
        val result = UsageMath.intervals(listOf(e("a", RESUMED, 70)), from = 0, now = 100)
        assertEquals(listOf(ForegroundInterval("a", 70, 100)), result)
    }

    @Test fun `screen off closes everything`() {
        val result = UsageMath.intervals(
            listOf(e("a", RESUMED, 10), e("", SCREEN_OFF, 40), e("a", PAUSED, 41)),
            from = 0, now = 100
        )
        assertEquals(listOf(ForegroundInterval("a", 10, 40)), result)
    }

    @Test fun `two activities of one app keep the first start`() {
        val result = UsageMath.intervals(
            listOf(e("a", RESUMED, 10), e("a", RESUMED, 20), e("a", PAUSED, 60)),
            from = 0, now = 100
        )
        assertEquals(listOf(ForegroundInterval("a", 10, 60)), result)
    }

    @Test fun `totals are clipped to the range and exclusions are skipped`() {
        val intervals = listOf(
            ForegroundInterval("a", 0, 100),
            ForegroundInterval("b", 50, 150),
            ForegroundInterval("launcher", 0, 200)
        )
        assertEquals(mapOf("a" to 50L, "b" to 50L, "launcher" to 50L), UsageMath.totalsByPackage(intervals, 50, 100))
        assertEquals(100L, UsageMath.total(intervals, 50, 100, excluded = setOf("launcher")))
    }
}

class StatsMathTest {
    private fun ev(state: AccessState, mode: RuleMode = RuleMode.DELAY) =
        AccessEvent(id = state.name + mode, packageName = "a", time = 0, typeOfState = state, ruleMode = mode)

    @Test fun `counts and decline share`() {
        val counts = StatsMath.count(
            listOf(
                ev(AccessState.ATTEMPTED), ev(AccessState.DECLINED_ON_DELAY),
                ev(AccessState.ATTEMPTED), ev(AccessState.OPENED),
                ev(AccessState.ATTEMPTED, RuleMode.BLOCKED), ev(AccessState.REPLACEMENT_OPENED, RuleMode.BLOCKED)
            )
        )
        assertEquals(3, counts.attempts)
        assertEquals(2, counts.delayAttempts)
        assertEquals(1, counts.declinedOnDelay)
        assertEquals(1, counts.replacements)
        assertEquals(0.5f, counts.declineShare!!, 0.0001f)
    }

    @Test fun `no waiting screens means no share`() {
        assertNull(StatsMath.count(emptyList()).declineShare)
    }

    @Test fun `streak counts calendar days since the last open`() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 12)
        fun millis(date: LocalDate) = date.atTime(15, 0).toInstant(zone).toEpochMilli()
        assertEquals(0, StatsMath.streakDays(millis(today), 0, today, zone))
        assertEquals(1, StatsMath.streakDays(millis(today.minusDays(1)), 0, today, zone))
        assertEquals(5, StatsMath.streakDays(null, millis(today.minusDays(5)), today, zone))
    }
}

class DigestSchedulerTest {
    @Test fun `next delivery is the next chosen hour today or the first one tomorrow`() {
        val hours = setOf(9, 13, 19)
        val morning = LocalDateTime.of(2026, 12, 12, 10, 30)
        assertEquals(LocalDateTime.of(2026, 12, 12, 13, 0), DigestScheduler.nextDelivery(hours, morning))
        val night = LocalDateTime.of(2026, 12, 12, 20, 0)
        assertEquals(LocalDateTime.of(2026, 12, 13, 9, 0), DigestScheduler.nextDelivery(hours, night))
        val exactly = LocalDateTime.of(2026, 12, 12, 13, 0)
        assertEquals(LocalDateTime.of(2026, 12, 12, 19, 0), DigestScheduler.nextDelivery(hours, exactly))
        assertNull(DigestScheduler.nextDelivery(emptySet(), morning))
    }
}
