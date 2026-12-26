package de.drehtuer.nexttimetracker.statistics

/** Where everything is in the graph, in pixels. The plot is divided evenly into [steps]. */
data class GraphFrame(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val steps: Int,
    val scale: Scale,
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val stepWidth: Float get() = width / steps

    fun leftOf(step: Int): Float = left + stepWidth * step

    fun centreOf(step: Int): Float = leftOf(step) + stepWidth / 2

    fun heightOf(minutes: Long): Float = height * minutes / scale.end

    fun yOf(minutes: Long): Float = bottom - heightOf(minutes)

    /** Bars leave less room between them if there are many. They are never wider than [widest]. */
    fun barWidth(widest: Float): Float = minOf(widest, stepWidth * if (steps <= FEW_STEPS) FEW_PART else MANY_PART)

    private companion object {
        const val FEW_STEPS = 12
        const val FEW_PART = 0.68f
        const val MANY_PART = 0.76f
    }
}
