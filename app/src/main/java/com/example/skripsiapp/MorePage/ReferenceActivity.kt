package com.example.skripsiapp.MorePage

import android.os.Bundle
import android.widget.ImageButton
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.skripsiapp.R

class ReferenceActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reference)

        val backButton: ImageButton = findViewById(R.id.backButton2)
        backButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val recyclerView: RecyclerView = findViewById(R.id.rv_references)

        // --- 1. Siapkan Data Referensi ---
        val references = listOf(
            ReferenceItem("MUIS Singapore", R.drawable.muis_image, "https://isomer-user-content.by.gov.sg/48/15766cc5-7b0d-4df0-938e-e61f1cb2b91e/FOOD%20ADDITIVE%20LISTING%205.pdf"),
            ReferenceItem("Halal Authority India", R.drawable.hai_image, "https://www.halalauthorityindia.com/pages/ecodes/6198ecodes.pdf"),
            ReferenceItem("BPJPH", R.drawable.bpjph_image, "https://cmsbl.halal.go.id/uploads/Daftar_Bahan_Dikecualikan_Dari_Kewajiban_Bersertifikat_Halal_NEW_39586726cb.pdf"),
            ReferenceItem("Halal Foundation", R.drawable.ahf_image, "https://halalfoundation.org/halal-and-haram-ingredients-list/"),
            ReferenceItem("IFANCA", R.drawable.ifanca_image, "https://ifanca.org/resources/halal-shoppers-guide-to-ingredients/"),
            ReferenceItem("Halal Research Council", R.drawable.hrc_image, "https://www.halalrc.org/images/Research%20Material/Presentations/Halal%20Food(Food%20Safety%20And%20Control%20System).pdf")
        )
        // Note: Ganti nama resource logo (R.drawable.logo_xxx) dengan nama file PNG Anda.

        // --- 2. Setup RecyclerView dengan GridLayoutManager ---
        val adapter = ReferenceAdapter(references)
        recyclerView.adapter = adapter

        // PENTING: Setting layoutManager dengan spanCount 2 untuk 2 kolom
        recyclerView.layoutManager = GridLayoutManager(this, 2)
    }
}