package com.example.nanotest   // должно совпадать с пакетом вашего проекта

import android.os.Bundle
import android.os.SystemClock
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model = Generation.getClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val input = EditText(this).apply { setText("Расскажи кратко, как устроен двигатель") }
        val button = Button(this).apply { text = "Спросить Nano" }
        val output = TextView(this).apply { textSize = 16f; setTextIsSelectable(true) }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 160, 40, 80)
            addView(input); addView(button); addView(output)
        }
        setContentView(ScrollView(this).apply { addView(column) })

        button.setOnClickListener {
            button.isEnabled = false
            lifecycleScope.launch {
                try {
                    var status = model.checkStatus()
                    if (status == FeatureStatus.DOWNLOADABLE) {
                        output.text = "Скачиваю модель..."
                        model.download().collect {
                            if (it is DownloadStatus.DownloadFailed) throw it.e
                        }
                        status = model.checkStatus()
                    }
                    if (status != FeatureStatus.AVAILABLE) {
                        output.text = "Nano пока недоступна, статус: $status"
                        return@launch
                    }
                    val name = model.getBaseModelName()
                    val start = SystemClock.elapsedRealtime()
                    var first = 0L
                    val answer = StringBuilder()
                    model.generateContentStream(input.text.toString()).collect { chunk ->
                        if (first == 0L) first = SystemClock.elapsedRealtime() - start
                        answer.append(chunk.candidates[0].text)
                        output.text = answer
                    }
                    val total = SystemClock.elapsedRealtime() - start
                    output.text = "$answer\n\n---\nМодель: $name\n" +
                        "Первые слова: ${first / 1000.0} с\n" +
                        "Всего: ${total / 1000.0} с\nСимволов: ${answer.length}"
                } catch (e: Exception) {
                    output.text = "Ошибка: $e"
                } finally {
                    button.isEnabled = true
                }
            }
        }
    }
}
