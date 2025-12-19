package com.example.skripsiapp

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.util.Locale

/**
 * SATU MODUL PUSAT (SINGLE SOURCE OF TRUTH)
 * Class ini menangani semua urusan pembersihan teks dan komunikasi ke Firestore.
 * ResultActivity dan HomeFragment hanya perlu memanggil fungsi di sini.
 */
object IngredientRepository {

    private const val TAG = "IngredientRepo"

    // 1. FUNGSI MEMBERSIHKAN TEKS (CLEANING)
    fun cleanOcrText(input: String): String {
        val regex = Regex("[^a-zA-Z0-9\\s]")
        return input.replace(regex, "")
            .replace(Regex("\\s+"), " ") // Hapus spasi ganda
            .trim()
            .lowercase()
    }

    // 2. FUNGSI NORMALISASI (MEMECAH PARAGRAF JADI LIST)
    fun normalizeTextToList(text: String): List<String> {
        val processedText = text
            .replace(Regex("(?<=[eE])\\s*-\\s*"), "") // E - 100 -> E100
            .replace(Regex("(?<=[eE])\\s"), "")       // E 100 -> E100

        val cleanedText = processedText
            .replace(Regex("[\\(\\)\\[\\]\\*\\+\\/\\{\\}]"), " ") // Hapus simbol kurung
            .replace(Regex("\\s{2,}"), " ") // Standarisasi spasi

        return cleanedText
            .replace(";", "\n") // Titik koma jadi baris baru
            .replace(",", "\n") // Koma jadi baris baru
            .replace(":", "\n") // <--- PERBAIKAN UTAMA: Titik dua jadi baris baru
            .replace(".", "\n") // OPSIONAL: Titik juga bisa jadi pemisah jika teksnya rapat
            .split("\n")
            .map { cleanOcrText(it) } // Bersihkan setiap item
            .filter { it.isNotBlank() } // Hapus yang kosong
    }

    // 3. FUNGSI UTAMA: MENCARI KE FIRESTORE (TRIPLE LAYER SEARCH)
    fun findIngredientInFirestore(ingredientName: String): Task<DocumentSnapshot?> {
        val db = FirebaseFirestore.getInstance()
        val cleanName = cleanOcrText(ingredientName)

        if (cleanName.isEmpty()) return Tasks.forResult(null)

        // WAJIB: Gunakan Source.SERVER agar tidak kena cache lama
        val source = Source.SERVER
        val docRef = db.collection("ingredients").document(cleanName)

        // LAYER 1: Cek ID Dokumen
        return docRef.get(source).continueWithTask { task ->
            if (task.isSuccessful) {
                val doc = task.result
                if (doc != null && doc.exists()) {
                    Log.d(TAG, "✅ Ketemu ID: $cleanName")
                    return@continueWithTask Tasks.forResult<DocumentSnapshot?>(doc)
                }
            }

            // LAYER 2: Cek Field "name"
            db.collection("ingredients")
                .whereEqualTo("name", cleanName)
                .get(source)
                .continueWithTask { nameTask ->
                    if (nameTask.isSuccessful && !nameTask.result.isEmpty) {
                        Log.d(TAG, "✅ Ketemu Name: $cleanName")
                        Tasks.forResult<DocumentSnapshot?>(nameTask.result.documents[0])
                    } else {
                        // LAYER 3: Cek Aliases
                        db.collection("ingredients")
                            .whereArrayContains("aliases", cleanName)
                            .get(source)
                            .continueWith { aliasTask ->
                                if (aliasTask.isSuccessful && !aliasTask.result.isEmpty) {
                                    Log.d(TAG, "✅ Ketemu Alias: $cleanName")
                                    aliasTask.result.documents[0]
                                } else {
                                    Log.w(TAG, "❌ Gagal Total: $cleanName")
                                    null // Menyerah
                                }
                            }
                    }
                }
        }
    }

    // 4. HELPER: FORMAT NAMA (Title Case)
    fun formatDisplayName(originalName: String): String {
        return originalName.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
    }
}