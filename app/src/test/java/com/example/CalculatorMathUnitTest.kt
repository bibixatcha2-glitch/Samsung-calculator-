package com.example

import com.example.domain.math.ConversionCategory
import com.example.domain.math.MathEngine
import com.example.domain.math.MathNotesEngine
import com.example.domain.math.UnitConverterEngine
import com.example.domain.math.VoiceMathParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorMathUnitTest {

    @Test
    fun basicAndScientificEvaluationsWork() {
        val div = MathEngine.evaluate("38,670÷50,000") as MathEngine.EvalResult.Success
        assertEquals("0.7734", div.formatted)

        val repeat = MathEngine.evaluateRepeat(15.0, "+", 3.0) as MathEngine.EvalResult.Success
        assertEquals("18", repeat.formatted)

        val sci = MathEngine.evaluate("sin(30) + log10(100)", isRadians = false) as MathEngine.EvalResult.Success
        assertEquals(2.5, sci.value, 1e-9)

        val pct = MathEngine.evaluate("200+10%") as MathEngine.EvalResult.Success
        assertEquals(220.0, pct.value, 1e-9)
    }

    @Test
    fun mathNotesVariablesFractionsAndGraphsWork() {
        val note = """
            a = 1/2
            b = 1/3
            sum = a + b =
            f(x) = x^2 - 4
        """.trimIndent()
        val (results, graphs) = MathNotesEngine.evaluateNotebook(note)
        val sumResult = results.first { it.assignedVariable == "sum" }
        assertEquals("5/6", sumResult.fractionResult)
        assertEquals(1, graphs.size)
        assertEquals("x^2 - 4", graphs.first().expressionBody)
    }

    @Test
    fun voiceParserHandlesUzbekPercentages() {
        val res = VoiceMathParser.parseAndEvaluate("200 ning 15 foizi")
        assertNotNull(res.numericValue)
        assertEquals(30.0, res.numericValue!!, 1e-9)
    }

    @Test
    fun unitConverterHandlesTemperatureAndLength() {
        val tempUnits = UnitConverterEngine.unitsFor(ConversionCategory.TEMPERATURE)
        val c = tempUnits.first { it.code == "C" }
        val f = tempUnits.first { it.code == "F" }
        val converted = UnitConverterEngine.convert(100.0, ConversionCategory.TEMPERATURE, c, f)
        assertTrue(kotlin.math.abs(converted - 212.0) < 1e-6)
    }
}
