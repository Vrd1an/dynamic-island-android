package com.dynamic.island.engine

import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import kotlin.math.sin

/**
 * Spring Physics Animator tailored to match iOS Dynamic Island fluid bounce and morphing.
 */
class SpringPhysicsAnimator {

    // Apple Spring Curves
    // Approximate iOS Spring Damping (~0.77 damping ratio)
    private val fluidInterpolator: TimeInterpolator = PathInterpolator(0.25f, 1f, 0.2f, 1f)

    /**
     * Animate width and height simultaneously with frame-by-frame hitbox updates
     */
    fun animateMorph(
        targetView: View,
        toWidthPx: Int,
        toHeightPx: Int,
        durationMs: Long = 380L,
        onUpdateFrame: ((currentWidth: Int) -> Unit)? = null,
        onEnd: (() -> Unit)? = null
    ): ValueAnimator {
        val startWidth = targetView.layoutParams.width.takeIf { it > 0 } ?: targetView.width
        val startHeight = targetView.layoutParams.height.takeIf { it > 0 } ?: targetView.height

        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = fluidInterpolator

            addUpdateListener { va ->
                val fraction = va.animatedValue as Float
                val currentWidth = (startWidth + (toWidthPx - startWidth) * fraction).toInt()
                val currentHeight = (startHeight + (toHeightPx - startHeight) * fraction).toInt()

                val params = targetView.layoutParams
                params.width = currentWidth
                params.height = currentHeight
                targetView.layoutParams = params

                onUpdateFrame?.invoke(currentWidth)
            }
        }

        animator.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
                onEnd?.invoke()
            }
        })

        animator.start()
        return animator
    }

    /**
     * Subtle bounce squeeze effect on tap (haptic visual pop)
     */
    fun performSqueezePop(view: View) {
        view.animate()
            .scaleX(0.94f)
            .scaleY(0.92f)
            .setDuration(90L)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(160L)
                    .setInterpolator(PathInterpolator(0.34f, 1.56f, 0.64f, 1f))
                    .start()
            }
            .start()
    }
}
