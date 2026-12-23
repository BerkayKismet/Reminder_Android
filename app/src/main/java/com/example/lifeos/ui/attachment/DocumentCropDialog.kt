package com.example.lifeos.ui.attachment

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberRangeSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.lifeos.R
import com.example.lifeos.domain.attachment.DocumentCrop
import com.example.lifeos.domain.model.Attachment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun DocumentCropDialog(
    attachment: Attachment,
    bitmap: Bitmap,
    onSaved: (Long) -> Unit,
    onDismiss: () -> Unit,
    viewModel: DocumentToolsViewModel = hiltViewModel(),
) {
    val horizontalRange = rememberRangeSliderState()
    val verticalRange = rememberRangeSliderState()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val crop = DocumentCrop(
        left = horizontalRange.startValue,
        top = verticalRange.startValue,
        right = horizontalRange.endValue,
        bottom = verticalRange.endValue,
    )
    val canSave = !busy && crop.left < crop.right && crop.top < crop.bottom
    val scope = rememberCoroutineScope()
    val name = stringResource(R.string.document_crop_name, attachment.displayName.substringBeforeLast('.'))
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.document_crop_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CropPreview(bitmap, crop)
                val horizontal = stringResource(R.string.document_crop_horizontal)
                Text(horizontal)
                RangeSlider(
                    state = horizontalRange,
                    onValueChange = {
                        horizontalRange.startValue = it.start
                        horizontalRange.endValue = it.endInclusive
                    },
                    enabled = !busy,
                    modifier = Modifier.semantics { contentDescription = horizontal },
                )
                val vertical = stringResource(R.string.document_crop_vertical)
                Text(vertical)
                RangeSlider(
                    state = verticalRange,
                    onValueChange = {
                        verticalRange.startValue = it.start
                        verticalRange.endValue = it.endInclusive
                    },
                    enabled = !busy,
                    modifier = Modifier.semantics { contentDescription = vertical },
                )
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (failed) {
                    Text(stringResource(R.string.document_crop_error), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = {
                busy = true
                failed = false
                scope.launch {
                    try {
                        val saved = viewModel.saveCrop(attachment, crop, name)
                        if (saved == null) failed = true else onSaved(saved.id)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        failed = true
                    } finally {
                        busy = false
                    }
                }
            }) { Text(stringResource(R.string.document_crop)) }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(R.string.document_cancel))
            }
        },
    )
}

@Composable
private fun CropPreview(bitmap: Bitmap, crop: DocumentCrop) {
    val outline = MaterialTheme.colorScheme.primary
    val ratio = bitmap.width.toFloat() / bitmap.height
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        Box(Modifier.width(minOf(maxWidth, 230.dp * ratio)).aspectRatio(ratio)) {
            Image(
                bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                contentDescription = stringResource(R.string.document_crop_preview),
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize(),
            )
            Canvas(Modifier.matchParentSize()) {
                drawRect(
                    color = outline,
                    topLeft = Offset(size.width * crop.left, size.height * crop.top),
                    size = Size(size.width * (crop.right - crop.left), size.height * (crop.bottom - crop.top)),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}
