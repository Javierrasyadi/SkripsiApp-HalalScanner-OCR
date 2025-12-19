package com.example.skripsiapp.MorePage

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.skripsiapp.HistoryActivity
import com.example.skripsiapp.R

class MoreFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: MoreMenuAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_more, container, false)

        recyclerView = view.findViewById(R.id.rv_more_menu)
        recyclerView.layoutManager = LinearLayoutManager(context)

        val menuItems = listOf(
            MoreMenuItem("history", R.drawable.ic_history, "History"),
            MoreMenuItem("about_us", R.drawable.ic_about_us, "About Us"),
            MoreMenuItem("references", R.drawable.ic_reference, "Fatwa Reference"),
            MoreMenuItem("feedback", R.drawable.ic_feedback, "Send Feedback")
        )

        adapter = MoreMenuAdapter(menuItems) { menuItem ->
            handleMenuItemClick(menuItem.id)
        }
        recyclerView.adapter = adapter

        return view
    }

    private fun handleMenuItemClick(menuId: String) {
        context?.let { ctx ->
            when (menuId) {
                "history" -> {
                    val intent = Intent(ctx, HistoryActivity::class.java)
                    startActivity(intent)
                }
                "about_us" -> {
                    val intent = Intent(ctx, AboutUsActivity::class.java)
                    startActivity(intent)
                }
                "references" -> {
                    val intent = Intent(ctx, ReferenceActivity::class.java)
                    startActivity(intent)
                }
                "feedback" -> {
                    sendFeedbackEmail()
                }
            }
        }
    }

    private fun sendFeedbackEmail() {
        val subject = "Feedback for Halal Scan App"
        val message = """
Dear Developer,

I would like to provide some feedback regarding the Halal Scan application.

[Please describe your feedback here. For example:
- Bug report: (e.g., "The app crashed when I scanned a product with no text.")
- Feature request: (e.g., "It would be great to have a dark mode option.")
- General suggestion: (e.g., "The OCR accuracy could be improved for blurry images.")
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
            // Menggunakan Intent.createChooser agar user bisa memilih aplikasi email
            startActivity(Intent.createChooser(intent, "Send feedback via email"))
        } catch (e: Exception) {
            // Jika tidak ada aplikasi email yang terinstal
            Toast.makeText(context, "No email app installed.", Toast.LENGTH_SHORT).show()
        }
    }
}