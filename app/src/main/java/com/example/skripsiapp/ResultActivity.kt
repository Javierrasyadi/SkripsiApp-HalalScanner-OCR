package com.example.skripsiapp

import android.content.ContentValues.TAG
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.skripsiapp.HistoryData.AppDatabase
import com.example.skripsiapp.HistoryData.ScanHistory
import com.example.skripsiapp.HistoryData.ScanHistoryDao
import com.google.android.flexbox.FlexboxLayout
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.common.reflect.TypeToken
import com.google.firebase.firestore.BuildConfig
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.gson.Gson
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class ResultActivity : AppCompatActivity() {

    private lateinit var resultImageView: ImageView
    private lateinit var ingredientsTextView: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var reportButton: Button
    private lateinit var toggleButtonGroup: MaterialButtonToggleGroup
    private lateinit var ocrScrollView: ScrollView
    private lateinit var toggleExpandText: TextView
    private lateinit var statusCard: MaterialCardView
    private lateinit var statusIcon: ImageView
    private lateinit var statusText: TextView
    private lateinit var buttonGoHome: Button
    private lateinit var backButton: ImageButton
    private lateinit var ingredientCauseCard: MaterialCardView
    private lateinit var ingredientCauseLayout: FlexboxLayout
    private lateinit var buttonReportOptional: FloatingActionButton
    private lateinit var reasonsCard: MaterialCardView
    private lateinit var tvReasonsContent: TextView
    private lateinit var tvSubtitleUndefined: TextView
    private lateinit var dividerUndefined: View
    private lateinit var undefinedIngredientsCard: MaterialCardView
    private lateinit var undefinedIngredientsLayout: FlexboxLayout

    private var isExpanded = false
    private var selectedCountry = "hanafi"
    private val languageIdentifier = LanguageIdentification.getClient()
    private var undefinedIngredients: List<String> = emptyList()
    private var currentIngredientsList: List<String> = emptyList()

    private var haramMap: Map<String, Map<String, String>> = emptyMap()
    private var syubhatMap: Map<String, Map<String, String>> = emptyMap()
    private var halalMap: Map<String, Map<String, String>> = emptyMap()

    private lateinit var scanHistoryDao: ScanHistoryDao
    private val activityScope = CoroutineScope(Dispatchers.Main + Job())

    private var originalImageUri: String? = null
    private var originalOcrText: String? = null
    private var translatedOcrResult: String? = null
    private var finalStatus: String = "Unavailable"
    private var isFromHistory: Boolean = false

    private val TAG = "ResultActivity"

    private val recognizerOptionsList = listOf(
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS),
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build()),
        TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build()),
        TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build()),
        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_result)

        val database = AppDatabase.getDatabase(applicationContext)
        scanHistoryDao = database.scanHistoryDao()

        // Inisialisasi komponen UI
        resultImageView = findViewById(R.id.resultImageView)
        ingredientsTextView = findViewById(R.id.ingredientsTVRecognition)
        progressBar = findViewById(R.id.progressBar)
        toggleButtonGroup = findViewById(R.id.toggleButtonGroup)
        reportButton = findViewById(R.id.reportButton)
        ocrScrollView = findViewById(R.id.ocrScrollView)
        toggleExpandText = findViewById(R.id.toggleExpandText)
        statusCard = findViewById(R.id.statusCard)
        statusIcon = findViewById(R.id.statusIcon)
        statusText = findViewById(R.id.statusText)
        buttonGoHome = findViewById(R.id.buttonGoHome)
        backButton = findViewById(R.id.backButton)
        ingredientCauseCard = findViewById(R.id.ingredientCauseCard)
        ingredientCauseLayout = findViewById(R.id.ingredientCauseLayout)
        buttonReportOptional = findViewById(R.id.buttonReportOptional)
        reasonsCard = findViewById(R.id.reasonsCard)
        tvReasonsContent = findViewById(R.id.tv_reasons_content)
        tvSubtitleUndefined = findViewById(R.id.tv_subtitle_undefined)
        dividerUndefined = findViewById(R.id.divider_undefined)
        undefinedIngredientsCard = findViewById(R.id.undefinedIngredientsCard)
        undefinedIngredientsLayout = findViewById(R.id.undefinedIngredientsLayout)

        isFromHistory = intent.getBooleanExtra("from_history", false)

        if (isFromHistory) {
            setupHistoryView()
        } else {
            setupLiveScanView()
        }

        setupCommonListeners()
    }

    private fun setupHistoryView() {
        progressBar.visibility = View.VISIBLE
        reportButton.visibility = View.GONE
        buttonGoHome.visibility = View.GONE
        buttonReportOptional.visibility = View.VISIBLE
        toggleExpandText.visibility = View.VISIBLE

        originalImageUri = intent.getStringExtra("cropped_image_uri")
        originalOcrText = intent.getStringExtra("ocr_text")
        translatedOcrResult = intent.getStringExtra("translated_ocr_text")
        finalStatus = intent.getStringExtra("status") ?: "Unavailable"
        selectedCountry = intent.getStringExtra("selected_country_id") ?: "hanafi"

        val currentIngredientsListJson = intent.getStringExtra("currentIngredientsListJson")
        if (currentIngredientsListJson != null) {
            val type = object : TypeToken<List<String>>() {}.type
            currentIngredientsList = Gson().fromJson(currentIngredientsListJson, type) ?: emptyList()
        }

        val undefinedIngredientsJson = intent.getStringExtra("undefinedIngredientsJson")
        if (undefinedIngredientsJson != null) {
            val type = object : TypeToken<List<String>>() {}.type
            undefinedIngredients = Gson().fromJson(undefinedIngredientsJson, type) ?: emptyList()
        }

        if (originalImageUri != null) {
            resultImageView.setImageURI(Uri.parse(originalImageUri))
        }
        ingredientsTextView.text = translatedOcrResult ?: originalOcrText

        val buttonIdToSelect = when (selectedCountry) {
            "hanafi" -> R.id.buttonIndonesia
            "syafii" -> R.id.buttonJepang
            else -> R.id.buttonIndonesia
        }
        toggleButtonGroup.check(buttonIdToSelect)

        checkIngredientsWithDatabase(currentIngredientsList)

        backButton.setOnClickListener { finish() }
    }

    private fun setupLiveScanView() {
        val imageUriString = intent.getStringExtra("cropped_image_uri")
        imageUriString?.let {
            originalImageUri = it
            val imageUri = Uri.parse(it)
            resultImageView.setImageURI(imageUri)
            processImageForTextRecognition(imageUri)
        } ?: run {
            Toast.makeText(this, "Gagal menerima URI gambar.", Toast.LENGTH_SHORT).show()
            finish()
        }
        buttonReportOptional.visibility = View.VISIBLE

        backButton.setOnClickListener {
            saveScanHistory(true)
            val intent = Intent(this, CameraActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }
        buttonGoHome.setOnClickListener {
            saveScanHistory(true)
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun setupCommonListeners() {
        toggleButtonGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                selectedCountry = getCountryIdFromButton(checkedId)
                if (currentIngredientsList.isNotEmpty()) {
                    progressBar.visibility = View.VISIBLE
                    checkIngredientsWithDatabase(currentIngredientsList)
                } else {
                    updateStatusUI("Unavailable", selectedCountry)
                    finalStatus = "Unavailable"
                }
            }
        }

        reportButton.setOnClickListener { sendUndefinedIngredientsEmail() }

        toggleExpandText.setOnClickListener {
            if (isExpanded) {
                val params = ocrScrollView.layoutParams
                params.height = dpToPx(200)
                ocrScrollView.layoutParams = params
                toggleExpandText.text = "See More"
            } else {
                val params = ocrScrollView.layoutParams
                params.height = ViewGroup.LayoutParams.WRAP_CONTENT
                ocrScrollView.layoutParams = params
                toggleExpandText.text = "Hide"
            }
            isExpanded = !isExpanded
        }

        buttonReportOptional.setOnClickListener { sendGeneralFeedbackEmail() }
    }

    override fun onDestroy() {
        super.onDestroy()
        activityScope.coroutineContext.cancel()
    }

    private fun getCountryIdFromButton(checkedId: Int): String {
        return when (checkedId) {
            R.id.buttonIndonesia -> "hanafi"
            R.id.buttonJepang -> "syafii"
            else -> "hanafi"
        }
    }

    private fun processImageForTextRecognition(uri: Uri) {
        progressBar.visibility = View.VISIBLE
        Toast.makeText(this, "Detecting text...", Toast.LENGTH_SHORT).show()

        activityScope.launch {
            var finalOcrText = ""
            var image: InputImage? = null

            try {
                image = withContext(Dispatchers.IO) {
                    val imageStream = contentResolver.openInputStream(uri)
                    val bitmap = BitmapFactory.decodeStream(imageStream)
                    InputImage.fromBitmap(bitmap, 0)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error decoding image: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    ingredientsTextView.text = "Error while processing image."
                    progressBar.visibility = View.GONE
                    updateStatusUI("Unavailable", selectedCountry)
                    finalStatus = "Unavailable"
                    saveScanHistory(false)
                }
                return@launch
            }

            if (image != null) {
                for (recognizer in recognizerOptionsList) {
                    try {
                        val visionText = withContext(Dispatchers.IO) {
                            Tasks.await(recognizer.process(image))
                        }
                        val detectedText = visionText.text
                        if (detectedText.isNotEmpty() && detectedText.length > finalOcrText.length) {
                            finalOcrText = detectedText
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Recognizer failed: ${e.message}")
                    }
                }
            }

            withContext(Dispatchers.Main) {
                if (finalOcrText.isNotEmpty()) {
                    originalOcrText = finalOcrText
                    ingredientsTextView.text = finalOcrText
                    identifyLanguageAndTranslate(finalOcrText)
                } else {
                    ingredientsTextView.text = "No text detected."
                    progressBar.visibility = View.GONE
                    updateStatusUI("Unavailable", selectedCountry)
                    finalStatus = "Unavailable"
                    saveScanHistory(false)
                }
            }
        }
    }

    private fun identifyLanguageAndTranslate(text: String) {
        languageIdentifier.identifyLanguage(text)
            .addOnSuccessListener { languageCode ->
                val ingredientsList = IngredientRepository.normalizeTextToList(text)
                if (languageCode == "und" || languageCode == "en") {
                    ingredientsTextView.text = text
                    currentIngredientsList = ingredientsList
                    checkIngredientsWithDatabase(currentIngredientsList)
                } else {
                    downloadTranslationModel(languageCode) {
                        translate(text, languageCode)
                    }
                    ingredientsTextView.text = text
                }
            }
            .addOnFailureListener {
                ingredientsTextView.text = text
                Toast.makeText(this, "Failed to identify language.", Toast.LENGTH_LONG).show()
                progressBar.visibility = View.GONE
                translatedOcrResult = null
                updateStatusUI("Unavailable", selectedCountry)
                finalStatus = "Unavailable"
                saveScanHistory(false)
            }
    }

    private fun downloadTranslationModel(sourceLangCode: String, onComplete: () -> Unit) {
        val targetLang = TranslateLanguage.ENGLISH
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLangCode)
            .setTargetLanguage(targetLang)
            .build()
        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder().build()

        translator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener { onComplete() }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to download translation model.", Toast.LENGTH_SHORT).show()
                progressBar.visibility = View.GONE
                updateStatusUI("Unavailable", selectedCountry)
                finalStatus = "Unavailable"
                currentIngredientsList = emptyList()
                saveScanHistory(false)
            }
    }

    private fun translate(text: String, sourceLanguageCode: String) {
        val sourceLang = TranslateLanguage.fromLanguageTag(sourceLanguageCode)
        if (sourceLang == null) {
            ingredientsTextView.text = text
            Toast.makeText(this, "Language is not supported for translation.", Toast.LENGTH_SHORT).show()
            progressBar.visibility = View.GONE
            translatedOcrResult = null
            currentIngredientsList = IngredientRepository.normalizeTextToList(text)
            checkIngredientsWithDatabase(currentIngredientsList)
            return
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLang)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        val translator = Translation.getClient(options)

        translator.translate(text)
            .addOnSuccessListener { translatedText ->
                val ingredientsList = IngredientRepository.normalizeTextToList(translatedText)
                if (ingredientsList.isEmpty()) {
                    Toast.makeText(this, "No valid ingredients detected after translation.", Toast.LENGTH_SHORT).show()
                    progressBar.visibility = View.GONE
                    updateStatusUI("Unavailable", selectedCountry)
                    finalStatus = "Unavailable"
                    saveScanHistory(false)
                    return@addOnSuccessListener
                }
                currentIngredientsList = ingredientsList
                translatedOcrResult = translatedText
                ingredientsTextView.text = translatedText
                checkIngredientsWithDatabase(currentIngredientsList)
            }
            .addOnFailureListener {
                ingredientsTextView.text = "Translation failed for: $text"
                Toast.makeText(this, "Translation failed. Cannot verify status.", Toast.LENGTH_LONG).show()
                currentIngredientsList = IngredientRepository.normalizeTextToList(text)
                translatedOcrResult = null
                undefinedIngredients = currentIngredientsList.toMutableList()
                finalStatus = "Unavailable"
                updateStatusUI(finalStatus, selectedCountry)
                reportButton.visibility = View.VISIBLE
                saveScanHistory(false)
                progressBar.visibility = View.GONE
            }
    }

    // ----------------------------------------------------------------------------------
    // BAGIAN INI DIUBAH UNTUK MENAMPILKAN ALIAS, BUKAN NAMA ASLI DB
    // ----------------------------------------------------------------------------------
    private fun checkIngredientsWithDatabase(ingredients: List<String>) {
        val newHalalMap = mutableMapOf<String, Map<String, String>>()
        val newHaramMap = mutableMapOf<String, Map<String, String>>()
        val newSyubhatMap = mutableMapOf<String, Map<String, String>>()

        val displayIngredientsList = mutableListOf<String>()
        val foundUndefined = mutableListOf<String>()

        if (ingredients.isEmpty()) {
            updateStatusUI("Unavailable", selectedCountry)
            progressBar.visibility = View.GONE
            return
        }

        val tasks = mutableListOf<Task<DocumentSnapshot?>>()

        Log.d(TAG, "🚀 MEMULAI PENCARIAN KE SERVER UNTUK: $ingredients")

        ingredients.forEach { ingredientName ->
            tasks.add(IngredientRepository.findIngredientInFirestore(ingredientName))
        }

        Tasks.whenAllSuccess<DocumentSnapshot?>(tasks).addOnSuccessListener { results ->
            var isHaram = false
            var isSyubhat = false
            var hasHalalFound = false // PERBAIKAN: Ganti nama variabel agar lebih jelas maknanya

            ingredients.forEachIndexed { index, originalName ->
                val document = results[index]

                // Rapikan nama untuk tampilan
                val displayName = originalName.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                }

                if (document != null && document.exists()) {
                    // === DATA DITEMUKAN ===
                    displayIngredientsList.add(displayName)

                    val rulings = document.get("rulings") as? Map<String, Any>
                    if (rulings != null) {
                        val rawSchoolData = rulings[selectedCountry] ?: rulings[selectedCountry.replaceFirstChar { it.uppercase() }]
                        val schoolData = rawSchoolData as? Map<String, String>

                        if (schoolData != null) {
                            val status = schoolData["status"]?.lowercase() ?: "unavailable"
                            val reason = schoolData["reason"] ?: "No reason provided"
                            val detailMap = mapOf("reason" to reason, "status" to status)

                            when (status) {
                                "halal" -> {
                                    newHalalMap[displayName] = detailMap
                                    hasHalalFound = true // PERBAIKAN: Tandai bahwa kita menemukan setidaknya 1 bahan halal
                                }
                                "haram" -> {
                                    newHaramMap[displayName] = detailMap
                                    isHaram = true
                                    // isHalal = false <-- DIHAPUS: Jangan batalkan flag halal dulu, biarkan logic akhir yang menentukan
                                }
                                "syubhat" -> {
                                    newSyubhatMap[displayName] = detailMap
                                    isSyubhat = true
                                    // isHalal = false <-- DIHAPUS
                                }
                                else -> {
                                    foundUndefined.add(displayName)
                                }
                            }
                        } else { foundUndefined.add(displayName) }
                    } else { foundUndefined.add(displayName) }
                } else {
                    // === TIDAK KETEMU (UNDEFINED) ===

                    // Masukkan ke daftar tampilan dan undefined
                    displayIngredientsList.add(displayName)
                    foundUndefined.add(displayName)

                    // PERBAIKAN KRUSIAL:
                    // HAPUS baris: isHalal = false
                    // Alasannya: Jika kita menemukan "Bread" (undefined), itu tidak boleh menghapus fakta bahwa kita sudah menemukan "Water" (Halal).
                }
            }

            // PERBAIKAN LOGIKA PENENTUAN STATUS AKHIR
            val finalResultStatus = when {
                isHaram -> "Haram"      // Prioritas 1: Jika ada SATU saja haram, maka HARAM.
                isSyubhat -> "Syubhat"  // Prioritas 2: Jika tidak ada haram tapi ada syubhat, maka SYUBHAT.

                // Prioritas 3 (Revisi Anda):
                // Jika ada bahan Halal yang ditemukan, MAKA HALAL.
                // (Meskipun ada bahan undefined seperti Bread/Ketchup, tetap dianggap Halal sesuai permintaan Anda)
                hasHalalFound -> "Halal"

                // Prioritas 4: Jika tidak ada haram, syubhat, ataupun halal sama sekali (semua undefined)
                else -> "Unavailable"
            }

            // Update Variabel Global
            this.halalMap = newHalalMap
            this.haramMap = newHaramMap
            this.syubhatMap = newSyubhatMap
            this.undefinedIngredients = foundUndefined
            this.currentIngredientsList = displayIngredientsList
            this.finalStatus = finalResultStatus

            Log.d(TAG, "Status Akhir: $finalResultStatus (HalalFound: $hasHalalFound, Undefined: ${foundUndefined.size})")

            updateStatusUI(finalResultStatus, selectedCountry)

            // Tombol report muncul jika ada bahan undefined, apapun status akhirnya
            reportButton.visibility = if (foundUndefined.isNotEmpty()) View.VISIBLE else View.GONE
            progressBar.visibility = View.GONE

        }.addOnFailureListener { e ->
            Log.e(TAG, "Error checking ingredients", e)
            Toast.makeText(this, "Gagal terhubung ke database.", Toast.LENGTH_SHORT).show()
            progressBar.visibility = View.GONE
            updateStatusUI("Unavailable", selectedCountry)
        }
    }

    // ... Sisa kode UI (dpToPx, updateStatusUI, saveScanHistory, sendEmail) sama seperti sebelumnya ...
    // Pastikan LevenshteinDistance DIHAPUS karena tidak dipakai lagi.

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun updateStatusUI(status: String, country: String) {
        // 1. SETUP WARNA CARD UTAMA (HEADER)
        val displayCountryCode = when (country) {
            "hanafi" -> "Hanafi"
            "syafii" -> "Syafii"
            else -> country.uppercase()
        }

        val (bgColorRes, iconRes, baseMessage) = when (status.lowercase()) {
            "halal" -> Triple(R.color.greenhalal, R.drawable.ic_halal, "This Product is Halal")
            "haram" -> Triple(R.color.red, R.drawable.ic_haram, "This Product is Haram")
            "syubhat" -> Triple(R.color.orange, R.drawable.ic_syubhat, "This Product is Syubhat")
            else -> Triple(R.color.grey, R.drawable.ic_unavailable, "This Product is Unavailable")
        }

        statusCard.setCardBackgroundColor(ContextCompat.getColor(this, bgColorRes))
        statusIcon.setImageResource(iconRes)
        statusText.text = "$baseMessage ($displayCountryCode)"
        statusCard.visibility = View.VISIBLE

        // 2. SETUP ALASAN (REASONS CARD)
        val reasonsTextBuilder = StringBuilder()
        var hasRelevantReasons = false
        val mapToFilter = when (status.lowercase()) {
            "haram" -> haramMap
            "syubhat" -> syubhatMap
            "halal" -> halalMap
            else -> emptyMap()
        }

        val ingredientsWithReasons = currentIngredientsList.filter { mapToFilter.containsKey(it) }

        if (ingredientsWithReasons.isNotEmpty()) {
            reasonsTextBuilder.append("Due to:\n")
            for (ingredient in ingredientsWithReasons) {
                val reason: String? = mapToFilter[ingredient]?.get("reason")
                if (!reason.isNullOrBlank()) {
                    reasonsTextBuilder.append("- $ingredient ($reason)\n")
                    hasRelevantReasons = true
                }
            }
        }

        if (hasRelevantReasons && status.lowercase() != "unavailable") {
            tvReasonsContent.text = reasonsTextBuilder.toString().trim()
            reasonsCard.visibility = View.VISIBLE
        } else {
            reasonsCard.visibility = View.GONE
        }

        // 3. PISAHKAN BAHAN (DEFINED VS UNDEFINED)
        // Bersihkan layout container terlebih dahulu
        ingredientCauseLayout.removeAllViews()
        undefinedIngredientsLayout.removeAllViews()

        if (currentIngredientsList.isNotEmpty()) {
            for (ingredient in currentIngredientsList) {
                // Cek apakah bahan ini ada di database (status apa saja)
                val isHaram = haramMap.containsKey(ingredient)
                val isSyubhat = syubhatMap.containsKey(ingredient)
                val isHalal = halalMap.containsKey(ingredient)

                // Jika tidak ada di satupun map, berarti UNDEFINED
                val isUndefined = !isHaram && !isSyubhat && !isHalal

                // Buat Chip/Label Bahan
                val textView = TextView(this)
                textView.text = ingredient
                textView.textSize = 16f
                textView.setTypeface(null, Typeface.BOLD)
                textView.setPadding(dpToPx(8), dpToPx(4), dpToPx(8), dpToPx(4))
                textView.setBackgroundResource(R.drawable.ingredient_label_background)

                val layoutParams = FlexboxLayout.LayoutParams(
                    FlexboxLayout.LayoutParams.WRAP_CONTENT,
                    FlexboxLayout.LayoutParams.WRAP_CONTENT
                )
                layoutParams.setMargins(0, 0, dpToPx(8), dpToPx(8))
                textView.layoutParams = layoutParams

                if (isUndefined) {
                    // === MASUKKAN KE CARD BAWAH (UNDEFINED) ===
                    textView.setTextColor(ContextCompat.getColor(this, R.color.grey))
                    undefinedIngredientsLayout.addView(textView)
                } else {
                    // === MASUKKAN KE CARD ATAS (DEFINED) ===
                    val textColorRes = when {
                        isHaram -> R.color.red
                        isSyubhat -> R.color.orange
                        else -> R.color.greenhalal
                    }
                    textView.setTextColor(ContextCompat.getColor(this, textColorRes))
                    ingredientCauseLayout.addView(textView)
                }
            }
        }

        // 4. ATUR VISIBILITAS BERDASARKAN ISI LAYOUT
        // Logic: Jika ada isinya (childCount > 0), Tampilkan. Jika kosong, Sembunyikan.

        // -- Card Atas (Defined) --
        if (ingredientCauseLayout.childCount > 0) {
            ingredientCauseCard.visibility = View.VISIBLE
            findViewById<View>(R.id.tv_subtitle_breakdown).visibility = View.VISIBLE
            findViewById<View>(R.id.divider_breakdown).visibility = View.VISIBLE
        } else {
            ingredientCauseCard.visibility = View.GONE
            // Opsional: Sembunyikan judul jika kosong, atau biarkan saja
        }

        // -- Card Bawah (Undefined) --
        // Logika ini memastikan card undefined MUNCUL MESKIPUN status produk Halal/Haram
        if (undefinedIngredientsLayout.childCount > 0) {
            tvSubtitleUndefined.visibility = View.VISIBLE
            dividerUndefined.visibility = View.VISIBLE
            undefinedIngredientsCard.visibility = View.VISIBLE

            // Tampilkan tombol Report hanya jika ada undefined ingredients
            reportButton.visibility = View.VISIBLE
        } else {
            tvSubtitleUndefined.visibility = View.GONE
            dividerUndefined.visibility = View.GONE
            undefinedIngredientsCard.visibility = View.GONE

            // Sembunyikan tombol Report jika semua bahan teridentifikasi
            reportButton.visibility = View.GONE
        }
    }

    private fun sendUndefinedIngredientsEmail() {
        // ... Kode send email sama ...
        val subject = "Report of Undefined Ingredients (App Version: ${BuildConfig.VERSION_NAME})"
        val message = """
Dear Developer,

I would like to report the following ingredients that were not defined in the application's database for the selected mazhab ($selectedCountry):

${undefinedIngredients.joinToString("\n")}

Original OCR Text:
${originalOcrText ?: "N/A"}

Translated Text:
${translatedOcrResult ?: "N/A"}

Product Final Status: ${finalStatus}

Please review and categorize them appropriately (halal, haram, or syubhat).

Thank you.
""".trimIndent()

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf("halalappocr@gmail.com"))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
        }

        try {
            startActivity(Intent.createChooser(intent, "Send report via email"))
        } catch (e: Exception) {
            Toast.makeText(this, "No email app installed.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendGeneralFeedbackEmail() {
        // ... Kode send email sama ...
        val subject = "General Feedback / Bug Report (App Version: ${BuildConfig.VERSION_NAME})"
        val message = """
Dear Developer,

I would like to provide some feedback or report an issue regarding the Halal Scan application.

[Please describe your feedback, suggestion, correction, or bug report here.
For example:
- Bug: (e.g., "The app crashed when I scanned X product.")
- Suggestion: (e.g., "Consider adding feature Y.")
- Correction: (e.g., "Ingredient 'X' should be 'Halal' in 'Hanafi' version, not 'Syubhat'.")
- Rate: (e.g., "Overall, I rate this app 5 stars! Thank you.")
- Other comments:
]

Thank you for your hard work!

Sincerely,
[Your Name/App User]
""".trimIndent()

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf("halalappocr@gmail.com"))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
        }

        try {
            startActivity(Intent.createChooser(intent, "Send feedback via email"))
        } catch (e: Exception) {
            Toast.makeText(this, "No email app installed.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveScanHistory(isExitingNormally: Boolean) {
        if (isFromHistory && isExitingNormally) {
            Log.d("SaveHistory", "Tidak menyimpan history: sedang melihat dari history.")
            return
        }

        if (originalImageUri == null || originalOcrText == null) {
            Log.w("SaveHistory", "Data tidak lengkap untuk menyimpan riwayat scan. Melewati penyimpanan.")
            return
        }

        activityScope.launch {
            try {
                // Siapkan Map<String, String> (bahan -> alasan) untuk disimpan
                val ingredientReasonsToSave = mutableMapOf<String, String>()
                for (ingredient in currentIngredientsList) {
                    val reason: String? = when {
                        haramMap.containsKey(ingredient) -> haramMap[ingredient]?.get("reason")
                        syubhatMap.containsKey(ingredient) -> syubhatMap[ingredient]?.get("reason")
                        halalMap.containsKey(ingredient) -> halalMap[ingredient]?.get("reason")
                        else -> null // Tidak ada alasan untuk undefined ingredients di sini
                    }
                    if (reason != null) {
                        ingredientReasonsToSave[ingredient] = reason
                    }
                }

                val currentIngredientsListJson = Gson().toJson(currentIngredientsList) // Ini adalah list bahan saja
                val recognizedIngredientsWithReasonsJson = Gson().toJson(ingredientReasonsToSave) // Simpan alasan

                val undefinedIngredientsJson = Gson().toJson(undefinedIngredients)

                val scanHistory = ScanHistory(
                    imageUri = originalImageUri!!,
                    ocrText = originalOcrText!!,
                    translatedOcrText = translatedOcrResult,
                    currentIngredientsListJson = currentIngredientsListJson, // Simpan list bahan mentah
                    recognizedIngredientsWithReasons = recognizedIngredientsWithReasonsJson, // Simpan alasan bahan
                    status = finalStatus,
                    selectedCountryId = selectedCountry,
                    undefinedIngredientsJson = undefinedIngredientsJson // Simpan undefined ingredients
                )

                val id = scanHistoryDao.insert(scanHistory)
                Log.d("SaveHistory", "Riwayat scan berhasil disimpan dengan ID: $id")
            } catch (e: Exception) {
                Log.e("SaveHistory", "Gagal menyimpan riwayat scan: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ResultActivity, "Gagal menyimpan riwayat.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}



