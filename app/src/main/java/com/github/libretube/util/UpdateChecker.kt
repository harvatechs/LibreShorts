package com.github.libretube.util

import android.content.Context
import com.github.libretube.R
import com.github.libretube.extensions.toastFromMainDispatcher

/**
 * Update checks to upstream LibreTube releases are disabled in LibreShorts.
 */
class UpdateChecker(private val context: Context) {
    suspend fun checkUpdate(isManualCheck: Boolean = false) {
        if (isManualCheck) {
            context.toastFromMainDispatcher(R.string.app_uptodate)
        }
    }
}
