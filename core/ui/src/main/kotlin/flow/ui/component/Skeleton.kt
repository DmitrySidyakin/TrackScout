package flow.ui.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import flow.designsystem.component.Surface
import flow.designsystem.theme.AppTheme

/**
 * Grey stand-ins for the cards a list is loading, pulsing gently: the screen keeps its shape
 * while it loads instead of showing a spinner in the middle of nothing.
 */
@Composable
fun SkeletonList(
    modifier: Modifier = Modifier,
    count: Int = 6,
) {
    val transition = rememberInfiniteTransition(label = "Skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
        label = "Skeleton_Alpha",
    )
    Column(
        modifier = modifier
            .clipToBounds()
            .alpha(alpha)
            .padding(horizontal = AppTheme.spaces.mediumLarge, vertical = AppTheme.spaces.medium),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium),
    ) {
        repeat(count) { SkeletonCard() }
    }
}

@Composable
private fun SkeletonCard() = Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = AppTheme.shapes.large,
    tonalElevation = AppTheme.elevations.medium,
) {
    Column(
        modifier = Modifier.padding(AppTheme.spaces.large),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.mediumSmall),
    ) {
        Bar(widthFraction = 0.4f, height = 10.dp)
        Bar(widthFraction = 1f, height = 14.dp)
        Bar(widthFraction = 0.7f, height = 14.dp)
        Row(
            modifier = Modifier.padding(top = AppTheme.spaces.small),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium),
        ) {
            repeat(3) { Bar(width = 44.dp, height = 12.dp) }
        }
    }
}

@Composable
private fun Bar(
    height: Dp,
    widthFraction: Float? = null,
    width: Dp? = null,
) = Box(
    modifier = Modifier
        .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth(widthFraction ?: 1f))
        .height(height)
        .background(AppTheme.colors.onSurface.copy(alpha = 0.12f), AppTheme.shapes.small),
)
