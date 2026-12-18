package com.example.domain.math

import java.util.Locale

object VoiceMathParser {

    data class VoiceResult(
        val spokenQuery: String,
        val expression: String,
        val resultText: String,
        val numericValue: Double?
    )

    fun parseAndEvaluate(spoken: String): VoiceResult {
        val raw = spoken.trim()
        val lower = raw.lowercase(Locale.US)
            .replace("‘", "'")
            .replace("’", "'")
            .replace(",", ".")

        // Pattern 1: "200 ning 15 foizi" or "200 dan 15 foiz"
        val uzPercentOf = Regex("""(\d+(?:\.\d+)?)\s*(?:ning|dan)\s*(\d+(?:\.\d+)?)\s*(?:foizi|foiz|%)""")
            .find(lower)
        if (uzPercentOf != null) {
            val base = uzPercentOf.groupValues[1]
            val pct = uzPercentOf.groupValues[2]
            val expr = "$base×$pct%"
            return evalAndBuild(raw, expr)
        }

        // Pattern 2: "15% of 200" or "15 percent of 200"
        val enPercentOf = Regex("""(\d+(?:\.\d+)?)\s*(?:%|percent)\s*(?:of)\s*(\d+(?:\.\d+)?)""")
            .find(lower)
        if (enPercentOf != null) {
            val pct = enPercentOf.groupValues[1]
            val base = enPercentOf.groupValues[2]
            val expr = "$base×$pct%"
            return evalAndBuild(raw, expr)
        }

        // Pattern 3: "500 ga 20 foiz qo'sh" / "500 dan 20 foiz ayir"
        val uzAddSubPercent = Regex("""(\d+(?:\.\d+)?)\s*(?:ga|dan)\s*(\d+(?:\.\d+)?)\s*(?:foiz|%)\s*(qo'sh|qosh|plus|ayir|minus|chegir)""")
            .find(lower)
        if (uzAddSubPercent != null) {
            val base = uzAddSubPercent.groupValues[1]
            val pct = uzAddSubPercent.groupValues[2]
            val action = uzAddSubPercent.groupValues[3]
            val op = if (action.startsWith("ay") || action == "minus" || action.startsWith("che")) "−" else "+"
            val expr = "$base$op$pct%"
            return evalAndBuild(raw, expr)
        }

        // Pattern 4: "144 kvadrat ildiz" / "kvadrat ildiz 144"
        val uzSqrt = Regex("""(?:kvadrat ildiz(?:i)?|ildiz(?:i)?|sqrt)\s*(\d+(?:\.\d+)?)|(\d+(?:\.\d+)?)\s*(?:ning\s*)?(?:kvadrat ildiz(?:i)?|ildizi)""")
            .find(lower)
        if (uzSqrt != null) {
            val num = uzSqrt.groupValues[1].ifEmpty { uzSqrt.groupValues[2] }
            val expr = "√($num)"
            return evalAndBuild(raw, expr)
        }

        // General natural-language word replacement
        var expr = lower
            .replace(Regex("""\bqo'sh(?:ish|ilgan)?\b|\bqosh(?:ish|ilgan)?\b|\bplus\b"""), "+")
            .replace(Regex("""\bayir(?:ish|ilgan)?\b|\bminus\b"""), "−")
            .replace(Regex("""\bko'paytir(?:ish|ilgan)?\b|\bkopaytir(?:ish|ilgan)?\b|\btimes\b|\bmultiplied by\b"""), "×")
            .replace(Regex("""\bbo'l(?:ish|ingan)?\b|\bbol(?:ish|ingan)?\b|\bdivided by\b"""), "÷")
            .replace(Regex("""\bdaraja(?:si)?\b|\bpower\b"""), "^")
            .replace(Regex("""\bfoiz(?:i)?\b|\bpercent\b"""), "%")
            .replace(Regex("""\bpi\b"""), "π")
            .replace(Regex("""[^0-9+\-*/×÷−^%.()a-zπ]"""), "")

        if (expr.isEmpty()) {
            return VoiceResult(raw, raw, "Ifoda tushunilmadi", null)
        }
        return evalAndBuild(raw, expr)
    }

    private fun evalAndBuild(raw: String, expr: String): VoiceResult {
        return when (val res = MathEngine.evaluate(expr)) {
            is MathEngine.EvalResult.Success -> VoiceResult(
                spokenQuery = raw,
                expression = expr,
                resultText = res.formatted,
                numericValue = res.value
            )
            is MathEngine.EvalResult.Error -> VoiceResult(
                spokenQuery = raw,
                expression = expr,
                resultText = res.message,
                numericValue = null
            )
        }
    }
}
