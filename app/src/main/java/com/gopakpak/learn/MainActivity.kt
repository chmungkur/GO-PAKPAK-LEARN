package com.gopakpak.learn

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.TextView

class MainActivity : GPLBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setupNavbar()

        if (savedInstanceState == null) {
            showHome()
        }

    }

    private fun setupNavbar() {
        findViewById<TextView>(R.id.btnHome).setOnClickListener {
            showHome()
        }

        findViewById<TextView>(R.id.btnBelajarNav).setOnClickListener {
            showLesson()
        }

        findViewById<TextView>(R.id.btnFavorite).setOnClickListener {
            showHub("favorite")
        }

        findViewById<TextView>(R.id.btnHistoryNav).setOnClickListener {
            showHub("history")
        }

        findViewById<TextView>(R.id.btnPengaturan).setOnClickListener {
            showHub("settings")
        }
    }

    private fun setupNavbarAppearance() {
        findViewById<android.view.View>(R.id.homeBottomNav)
            .setBackgroundColor(globalColors.navy)

        selectNavbar(R.id.btnHome)
    }

    private fun selectNavbar(activeId: Int) {
        val navIds = listOf(
            R.id.btnHome,
            R.id.btnBelajarNav,
            R.id.btnFavorite,
            R.id.btnHistoryNav,
            R.id.btnPengaturan
        )

        navIds.forEach { id ->
            val item = findViewById<TextView>(id)
            val active = id == activeId
            val color = if (active) globalColors.gold else Color.WHITE

            item.setTextColor(color)
            item.setTextSize(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                GPLTypography.textSize(this, 12f)
            )
            item.setCompoundDrawableTintList(
                ColorStateList.valueOf(color)
            )
        }
    }

    private fun showLesson() {
        selectNavbar(R.id.btnBelajarNav)

        supportFragmentManager.beginTransaction()
            .replace(
                R.id.mainContentContainer,
                LessonFragment(),
                "lesson"
            )
            .commit()
    }

    private fun showHome() {
        selectNavbar(R.id.btnHome)

        supportFragmentManager.beginTransaction()
            .replace(
                R.id.mainContentContainer,
                HomeFragment(),
                "home"
            )
            .commit()
    }

    private fun showHub(page: String) {
        val activeId = when (page) {
            "favorite" -> R.id.btnFavorite
            "history" -> R.id.btnHistoryNav
            else -> R.id.btnPengaturan
        }

        selectNavbar(activeId)

        supportFragmentManager.beginTransaction()
            .replace(
                R.id.mainContentContainer,
                GPLHubFragment.newInstance(page),
                "hub_$page"
            )
            .commit()
    }

    private fun openHub(page: String) {
        startActivity(
            Intent(this, GPLHubActivity::class.java)
                .putExtra("hub_page", page)
        )
    }
}
