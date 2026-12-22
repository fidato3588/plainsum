package app.plainsum.calculator

enum class Kind { Number, Function, Control, Operator }

/** A key either types [token] or performs [action]. [second] replaces it after the 2nd key. */
class Key(
    val label: String,
    val spoken: String,
    val kind: Kind,
    val token: String? = null,
    val action: Action? = null,
    val second: Key? = null,
)

private fun number(digit: String) = Key(digit, digit, Kind.Number, digit)
private fun operator(symbol: String, spoken: String) = Key(symbol, spoken, Kind.Operator, symbol)
private fun control(label: String, spoken: String, action: Action) = Key(label, spoken, Kind.Control, action = action)
private fun function(label: String, spoken: String, token: String, second: Key? = null) =
    Key(label, spoken, Kind.Function, token, second = second)

/** The history key has neither token nor action: the screen handles it. */
val historyKey = Key("History", "history", Kind.Control)

val controlRow = listOf(
    control("2nd", "second functions", Action.Second),
    control("Deg/Rad", "switch degrees and radians", Action.Angle),
    control("←", "move left", Action.Left),
    control("→", "move right", Action.Right),
    historyKey,
)

val functionRows = listOf(
    listOf(
        function("sin", "sine", "sin(", function("sin⁻¹", "inverse sine", "sin⁻¹(")),
        function("cos", "cosine", "cos(", function("cos⁻¹", "inverse cosine", "cos⁻¹(")),
        function("tan", "tangent", "tan(", function("tan⁻¹", "inverse tangent", "tan⁻¹(")),
        function("ln", "natural log", "ln(", function("eˣ", "e to the power", "e^")),
        function("log", "log base 10", "log(", function("10ˣ", "10 to the power", "10^")),
    ),
    listOf(
        function("x²", "squared", "²", function("sinh", "hyperbolic sine", "sinh(")),
        function("xʸ", "to the power", "^", function("cosh", "hyperbolic cosine", "cosh(")),
        function("√", "square root", "√(", function("tanh", "hyperbolic tangent", "tanh(")),
        function("x⁻¹", "reciprocal", "⁻¹", function("∛", "cube root", "∛(")),
        function("n!", "factorial", "!", function("|x|", "absolute value", "abs(")),
    ),
    listOf(
        function("(", "open bracket", "("),
        function(")", "close bracket", ")"),
        function("π", "pi", "π"),
        function("e", "Euler's number", "e"),
        function("×10ˣ", "times 10 to the power", "E"),
    ),
)

val numberRows = listOf(
    listOf(number("7"), number("8"), number("9"), control("Del", "delete", Action.Delete), control("AC", "clear", Action.Clear)),
    listOf(number("4"), number("5"), number("6"), operator("×", "times"), operator("÷", "divide")),
    listOf(number("1"), number("2"), number("3"), operator("+", "plus"), operator("−", "minus")),
    listOf(
        number("0"),
        Key(".", "point", Kind.Number, "."),
        Key("%", "percent", Kind.Function, "%"),
        Key("Ans", "last answer", Kind.Function, "Ans"),
        Key("=", "equals", Kind.Operator, action = Action.Equals),
    ),
)

val allKeys: List<Key> = (listOf(controlRow) + functionRows + numberRows).flatten()
