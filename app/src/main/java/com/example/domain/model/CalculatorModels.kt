package com.example.domain.model

enum class CalculatorMode(val labelUz: String) {
    BASIC("Oddiy"),
    SCIENTIFIC("Ilmiy"),
    MATH_NOTES("Matematik eslatmalar"),
    CONVERT("Konvertatsiya")
}

data class HistoryItem(
    val id: Long = 0,
    val expression: String,
    val result: String,
    val mode: CalculatorMode = CalculatorMode.BASIC,
    val timestamp: Long = System.currentTimeMillis()
)

data class MathNote(
    val id: Long = 0,
    val title: String,
    val content: String,
    val strokesJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
)
