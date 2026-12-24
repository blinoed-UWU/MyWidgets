package com.mywidgets.app.domain.usecase

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class ScriptContext(
    val batteryPercent: Int = 100,
    val nextLesson: String = "Нет уроков",
    val lessonsLeft: Int = 0,
    val temperature: String = "--",
    val weatherCondition: String = "",
    val city: String = "Москва",
    val ownerName: String = "Mark",
    val ownerBio: String = "",
    val waterMl: Int = 0,
    val nowOverride: LocalDateTime? = null
)

data class ScriptExecutionResult(
    val title: String,
    val body: String,
    val badge: String,
    val footer: String,
    val consoleOutput: String,
    val error: String? = null
)

class RunCustomWidgetScriptUseCase {

    companion object {
        private const val MAX_LINES = 200
    }

    operator fun invoke(
        code: String,
        ctx: ScriptContext = ScriptContext()
    ): ScriptExecutionResult {
        val env = mutableMapOf<String, String>()
        val now = ctx.nowOverride ?: LocalDateTime.now()
        val minutesPassed = now.hour * 60 + now.minute
        val dayProgress = ((minutesPassed / 1440.0) * 100).toInt().coerceIn(0, 100)

        env["hour"] = now.hour.toString()
        env["minute"] = now.minute.toString()
        env["day"] = now.dayOfMonth.toString()
        env["month"] = now.monthValue.toString()
        env["year"] = now.year.toString()
        env["time"] = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        env["date"] = now.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        env["weekday"] = dayNameRu(now.dayOfWeek)
        env["battery"] = ctx.batteryPercent.toString()
        env["next_lesson"] = ctx.nextLesson
        env["lessons_left"] = ctx.lessonsLeft.toString()
        env["day_progress"] = dayProgress.toString()
        env["temp"] = ctx.temperature
        env["weather"] = ctx.weatherCondition
        env["city"] = ctx.city
        env["owner"] = ctx.ownerName
        env["owner_bio"] = ctx.ownerBio
        env["water_ml"] = ctx.waterMl.toString()

        val logs = mutableListOf<String>()

        return try {
            val lines = code.lines().take(MAX_LINES)
            var i = 0
            while (i < lines.size) {
                val raw = lines[i]
                val trimmed = raw.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    i++
                    continue
                }

                if (trimmed.startsWith("if ") && trimmed.endsWith(":")) {
                    val branches = mutableListOf<Pair<String?, MutableList<String>>>()
                    val firstCond = trimmed.removePrefix("if ").removeSuffix(":").trim()
                    var currentBlock = mutableListOf<String>()
                    branches.add(firstCond to currentBlock)
                    i++
                    while (i < lines.size) {
                        val sub = lines[i]
                        val subTrim = sub.trim()
                        if (subTrim.isEmpty() || subTrim.startsWith("#")) {
                            i++
                            continue
                        }
                        if (!sub.startsWith(" ") && !sub.startsWith("\t")) {
                            if (subTrim.startsWith("elif ") && subTrim.endsWith(":")) {
                                val elifCond = subTrim.removePrefix("elif ").removeSuffix(":").trim()
                                currentBlock = mutableListOf()
                                branches.add(elifCond to currentBlock)
                                i++
                                continue
                            } else if (subTrim == "else:") {
                                currentBlock = mutableListOf()
                                branches.add(null to currentBlock)
                                i++
                                continue
                            } else {
                                break
                            }
                        }
                        currentBlock.add(subTrim)
                        i++
                    }
                    for ((condExpr, block) in branches) {
                        if (condExpr == null || evalCondition(condExpr, env)) {
                            for (stmt in block) {
                                executeStatement(stmt, env, logs)
                            }
                            break
                        }
                    }
                    continue
                }

                executeStatement(trimmed, env, logs)
                i++
            }

            ScriptExecutionResult(
                title = env["title"] ?: "Python-виджет",
                body = env["body"] ?: logs.joinToString("\n").ifBlank { "Задайте title и body в скрипте" },
                badge = env["badge"] ?: "PY",
                footer = env["footer"] ?: "",
                consoleOutput = logs.joinToString("\n")
            )
        } catch (e: Exception) {
            ScriptExecutionResult(
                title = env["title"] ?: "Ошибка скрипта",
                body = e.message ?: "Не удалось выполнить скрипт",
                badge = "ERR",
                footer = "",
                consoleOutput = logs.joinToString("\n"),
                error = e.message ?: "Ошибка выполнения"
            )
        }
    }

    private fun executeStatement(
        stmt: String,
        env: MutableMap<String, String>,
        logs: MutableList<String>
    ) {
        if (stmt.startsWith("print(") && stmt.endsWith(")")) {
            val inner = stmt.removePrefix("print(").removeSuffix(")")
            logs.add(evalExpr(inner, env))
            return
        }

        val eqIdx = findAssignmentEquals(stmt)
        if (eqIdx > 0) {
            val varName = stmt.substring(0, eqIdx).trim()
            val expr = stmt.substring(eqIdx + 1).trim()
            if (varName.isNotEmpty()) {
                env[varName] = evalExpr(expr, env)
            }
        }
    }

    private fun findAssignmentEquals(stmt: String): Int {
        var inSingle = false
        var inDouble = false
        var parenDepth = 0
        for (i in stmt.indices) {
            when (val ch = stmt[i]) {
                '\'' -> if (!inDouble) inSingle = !inSingle
                '"' -> if (!inSingle) inDouble = !inDouble
                '(' -> if (!inSingle && !inDouble) parenDepth++
                ')' -> if (!inSingle && !inDouble) parenDepth = (parenDepth - 1).coerceAtLeast(0)
                '=' -> if (!inSingle && !inDouble && parenDepth == 0) {
                    val prev = stmt.getOrNull(i - 1)
                    val next = stmt.getOrNull(i + 1)
                    if (prev !in listOf('!', '<', '>', '=') && next != '=') return i
                }
            }
        }
        return -1
    }

    private fun evalCondition(cond: String, env: Map<String, String>): Boolean {
        val trimmed = stripOuterParens(cond.trim())

        val orParts = splitTopLevelKeyword(trimmed, "or")
        if (orParts.size > 1) return orParts.any { evalCondition(it, env) }

        val andParts = splitTopLevelKeyword(trimmed, "and")
        if (andParts.size > 1) return andParts.all { evalCondition(it, env) }

        if (trimmed.startsWith("not ")) {
            return !evalCondition(trimmed.removePrefix("not ").trim(), env)
        }

        val notInParts = splitTopLevelKeyword(trimmed, "not in")
        if (notInParts.size == 2) {
            val needle = evalExpr(notInParts[0], env)
            val haystack = evalExpr(notInParts[1], env)
            return !haystack.contains(needle)
        }

        val inParts = splitTopLevelKeyword(trimmed, "in")
        if (inParts.size == 2) {
            val needle = evalExpr(inParts[0], env)
            val haystack = evalExpr(inParts[1], env)
            return haystack.contains(needle)
        }

        val operators = listOf("==", "!=", ">=", "<=", ">", "<")
        for (op in operators) {
            val idx = findTopLevelToken(trimmed, op)
            if (idx > 0) {
                val left = evalExpr(trimmed.substring(0, idx).trim(), env)
                val right = evalExpr(trimmed.substring(idx + op.length).trim(), env)
                val lNum = left.toDoubleOrNull()
                val rNum = right.toDoubleOrNull()
                return when (op) {
                    "==" -> if (lNum != null && rNum != null) lNum == rNum else left == right
                    "!=" -> if (lNum != null && rNum != null) lNum != rNum else left != right
                    ">=" -> (lNum ?: 0.0) >= (rNum ?: 0.0)
                    "<=" -> (lNum ?: 0.0) <= (rNum ?: 0.0)
                    ">" -> (lNum ?: 0.0) > (rNum ?: 0.0)
                    "<" -> (lNum ?: 0.0) < (rNum ?: 0.0)
                    else -> false
                }
            }
        }
        val v = evalExpr(trimmed, env)
        return v.isNotBlank() && v != "0" && v.lowercase() != "false" && v.lowercase() != "none"
    }

    private fun evalExpr(raw: String, env: Map<String, String>): String {
        val expr = stripOuterParens(raw.trim())
        if (expr.isEmpty()) return ""
        if (expr == "now()" || expr == "time()") return env["time"] ?: ""
        if (expr == "date()") return env["date"] ?: ""

        // Top-level binary + and - scanned RIGHT-to-LEFT for proper left-associativity (10 - 3 - 2 == 5)
        val addSub = findLastTopLevelAddSub(expr)
        if (addSub != null) {
            val (idx, op) = addSub
            val leftStr = evalExpr(expr.substring(0, idx), env)
            val rightStr = evalExpr(expr.substring(idx + 1), env)
            val lNum = leftStr.toDoubleOrNull()
            val rNum = rightStr.toDoubleOrNull()
            return if (op == '+') {
                if (lNum != null && rNum != null) formatNumber(lNum + rNum) else leftStr + rightStr
            } else {
                if (lNum != null && rNum != null) formatNumber(lNum - rNum) else leftStr
            }
        }

        // Top-level *, //, /, % scanned RIGHT-to-LEFT
        val mulDiv = findLastTopLevelMulDiv(expr)
        if (mulDiv != null) {
            val (idx, op) = mulDiv
            val left = evalExpr(expr.substring(0, idx), env).toDoubleOrNull()
            val right = evalExpr(expr.substring(idx + op.length), env).toDoubleOrNull()
            if (left != null && right != null) {
                val res = when (op) {
                    "*" -> left * right
                    "//" -> if (right != 0.0) kotlin.math.floor(left / right) else 0.0
                    "/" -> if (right != 0.0) left / right else 0.0
                    "%" -> if (right != 0.0) left % right else 0.0
                    else -> 0.0
                }
                return formatNumber(res)
            }
        }

        // Unary minus on number/variable
        if (expr.startsWith("-") && expr.length > 1 && expr[1] != ' ') {
            val v = evalExpr(expr.substring(1), env).toDoubleOrNull()
            if (v != null) return formatNumber(-v)
        }

        // f-string
        if ((expr.startsWith("f\"") && expr.endsWith("\"") && expr.length >= 3) ||
            (expr.startsWith("f'") && expr.endsWith("'") && expr.length >= 3)
        ) {
            val inner = expr.substring(2, expr.length - 1)
            return Regex("\\{([^}]+)\\}").replace(inner) { match ->
                evalExpr(match.groupValues[1], env)
            }
        }

        // Plain string literal
        if ((expr.startsWith("\"") && expr.endsWith("\"") && expr.length >= 2) ||
            (expr.startsWith("'") && expr.endsWith("'") && expr.length >= 2)
        ) {
            return expr.substring(1, expr.length - 1)
        }

        // Built-in functions
        val openParen = expr.indexOf('(')
        if (openParen > 0 && expr.endsWith(")")) {
            val fnName = expr.substring(0, openParen).trim()
            val argBody = expr.substring(openParen + 1, expr.length - 1)
            val args = splitTopLevelComma(argBody)
            when (fnName) {
                "len" -> return evalExpr(argBody, env).length.toString()
                "str" -> return evalExpr(argBody, env)
                "int" -> return (evalExpr(argBody, env).toDoubleOrNull()?.toLong() ?: 0L).toString()
                "abs" -> return formatNumber(abs(evalExpr(argBody, env).toDoubleOrNull() ?: 0.0))
                "round" -> return (evalExpr(argBody, env).toDoubleOrNull()?.roundToLong() ?: 0L).toString()
                "upper" -> return evalExpr(argBody, env).uppercase()
                "lower" -> return evalExpr(argBody, env).lowercase()
                "min" -> {
                    val nums = args.mapNotNull { evalExpr(it, env).toDoubleOrNull() }
                    return if (nums.isNotEmpty()) formatNumber(nums.min()) else "0"
                }
                "max" -> {
                    val nums = args.mapNotNull { evalExpr(it, env).toDoubleOrNull() }
                    return if (nums.isNotEmpty()) formatNumber(nums.max()) else "0"
                }
            }
        }

        return env[expr] ?: expr
    }

    private fun stripOuterParens(expr: String): String {
        var cur = expr
        while (cur.startsWith("(") && cur.endsWith(")")) {
            var depth = 0
            var inSingle = false
            var inDouble = false
            var enclosesAll = true
            for (i in cur.indices) {
                when (cur[i]) {
                    '\'' -> if (!inDouble) inSingle = !inSingle
                    '"' -> if (!inSingle) inDouble = !inDouble
                    '(' -> if (!inSingle && !inDouble) depth++
                    ')' -> if (!inSingle && !inDouble) {
                        depth--
                        if (depth == 0 && i < cur.lastIndex) {
                            enclosesAll = false
                            break
                        }
                    }
                }
            }
            if (enclosesAll && depth == 0) {
                cur = cur.substring(1, cur.length - 1).trim()
            } else {
                break
            }
        }
        return cur
    }

    private fun findLastTopLevelAddSub(expr: String): Pair<Int, Char>? {
        var inSingle = false
        var inDouble = false
        var depth = 0
        var lastFound: Pair<Int, Char>? = null
        for (i in expr.indices) {
            val ch = expr[i]
            when (ch) {
                '\'' -> if (!inDouble) inSingle = !inSingle
                '"' -> if (!inSingle) inDouble = !inDouble
                '(' -> if (!inSingle && !inDouble) depth++
                ')' -> if (!inSingle && !inDouble) depth = (depth - 1).coerceAtLeast(0)
                '+', '-' -> if (!inSingle && !inDouble && depth == 0 && i > 0) {
                    val prevNonSpace = expr.substring(0, i).trimEnd().lastOrNull()
                    if (prevNonSpace != null && prevNonSpace !in listOf('+', '-', '*', '/', '%', '(')) {
                        lastFound = i to ch
                    }
                }
            }
        }
        return lastFound
    }

    private fun findLastTopLevelMulDiv(expr: String): Pair<Int, String>? {
        var inSingle = false
        var inDouble = false
        var depth = 0
        var lastFound: Pair<Int, String>? = null
        var i = 0
        while (i < expr.length) {
            val ch = expr[i]
            when {
                ch == '\'' && !inDouble -> inSingle = !inSingle
                ch == '"' && !inSingle -> inDouble = !inDouble
                ch == '(' && !inSingle && !inDouble -> depth++
                ch == ')' && !inSingle && !inDouble -> depth = (depth - 1).coerceAtLeast(0)
                !inSingle && !inDouble && depth == 0 && i > 0 -> {
                    if (ch == '/' && expr.getOrNull(i + 1) == '/') {
                        lastFound = i to "//"
                        i += 2
                        continue
                    } else if (ch == '*' || ch == '/' || ch == '%') {
                        lastFound = i to ch.toString()
                    }
                }
            }
            i++
        }
        return lastFound
    }

    private fun findTopLevelToken(expr: String, token: String): Int {
        var inSingle = false
        var inDouble = false
        var depth = 0
        for (i in 0..(expr.length - token.length)) {
            when (expr[i]) {
                '\'' -> if (!inDouble) inSingle = !inSingle
                '"' -> if (!inSingle) inDouble = !inDouble
                '(' -> if (!inSingle && !inDouble) depth++
                ')' -> if (!inSingle && !inDouble) depth = (depth - 1).coerceAtLeast(0)
            }
            if (!inSingle && !inDouble && depth == 0 && expr.startsWith(token, i)) {
                return i
            }
        }
        return -1
    }

    private fun splitTopLevelKeyword(expr: String, keyword: String): List<String> {
        val result = mutableListOf<String>()
        var inSingle = false
        var inDouble = false
        var depth = 0
        var last = 0
        val padded = " $keyword "
        var i = 0
        while (i <= expr.length - padded.length) {
            val ch = expr[i]
            when (ch) {
                '\'' -> if (!inDouble) inSingle = !inSingle
                '"' -> if (!inSingle) inDouble = !inDouble
                '(' -> if (!inSingle && !inDouble) depth++
                ')' -> if (!inSingle && !inDouble) depth = (depth - 1).coerceAtLeast(0)
            }
            if (!inSingle && !inDouble && depth == 0 && expr.startsWith(padded, i)) {
                result.add(expr.substring(last, i).trim())
                last = i + padded.length
                i = last
                continue
            }
            i++
        }
        result.add(expr.substring(last).trim())
        return result
    }

    private fun splitTopLevelComma(expr: String): List<String> {
        val result = mutableListOf<String>()
        var inSingle = false
        var inDouble = false
        var depth = 0
        var last = 0
        for (i in expr.indices) {
            when (expr[i]) {
                '\'' -> if (!inDouble) inSingle = !inSingle
                '"' -> if (!inSingle) inDouble = !inDouble
                '(' -> if (!inSingle && !inDouble) depth++
                ')' -> if (!inSingle && !inDouble) depth = (depth - 1).coerceAtLeast(0)
                ',' -> if (!inSingle && !inDouble && depth == 0) {
                    result.add(expr.substring(last, i).trim())
                    last = i + 1
                }
            }
        }
        val tail = expr.substring(last).trim()
        if (tail.isNotEmpty()) result.add(tail)
        return result
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    private fun dayNameRu(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "Пн"
        DayOfWeek.TUESDAY -> "Вт"
        DayOfWeek.WEDNESDAY -> "Ср"
        DayOfWeek.THURSDAY -> "Чт"
        DayOfWeek.FRIDAY -> "Пт"
        DayOfWeek.SATURDAY -> "Сб"
        DayOfWeek.SUNDAY -> "Вс"
    }
}
