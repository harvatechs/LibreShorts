package com.github.libretube.ui.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.core.net.toUri
import com.github.libretube.constants.IntentData
import com.github.libretube.extensions.TAG
import com.github.libretube.helpers.IntentHelper
import com.github.libretube.helpers.NavigationHelper
import com.github.libretube.shorts.ShortsPolicy
import com.github.libretube.ui.base.BaseActivity

class RouterActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri() ?: intent.data
        if (uri != null) {
            handleSendText(uri)
        } else {
            NavigationHelper.restartMainActivity(this)
        }
    }

    private fun handleSendText(uri: Uri) {
        Log.i(TAG(), uri.toString())
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)!!
        when (val result = ShortsPolicy.validateInboundUrl(uri)) {
            is ShortsPolicy.InboundLinkResult.CandidateShortId -> {
                launchIntent.putExtra(IntentData.videoId, result.videoId)
            }
            is ShortsPolicy.InboundLinkResult.ChannelRoute -> {
                IntentHelper.resolveType(launchIntent, result.uri)
            }
            is ShortsPolicy.InboundLinkResult.SearchRoute -> {
                launchIntent.putExtra(IntentData.query, result.query)
            }
            is ShortsPolicy.InboundLinkResult.NotConfirmedShort -> {
                launchIntent.putExtra("not_confirmed_short", true)
            }
        }
        launchIntent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(launchIntent)
        finishAndRemoveTask()
    }
}
