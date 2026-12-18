package com.luminalabs.datestamp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import com.luminalabs.datestamp.batch.StampJob
import com.luminalabs.datestamp.monetize.Ads
import com.luminalabs.datestamp.monetize.Entitlements
import com.luminalabs.datestamp.monetize.PlayBilling
import com.luminalabs.datestamp.ui.DateStampApp
import com.luminalabs.datestamp.ui.components.Clicker
import com.luminalabs.datestamp.ui.pick.PickViewModel
import com.luminalabs.datestamp.ui.style.StyleViewModel
import com.luminalabs.datestamp.ui.theme.DateStampTheme

class MainActivity : ComponentActivity() {

    private val pickViewModel: PickViewModel by viewModels()
    private val styleViewModel: StyleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        Entitlements.init(this)
        PlayBilling.init(this)
        // Saved settings for the banner rule (no banners before the first saved batch) and
        // the knob click switch, read before the first frame.
        Ads.init(this)
        Clicker.init(this)
        // Consent first (EEA/UK), then the ads SDK. Free users only ever see ads after this.
        Ads.gatherConsentAndInit(this)

        // A share that started the app. Skipped on recreation (rotation, process restore):
        // those photos are already in the restored batch.
        if (savedInstanceState == null) addShared(intent)
        // A share while the app is already open (singleTop delivers it here).
        addOnNewIntentListener { addShared(it) }

        setContent {
            DateStampTheme {
                DateStampApp(pickViewModel, styleViewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        StampJob.uiVisible = true
    }

    override fun onStop() {
        StampJob.uiVisible = false
        super.onStop()
    }

    private fun addShared(intent: Intent?) {
        intent ?: return
        val uris: List<Uri> = when (intent.action) {
            Intent.ACTION_SEND ->
                listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return
        }
        pickViewModel.addFromShare(uris)
    }
}
