package com.example.ajcalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CalculatorApp() }
    }
}

fun factorial(n: Double): Double {
    if (n < 0.0) return Double.NaN
    if (n == 0.0 || n == 1.0) return 1.0
    val intN = n.toInt()
    if (intN.toDouble() == n) {
        var result = 1.0
        for (i in 2..intN) result *= i
        return result
    }
    return exp(ln(2 * PI * n) / 2 + n * (ln(n) - 1))
}

fun evaluateExpression(expr: String): String {
    try {
        if (expr.isEmpty()) return ""
        var parsed = expr.replace("×", "*").replace("−", "-").replace("÷", "/")
        parsed = parsed.replace("π", PI.toString()).replace("e", E.toString())
        parsed = parsed.replace("√", "sqrt")
        parsed = parsed.replace("sin⁻¹", "asin").replace("cos⁻¹", "acos").replace("tan⁻¹", "atan")
        return eval(parsed)
    } catch (e: Exception) { return "Error" }
}

fun eval(str: String): String {
    return object : Any() {
        var pos = -1; var ch = 0
        fun nextChar() { ch = if (++pos < str.length) str[pos].code else -1 }
        fun eat(c: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == c) { nextChar(); return true }
            return false
        }
        fun parse(): Double { nextChar(); val x = parseExpr(); if (pos < str.length) throw RuntimeException("Unexpected"); return x }
        fun parseExpr(): Double {
            var x = parseTerm()
            while (true) { if (eat('+'.code)) x += parseTerm() else if (eat('-'.code)) x -= parseTerm() else return x }
        }
        fun parseTerm(): Double {
            var x = parseFact()
            while (true) { if (eat('*'.code)) x *= parseFact() else if (eat('/'.code)) x /= parseFact() else return x }
        }
        fun parseFact(): Double {
            if (eat('+'.code)) return parseFact()
            if (eat('-'.code)) return -parseFact()
            var x: Double; val s = pos
            if (eat('('.code)) { x = parseExpr(); eat(')'.code) }
            else if ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) {
                while ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) nextChar()
                x = str.substring(s, pos).toDouble()
            } else if (ch >= 'a'.code && ch <= 'z'.code) {
                while (ch >= 'a'.code && ch <= 'z'.code) nextChar()
                val f = str.substring(s, pos); x = parseFact()
                x = when (f) {
                    "sin" -> sin(Math.toRadians(x)); "cos" -> cos(Math.toRadians(x)); "tan" -> tan(Math.toRadians(x))
                    "asin" -> Math.toDegrees(asin(x)); "acos" -> Math.toDegrees(acos(x)); "atan" -> Math.toDegrees(atan(x))
                    "log" -> log10(x); "ln" -> ln(x); "sqrt" -> sqrt(x)
                    else -> throw RuntimeException("Unknown: $f")
                }
            } else throw RuntimeException("Unexpected")
            while (true) { if (eat('!'.code)) x = factorial(x) else if (eat('%'.code)) x /= 100.0 else break }
            if (eat('^'.code)) x = x.pow(parseFact())
            return x
        }
    }.parse().let {
        if (it.isNaN()) "Error"
        else if (it == it.toLong().toDouble()) it.toLong().toString()
        else String.format("%.8f", it).trimEnd('0').trimEnd('.')
    }
}

val Amber = Color(0xFFFFA000)
val DarkCard = Color(0xFF242424)
val DarkBg = Color(0xFF1A1A1A)

@Composable
fun CalculatorApp() {
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().background(DarkBg).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // display — dark card with amber left accent bar
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .background(DarkCard, RoundedCornerShape(12.dp))
        ) {
            Box(Modifier.width(4.dp).fillMaxHeight()
                .background(Amber, RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)))
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().padding(14.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                Text(expression, fontSize = 28.sp, color = Color(0xFFAAAAAA),
                    textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (result.isEmpty() && expression.isEmpty()) "0" else result,
                    fontSize = 48.sp, color = Color.White, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // sci rows — 6 cols, dedicated inv buttons (no 2nd button)
        val sciRows = listOf(
            listOf("sin", "cos", "tan", "sin⁻¹", "cos⁻¹", "tan⁻¹"),
            listOf("log", "ln", "√", "x²", "xʸ", "n!")
        )
        sciRows.forEach { row ->
            Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { char ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .background(Color(0xFF2E2415), RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                when (char) {
                                    "x²" -> expression += "^2"
                                    "xʸ" -> expression += "^"
                                    "√" -> expression += "√("
                                    "n!" -> expression += "!"
                                    "sin","cos","tan","log","ln","sin⁻¹","cos⁻¹","tan⁻¹" -> expression += "$char("
                                    else -> expression += char
                                }
                            }
                    ) { Text(char, fontSize = 12.sp, color = Amber, fontWeight = FontWeight.SemiBold) }
                }
            }
        }

        // action row — AC, DEL, (, ), % — 5 cols (removed ±)
        Row(Modifier.fillMaxWidth().height(50.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("AC", "DEL", "(", ")", "%").forEach { char ->
                val bg = if (char in listOf("AC","DEL")) Color(0xFF2A1400) else Color(0xFF2E2415)
                val fg = if (char in listOf("AC","DEL")) Color(0xFFFF6F00) else Amber
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .background(bg, RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            when (char) {
                                "AC" -> { expression = ""; result = "" }
                                "DEL" -> { if (expression.isNotEmpty()) expression = expression.dropLast(1) }
                                else -> expression += char
                            }
                        }
                ) { Text(char, fontSize = 15.sp, color = fg, fontWeight = FontWeight.Bold) }
            }
        }

        // main number grid layout (removed click indicator)
        Row(
            modifier = Modifier.fillMaxWidth().height(260.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Digits Column (3 cols wide)
            Column(
                modifier = Modifier.weight(3f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val digitRows = listOf(
                    listOf("7", "8", "9"),
                    listOf("4", "5", "6"),
                    listOf("1", "2", "3"),
                    listOf("0", ".", "π")
                )
                digitRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(59.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { char ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(DarkCard, shape = RoundedCornerShape(8.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { expression += char }
                            ) {
                                Text(char, fontSize = 22.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Operators Column (1 col wide)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val ops = listOf("÷", "×", "−", "+")
                ops.forEach { op ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(59.dp)
                            .background(Color(0xFF2E2415), shape = RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { expression += op }
                    ) {
                        Text(op, fontSize = 22.sp, color = Amber, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Extras & Equals Column (1 col wide)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: e
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(59.dp)
                        .background(DarkCard, shape = RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { expression += "e" }
                ) {
                    Text("e", fontSize = 22.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }

                // Row 2: Spacer placeholder
                Spacer(modifier = Modifier.fillMaxWidth().height(59.dp))

                // Row 3 & 4: vertical span-2 `=` button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp) // 59 * 2 + 8 = 126
                        .background(Amber, shape = RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { result = evaluateExpression(expression) }
                ) {
                    Text("=", fontSize = 28.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
