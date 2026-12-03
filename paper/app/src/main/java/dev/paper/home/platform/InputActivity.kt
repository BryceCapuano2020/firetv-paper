package dev.paper.home.platform

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvView
import android.os.Bundle
import android.view.View

class InputActivity : Activity() {

    private lateinit var tvView: TvView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tvView = TvView(this).apply { setCallback(KeepScreenOnWhileVideoPlays(this)) }
        setContentView(tvView)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        val inputId = intent.getStringExtra(EXTRA_INPUT_ID) ?: return finish()
        tvView.tune(inputId, TvContract.buildChannelUriForPassthroughInput(inputId))
    }

    override fun onStop() {
        super.onStop()
        tvView.reset()
    }

    companion object {
        private const val EXTRA_INPUT_ID = "inputId"

        fun intent(context: Context, inputId: String): Intent =
            Intent(context, InputActivity::class.java).putExtra(EXTRA_INPUT_ID, inputId)
    }
}

private class KeepScreenOnWhileVideoPlays(private val screen: View) : TvView.TvInputCallback() {
    override fun onVideoAvailable(inputId: String) {
        screen.keepScreenOn = true
    }

    override fun onVideoUnavailable(inputId: String, reason: Int) {
        screen.keepScreenOn = false
    }
}
