package com.mywidgets.app.domain.usecase

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class ScriptContext(
    val batteryPercent: Int = 100,
    val nextLesson: String = "Нет уроков",
    val lessonsLeft: Int = 0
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

    operator fun invoke(
        code: String,
        ctx: ScriptContext = ScriptContext()
    ): ScriptExecutionResult {
        val env = mutableMapOf<String, String>()
        val now = LocalDateTime.now()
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

        val logs = mutableListOf<String>()

        return try {
            val lines = code.lines()
            var i = 0
            while (i < lines.size) {
                val raw = lines[i]
                val trimmed = raw.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    i++
                    continue
                }

                if (trimmed.startsWith("if ") && trimmed.endsWith(":")) {
                    val condExpr = trimmed.removePrefix("if ").removeSuffix(":").trim()
                    val condResult = evalCondition(condExpr, env)
                    val ifBlock = mutableListOf<String>()
                    val elseBlock = mutableListOf<String>()
                    var inElse = false
                    i++
                    while (i < lines.size) {
                        val sub = lines[i]
                        val subTrim = sub.trim()
                        if (subTrim.isEmpty() || subTrim.startsWith("#")) {
                            i++
                            continue
                        }
                        if (subTrim == "else:") {
                            inElse = true
                            i++
                            continue
                        }
                        if (!sub.startsWith(" ") && !sub.startsWith("\t")) {
                            break
                        }
                        if (inElse) elseBlock.add(subTrim) else ifBlock.add(subTrim)
                        i++
                    }
                    val chosen = if (condResult) ifBlock else elseBlock
                    for (stmt in chosen) {
                        executeStatement(stmt, env, logs)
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
                error = e.message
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

        val eqIdx = stmt.indexOf('=')
        if (eqIdx > 0 && stmt.getOrNull(eqIdx - 1) !in listOf('!', '<', '>', '=')) {
            val varName = stmt.substring(0, eqIdx).trim()
            val expr = stmt.substring(eqIdx + 1).trim()
            env[varName] = evalExpr(expr, env)
        }
    }

    private fun evalCondition(cond: String, env: Map<String, String>): Boolean {
        val operators = listOf("==", "!=", ">=", "<=", ">", "<")
        for (op in operators) {
            val idx = cond.indexOf(op)
            if (idx > 0) {
                val left = evalExpr(cond.substring(0, idx).trim(), env)
                val right = evalExpr(cond.substring(idx + op.length).trim(), env)
                val lNum = left.toDoubleOrNull()
                val rNum = right.toDoubleOrNull()
                return when (op) {
                    "==" -> left == right
                    "!=" -> left != right
                    ">=" -> (lNum ?: 0.0) >= (rNum ?: 0.0)
                    "<=" -> (lNum ?: 0.0) <= (rNum ?: 0.0)
                    ">" -> (lNum ?: 0.0) > (rNum ?: 0.0)
                    "<" -> (lNum ?: 0.0) < (rNum ?: 0.0)
                    else -> false
                }
            }
        }
        val v = evalExpr(cond, env)
        return v.isNotBlank() && v != "0" && v.lowercase() != "false"
    }

    private fun evalExpr(raw: String, env: Map<String, String>): String {
        val expr = raw.trim()
        if (expr == "now()" || expr == "time()") return env["time"] ?: ""
        if (expr == "date()") return env["date"] ?: ""

        if ((expr.startsWith("f\"") && expr.endsWith("\"")) ||
            (expr.startsWith("f'") && expr.endsWith("'"))
        ) {
            val inner = expr.substring(2, expr.length - 1)
            return Regex("\\{([^}]+)\\}").replace(inner) { match ->
                evalExpr(match.groupValues[1], env)
            }
        }

        if ((expr.startsWith("\"") && expr.endsWith("\"")) ||
            (expr.startsWith("'") && expr.endsWith("'"))
        ) {
            return expr.substring(1, expr.length - 1)
        }

        if (expr.startsWith("len(") && expr.endsWith(")")) {
            val inner = evalExpr(expr.removePrefix("len(").removeSuffix(")"), env)
            return inner.length.toString()
        }

        val parts = splitTopLevelPlus(expr)
        if (parts.size > 1) {
            val evaluated = parts.map { evalExpr(it, env) }
            val numbers = evaluated.mapNotNull { it.toDoubleOrNull() }
            return if (numbers.size == evaluated.size) {
                formatNumber(numbers.sum())
            } else {
                evaluated.joinToString("")
            }
        }

        for (op in listOf('-', '*', '/')) {
            val idx = findTopLevelOp(expr, op)
            if (idx > 0) {
                val left = evalExpr(expr.substring(0, idx), env).toDoubleOrNull()
                val right = evalExpr(expr.substring(idx + 1), env).toDoubleOrNull()
                if (left != null && right != null) {
                    val res = when (op) {
                        '-' -> left - right
                        '*' -> left * right
                        '/' -> if (right != 0.0) left / right else 0.0
                        else -> 0.0
                    }
                    return formatNumber(res)
                }
            }
        }

        return env[expr] ?: expr
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.2f", value)
    }

    private fun splitTopLevelPlus(expr: String): List<String> {
        val result = mutableListOf<String>()
        var inSingle = false
        var inDouble = false
        var last = 0
        for (i in expr.indices) {
            when (expr[i]) {
                '\'' -> if (!inDouble) inSingle = !inSingle
                '"' -> if (!inSingle) inDouble = !inDouble
                '+' -> if (!inSingle && !inDouble) {
                    result.add(expr.substring(last, i))
                    last = i + 1
                }
            }
        }
        result.add(expr.substring(last))
        return result
    }

    private fun findTopLevelOp(expr: String, op: Char): Int {
        var inSingle = false
        var inDouble = false
        for (i in expr.indices) {
            when (expr[i]) {
                '\'' -> if (!inDouble) inSingle = !inSingle
                '"' -> if (!inSingle) inDouble = !inDouble
                op -> if (!inSingle && !inDouble) return i
            }
        }
        return -1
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
