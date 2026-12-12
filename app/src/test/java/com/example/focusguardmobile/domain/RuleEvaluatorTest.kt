package com.example.focusguardmobile.domain

import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun rule(
    mode: RuleMode,
    delay: Int = 60,
    window: Pair<String, String>? = null,
    limit: Int? = null
) = RuleEntity(
    packageName = "app",
    mode = mode,
    delaySeconds = delay,
    windowStart = window?.first,
    windowEnd = window?.second,
    dailyLimitMinutes = limit
)

private fun at(h: Int, m: Int = 0) = h * 60 + m
private const val MIN = 60_000L

class TimeWindowTest {
    @Test fun `normal window contains start but not end`() {
        val w = TimeWindow.parse("19:00", "20:00")!!
        assertTrue(w.contains(at(19)))
        assertTrue(w.contains(at(19, 59)))
        assertFalse(w.contains(at(20)))
        assertFalse(w.contains(at(18, 59)))
    }

    @Test fun `window across midnight`() {
        val w = TimeWindow.parse("22:00", "01:00")!!
        assertTrue(w.contains(at(23)))
        assertTrue(w.contains(at(0, 30)))
        assertFalse(w.contains(at(1)))
        assertFalse(w.contains(at(12)))
    }

    @Test fun `invalid or empty windows are null`() {
        assertNull(TimeWindow.parse(null, "10:00"))
        assertNull(TimeWindow.parse("25:00", "10:00"))
        assertNull(TimeWindow.parse("10:00", "10:00"))
        assertNull(TimeWindow.parse("ab", "10:00"))
    }

    @Test fun `format pads with zeros`() {
        assertEquals("07:05", TimeWindow.formatMinute(at(7, 5)))
    }
}

class RuleEvaluatorTest {
    @Test fun `no rule means no interception`() {
        assertEquals(AccessDecision.NoRule, RuleEvaluator.evaluate(null, at(12), null))
    }

    @Test fun `delay rule shows waiting screen with its length`() {
        assertEquals(AccessDecision.Delay(120), RuleEvaluator.evaluate(rule(RuleMode.DELAY, delay = 120), at(12), null))
    }

    @Test fun `blocked without window is always blocked`() {
        assertEquals(
            AccessDecision.Block(BlockReason.RULE),
            RuleEvaluator.evaluate(rule(RuleMode.BLOCKED), at(12), null)
        )
    }

    @Test fun `outside window is blocked and says when it opens`() {
        val r = rule(RuleMode.DELAY, window = "19:00" to "20:00")
        assertEquals(AccessDecision.Block(BlockReason.OUTSIDE_WINDOW, at(19)), RuleEvaluator.evaluate(r, at(12), null))
    }

    @Test fun `blocked with window opens freely inside it`() {
        val r = rule(RuleMode.BLOCKED, window = "19:00" to "20:00")
        assertEquals(AccessDecision.Open(limitExceeded = false), RuleEvaluator.evaluate(r, at(19, 30), null))
    }

    @Test fun `delay inside window still waits`() {
        val r = rule(RuleMode.DELAY, window = "19:00" to "20:00")
        assertEquals(AccessDecision.Delay(60), RuleEvaluator.evaluate(r, at(19, 30), null))
    }

    @Test fun `reminder only notifies when limit is used up`() {
        val r = rule(RuleMode.REMINDER, limit = 30)
        assertEquals(AccessDecision.Open(false), RuleEvaluator.evaluate(r, at(12), 29 * MIN))
        assertEquals(AccessDecision.Open(true), RuleEvaluator.evaluate(r, at(12), 30 * MIN))
    }

    @Test fun `delay rule blocks after the limit`() {
        val r = rule(RuleMode.DELAY, limit = 30)
        assertEquals(AccessDecision.Block(BlockReason.LIMIT_REACHED), RuleEvaluator.evaluate(r, at(12), 31 * MIN))
    }

    @Test fun `unknown usage never triggers the limit`() {
        val r = rule(RuleMode.DELAY, limit = 30)
        assertEquals(AccessDecision.Delay(60), RuleEvaluator.evaluate(r, at(12), null))
    }
}

class RuleStrictnessTest {
    private fun stricter(old: RuleEntity?, new: RuleEntity?) = RuleStrictness.isStricterOrEqual(old, new)

    @Test fun `new rule applies at once, deletion waits`() {
        assertTrue(stricter(null, rule(RuleMode.REMINDER)))
        assertFalse(stricter(rule(RuleMode.REMINDER), null))
    }

    @Test fun `same rule is not a relaxation`() {
        val r = rule(RuleMode.DELAY, window = "19:00" to "21:00", limit = 30)
        assertTrue(stricter(r, r))
    }

    @Test fun `mode order reminder - delay - blocked`() {
        assertTrue(stricter(rule(RuleMode.REMINDER), rule(RuleMode.DELAY)))
        assertTrue(stricter(rule(RuleMode.DELAY), rule(RuleMode.BLOCKED)))
        assertFalse(stricter(rule(RuleMode.BLOCKED), rule(RuleMode.DELAY)))
        assertFalse(stricter(rule(RuleMode.DELAY), rule(RuleMode.REMINDER)))
    }

    @Test fun `shorter delay is a relaxation, longer is not`() {
        assertTrue(stricter(rule(RuleMode.DELAY, delay = 60), rule(RuleMode.DELAY, delay = 120)))
        assertFalse(stricter(rule(RuleMode.DELAY, delay = 120), rule(RuleMode.DELAY, delay = 60)))
    }

    @Test fun `narrowing a window is stricter, widening is a relaxation`() {
        val wide = rule(RuleMode.DELAY, window = "18:00" to "22:00")
        val narrow = rule(RuleMode.DELAY, window = "19:00" to "20:00")
        assertTrue(stricter(wide, narrow))
        assertFalse(stricter(narrow, wide))
    }

    @Test fun `adding a window to a delay rule is stricter`() {
        assertTrue(stricter(rule(RuleMode.DELAY), rule(RuleMode.DELAY, window = "19:00" to "20:00")))
    }

    @Test fun `adding a window to a blocked rule opens it, so it is a relaxation`() {
        assertFalse(stricter(rule(RuleMode.BLOCKED), rule(RuleMode.BLOCKED, window = "19:00" to "20:00")))
    }

    @Test fun `removing or raising a limit is a relaxation`() {
        assertFalse(stricter(rule(RuleMode.DELAY, limit = 30), rule(RuleMode.DELAY)))
        assertFalse(stricter(rule(RuleMode.DELAY, limit = 30), rule(RuleMode.DELAY, limit = 60)))
        assertTrue(stricter(rule(RuleMode.DELAY, limit = 60), rule(RuleMode.DELAY, limit = 30)))
        assertTrue(stricter(rule(RuleMode.DELAY), rule(RuleMode.DELAY, limit = 30)))
    }

    @Test fun `changing only the replacement is not a relaxation`() {
        val r = rule(RuleMode.BLOCKED)
        assertTrue(stricter(r, r.copy(replacementPackage = "notes")))
    }
}
