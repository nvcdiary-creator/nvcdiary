package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

class NepaliSpeechController(
  val listeningIndex: Int,
  val statusMessage: String,
  val toggleListening: (rowIndex: Int) -> Unit,
  val stopListening: () -> Unit,
)

@Composable
fun rememberNepaliSpeechController(
  onResultText: (rowIndex: Int, text: String) -> Unit,
): NepaliSpeechController {
  val context = LocalContext.current
  val currentCallback by rememberUpdatedState(onResultText)

  var listeningIndex by remember { mutableIntStateOf(-1) }
  var pendingIndex by remember { mutableIntStateOf(-1) }
  var statusMessage by remember { mutableStateOf("") }

  val recognizer = remember(context) {
    if (SpeechRecognizer.isRecognitionAvailable(context)) {
      SpeechRecognizer.createSpeechRecognizer(context)
    } else {
      null
    }
  }

  val stopListening = remember(recognizer) {
    {
      try {
        recognizer?.cancel()
      } catch (_: Exception) {
      }
      listeningIndex = -1
      statusMessage = ""
    }
  }

  val startRecognizer = remember(recognizer) {
    { rowIndex: Int ->
      if (recognizer == null) {
        statusMessage = "यो उपकरणमा भ्वाइस इनपुट उपलब्ध छैन। टाइप गर्नुहोस्।"
      } else {
        try {
          recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
              listeningIndex = rowIndex
              statusMessage = "सुन्दै छु… बोल्नुहोस्।"
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
              listeningIndex = -1
              statusMessage = when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "माइक्रोफोन प्रयोग गर्ने अनुमति दिनुहोस्।"
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                  "आवाज बुझ्न सकिएन। फेरि प्रयास गर्नुहोस्।"
                else -> "माइक्रोफोन सुरु हुन सकेन। फेरि प्रयास गर्नुहोस्।"
              }
            }

            override fun onResults(results: Bundle?) {
              val spoken = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
              listeningIndex = -1
              statusMessage = ""
              if (spoken.isNotEmpty()) {
                currentCallback(rowIndex, spoken)
              }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
          })

          val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ne-NP")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ne-NP")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
          }
          recognizer.startListening(intent)
          listeningIndex = rowIndex
          statusMessage = "सुन्दै छु… बोल्नुहोस्।"
        } catch (_: Exception) {
          listeningIndex = -1
          statusMessage = "माइक्रोफोन सुरु हुन सकेन।"
        }
      }
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted && pendingIndex >= 0) {
      val idx = pendingIndex
      pendingIndex = -1
      startRecognizer(idx)
    } else {
      pendingIndex = -1
      statusMessage = "माइक्रोफोन प्रयोग गर्ने अनुमति दिनुहोस्।"
    }
  }

  DisposableEffect(recognizer) {
    onDispose {
      try {
        recognizer?.destroy()
      } catch (_: Exception) {
      }
    }
  }

  val toggleListening: (Int) -> Unit = { rowIndex ->
    if (listeningIndex == rowIndex) {
      stopListening()
    } else {
      stopListening()
      val hasPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO,
      ) == PackageManager.PERMISSION_GRANTED
      if (hasPermission) {
        startRecognizer(rowIndex)
      } else {
        pendingIndex = rowIndex
        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      }
    }
  }

  return NepaliSpeechController(
    listeningIndex = listeningIndex,
    statusMessage = statusMessage,
    toggleListening = toggleListening,
    stopListening = stopListening,
  )
}
