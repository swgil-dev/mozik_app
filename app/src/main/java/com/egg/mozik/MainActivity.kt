package com.egg.mozik

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvTimer: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnRecord: ImageButton
    private lateinit var rvRecordings: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var waveformView: WaveformView
    private lateinit var adapter: RecordingAdapter
    private lateinit var mediaRecorder: MediaRecorder

    private var mediaPlayer: MediaPlayer? = null

    private var isRecording = false
    private var currentFile: File? = null
    private var secondsElapsed = 0
    private val handler = Handler(Looper.getMainLooper())

    private val timerRunnable = object : Runnable {
        override fun run() {
            secondsElapsed++
            val minutes = secondsElapsed / 60
            val seconds = secondsElapsed % 60
            tvTimer.text = String.format("%02d:%02d", minutes, seconds)
            handler.postDelayed(this, 1000)
        }
    }

    private val updateWaveform = object : Runnable {
        override fun run() {

            if (isRecording) {

                try {
                    val amplitude = mediaRecorder.maxAmplitude
                    waveformView.addAmplitude(amplitude)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                handler.postDelayed(this, 50)
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = getString(R.string.app_name)

        tvTimer = findViewById(R.id.tvTimer)
        tvStatus = findViewById(R.id.tvStatus)
        btnRecord = findViewById(R.id.btnRecord)
        rvRecordings = findViewById(R.id.rvRecordings)
        tvEmpty = findViewById(R.id.tvEmpty)

        waveformView = findViewById(R.id.waveformView)

        adapter = RecordingAdapter(mutableListOf()) { file ->
            playRecording(file)
        }
        rvRecordings.layoutManager = LinearLayoutManager(this)
        rvRecordings.adapter = adapter

        btnRecord.setOnClickListener {
            if (isRecording) stopRecording() else checkPermissionAndRecord()
        }

        loadRecordings()
    }

    private fun checkPermissionAndRecord() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), RC_AUDIO)
        } else {
            startRecording()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == RC_AUDIO &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startRecording()
        } else {
            Toast.makeText(this, getString(R.string.permission_denied), Toast.LENGTH_SHORT).show()
        }
    }

    private fun startRecording() {
        val dir = getExternalFilesDir(null) ?: filesDir
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        currentFile = File(dir, "REC_$timestamp.m4a")

        mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        mediaRecorder?.run {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(currentFile!!.absolutePath)
            prepare()
            start()
        }

        isRecording = true
        secondsElapsed = 0
        tvTimer.text = "00:00"
        tvStatus.text = getString(R.string.recording)
        btnRecord.setImageResource(R.drawable.ic_stop)
        handler.postDelayed(timerRunnable, 1000)
        handler.post(updateWaveform)
    }

    private fun stopRecording() {
        mediaRecorder?.run {
            stop()
            release()
        }

        isRecording = false
        handler.removeCallbacks(timerRunnable)

        tvStatus.text = getString(R.string.tap_to_record)
        btnRecord.setImageResource(R.drawable.ic_mic)
        loadRecordings()
    }

    private fun playRecording(file: File) {
        if (adapter.playingFile == file) {
            stopPlayback()
            return
        }
        stopPlayback()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
            start()
            setOnCompletionListener { stopPlayback() }
        }
        adapter.playingFile = file
        adapter.notifyDataSetChanged()
    }

    private fun stopPlayback() {
        mediaPlayer?.run {
            stop()
            release()
        }
        mediaPlayer = null
        adapter.playingFile = null
        adapter.notifyDataSetChanged()
    }

    private fun loadRecordings() {
        val dir = getExternalFilesDir(null) ?: filesDir
        val files = dir.listFiles { f -> f.extension == "m4a" }
            ?.sortedByDescending { it.lastModified() }
            ?.toMutableList() ?: mutableListOf()

        adapter.updateList(files)
        tvEmpty.visibility = if (files.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isRecording) stopRecording()
        stopPlayback()
        handler.removeCallbacks(timerRunnable)
    }

    companion object {
        private const val RC_AUDIO = 100
    }
}
