package com.jarvis.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), RecognitionListener {

    private lateinit var texto: TextView
    private lateinit var boton: Button
    private var reconocedor: SpeechRecognizer? = null
    private var voz: TextToSpeech? = null
    private var escuchando = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val capa = LinearLayout(this)
        capa.orientation = LinearLayout.VERTICAL
        capa.setPadding(48, 96, 48, 48)

        texto = TextView(this)
        texto.text = "Jarvis en línea"
        texto.textSize = 24f

        boton = Button(this)
        boton.text = "Empezar a escuchar"
        boton.setOnClickListener { alternar() }

        capa.addView(texto)
        capa.addView(boton)
        setContentView(capa)

        voz = TextToSpeech(this) { estado ->
            if (estado == TextToSpeech.SUCCESS) {
                voz?.language = Locale("es", "ES")
            }
        }
    }

    private fun alternar() {
        if (escuchando) {
            escuchando = false
            reconocedor?.cancel()
            boton.text = "Empezar a escuchar"
            texto.text = "En pausa"
            return
        }
        val permiso = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
        if (permiso != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return
        }
        empezar()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            empezar()
        } else {
            texto.text = "Sin permiso de micrófono"
        }
    }

    private fun empezar() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            texto.text = "Este teléfono no tiene reconocimiento de voz"
            return
        }
        if (reconocedor == null) {
            reconocedor = SpeechRecognizer.createSpeechRecognizer(this)
            reconocedor?.setRecognitionListener(this)
        }
        escuchando = true
        boton.text = "Parar"
        texto.text = "Escuchando… di “Jarvis”"
        escucharOtraVez()
    }

    private fun escucharOtraVez() {
        val intento = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intento.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intento.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
        reconocedor?.startListening(intento)
    }

    private fun decir(frase: String) {
        texto.text = frase
        voz?.speak(frase, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    override fun onResults(results: Bundle?) {
        val lista = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val oido = lista?.firstOrNull() ?: ""
        val minusculas = oido.lowercase(Locale.getDefault())

        if (minusculas.contains("jarvis")) {
            if (minusculas.contains("hora")) {
                val hora = SimpleDateFormat("H:mm", Locale.getDefault()).format(Date())
                decir("Son las $hora")
            } else {
                decir("A sus órdenes")
            }
        } else if (oido.isNotEmpty()) {
            texto.text = "Oí: $oido"
        }

        if (escuchando) {
            handler.postDelayed({ if (escuchando) escucharOtraVez() }, 1500)
        }
    }

    override fun onError(error: Int) {
        if (escuchando) {
            handler.postDelayed({ if (escuchando) escucharOtraVez() }, 1000)
        }
    }

    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    override fun onDestroy() {
        escuchando = false
        reconocedor?.destroy()
        voz?.shutdown()
        super.onDestroy()
    }
}
