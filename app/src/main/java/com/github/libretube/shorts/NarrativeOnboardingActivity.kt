package com.github.libretube.shorts

import android.content.Intent
import android.os.Bundle
import androidx.core.view.WindowCompat
import com.github.libretube.databinding.ActivityNarrativeOnboardingBinding
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.ui.activities.MainActivity
import com.github.libretube.ui.base.BaseActivity

/**
 * Minimal one-time welcome screen explaining LibreShorts' purpose and philosophy.
 */
class NarrativeOnboardingActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val binding = ActivityNarrativeOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ShortsMotionHelper.applySafeTopPadding(binding.narrativeHeader, extraTopDp = 16)
        ShortsMotionHelper.applySafeBottomPadding(binding.narrativeRoot, extraBottomDp = 16)
        ShortsMotionHelper.attachPressFeedback(binding.continueButton)

        binding.continueButton.setOnClickListener {
            ShortsMotionHelper.performConfirmHaptic(it)
            PreferenceHelper.putBoolean(KEY_NARRATIVE_SEEN, true)
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    companion object {
        const val KEY_NARRATIVE_SEEN = "ls_narrative_seen"
    }
}
