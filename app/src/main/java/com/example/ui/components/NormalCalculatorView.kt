package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

private enum class CalcKeyType {
    DIGIT, OPERATOR, ACTION, EQUALS
}

private data class CalcKey(
    val label: String,
    val type: CalcKeyType,
    val tag: String
)

private val CalculatorRows = listOf(
    listOf(
        CalcKey("AC", CalcKeyType.ACTION, "ac"),
        CalcKey("⌫", CalcKeyType.ACTION, "backspace"),
        CalcKey("%", CalcKeyType.ACTION, "percent"),
        CalcKey("÷", CalcKeyType.OPERATOR, "div")
    ),
    listOf(
        CalcKey("7", CalcKeyType.DIGIT, "7"),
        CalcKey("8", CalcKeyType.DIGIT, "8"),
        CalcKey("9", CalcKeyType.DIGIT, "9"),
        CalcKey("×", CalcKeyType.OPERATOR, "mul")
    ),
    listOf(
        CalcKey("4", CalcKeyType.DIGIT, "4"),
        CalcKey("5", CalcKeyType.DIGIT, "5"),
        CalcKey("6", CalcKeyType.DIGIT, "6"),
        CalcKey("−", CalcKeyType.OPERATOR, "sub")
    ),
    listOf(
        CalcKey("1", CalcKeyType.DIGIT, "1"),
        CalcKey("2", CalcKeyType.DIGIT, "2"),
        CalcKey("3", CalcKeyType.DIGIT, "3"),
        CalcKey("+", CalcKeyType.OPERATOR, "add")
    ),
    listOf(
        CalcKey("±", CalcKeyType.ACTION, "sign"),
        CalcKey("0", CalcKeyType.DIGIT, "0"),
        CalcKey(".", CalcKeyType.DIGIT, "dot"),
        CalcKey("=", CalcKeyType.EQUALS, "equals")
    )
)

@Composable
fun NormalCalculatorView(
    modifier: Modifier = Modifier
) {
    var expression by remember { mutableStateOf("") }
    var displayResult by remember { mutableStateOf("0") }
    var justEvaluated by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val history = remember { mutableStateListOf<Pair<String, String>>() }

    val operators = setOf('+', '−', '×', '÷')

    fun recomputePreview(expr: String) {
        errorMessage = null
        if (expr.isBlank()) {
            displayResult = "0"
            return
        }
        val eval = evaluateExpressionSafe(expr)
        if (eval != null) {
            displayResult = formatBigDecimalClean(eval)
        }
    }

    fun onKeyPress(key: CalcKey) {
        errorMessage = null
        when (key.label) {
            "AC" -> {
                expression = ""
                displayResult = "0"
                justEvaluated = false
            }

            "⌫" -> {
                if (justEvaluated) {
                    expression = ""
                    displayResult = "0"
                    justEvaluated = false
                } else if (expression.isNotEmpty()) {
                    expression = expression.dropLast(1)
                    recomputePreview(expression)
                }
            }

            "=" -> {
                if (expression.isBlank()) return
                val result = evaluateExpressionSafe(expression)
                if (result == null) {
                    errorMessage = "Cannot divide by zero or invalid expression"
                } else {
                    val formatted = formatBigDecimalClean(result)
                    history.add(0, expression to formatted)
                    if (history.size > 10) history.removeAt(history.lastIndex)
                    displayResult = formatted
                    expression = formatted
                    justEvaluated = true
                }
            }

            "%" -> {
                val eval = evaluateExpressionSafe(expression.ifBlank { displayResult })
                if (eval != null) {
                    val pct = eval.divide(BigDecimal(100), MathContext.DECIMAL64)
                    val formatted = formatBigDecimalClean(pct)
                    expression = formatted
                    displayResult = formatted
                    justEvaluated = false
                }
            }

            "±" -> {
                if (expression.isBlank() || expression == "0") return
                expression = if (expression.startsWith("-")) {
                    expression.drop(1)
                } else {
                    "-$expression"
                }
                justEvaluated = false
                recomputePreview(expression)
            }

            "+", "−", "×", "÷" -> {
                val op = key.label[0]
                if (expression.isEmpty()) {
                    if (op == '−') {
                        expression = "-"
                    }
                    return
                }
                justEvaluated = false
                val lastChar = expression.last()
                expression = if (lastChar in operators) {
                    expression.dropLast(1) + op
                } else {
                    expression + op
                }
            }

            "." -> {
                if (justEvaluated) {
                    expression = "0."
                    justEvaluated = false
                    recomputePreview(expression)
                    return
                }
                val currentToken = expression.takeLastWhile { it !in operators }
                if (!currentToken.contains('.')) {
                    expression += if (currentToken.isEmpty() || currentToken == "-") "0." else "."
                    recomputePreview(expression)
                }
            }

            else -> {
                // Digit 0-9
                if (justEvaluated) {
                    expression = key.label
                    justEvaluated = false
                } else if (expression == "0") {
                    expression = key.label
                } else if (expression.length < 32) {
                    expression += key.label
                }
                recomputePreview(expression)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val keyMinHeight = if (metrics.isCompactHeight) 50.dp else 64.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 10.dp else 14.dp)
        ) {
            // Display Panel
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("normal_calc_display_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = if (metrics.isCompactHeight) 14.dp else 22.dp),
                    horizontalAlignment = Alignment.End
                ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("normal_calc_expression")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage ?: displayResult,
                    fontSize = if (errorMessage != null) 16.sp else 38.sp,
                    lineHeight = if (errorMessage != null) 22.sp else 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (errorMessage != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("normal_calc_result")
                )
            }
        }

        // Recent History Chips (Tap to reuse)
        if (history.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(history) { (expr, res) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.clickable {
                            expression = res
                            displayResult = res
                            justEvaluated = false
                        }
                    ) {
                        Text(
                            text = "$expr = $res",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // 4 x 5 Tactile M3 Keypad
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalculatorRows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowKeys.forEach { key ->
                        val containerColor = when (key.type) {
                            CalcKeyType.EQUALS -> MaterialTheme.colorScheme.primary
                            CalcKeyType.OPERATOR -> MaterialTheme.colorScheme.primaryContainer
                            CalcKeyType.ACTION -> MaterialTheme.colorScheme.secondaryContainer
                            CalcKeyType.DIGIT -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val contentColor = when (key.type) {
                            CalcKeyType.EQUALS -> MaterialTheme.colorScheme.onPrimary
                            CalcKeyType.OPERATOR -> MaterialTheme.colorScheme.primary
                            CalcKeyType.ACTION -> MaterialTheme.colorScheme.onSecondaryContainer
                            CalcKeyType.DIGIT -> MaterialTheme.colorScheme.onSurface
                        }

                        Surface(
                            onClick = { onKeyPress(key) },
                            shape = RoundedCornerShape(18.dp),
                            color = containerColor,
                            border = if (key.type == CalcKeyType.DIGIT) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = keyMinHeight)
                                .testTag("calc_key_${key.tag}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key.label == "⌫") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = contentColor
                                    )
                                } else {
                                    Text(
                                        text = key.label,
                                        fontSize = if (key.type == CalcKeyType.DIGIT) 22.sp else 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = contentColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun evaluateExpressionSafe(raw: String): BigDecimal? {
    val cleaned = raw.trim().trimEnd('+', '−', '×', '÷', '-')
    if (cleaned.isEmpty()) return null

    // Tokenize numbers and binary operators (+, −, ×, ÷)
    val numbers = mutableListOf<BigDecimal>()
    val ops = mutableListOf<Char>()
    var i = 0
    val n = cleaned.length
    val opChars = setOf('+', '−', '×', '÷')

    while (i < n) {
        val sb = StringBuilder()
        if (cleaned[i] == '-' || cleaned[i] == '−') {
            // Leading unary minus
            if (i == 0 || cleaned[i - 1] in opChars) {
                sb.append('-')
                i++
            }
        }
        while (i < n && (cleaned[i].isDigit() || cleaned[i] == '.')) {
            sb.append(cleaned[i])
            i++
        }
        val numStr = sb.toString()
        val num = numStr.toBigDecimalOrNull() ?: return null
        numbers.add(num)

        if (i < n) {
            val ch = cleaned[i]
            if (ch in opChars) {
                ops.add(ch)
                i++
            } else {
                return null
            }
        }
    }

    if (numbers.size != ops.size + 1) return null

    // First pass: × and ÷
    val reducedNumbers = mutableListOf(numbers[0])
    val reducedOps = mutableListOf<Char>()
    for (idx in ops.indices) {
        val op = ops[idx]
        val nextNum = numbers[idx + 1]
        when (op) {
            '×' -> {
                val prev = reducedNumbers.removeAt(reducedNumbers.lastIndex)
                reducedNumbers.add(prev.multiply(nextNum, MathContext.DECIMAL64))
            }
            '÷' -> {
                if (nextNum.compareTo(BigDecimal.ZERO) == 0) return null
                val prev = reducedNumbers.removeAt(reducedNumbers.lastIndex)
                reducedNumbers.add(prev.divide(nextNum, 10, RoundingMode.HALF_UP))
            }
            else -> {
                reducedOps.add(op)
                reducedNumbers.add(nextNum)
            }
        }
    }

    // Second pass: + and −
    var total = reducedNumbers[0]
    for (idx in reducedOps.indices) {
        val nextNum = reducedNumbers[idx + 1]
        total = when (reducedOps[idx]) {
            '+' -> total.add(nextNum, MathContext.DECIMAL64)
            '−' -> total.subtract(nextNum, MathContext.DECIMAL64)
            else -> total
        }
    }
    return total
}

private fun formatBigDecimalClean(value: BigDecimal): String {
    val scaled = value.setScale(8, RoundingMode.HALF_UP).stripTrailingZeros()
    return if (scaled.compareTo(BigDecimal.ZERO) == 0) {
        "0"
    } else {
        scaled.toPlainString()
    }
}
