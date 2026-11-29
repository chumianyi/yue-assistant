package com.yue.assistant.capability

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.nfc.Tag
import android.os.Build
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NfcReceiver : BroadcastReceiver() {
    @Inject lateinit var nfcManager: NfcManager

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            intent.getParcelableExtra("android.nfc.extra.TAG", Tag::class.java)
        else @Suppress("DEPRECATION") intent.getParcelableExtra("android.nfc.extra.TAG")
        if (tag != null) {
            CoroutineScope(Dispatchers.IO).launch {
                nfcManager.handleTag(tag)
                pending.finish()
            }
        } else pending.finish()
    }
}
