package me.kaegr.seldom.session

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

enum class Modifier(val js: String, val label: String) {
    CONTROL("Control", "Ctrl"),
    ALT("Alt", "Alt"),
    SHIFT("Shift", "Shift"),
    META("Meta", "Super"),
}

enum class Latch { OFF, ONCE, LOCKED }

sealed interface ExtraKey {
    val label: String

    data class Mod(val modifier: Modifier) : ExtraKey {
        override val label get() = modifier.label
    }

    data class Press(override val label: String, val key: String, val code: String = key) : ExtraKey
}

val EXTRA_KEYS: List<ExtraKey> = listOf(
    ExtraKey.Press("Esc", "Escape"),
    ExtraKey.Press("Tab", "Tab"),
    ExtraKey.Mod(Modifier.CONTROL),
    ExtraKey.Mod(Modifier.ALT),
    ExtraKey.Mod(Modifier.SHIFT),
    ExtraKey.Mod(Modifier.META),
    ExtraKey.Press("←", "ArrowLeft"),
    ExtraKey.Press("↓", "ArrowDown"),
    ExtraKey.Press("↑", "ArrowUp"),
    ExtraKey.Press("→", "ArrowRight"),
)

fun parseLatches(message: String): Map<Modifier, Latch>? {
    val state = try {
        Json.parseToJsonElement(message).jsonObject
    } catch (_: RuntimeException) {
        return null
    }
    return Modifier.entries.associateWith { modifier ->
        val level = (state[modifier.js] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        Latch.entries.getOrNull(level ?: return null) ?: return null
    }
}

fun extraKeyScript(key: ExtraKey): String = when (key) {
    is ExtraKey.Mod -> "window.__seldomKeys && __seldomKeys.tap(${JsonPrimitive(key.modifier.js)})"
    is ExtraKey.Press -> "window.__seldomKeys && __seldomKeys.press(${JsonPrimitive(key.key)}, ${JsonPrimitive(key.code)})"
}

@SuppressLint("ViewConstructor")
class ExtraKeysBar(context: Context, private val onKey: (ExtraKey) -> Unit) : LinearLayout(context) {
    private val modifierViews = mutableMapOf<Modifier, TextView>()

    init {
        orientation = HORIZONTAL
        setBackgroundColor(BAR_COLOR)
        isFocusable = false
        // Swallows touches between keys so they do not reach the page underneath.
        isClickable = true
        EXTRA_KEYS.forEach { key ->
            val view = TextView(context).apply {
                text = key.label
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                isFocusable = false
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onKey(key)
                }
            }
            addView(view, LayoutParams(0, dp(44), 1f))
            if (key is ExtraKey.Mod) modifierViews[key.modifier] = view
        }
        render(emptyMap())
    }

    fun render(latches: Map<Modifier, Latch>) {
        modifierViews.forEach { (modifier, view) ->
            val latch = latches[modifier] ?: Latch.OFF
            view.setBackgroundColor(
                when (latch) {
                    Latch.OFF -> Color.TRANSPARENT
                    Latch.ONCE -> ONCE_COLOR
                    Latch.LOCKED -> LOCKED_COLOR
                },
            )
            view.setTypeface(null, if (latch == Latch.LOCKED) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private companion object {
        val BAR_COLOR = Color.argb(0xE6, 0x20, 0x21, 0x24)
        val ONCE_COLOR = Color.argb(0x66, 0x5C, 0x6B, 0xC0)
        val LOCKED_COLOR = Color.rgb(0x5C, 0x6B, 0xC0)
    }
}
