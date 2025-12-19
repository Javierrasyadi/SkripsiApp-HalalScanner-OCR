package com.example.skripsiapp.HistoryData

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.google.common.reflect.TypeToken
import com.google.gson.Gson
import java.util.Date

@Entity(tableName = "scan_history")
@TypeConverters(Converters::class) // Daftarkan TypeConverter
data class ScanHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val imageUri: String, // URI gambar yang discan
    val ocrText: String, // Teks hasil OCR
    val translatedOcrText: String?, // Teks hasil terjemahan (bisa null jika tidak diterjemahkan)
    val currentIngredientsListJson: String, // NEW: Simpan currentIngredientsList (list bahan yang terdeteksi)
    val recognizedIngredientsWithReasons: String, // NEW: Untuk menyimpan Map<bahan, alasan>
    val status: String, // Status akhir (Halal, Haram, Syubhat, Unavailable)
    val selectedCountryId: String, // ID negara yang dipilih saat scan (j8a7rUz7Dfq1CH3KedaF, jepang, saudi)
    val undefinedIngredientsJson: String, // Tetap JSON dari List<String>
    val timestamp: Date = Date() // Waktu scan
)

// Perbarui Converters untuk List<String> dan Map<String, String>
class Converters {
    // Untuk List<String> (misalnya undefinedIngredients)
    @TypeConverter
    fun fromStringList(list: List<String>?): String? {
        if (list == null) return null
        return Gson().toJson(list)
    }

    @TypeConverter
    fun toStringList(json: String?): List<String>? {
        if (json == null) return null
        val type = object : TypeToken<List<String>>() {}.type
        return Gson().fromJson(json, type)
    }

    // Untuk Map<String, String> (yaitu ingredient -> reason)
    @TypeConverter
    fun fromStringStringMap(map: Map<String, String>?): String? {
        if (map == null) return null
        return Gson().toJson(map)
    }

    @TypeConverter
    fun toStringStringMap(json: String?): Map<String, String>? {
        if (json == null) return null
        val type = object : TypeToken<Map<String, String>>() {}.type
        return Gson().fromJson(json, type)
    }

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }
}
