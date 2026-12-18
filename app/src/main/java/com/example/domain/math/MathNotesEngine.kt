package com.example.domain.math

data class MathNoteLineResult(
    val lineIndex: Int,
    val rawLine: String,
    val assignedVariable: String? = null,
    val evaluatedValue: Double? = null,
    val formattedResult: String? = null,
    val fractionResult: String? = null,
    val graphFunction: GraphFunction? = null,
    val error: String? = null
)

data class GraphFunction(
    val label: String,
    val expressionBody: String,
    val variablesSnapshot: Map<String, Double>
)

object MathNotesEngine {

    fun evaluateNotebook(text: String, isRadians: Boolean = false): Pair<List<MathNoteLineResult>, List<GraphFunction>> {
        val lines = text.lines()
        val variables = mutableMapOf<String, Double>()
        val results = mutableListOf<MathNoteLineResult>()
        val graphs = mutableListOf<GraphFunction>()

        for ((idx, line) in lines.withIndex()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                results.add(MathNoteLineResult(idx, line))
                continue
            }

            // Detect graph equation: y = ... or f(x) = ... or g(x) = ...
            val graphMatch = Regex("""^(?:y|[a-zA-Z]\(x\))\s*=\s*(.+)$""").find(trimmed)
            if (graphMatch != null) {
                val body = graphMatch.groupValues[1].trim()
                if (body.isNotEmpty() && containsXVariable(body)) {
                    val fn = GraphFunction(
                        label = trimmed,
                        expressionBody = body,
                        variablesSnapshot = variables.toMap()
                    )
                    graphs.add(fn)
                    results.add(
                        MathNoteLineResult(
                            lineIndex = idx,
                            rawLine = line,
                            graphFunction = fn
                        )
                    )
                    continue
                }
            }

            // Detect variable assignment: name = expr (without trailing =)
            val assignMatch = Regex("""^([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*(.+?)\s*=?\s*$""").find(trimmed)
            if (assignMatch != null) {
                val varName = assignMatch.groupValues[1]
                val expr = assignMatch.groupValues[2]
                when (val eval = MathEngine.evaluate(expr, isRadians, variables)) {
                    is MathEngine.EvalResult.Success -> {
                        variables[varName] = eval.value
                        results.add(
                            MathNoteLineResult(
                                lineIndex = idx,
                                rawLine = line,
                                assignedVariable = varName,
                                evaluatedValue = eval.value,
                                formattedResult = eval.formatted,
                                fractionResult = eval.fraction
                            )
                        )
                    }
                    is MathEngine.EvalResult.Error -> {
                        results.add(
                            MathNoteLineResult(
                                lineIndex = idx,
                                rawLine = line,
                                assignedVariable = varName,
                                error = eval.message
                            )
                        )
                    }
                }
                continue
            }

            // Evaluate expression line (either ending with '=' or standalone math expression)
            val exprToEval = if (trimmed.endsWith("=")) {
                trimmed.dropLast(1).trim()
            } else {
                trimmed
            }

            // Only evaluate if it looks mathematical (contains digit, operator, or known variable)
            val looksMath = exprToEval.any { it.isDigit() || it in "+-*/×÷^%√()" } ||
                variables.keys.any { Regex("""\b$it\b""").containsMatchIn(exprToEval) }

            if (!looksMath || exprToEval.isEmpty()) {
                results.add(MathNoteLineResult(idx, line))
                continue
            }

            when (val eval = MathEngine.evaluate(exprToEval, isRadians, variables)) {
                is MathEngine.EvalResult.Success -> {
                    results.add(
                        MathNoteLineResult(
                            lineIndex = idx,
                            rawLine = line,
                            evaluatedValue = eval.value,
                            formattedResult = eval.formatted,
                            fractionResult = eval.fraction
                        )
                    )
                }
                is MathEngine.EvalResult.Error -> {
                    if (trimmed.endsWith("=")) {
                        results.add(
                            MathNoteLineResult(
                                lineIndex = idx,
                                rawLine = line,
                                error = eval.message
                            )
                        )
                    } else {
                        results.add(MathNoteLineResult(idx, line))
                    }
                }
            }
        }

        return results to graphs
    }

    private fun containsXVariable(body: String): Boolean {
        val cleaned = body.replace(Regex("""\b(exp)\b"""), "")
        return Regex("""\bx\b|(?<=\d)x\b|\bx(?=\d|\^)""").containsMatchIn(cleaned)
    }
}
