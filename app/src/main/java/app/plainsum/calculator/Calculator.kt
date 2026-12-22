package app.plainsum.calculator

enum class Action { Clear, Delete, Left, Right, Equals, Angle, Second }

data class HistoryEntry(val expression: String, val result: String)

/** Everything the calculator remembers. Each key press returns a new state. */
data class Calculator(
    val tokens: List<String> = emptyList(),
    val cursor: Int = 0,
    val degrees: Boolean = true,
    val second: Boolean = false,
    val ans: Double = 0.0,
    val result: String? = null,
    val error: CalcError? = null,
    val history: List<HistoryEntry> = emptyList(),
) {
    val expression: String get() = tokens.joinToString("")

    /** The answer so far, once there is something to work out. */
    val preview: String?
        get() {
            if (result != null || error != null || tokens.all { it.isDigitOrPoint() }) return null
            return try {
                formatNumber(evaluate(expression, degrees, ans))
            } catch (_: CalcException) {
                null
            }
        }

    fun insert(token: String): Calculator {
        val base = when {
            result == null -> this
            token in continuesFromAnswer -> copy(tokens = listOf("Ans"), cursor = 1)
            else -> copy(tokens = emptyList(), cursor = 0)
        }.editing()
        if (base.tokens.size >= MAX_TOKENS) return base
        return base.copy(
            tokens = base.tokens.take(base.cursor) + token + base.tokens.drop(base.cursor),
            cursor = base.cursor + 1,
        )
    }

    fun press(action: Action): Calculator = when (action) {
        Action.Clear -> copy(tokens = emptyList(), cursor = 0).editing()
        Action.Delete -> if (cursor == 0) editing() else {
            copy(tokens = tokens.take(cursor - 1) + tokens.drop(cursor), cursor = cursor - 1).editing()
        }
        Action.Left -> copy(cursor = maxOf(0, cursor - 1)).editing()
        Action.Right -> copy(cursor = minOf(tokens.size, cursor + 1)).editing()
        Action.Angle -> copy(degrees = !degrees).editing()
        Action.Second -> copy(second = !second)
        Action.Equals -> solve()
    }

    private fun solve(): Calculator {
        if (tokens.isEmpty() || result != null) return this
        return try {
            val value = evaluate(expression, degrees, ans)
            val text = formatNumber(value)
            copy(
                cursor = tokens.size,
                second = false,
                ans = value,
                result = text,
                error = null,
                history = (listOf(HistoryEntry(expression, text)) + history).take(MAX_HISTORY),
            )
        } catch (e: CalcException) {
            copy(second = false, error = e.error)
        }
    }

    private fun editing() = copy(second = false, result = null, error = null)

    /** Puts an earlier answer in at the cursor, bracketed where it would otherwise run into its neighbour. */
    fun recall(entry: HistoryEntry): Calculator {
        val previous = if (result == null) tokens.getOrNull(cursor - 1) else null
        val needsBrackets = previous != null && (previous.last().let { it.isDigit() || it == '.' } || entry.result.startsWith("−"))
        return insert(if (needsBrackets) "(${entry.result})" else entry.result)
    }

    fun clearHistory(): Calculator = copy(history = emptyList())

    /** One field per line. Unit separators split lists, since no key can type one. */
    fun encode(): String = listOf(
        cursor, degrees, second, ans, result.orEmpty(), error?.name.orEmpty(),
        tokens.joinToString(SEPARATOR),
        history.joinToString(SEPARATOR) { it.expression + SEPARATOR + it.result },
    ).joinToString("\n")

    companion object {
        private const val MAX_TOKENS = 200
        private const val MAX_HISTORY = 50
        private const val SEPARATOR = "\u001F"
        private val continuesFromAnswer = setOf("+", "−", "×", "÷", "^", "²", "⁻¹", "!", "%")

        private fun String.isDigitOrPoint() = length == 1 && (this[0].isDigit() || this == ".")
        private fun String.parts() = if (isEmpty()) emptyList() else split(SEPARATOR)

        fun decode(text: String?): Calculator = try {
            val fields = text.orEmpty().split("\n")
            val tokens = fields[6].parts()
            Calculator(
                tokens = tokens,
                cursor = fields[0].toInt().coerceIn(0, tokens.size),
                degrees = fields[1].toBooleanStrict(),
                second = fields[2].toBooleanStrict(),
                ans = fields[3].toDouble(),
                result = fields[4].ifEmpty { null },
                error = fields[5].ifEmpty { null }?.let(CalcError::valueOf),
                history = fields[7].parts().chunked(2) { HistoryEntry(it[0], it[1]) },
            )
        } catch (_: RuntimeException) {
            Calculator()
        }
    }
}
