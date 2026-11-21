package com.example.focusguardmobile.data.local

import androidx.room.TypeConverter
import com.example.focusguardmobile.data.local.entity.RuleMode

class Converters {
    @TypeConverter
    fun fromRuleMode(mode: RuleMode?): String? {
        return mode?.name
    }

    @TypeConverter
    fun toRuleMode(value: String?): RuleMode? {
        return value?.let { RuleMode.valueOf(it) }
    }
}