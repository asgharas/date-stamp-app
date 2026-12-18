package com.luminalabs.datestamp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import com.luminalabs.datestamp.ui.pick.PickScreen
import com.luminalabs.datestamp.ui.pick.PickViewModel
import com.luminalabs.datestamp.ui.theme.DateStampTheme

class MainActivity : ComponentActivity() {

    private val pickViewModel: PickViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // A share that started the app. Skipped on recreation (rotation, process restore):
        // those photos are already in the restored batch.
        if (savedInstanceState == null) addShared(intent)
        // A share while the app is already open (singleTop delivers it here).
        addOnNewIntentListener { addShared(it) }

        setContent {
            DateStampTheme {
                PickScreen(pickViewModel)
            }
        }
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
