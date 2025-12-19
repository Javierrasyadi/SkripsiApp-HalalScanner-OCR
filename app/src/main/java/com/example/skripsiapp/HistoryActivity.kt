package com.example.skripsiapp

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.skripsiapp.HistoryData.AppDatabase
import com.example.skripsiapp.HistoryData.HistoryAdapter
import com.example.skripsiapp.HistoryData.ScanHistory
import com.example.skripsiapp.HistoryData.ScanHistoryDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HistoryActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var historyAdapter: HistoryAdapter
    private lateinit var scanHistoryDao: ScanHistoryDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        val backButton: ImageButton = findViewById(R.id.backButton)
        backButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        recyclerView = findViewById(R.id.rv_history)
        recyclerView.layoutManager = LinearLayoutManager(this)

        scanHistoryDao = AppDatabase.getDatabase(applicationContext).scanHistoryDao()

        historyAdapter = HistoryAdapter(
            onItemClick = { scanHistory ->
                openResultActivityWithHistory(scanHistory)
            },
            onDeleteItem = { scanHistory ->
                deleteScanHistory(scanHistory)
            }
        )
        recyclerView.adapter = historyAdapter

        lifecycleScope.launch {
            scanHistoryDao.getAllScanHistory().collectLatest { historyList ->
                historyAdapter.submitList(historyList)
            }
        }

        // Setup Swipe-to-Delete
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(
            0, // No drag directions
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT // Swipe left or right
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                return false // Not interested in reordering
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val itemToDelete = historyAdapter.getItemAt(position)
                    historyAdapter.onDeleteItem(itemToDelete) // Panggil callback delete
                }
            }
            // --- MENGGAMBAR LATAR BELAKANG MERAH DAN IKON ---
            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float, // Perubahan posisi X (seberapa jauh item digeser)
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val itemView = viewHolder.itemView
                val itemHeight = itemView.bottom - itemView.top

                // Ambil drawable ikon delete dan warna merah
                val deleteIcon = ContextCompat.getDrawable(this@HistoryActivity, R.drawable.ic_delete) // Ganti R.drawable.ic_delete
                val intrinsicWidth = deleteIcon?.intrinsicWidth ?: 0
                val intrinsicHeight = deleteIcon?.intrinsicHeight ?: 0
                val background = ColorDrawable()
                val backgroundColor = ContextCompat.getColor(this@HistoryActivity, R.color.red) // Warna merah untuk hapus

                // Atur latar belakang merah
                background.color = backgroundColor

                // 1. Swipe ke KANAN (Item dihapus ke kanan)
                if (dX > 0) { // Jika digeser ke kanan
                    background.setBounds(itemView.left, itemView.top, itemView.left + dX.toInt(), itemView.bottom)

                    // Hitung posisi ikon delete
                    val deleteIconTop = itemView.top + (itemHeight - intrinsicHeight) / 2
                    val deleteIconMargin = (itemHeight - intrinsicHeight) / 2
                    val deleteIconLeft = itemView.left + deleteIconMargin
                    val deleteIconRight = itemView.left + deleteIconMargin + intrinsicWidth
                    val deleteIconBottom = deleteIconTop + intrinsicHeight

                    // Terapkan batas dan gambar ikon
                    deleteIcon?.setBounds(deleteIconLeft, deleteIconTop, deleteIconRight, deleteIconBottom)
                    deleteIcon?.setTint(Color.WHITE) // Atur ikon menjadi putih agar kontras

                }
                // 2. Swipe ke KIRI (Item dihapus ke kiri)
                else if (dX < 0) { // Jika digeser ke kiri
                    background.setBounds(itemView.right + dX.toInt(), itemView.top, itemView.right, itemView.bottom)

                    // Hitung posisi ikon delete
                    val deleteIconTop = itemView.top + (itemHeight - intrinsicHeight) / 2
                    val deleteIconMargin = (itemHeight - intrinsicHeight) / 2
                    val deleteIconRight = itemView.right - deleteIconMargin
                    val deleteIconLeft = itemView.right - deleteIconMargin - intrinsicWidth
                    val deleteIconBottom = deleteIconTop + intrinsicHeight

                    // Terapkan batas dan gambar ikon
                    deleteIcon?.setBounds(deleteIconLeft, deleteIconTop, deleteIconRight, deleteIconBottom)
                    deleteIcon?.setTint(Color.WHITE) // Atur ikon menjadi putih
                }

                // Gambar background dan ikon HANYA jika ada pergeseran
                if (dX != 0f) {
                    background.draw(c)
                    deleteIcon?.draw(c)
                }

                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }

        val itemTouchHelper = ItemTouchHelper(itemTouchHelperCallback)
        itemTouchHelper.attachToRecyclerView(recyclerView)
    }

    private fun openResultActivityWithHistory(scanHistory: ScanHistory) {
        val intent = Intent(this, ResultActivity::class.java).apply {
            putExtra("cropped_image_uri", scanHistory.imageUri)
            putExtra("ocr_text", scanHistory.ocrText)
            putExtra("translated_ocr_text", scanHistory.translatedOcrText)
            putExtra("currentIngredientsListJson", scanHistory.currentIngredientsListJson)
            putExtra("recognizedIngredientsWithReasons", scanHistory.recognizedIngredientsWithReasons)
            putExtra("status", scanHistory.status)
            putExtra("selected_country_id", scanHistory. selectedCountryId)
            putExtra("undefinedIngredientsJson", scanHistory.undefinedIngredientsJson)
            putExtra("from_history", true)
        }
        startActivity(intent)
    }

    // Fungsi baru untuk menghapus riwayat dari database
    private fun deleteScanHistory(scanHistory: ScanHistory) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { // Jalankan operasi database di background thread
                scanHistoryDao.delete(scanHistory) // Panggil fungsi delete dari DAO
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(this@HistoryActivity, "History Removed", Toast.LENGTH_SHORT).show()
            }
        }
    }
}