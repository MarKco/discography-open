package com.ilsecondodasinistra.discography.core.database

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

internal class Converters {
    @TypeConverter
    fun fromList(value: List<String>): String = Json.encodeToString(value)

    @TypeConverter
    fun toList(value: String): List<String> = Json.decodeFromString(value)
}
