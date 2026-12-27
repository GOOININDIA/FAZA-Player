package com.example.extra.engine

import com.example.extra.model.CellCoord
import com.example.extra.model.ExtraSheet
import java.util.Locale
import kotlin.math.abs

/**
 * Offline spreadsheet formula evaluator supporting:
 * - SUM, AVERAGE, MIN, MAX, COUNT over cell references, ranges (A1:B5), and literals
 * - Basic arithmetic expressions (+, -, *, /, parentheses) with cell references
 */
object FormulaEvaluator {

    private val CELL_REF_REGEX = Regex("""\$?([A-Za-z]+)\$?(\d+)""")
    private val FUNC_REGEX = Regex("""([A-Za-z]+)\(([^()]*)\)""")

    fun columnIndexToLabel(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    fun labelToColumnIndex(label: String): Int {
        var result = 0
        for (ch in label.uppercase(Locale.US)) {
            if (ch !in 'A'..'Z') return -1
            result = result * 26 + (ch - 'A' + 1)
        }
        return result - 1
    }

    fun parseCellRef(ref: String): CellCoord? {
        val m = CELL_REF_REGEX.matchEntire(ref.trim()) ?: return null
        val col = labelToColumnIndex(m.groupValues[1])
        val row = m.groupValues[2].toIntOrNull()?.minus(1) ?: return null
        if (col < 0 || row < 0) return null
        return CellCoord(row, col)
    }

    fun cellRefLabel(row: Int, col: Int): String = "${columnIndexToLabel(col)}${row + 1}"

    fun displayValue(
        sheet: ExtraSheet,
        row: Int,
        col: Int,
        visited: MutableSet<CellCoord> = mutableSetOf()
    ): String {
        val raw = sheet.cellAt(row, col).rawValue
        if (!raw.trimStart().startsWith("=")) return raw
        val coord = CellCoord(row, col)
        if (!visited.add(coord)) return "#CYCLE!"
        return try {
            evaluateFormula(sheet, raw, visited)
        } finally {
            visited.remove(coord)
        }
    }

    fun evaluateFormula(
        sheet: ExtraSheet,
        formula: String,
        visited: MutableSet<CellCoord> = mutableSetOf()
    ): String {
        val trimmed = formula.trim()
        if (!trimmed.startsWith("=")) return trimmed
        var expr = trimmed.removePrefix("=").trim()
        if (expr.isEmpty()) return ""

        return try {
            // Resolve innermost functions first (supports nesting like =SUM(A1:A3)+AVERAGE(B1:B3))
            var safety = 0
            while (safety++ < 20) {
                val match = FUNC_REGEX.find(expr) ?: break
                val name = match.groupValues[1].uppercase(Locale.US)
                val argsRaw = match.groupValues[2]
                val funcResult = evaluateFunction(sheet, name, argsRaw, visited)
                if (funcResult.startsWith("#")) return funcResult
                expr = expr.replaceRange(match.range, funcResult)
            }

            // Replace remaining cell references with numeric values
            var refError = false
            expr = CELL_REF_REGEX.replace(expr) { m ->
                val coord = parseCellRef(m.value)
                if (coord == null) {
                    refError = true
                    "0"
                } else {
                    val num = resolveNumericValue(sheet, coord.row, coord.col, visited) ?: 0.0
                    num.toString()
                }
            }
            if (refError) return "#REF!"

            val value = ArithmeticParser(expr).parse()
            formatNumber(value)
        } catch (_: ArithmeticException) {
            "#DIV/0!"
        } catch (_: Exception) {
            "#ERR"
        }
    }

    private fun evaluateFunction(
        sheet: ExtraSheet,
        name: String,
        argsRaw: String,
        visited: MutableSet<CellCoord>
    ): String {
        val args = argsRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val values = mutableListOf<Double>()

        for (arg in args) {
            if (arg.contains(':')) {
                val parts = arg.split(':').map { it.trim() }
                if (parts.size != 2) return "#REF!"
                val start = parseCellRef(parts[0]) ?: return "#REF!"
                val end = parseCellRef(parts[1]) ?: return "#REF!"
                val r1 = minOf(start.row, end.row)
                val r2 = maxOf(start.row, end.row)
                val c1 = minOf(start.col, end.col)
                val c2 = maxOf(start.col, end.col)
                if ((r2 - r1 + 1) * (c2 - c1 + 1) > 10_000) return "#ERR"
                for (r in r1..r2) {
                    for (c in c1..c2) {
                        val coord = CellCoord(r, c)
                        if (visited.contains(coord)) return "#CYCLE!"
                        resolveNumericValue(sheet, r, c, visited)?.let { values.add(it) }
                    }
                }
            } else {
                val coord = parseCellRef(arg)
                if (coord != null) {
                    if (visited.contains(coord)) return "#CYCLE!"
                    resolveNumericValue(sheet, coord.row, coord.col, visited)?.let { values.add(it) }
                } else {
                    arg.toDoubleOrNull()?.let { values.add(it) }
                }
            }
        }

        val result = when (name) {
            "SUM" -> values.sum()
            "AVERAGE", "AVG" -> {
                if (values.isEmpty()) return "#DIV/0!"
                values.average()
            }
            "MIN" -> values.minOrNull() ?: 0.0
            "MAX" -> values.maxOrNull() ?: 0.0
            "COUNT" -> values.size.toDouble()
            else -> return "#NAME?"
        }
        return formatNumber(result)
    }

    private fun resolveNumericValue(
        sheet: ExtraSheet,
        row: Int,
        col: Int,
        visited: MutableSet<CellCoord>
    ): Double? {
        val raw = sheet.cellAt(row, col).rawValue.trim()
        if (raw.isEmpty()) return null
        val text = if (raw.startsWith("=")) {
            displayValue(sheet, row, col, visited)
        } else {
            raw
        }
        val cleaned = text.replace(",", "").replace("$", "").replace("₹", "").replace("€", "").trim()
        return cleaned.toDoubleOrNull()
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "#DIV/0!"
        val roundedLong = value.toLong()
        return if (abs(value - roundedLong.toDouble()) < 1e-9 && abs(value) < 1e15) {
            roundedLong.toString()
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    private class ArithmeticParser(private val input: String) {
        private var pos = 0

        fun parse(): Double {
            val value = parseExpression()
            skipWhitespace()
            if (pos < input.length) {
                throw IllegalArgumentException("Unexpected token at $pos")
            }
            return value
        }

        private fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                skipWhitespace()
                left = when {
                    match('+') -> left + parseTerm()
                    match('-') -> left - parseTerm()
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (true) {
                skipWhitespace()
                left = when {
                    match('*') -> left * parseFactor()
                    match('/') -> {
                        val right = parseFactor()
                        if (abs(right) < 1e-12) throw ArithmeticException("Division by zero")
                        left / right
                    }
                    else -> return left
                }
            }
        }

        private fun parseFactor(): Double {
            skipWhitespace()
            if (match('+')) return parseFactor()
            if (match('-')) return -parseFactor()
            if (match('(')) {
                val value = parseExpression()
                skipWhitespace()
                if (!match(')')) throw IllegalArgumentException("Missing closing parenthesis")
                return value
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                pos++
            }
            if (start == pos) throw IllegalArgumentException("Expected number at $pos")
            return input.substring(start, pos).toDouble()
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun match(ch: Char): Boolean {
            if (pos < input.length && input[pos] == ch) {
                pos++
                return true
            }
            return false
        }
    }
}
