package flow.topic

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.domain.usecase.ResolveFullImageUseCase
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
internal class ImageViewerViewModel @Inject constructor(
    private val resolveFullImageUseCase: ResolveFullImageUseCase,
) : ViewModel(), ContainerHost<ImageViewerState, Nothing> {

    override val container: Container<ImageViewerState, Nothing> = container(ImageViewerState())

    fun perform(action: ImageViewerAction) = when (action) {
        is ImageViewerAction.ImageShown -> resolveFullImage(action.image)
    }

    private fun resolveFullImage(image: PostImage) = intent {
        if (image !in state.fullImages) {
            val fullImage = resolveFullImageUseCase(image.src, image.link)
            reduce { state.copy(fullImages = state.fullImages + (image to fullImage)) }
        }
    }
}

/** [fullImages] are the resolved full-size image URLs of the shown post images. */
internal data class ImageViewerState(
    val fullImages: Map<PostImage, String> = emptyMap(),
)

internal sealed interface ImageViewerAction {
    data class ImageShown(val image: PostImage) : ImageViewerAction
}
