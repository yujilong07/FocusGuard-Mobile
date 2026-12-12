package com.example.focusguardmobile.domain

import com.example.focusguardmobile.data.local.entity.AccessEvent
import com.example.focusguardmobile.data.local.entity.AccessState
import com.example.focusguardmobile.data.local.entity.RuleMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Counters over a slice of the journal. */
data class EventCounts(
    val attempts: Int = 0,
    val declinedOnDelay: Int = 0,
    val declinedOnBlock: Int = 0,
    val replacements: Int = 0,
    val opened: Int = 0,
    val delayAttempts: Int = 0
) {
    /**
     * Share of waiting screens that ended with the user giving up, 0..1.
     * null when there were no waiting screens at all (nothing to divide by).
     */
    val declineShare: Float?
        get() = if (delayAttempts == 0) null else declinedOnDelay.toFloat() / delayAttempts
}

object StatsMath {

    fun count(events: List<AccessEvent>): EventCounts {
        var counts = EventCounts()
        for (e in events) {
            counts = when (e.typeOfState) {
                AccessState.ATTEMPTED -> counts.copy(
                    attempts = counts.attempts + 1,
                    delayAttempts = counts.delayAttempts + if (e.ruleMode == RuleMode.DELAY) 1 else 0
                )
                AccessState.DECLINED_ON_DELAY -> counts.copy(declinedOnDelay = counts.declinedOnDelay + 1)
                AccessState.DECLINED_ON_BLOCK -> counts.copy(declinedOnBlock = counts.declinedOnBlock + 1)
                AccessState.REPLACEMENT_OPENED -> counts.copy(replacements = counts.replacements + 1)
                AccessState.OPENED -> counts.copy(opened = counts.opened + 1)
                AccessState.LIMIT_REACHED -> counts
            }
        }
        return counts
    }

    /**
     * Days in a row without opening a strictly restricted app (DELAY / BLOCKED rules).
     * Opened yesterday -> 1, opened today -> 0. Never opened -> days since install.
     */
    fun streakDays(lastStrictOpen: Long?, installTime: Long, today: LocalDate, zone: ZoneId): Int {
        val from = Instant.ofEpochMilli(lastStrictOpen ?: installTime).atZone(zone).toLocalDate()
        return ChronoUnit.DAYS.between(from, today).toInt().coerceAtLeast(0)
    }
}
