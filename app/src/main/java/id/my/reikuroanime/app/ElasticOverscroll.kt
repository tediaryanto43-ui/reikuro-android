package id.my.reikuroanime.app

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.sign

private const val MAX_STRETCH = 0.2f
private const val STIFFNESS = 500f

@Composable
fun rememberElasticOverscroll(): OverscrollEffect = remember { ElasticOverscroll() }

private class ElasticOverscroll : OverscrollEffect {
    private var pull by mutableFloatStateOf(0f)
    private var token = 0

    // Selalu false agar ketukan tidak pernah dianggap awal geser.
    override val isInProgress: Boolean
        get() = false

    override val node: DelegatableNode = StretchNode()

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset
    ): Offset {
        if (source != NestedScrollSource.UserInput) return performScroll(delta)
        token++
        var relaxed = 0f
        val y = delta.y
        if (pull != 0f && y != 0f && sign(y) != sign(pull)) {
            val next = pull + y
            if (sign(next) != sign(pull)) {
                relaxed = -pull
                pull = 0f
            } else {
                relaxed = y
                pull = next
            }
        }
        val left = Offset(delta.x, y - relaxed)
        val scrolled = performScroll(left)
        var over = left.y - scrolled.y
        if (abs(over) > 0.5f) {
            pull = (pull + over).coerceIn(-4000f, 4000f)
        } else {
            over = 0f
        }
        return Offset(scrolled.x, relaxed + scrolled.y + over)
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity
    ) {
        val mine = ++token
        var start = 0f
        if (pull == 0f) {
            val used = performFling(velocity)
            start = ((velocity.y - used.y) * 0.5f).coerceIn(-6000f, 6000f)
        } else {
            performFling(Velocity.Zero)
        }
        if (mine != token) return
        animate(
            initialValue = pull,
            targetValue = 0f,
            initialVelocity = start,
            animationSpec = spring(dampingRatio = 1f, stiffness = STIFFNESS)
        ) { value, _ ->
            if (mine == token) pull = value
        }
    }

    private inner class StretchNode : Modifier.Node(), LayoutModifierNode {
        override fun MeasureScope.measure(
            measurable: Measurable,
            constraints: Constraints
        ): MeasureResult {
            val placeable = measurable.measure(constraints)
            return layout(placeable.width, placeable.height) {
                placeable.placeWithLayer(0, 0) {
                    val p = pull
                    if (p != 0f && placeable.height > 0) {
                        val f = 1f - 1f / (abs(p) / placeable.height * 2f + 1f)
                        scaleY = 1f + f * MAX_STRETCH
                        transformOrigin = TransformOrigin(0.5f, if (p > 0f) 0f else 1f)
                    }
                }
            }
        }
    }
}
