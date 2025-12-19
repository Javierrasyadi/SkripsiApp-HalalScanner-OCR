package com.example.skripsiapp.MorePage

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.skripsiapp.R

class AboutUsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about_us)

        val backButton: ImageButton = findViewById(R.id.backButton)
        backButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed() // Kembali ke FragmentMore
        }

        val developerInfoTextView: TextView = findViewById(R.id.tv_developer_info)

        val aboutText = "Hello! My name is [Your Name]. I am a dedicated final-year student at [Your University Name], and this application stands as my capstone project. This endeavor represents the culmination of my academic journey, where I've channeled my passion for mobile development into creating a practical solution. My primary motivation behind this application is to empower users with a reliable and accessible tool for instantly determining the halal status of products through advanced ingredient scanning. I am committed to leveraging technology to foster greater transparency and assist the community in making informed dietary choices. This project is a testament to my belief in technology's power to serve practical needs and contribute positively to society."

        val finalAboutText = aboutText
            .replace("[Your Name]", "Javier")
            .replace("[Your University Name]", "Islamic University of Indonesia")

        developerInfoTextView.text = finalAboutText
    }
}