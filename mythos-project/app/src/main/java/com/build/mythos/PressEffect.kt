package com.build.mythos

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.StateListAnimator
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.webkit.WebView
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

// Universal tactile button press effect: gives every clickable button, icon, chip, and menu row
// a physical press-down animation (scale + slight downward push + spring rebound + ripple)
// without affecting chat message text, selectable/long-press-only text, or scroll containers.

internal data class PressSpec(
    val scale: Float,
    val pushDp: Float,
    val downMs: Long,
    val upMs: Long,
)

/** Computes tactile press parameters based on button width in dp (pure Kotlin, JVM-testable). */
internal fun pressSpecForWidthDp(widthDp: Int): PressSpec = when {
    widthDp > 160 -> PressSpec(scale = 0.97f, pushDp = 1.2f, downMs = 75L, upMs = 150L)
    else -> PressSpec(scale = 0.92f, pushDp = 1.8f, downMs = 70L, upMs = 150L)
}

/** Pure helper: returns true only for short button/label text, never long or multi-line chat/body text. */
internal fun isButtonLikeText(text: CharSequence?): Boolean {
    if (text == null) return true
    if (text.length > 64) return false
    if ('\n' in text) return false
    return true
}

/** Opt a specific view (e.g. a full-screen scrim or custom animated surface) out of automatic press animation. */
internal fun View.noPressEffect() {
    setTag(R.id.mythos_no_press_effect, true)
    if (getTag(R.id.mythos_press_installed) == true) {
        stateListAnimator = null
        setTag(R.id.mythos_press_installed, null)
    }
}

internal object PressEffect {
    private val DOWN_INTERP = DecelerateInterpolator(1.5f)
    private val UP_INTERP = OvershootInterpolator(1.6f)
    private const val MAX_GROUP_HEIGHT_DP = 140

    /** Install tactile press effect on a single view if it is an eligible clickable button/control. */
    fun install(view: View) {
        if (view.getTag(R.id.mythos_press_installed) == true) return
        if (!isEligible(view)) return
        val density = view.resources.displayMetrics.density.coerceAtLeast(1f)
        val widthDp = if (view.width > 0) (view.width / density).toInt()
        else if (view.layoutParams?.width == ViewGroup.LayoutParams.MATCH_PARENT) 240
        else 0
        val spec = pressSpecForWidthDp(widthDp)
        view.stateListAnimator = buildAnimator(view, spec, density)
        ensureRippleForeground(view)
        view.setTag(R.id.mythos_press_installed, true)
    }

    /** Recursively install on [root] and watch for dynamically added buttons on layout passes. */
    fun installTree(root: View) {
        walk(root)
        if (root.getTag(R.id.mythos_press_watcher) == true) return
        root.setTag(R.id.mythos_press_watcher, true)
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            walk(root)
        }
        root.viewTreeObserver.addOnGlobalLayoutListener(listener)
        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) {
                if (v.viewTreeObserver.isAlive) {
                    v.viewTreeObserver.removeOnGlobalLayoutListener(listener)
                }
                v.setTag(R.id.mythos_press_watcher, null)
            }
        })
    }

    private fun walk(view: View) {
        install(view)
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                walk(view.getChildAt(i))
            }
        }
    }

    private fun isEligible(view: View): Boolean {
        // Must have an actual click listener (excludes chat bubbles that only have long-click or LinkMovementMethod).
        if (!view.isClickable || !view.hasOnClickListeners()) return false
        if (view.getTag(R.id.mythos_no_press_effect) == true) return false
        if (view.id == android.R.id.content) return false
        if (view.javaClass == View::class.java) return false // skip bare scrims/dividers/grabbers
        if (view is EditText || view is ScrollView || view is HorizontalScrollView ||
            view is SeekBar || view is ProgressBar || view is WebView || view is ListView
        ) return false
        if (view is TextView && view !is Button) {
            if (view.isTextSelectable) return false
            if (view.movementMethod != null) return false
            if (view.lineCount > 2) return false
            if (!isButtonLikeText(view.text)) return false
        }
        if (view is ViewGroup) {
            if (containsScrollContainer(view)) return false
            val density = view.resources.displayMetrics.density.coerceAtLeast(1f)
            if (view.height > (MAX_GROUP_HEIGHT_DP * density).toInt()) return false
        }
        return true
    }

    private fun containsScrollContainer(vg: ViewGroup): Boolean {
        for (i in 0 until vg.childCount) {
            val c = vg.getChildAt(i)
            if (c is ScrollView || c is HorizontalScrollView || c is ListView || c is WebView) return true
            if (c is ViewGroup && containsScrollContainer(c)) return true
        }
        return false
    }

    private fun buildAnimator(view: View, spec: PressSpec, density: Float): StateListAnimator {
        val pushPx = spec.pushDp * density
        val down = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, View.SCALE_X, spec.scale),
                ObjectAnimator.ofFloat(view, View.SCALE_Y, spec.scale),
                ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, pushPx),
            )
            duration = spec.downMs
            interpolator = DOWN_INTERP
        }
        val up = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, View.SCALE_X, 1f),
                ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f),
                ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, 0f),
            )
            duration = spec.upMs
            interpolator = UP_INTERP
        }
        return StateListAnimator().apply {
            addState(intArrayOf(android.R.attr.state_pressed), down)
            addState(IntArray(0), up)
        }
    }

    private fun ensureRippleForeground(view: View) {
        if (view.background is RippleDrawable || view.foreground != null) return
        val mask: Drawable = when (val bg = view.background) {
            is GradientDrawable -> (bg.constantState?.newDrawable()?.mutate() as? GradientDrawable)
                ?.apply { setColor(Color.WHITE) } ?: ColorDrawable(Color.WHITE)
            else -> ColorDrawable(Color.WHITE)
        }
        val rippleColor = if (Palette.dark) 0x26FFFFFF else 0x1F000000
        view.foreground = RippleDrawable(ColorStateList.valueOf(rippleColor), null, mask)
    }
}
