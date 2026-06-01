package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class BackupData(
    val habits: List<Habit>,
    val logs: List<HabitLog>
) {
    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        private val adapter = moshi.adapter(BackupData::class.java)

        fun toJson(data: BackupData): String {
            return adapter.toJson(data)
        }

        fun fromJson(json: String): BackupData? {
            return try {
                adapter.fromJson(json)
            } catch (e: Exception) {
                null
            }
        }
    }
}
