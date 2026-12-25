package de.drehtuer.nexttimetracker.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat

/** Android's file pickers. They stay open until the test answers. */
class FakePickers : ActivityResultRegistryOwner {
    /** What the pickers were opened with, such as the suggested name. */
    val opened = mutableListOf<Any?>()
    private var request: Int? = null

    override val activityResultRegistry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            opened += input
            request = requestCode
        }
    }

    /** Answers the open picker. Without an [address], the user has left it. To be called on the main thread. */
    fun answer(address: String?) {
        val data = address?.let { Intent().setData(Uri.parse(it)) }
        val result = if (address == null) Activity.RESULT_CANCELED else Activity.RESULT_OK
        activityResultRegistry.dispatchResult(checkNotNull(request) { "no picker is open" }, result, data)
        request = null
    }
}
