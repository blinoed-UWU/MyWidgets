package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.DicePhase
import com.mywidgets.app.domain.model.DiceRollState
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetLayoutTier
import com.mywidgets.app.domain.usecase.AsciiShapeRenderer
import com.mywidgets.app.presentation.MainActivity
import kotlin.math.pow
import kotlin.random.Random

class AsciiShapeWidgetProvider : BaseWidgetProvider() {

    override fun onCustomAction(context: Context, intent: Intent) {
        val store = WidgetStore(context)
        if (intent.action == ACTION_ROLL_OR_CYCLE) {
            val shape = store.getAsciiShape()
            if (shape == AsciiShape.DICE) {
                val rolled = Random.nextInt(1, 7)
                store.saveDiceRollState(
                    DiceRollState(
                        phase = DicePhase.ROLLING,
                        targetValue = rolled,
                        phaseStartedAtMs = System.currentTimeMillis()
                    )
                )
            } else {
                val all = AsciiShape.entries
                val next = all[(all.indexOf(shape) + 1) % all.size]
                store.setAsciiShape(next)
            }
            updateAll(context)
        }
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_ROLL_OR_CYCLE = "com.mywidgets.app.ASCII_ROLL_OR_CYCLE"

        @Volatile
        private var currentAngle = 0.2f

        fun hasActiveWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return manager.getAppWidgetIds(ComponentName(context, AsciiShapeWidgetProvider::class.java)).isNotEmpty()
        }

        fun isDiceRolling(context: Context): Boolean {
            val store = WidgetStore(context)
            return store.getAsciiShape() == AsciiShape.DICE &&
                store.getDiceRollState().phase == DicePhase.ROLLING
        }

        fun tickFrame(context: Context) {
            val store = WidgetStore(context)
            val shape = store.getAsciiShape()
            val now = System.currentTimeMillis()

            if (shape == AsciiShape.DICE) {
                val dice = store.getDiceRollState()
                when (dice.phase) {
                    DicePhase.IDLE -> currentAngle += 0.13f
                    DicePhase.ROLLING -> {
                        val elapsed = (now - dice.phaseStartedAtMs).coerceAtLeast(0L)
                        val duration = 1250f
                        if (elapsed >= duration) {
                            store.saveDiceRollState(dice.copy(phase = DicePhase.RESULT_HOLD, phaseStartedAtMs = now))
                        } else {
                            val progress = (elapsed / duration).coerceIn(0f, 1f)
                            val speed = 0.65f * (1f - progress).pow(1.6f) + 0.05f
                            currentAngle += speed
                        }
                    }
                    DicePhase.RESULT_HOLD -> {
                        val elapsed = now - dice.phaseStartedAtMs
                        if (elapsed >= 2500L) {
                            store.saveDiceRollState(dice.copy(phase = DicePhase.IDLE, phaseStartedAtMs = now))
                        }
                    }
                }
            } else {
                currentAngle += 0.13f
            }

            updateAll(context)
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, AsciiShapeWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.ASCII_SHAPE)
            val shape = store.getAsciiShape()
            val dice = store.getDiceRollState()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_ascii_shape)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            // Tighter vertical padding for ASCII art so all 9 lines render crisply
            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE ->
                    WidgetThemeHelper.applyResponsivePadding(context, views, size, horizOverrideDp = 4, vertOverrideDp = 3)
                WidgetLayoutTier.WIDE_STRIP ->
                    WidgetThemeHelper.applyResponsivePadding(context, views, size, horizOverrideDp = 8, vertOverrideDp = 4)
                WidgetLayoutTier.TALL_COLUMN ->
                    WidgetThemeHelper.applyResponsivePadding(context, views, size, horizOverrideDp = 4, vertOverrideDp = 7)
                else ->
                    WidgetThemeHelper.applyResponsivePadding(context, views, size, horizOverrideDp = 10, vertOverrideDp = 8)
            }

            val asciiText: String
            val badgeText: String
            val isHoldingResult = shape == AsciiShape.DICE && dice.phase == DicePhase.RESULT_HOLD

            if (shape == AsciiShape.DICE) {
                when (dice.phase) {
                    DicePhase.IDLE -> {
                        asciiText = AsciiShapeRenderer.render(AsciiShape.DICE, currentAngle, dice.targetValue)
                        badgeText = "Бросить"
                    }
                    DicePhase.ROLLING -> {
                        asciiText = AsciiShapeRenderer.render(AsciiShape.DICE, currentAngle, dice.targetValue)
                        badgeText = "Крутится..."
                    }
                    DicePhase.RESULT_HOLD -> {
                        asciiText = AsciiShapeRenderer.renderDiceFaceOn(dice.targetValue)
                        badgeText = if (size.isTinySquare) "${dice.targetValue}" else "Выпало: ${dice.targetValue}"
                    }
                }
            } else {
                asciiText = AsciiShapeRenderer.render(shape, currentAngle)
                badgeText = "Сменить"
            }

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_ascii_title, View.GONE)
                    views.setViewVisibility(
                        R.id.tv_ascii_result,
                        if (isHoldingResult) View.VISIBLE else View.GONE
                    )
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_canvas, 5.8f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_result, 8.5f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_ascii_title, if (size.isWide) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_ascii_result, View.VISIBLE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_title, 10f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_result, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_canvas, if (size.isWide) 6.8f else 6.2f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_ascii_title, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_ascii_result, View.VISIBLE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_title, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_result, 9f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_canvas, 6.4f)
                }

                WidgetLayoutTier.COMPACT_CARD -> {
                    views.setViewVisibility(R.id.tv_ascii_title, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_ascii_result, View.VISIBLE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_title, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_result, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_canvas, 8.5f)
                }

                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_ascii_title, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_ascii_result, View.VISIBLE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_title, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_ascii_result, 10f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_ascii_canvas,
                        if (size.isLargeCard) 12f else 9.8f
                    )
                }
            }

            views.setTextViewText(R.id.tv_ascii_title, shape.label)
            views.setTextViewText(R.id.tv_ascii_result, badgeText)
            views.setTextViewText(R.id.tv_ascii_canvas, asciiText)

            views.setTextColor(R.id.tv_ascii_title, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_ascii_result, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_ascii_result, palette.accentTextColor)
            views.setTextColor(R.id.tv_ascii_canvas, palette.primaryTextColor)

            val actionPi = PendingIntent.getBroadcast(
                context, 1001,
                Intent(context, AsciiShapeWidgetProvider::class.java).apply { action = ACTION_ROLL_OR_CYCLE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openPi = PendingIntent.getActivity(
                context, 1002,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Attach roll/cycle to root as well so 1x1 taps always fire reliably
            views.setOnClickPendingIntent(R.id.widget_root, actionPi)
            views.setOnClickPendingIntent(R.id.tv_ascii_canvas, actionPi)
            views.setOnClickPendingIntent(R.id.tv_ascii_result, actionPi)
            views.setOnClickPendingIntent(R.id.tv_ascii_title, openPi)

            manager.updateAppWidget(id, views)
        }
    }
}
