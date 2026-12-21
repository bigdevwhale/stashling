package app.stashling.ui.find

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.stashling.domain.tr

/**
 * A saved picture on the whole screen (#5): pinch or double-tap to look closer, drag to move around,
 * a single tap or «back» to put it away.
 */
@Composable
fun PicViewer(img: ImageBitmap, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        var zoom by remember { mutableFloatStateOf(1f) }
        var pan by remember { mutableStateOf(Offset.Zero) }
        var size by remember { mutableStateOf(IntSize.Zero) }
        fun clampPan(p: Offset, z: Float): Offset {
            val mx = size.width * (z - 1) / 2f
            val my = size.height * (z - 1) / 2f
            return Offset(p.x.coerceIn(-mx, mx), p.y.coerceIn(-my, my))
        }
        Box(
            Modifier.fillMaxSize().background(Color(0xF0120D08)).onSizeChanged { size = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, move, gesture, _ ->
                        zoom = (zoom * gesture).coerceIn(1f, 6f)
                        pan = clampPan(pan + move, zoom)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { at ->
                            if (zoom > 1.05f) { zoom = 1f; pan = Offset.Zero }
                            else {
                                zoom = 2.5f
                                val c = Offset(size.width / 2f, size.height / 2f)
                                pan = clampPan((c - at) * (zoom - 1), zoom)
                            }
                        },
                        onTap = { onClose() },
                    )
                },
        ) {
            Image(
                img, null,
                Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y },
                contentScale = ContentScale.Fit,
            )
            if (zoom <= 1.05f) Text(
                tr("Разведите пальцы, чтобы приблизить · нажмите, чтобы закрыть", "Pinch to zoom · tap to close"),
                color = Color(0xFFF3E7D3), fontSize = 13.sp,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp, start = 24.dp, end = 24.dp)
                    .background(Color(0xCC120D08), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}
