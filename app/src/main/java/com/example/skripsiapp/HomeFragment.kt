package com.example.skripsiapp

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

// --- DEFINISI DATA CLASS INI DI SINI (Di luar kelas HomeFragment, tapi dalam file yang sama) ---
data class IngredientSearchResult(
    val ingredientName: String, // Nama bahan (misal: Water)
    val mazhabName: String,     // Nama Mazhab (Hanafi/Syafii)
    val status: String,         // Halal/Haram/Syubhat
    val reason: String? = null
)

// --- ADAPTER DIPERBARUI ---
class CountryStatusAdapter : RecyclerView.Adapter<CountryStatusAdapter.ViewHolder>() {

    private val results = mutableListOf<IngredientSearchResult>()

    fun submitList(newResults: List<IngredientSearchResult>) {
        results.clear()
        results.addAll(newResults)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_country_status, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(results[position])
    }

    override fun getItemCount(): Int = results.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val countryNameTextView: TextView = itemView.findViewById(R.id.tv_country_name)
        private val statusIconImageView: ImageView = itemView.findViewById(R.id.iv_status_icon_item)
        private val statusTextView: TextView = itemView.findViewById(R.id.tv_status_text_item)
        private val countryIconImageView: ImageView = itemView.findViewById(R.id.iv_country_icon)
        private val reasonTextView: TextView = itemView.findViewById(R.id.tv_reason_text_item)

        fun bind(result: IngredientSearchResult) {
            // Format Judul: "Nama Bahan - Mazhab" (Misal: Water - Hanafi)
            // Agar user tahu baris ini milik bahan yang mana
            val formattedTitle = "${result.ingredientName} (${result.mazhabName})"
            countryNameTextView.text = formattedTitle

            val statusColor: Int
            val statusIconRes: Int
            val statusText: String

            when (result.status.lowercase()) {
                "halal" -> {
                    statusText = "Halal"
                    statusColor = ContextCompat.getColor(itemView.context, R.color.greenhalal)
                    statusIconRes = R.drawable.ic_halal
                }
                "haram" -> {
                    statusText = "Haram"
                    statusColor = ContextCompat.getColor(itemView.context, R.color.red)
                    statusIconRes = R.drawable.ic_haram
                }
                "syubhat" -> {
                    statusText = "Syubhat"
                    statusColor = ContextCompat.getColor(itemView.context, R.color.orange)
                    statusIconRes = R.drawable.ic_syubhat
                }
                else -> { // Not Found / Unavailable
                    statusText = result.status
                    statusColor = ContextCompat.getColor(itemView.context, R.color.grey)
                    statusIconRes = R.drawable.ic_unavailable
                }
            }

            statusTextView.setTextColor(statusColor)
            statusTextView.text = statusText
            statusIconImageView.setImageResource(statusIconRes)

            // Icon Mazhab
            val countryIconRes = when (result.mazhabName.lowercase()) {
                "hanafi" -> R.drawable.ic_mazhab_circle // Pastikan drawable ini ada
                "syafii" -> R.drawable.ic_mazhab_circle
                else -> R.drawable.ic_search
            }
            countryIconImageView.setImageResource(countryIconRes)

            // Reason
            if (!result.reason.isNullOrBlank()) {
                reasonTextView.text = result.reason
                reasonTextView.visibility = View.VISIBLE
            } else {
                reasonTextView.visibility = View.GONE
            }
        }
    }
}

// --- FRAGMENT UTAMA ---
class HomeFragment : Fragment() {

    private lateinit var searchEditText: EditText
    private lateinit var searchButton: ImageButton // Asumsi ada tombol search icon di layout (opsional)
    private lateinit var cautionTextView: TextView
    private lateinit var searchResultsCard: MaterialCardView
    private lateinit var resultsTitleTextView: TextView
    private lateinit var searchedIngredientNameTextView: TextView
    private lateinit var countryResultsRecyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyStateLayout: LinearLayout

    private lateinit var countryStatusAdapter: CountryStatusAdapter
    private val fragmentScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        // Inisialisasi View
        searchEditText = view.findViewById(R.id.et_search_ingredient)
        cautionTextView = view.findViewById(R.id.tv_caution_text)
        searchResultsCard = view.findViewById(R.id.cv_search_results)
        resultsTitleTextView = view.findViewById(R.id.tv_results_title)
        searchedIngredientNameTextView = view.findViewById(R.id.tv_searched_ingredient_name)
        countryResultsRecyclerView = view.findViewById(R.id.rv_country_results)
        progressBar = view.findViewById(R.id.pb_search_loading)
        emptyStateLayout = view.findViewById(R.id.ll_empty_state)

        // Setup RecyclerView
        countryStatusAdapter = CountryStatusAdapter()
        countryResultsRecyclerView.adapter = countryStatusAdapter
        countryResultsRecyclerView.layoutManager = LinearLayoutManager(context)

        showEmptyState()

        // Listener Keyboard Search
        searchEditText.setOnEditorActionListener { v, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                // Sembunyikan keyboard setelah enter
                val imm = context?.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(v.windowToken, 0)
                true
            } else {
                false
            }
        }

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Panggil dialog disclaimer setiap kali Home dibuka
        showDisclaimerDialog()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        fragmentScope.coroutineContext.cancel()
    }

    // ------------------------------------------------------------------------
    // LOGIKA UTAMA (IDENTIK DENGAN RESULTACTIVITY)
    // ------------------------------------------------------------------------

    private fun performSearch() {
        val rawQuery = searchEditText.text.toString()

        if (rawQuery.isBlank()) {
            Toast.makeText(context, "Please enter ingredient(s)", Toast.LENGTH_SHORT).show()
            return
        }

        // 1. Gunakan normalizeTextToList (Sama dengan ResultActivity)
        // Ini otomatis menangani koma, multi-line, dan E-numbers
        val ingredientsList = IngredientRepository.normalizeTextToList(rawQuery)

        if (ingredientsList.isEmpty()) {
            cautionTextView.text = "Invalid input format."
            cautionTextView.visibility = View.VISIBLE
            return
        } else {
            cautionTextView.visibility = View.GONE
        }

        showLoadingState()

        // Update text yang dicari (untuk display)
        searchedIngredientNameTextView.text = "Searching: ${ingredientsList.joinToString(", ")}"

        // 2. Proses Pencarian Database
        checkIngredientsWithDatabase(ingredientsList)
    }

    private fun checkIngredientsWithDatabase(ingredients: List<String>) {
        val resultsList = mutableListOf<IngredientSearchResult>()
        val tasks = mutableListOf<Task<DocumentSnapshot?>>()

        // Buat task pencarian untuk setiap bahan
        ingredients.forEach { ingredientName ->
            tasks.add(IngredientRepository.findIngredientInFirestore(ingredientName))
        }

        Tasks.whenAllSuccess<DocumentSnapshot?>(tasks).addOnSuccessListener { results ->

            // Loop hasil pencarian
            ingredients.forEachIndexed { index, originalName ->
                val document = results[index]

                // Format nama agar rapi (Title Case) untuk tampilan
                val displayName = IngredientRepository.formatDisplayName(originalName)

                if (document != null && document.exists()) {
                    // === KETEMU ===
                    val rulings = document.get("rulings") as? Map<String, Any>

                    if (rulings != null) {
                        // Proses Mazhab Hanafi
                        processMazhabResult(displayName, "Hanafi", "hanafi", rulings, resultsList)
                        // Proses Mazhab Syafii
                        processMazhabResult(displayName, "Syafii", "syafii", rulings, resultsList)
                    } else {
                        addNotFoundResult(displayName, resultsList, "No rulings data found.")
                    }
                } else {
                    // === TIDAK KETEMU ===
                    addNotFoundResult(displayName, resultsList, "Not found in database.")
                }
            }

            // Tampilkan hasil ke Adapter
            showResultsState(resultsList)

        }.addOnFailureListener { e ->
            Log.e("HomeSearch", "Error searching: ${e.message}")
            Toast.makeText(context, "Connection Error. Please try again.", Toast.LENGTH_SHORT).show()
            showEmptyState()
        }
    }

    // Helper untuk memproses hasil per mazhab
    private fun processMazhabResult(
        ingredientName: String,
        mazhabDisplayName: String,
        mazhabKey: String,
        rulings: Map<String, Any>,
        list: MutableList<IngredientSearchResult>
    ) {
        // Handle key huruf besar/kecil (hanafi/Hanafi)
        val rawData = rulings[mazhabKey] ?: rulings[mazhabKey.replaceFirstChar { it.uppercase() }]
        val schoolData = rawData as? Map<String, String>

        if (schoolData != null) {
            val status = schoolData["status"]?.replaceFirstChar { it.uppercase() } ?: "Unavailable"
            val reason = schoolData["reason"] ?: "-"
            list.add(IngredientSearchResult(ingredientName, mazhabDisplayName, status, reason))
        } else {
            list.add(IngredientSearchResult(ingredientName, mazhabDisplayName, "Unavailable", "No data for this school."))
        }
    }

    private fun addNotFoundResult(name: String, list: MutableList<IngredientSearchResult>, msg: String) {
        // Jika tidak ketemu, kita tambahkan entri "Unavailable" untuk kedua mazhab agar konsisten
        list.add(IngredientSearchResult(name, "Hanafi", "Not Found", msg))
        list.add(IngredientSearchResult(name, "Syafii", "Not Found", msg))
    }

    // ------------------------------------------------------------------------
    // STATE MANAGEMENT UI
    // ------------------------------------------------------------------------

    private fun showLoadingState() {
        progressBar.visibility = View.VISIBLE
        searchResultsCard.visibility = View.GONE
        emptyStateLayout.visibility = View.GONE
    }

    private fun showEmptyState() {
        progressBar.visibility = View.GONE
        searchResultsCard.visibility = View.GONE
        emptyStateLayout.visibility = View.VISIBLE
        if (::countryStatusAdapter.isInitialized) {
            countryStatusAdapter.submitList(emptyList())
        }
    }

    private fun showResultsState(results: List<IngredientSearchResult>) {
        progressBar.visibility = View.GONE
        emptyStateLayout.visibility = View.GONE
        countryStatusAdapter.submitList(results)
        searchResultsCard.visibility = View.VISIBLE
    }

    private fun showDisclaimerDialog() {
        // 1. Inflate layout dialog yang sudah kita buat
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_disclaimer, null)

        // 2. Buat Builder AlertDialog
        val builder = AlertDialog.Builder(requireContext())
        builder.setView(dialogView)

        // 3. Buat Dialog dan atur background jadi transparan (agar card rounded terlihat)
        val dialog = builder.create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        // Mencegah user menutup dialog dengan klik di luar (opsional, agar mereka baca)
        dialog.setCancelable(false)

        // 4. Atur fungsi tombol "I Understand"
        val btnUnderstand = dialogView.findViewById<Button>(R.id.btn_understand)
        btnUnderstand.setOnClickListener {
            dialog.dismiss() // Tutup dialog
        }

        // 5. Tampilkan
        dialog.show()
    }
}



