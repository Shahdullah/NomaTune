package com.shahdullah.nomatune.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

const val SUPPORT_AD_URL = "https://nomatune.vercel.app/support-ad"

// Browsers that show ads, tried in order. Brave and other ad-blockers are skipped on purpose.
private val AD_FRIENDLY_BROWSERS = listOf(
    "com.android.chrome",
    "com.chrome.beta",
    "com.sec.android.app.sbrowser",
    "com.microsoft.emmx",
)

/** Opens the support-ad page in Chrome (in-app tab) even if Brave is the default browser. */
fun openSupportAd(context: Context) {
    val uri = Uri.parse(SUPPORT_AD_URL)
    val tab = CustomTabsIntent.Builder().setShowTitle(true).build()
    for (pkg in AD_FRIENDLY_BROWSERS) {
        try {
            tab.intent.setPackage(pkg)
            tab.launchUrl(context, uri)
            return
        } catch (_: ActivityNotFoundException) {
        }
    }
    // No ad-friendly browser installed: fall back to the default browser.
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    }
}
