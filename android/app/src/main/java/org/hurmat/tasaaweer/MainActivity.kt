package org.hurmat.tasaaweer

import android.app.Activity
import android.app.AlertDialog
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.util.Linkify
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** Setup (turning the service on) and the user's settings. */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var setup: LinearLayout
    private lateinit var status: TextView
    private lateinit var enabled: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }
        setContentView(ScrollView(this).apply { addView(col); fitsSystemWindows = true })

        col.addView(text(getString(R.string.intro), 16f))

        // Shown until the service is turned on.
        setup = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        setup.addView(heading(R.string.setup_title))
        setup.addView(text(getString(R.string.setup_steps)))
        setup.addView(row(
            button(R.string.turn_on) { turnOn() },
            button(R.string.app_info) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
            },
        ))
        col.addView(setup)

        status = text("", 16f).apply { setPadding(0, dp(16), 0, 0) }
        col.addView(status)
        enabled = Switch(this).apply {
            text = getString(R.string.enabled)
            textSize = 18f
            setPadding(0, dp(8), 0, dp(8))
            setOnCheckedChangeListener { _, on -> prefs.enabled = on; refresh() }
        }
        col.addView(enabled)

        col.addView(heading(R.string.mode_title))
        col.addView(choices(
            listOf(R.string.mode_figure to People.Mode.FIGURE, R.string.mode_face to People.Mode.FACE),
            prefs.mode) { prefs.mode = it })

        col.addView(heading(R.string.size_title))
        col.addView(choices(
            listOf(R.string.size_tiny to Prefs.MinSize.TINY, R.string.size_small to Prefs.MinSize.SMALL,
                R.string.size_medium to Prefs.MinSize.MEDIUM),
            prefs.minSize) { prefs.minSize = it })

        col.addView(CheckBox(this).apply {
            text = getString(R.string.closer)
            isChecked = prefs.closer
            setPadding(dp(4), dp(12), 0, dp(12))
            setOnCheckedChangeListener { _, on -> prefs.closer = on }
        })

        col.addView(heading(R.string.tile_title))
        col.addView(text(getString(R.string.tile_text)))
        col.addView(row(button(R.string.add_tile) {
            getSystemService(StatusBarManager::class.java).requestAddTileService(
                ComponentName(this, PauseTile::class.java), getString(R.string.app_name),
                Icon.createWithResource(this, R.drawable.ic_tile), mainExecutor) {}
        }))

        col.addView(heading(R.string.privacy_title))
        col.addView(text(getString(R.string.privacy_text)))
        col.addView(text("").apply {
            autoLinkMask = Linkify.WEB_URLS
            text = getString(R.string.about, appVersion())
            setPadding(0, dp(16), 0, 0)
            alpha = 0.7f
        })
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val on = Prefs.serviceOn(this)
        setup.visibility = if (on) View.GONE else View.VISIBLE
        enabled.isChecked = prefs.enabled
        enabled.isEnabled = on
        status.text = getString(when {
            !on -> R.string.status_off
            prefs.enabled -> R.string.status_on
            else -> R.string.status_paused
        })
    }

    /** Explain what the service sees before sending the user to switch it on. */
    private fun turnOn() {
        if (prefs.disclosureAccepted) return openServiceSettings()
        AlertDialog.Builder(this)
            .setTitle(R.string.disclosure_title)
            .setMessage(R.string.disclosure_text)
            .setPositiveButton(R.string.disclosure_agree) { _, _ ->
                prefs.disclosureAccepted = true
                openServiceSettings()
            }
            .setNegativeButton(R.string.disclosure_decline, null)
            .show()
    }

    private fun openServiceSettings() = startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    private fun appVersion() = packageManager.getPackageInfo(packageName, 0).versionName ?: ""

    // --- small view helpers ---

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(s: CharSequence, size: Float = 15f) = TextView(this).apply {
        text = s
        textSize = size
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun heading(id: Int) = TextView(this).apply {
        text = getString(id)
        textSize = 13f
        isAllCaps = true
        alpha = 0.7f
        setPadding(0, dp(24), 0, dp(4))
    }

    private fun button(id: Int, onClick: () -> Unit) = Button(this).apply {
        text = getString(id)
        setOnClickListener { onClick() }
    }

    private fun row(vararg views: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        for (v in views) addView(v, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            .apply { marginEnd = dp(8) })
    }

    private fun <T> choices(options: List<Pair<Int, T>>, current: T, onPick: (T) -> Unit) = RadioGroup(this).apply {
        for ((label, value) in options) {
            addView(RadioButton(this@MainActivity).apply {
                id = View.generateViewId()
                text = getString(label)
                isChecked = value == current
                setPadding(dp(4), dp(10), 0, dp(10))
                setOnClickListener { onPick(value) }
            })
        }
    }
}
