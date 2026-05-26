package com.poemas.app.ui

data class GrammarAdvice(
    val hints: List<String>,
    val correctedText: String
)

object PoemGrammarHelper {

    fun analyzeAndCorrect(poemBody: String): GrammarAdvice {
        if (poemBody.isBlank()) return GrammarAdvice(emptyList(), poemBody)

        val lines = poemBody.split("\n").toMutableList()
        val hints = mutableListOf<String>()

        for (index in lines.indices) {
            val line = lines[index]
            if (line.isBlank() || line.firstOrNull()?.isLetter() != true) continue
            if (index == 0) continue

            val prevLine = lines[index - 1].trimEnd()
            if (prevLine.isBlank()) continue

            val first = line.first()
            val rest = line.drop(1)
            val expectedUpper = prevLine.endsWith(".") || prevLine.endsWith("!") || prevLine.endsWith("?")
            val expectedLower = prevLine.endsWith(",") || prevLine.endsWith(";") || prevLine.endsWith(":")

            if (expectedUpper && first.isLowerCase()) {
                lines[index] = first.uppercaseChar() + rest
                hints += "Línea ${index + 1}: ajustada a mayúscula por cierre con punto/signo."
            } else if ((expectedLower || !expectedUpper) && first.isUpperCase()) {
                lines[index] = first.lowercaseChar() + rest
                hints += "Línea ${index + 1}: ajustada a minúscula para continuidad poética."
            }

            if (prevLine.lastOrNull()?.isLetter() == true) {
                hints += "Línea ${index}: la línea anterior podría requerir signo de puntuación."
            }
        }

        return GrammarAdvice(hints = hints.distinct(), correctedText = lines.joinToString("\n"))
    }
}
