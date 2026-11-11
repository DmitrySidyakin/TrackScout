package flow.ui.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import flow.designsystem.component.CircularProgressIndicator
import flow.designsystem.component.Icon
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.theme.AppTheme

/**
 * A full-screen image that can be zoomed with a pinch or a double tap and panned while zoomed.
 *
 * [placeholderSrc] (e.g. an already loaded thumbnail) is shown until [src] is loaded; [src] may be
 * null while it is still being resolved. Single-finger drags are left to the parent while the
 * image isn't zoomed, so it can be used inside a pager.
 */
@Composable
fun ZoomableRemoteImage(
    src: String?,
    placeholderSrc: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var state by remember(src) { mutableStateOf<AsyncImagePainter.State?>(null) }
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        scale = if (scale > 1f) 1f else DoubleTapScale
                        offset = Offset.Zero
                    },
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.size > 1 || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, MaxScale)
                            offset = if (scale > 1f) offset + event.calculatePan() else Offset.Zero
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val imageModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
        if (state !is AsyncImagePainter.State.Success) {
            AsyncImage(
                modifier = imageModifier,
                model = placeholderSrc,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
            )
        }
        if (src != null) {
            AsyncImage(
                modifier = imageModifier,
                model = src,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                onState = { state = it },
            )
        }
        when (state) {
            is AsyncImagePainter.State.Success -> Unit
            is AsyncImagePainter.State.Error -> if (placeholderSrc == null) {
                Icon(
                    modifier = Modifier.size(AppTheme.sizes.large),
                    icon = FlowIcons.ImagePlaceholder,
                    tint = AppTheme.colors.outline,
                    contentDescription = contentDescription,
                )
            }

            else -> CircularProgressIndicator(modifier = Modifier.size(AppTheme.sizes.medium))
        }
    }
}

private const val DoubleTapScale = 2.5f
private const val MaxScale = 5f
