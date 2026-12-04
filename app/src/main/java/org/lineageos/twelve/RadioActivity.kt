/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve

import android.hardware.radio.ProgramSelector
import android.hardware.radio.RadioManager
import android.hardware.radio.RadioMetadata
import android.hardware.radio.RadioTuner
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.exp

/**
 * Proof of concept broadcast radio player: tunes through [RadioManager] and plays audio
 * through the audio HAL's FM loopback, like FM2 does.
 */
class RadioActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var frequencyTextView: TextView
    private lateinit var rdsTextView: TextView

    private var tuner: RadioTuner? = null

    private val tunerCallback = object : RadioTuner.Callback() {
        override fun onProgramInfoChanged(info: RadioManager.ProgramInfo) {
            val frequency = info.selector.primaryId.value
            frequencyTextView.text = String.format("%.1f MHz", frequency / 1000.0)

            val metadata = info.metadata
            rdsTextView.text = listOfNotNull(
                metadata?.getString(RadioMetadata.METADATA_KEY_RDS_PS),
                metadata?.getString(RadioMetadata.METADATA_KEY_RDS_RT),
            ).joinToString("\n")
        }

        override fun onTuneFailed(result: Int, selector: ProgramSelector?) {
            Log.e(LOG_TAG, "Tune failed: $result")
        }

        override fun onError(status: Int) {
            Log.e(LOG_TAG, "Tuner error: $status")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        frequencyTextView = TextView(this).apply { textSize = 32f }
        rdsTextView = TextView(this)

        fun button(text: String, onClick: () -> Unit) = Button(this).apply {
            this.text = text
            setOnClickListener { onClick() }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            addView(frequencyTextView)
            addView(rdsTextView)
            addView(LinearLayout(context).apply {
                addView(button("<<") { tuner?.seek(RadioTuner.DIRECTION_DOWN, false) })
                addView(button("<") { tuner?.step(RadioTuner.DIRECTION_DOWN, false) })
                addView(button(">") { tuner?.step(RadioTuner.DIRECTION_UP, false) })
                addView(button(">>") { tuner?.seek(RadioTuner.DIRECTION_UP, false) })
            })
        })
    }

    override fun onStart() {
        super.onStart()
        openTuner()
        if (tuner != null) {
            startAudio()
        }
    }

    override fun onStop() {
        stopAudio()
        tuner?.close()
        tuner = null
        super.onStop()
    }

    private fun openTuner() {
        val radioManager = getSystemService(RadioManager::class.java) ?: run {
            frequencyTextView.text = "No radio service"
            return
        }

        val modules = ArrayList<RadioManager.ModuleProperties>()
        if (radioManager.listModules(modules) != RadioManager.STATUS_OK || modules.isEmpty()) {
            frequencyTextView.text = "No radio modules"
            return
        }

        val module = modules.first()
        val fmBand = module.bands.filterIsInstance<RadioManager.FmBandDescriptor>().firstOrNull()
        if (fmBand == null) {
            frequencyTextView.text = "No FM band"
            return
        }

        tuner = try {
            radioManager.openTuner(
                module.id, RadioManager.FmBandConfig.Builder(fmBand).build(), true, tunerCallback,
                handler
            )
        } catch (e: RuntimeException) {
            Log.e(LOG_TAG, "Failed to open tuner", e)
            null
        }
        if (tuner == null) {
            frequencyTextView.text = "Failed to open tuner"
        }
    }

    private val audioManager by lazy { getSystemService(AudioManager::class.java) }

    private var audioDevice: Int? = null

    /**
     * Uses the audio HAL's FM hardware loopback (FM chip straight to the output), like FM2.
     */
    private fun startAudio() {
        if (audioDevice != null) return

        val headphones = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        val device = if (headphones) {
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        } else {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        }

        val index = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val db = audioManager.getStreamVolumeDb(AudioManager.STREAM_MUSIC, index, device)
        audioManager.setParameters("fm_volume=${exp(db * 0.115129f)}")
        audioManager.setParameters("handle_fm=${device or DEVICE_OUT_FM}")
        audioDevice = device
    }

    private fun stopAudio() {
        val device = audioDevice ?: return
        audioDevice = null
        // Same as FM2: the device without the FM bit tears the loopback down.
        audioManager.setParameters("handle_fm=$device")
    }

    companion object {
        private const val LOG_TAG = "TwelveRadio"
        private const val DEVICE_OUT_FM = 0x100000
    }
}
