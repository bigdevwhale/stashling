package app.stashling.ui.kit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import app.stashling.data.Dust
import java.io.File

/** Screens are drawn still (no breathing) for renders and screenshots. */
object Still { @Volatile var on = false }

/** Pictures from res/drawable-nodpi by name, decoded once. */
object Art {
    private val cache = HashMap<String, ImageBitmap?>()

    @SuppressLint("DiscouragedApi")
    @Synchronized fun get(ctx: Context, name: String): ImageBitmap? = cache.getOrPut(name) {
        val id = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
        if (id == 0) null else BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false })?.asImageBitmap()
    }

    /** A saved picture, scaled down for a thumbnail. */
    @Synchronized fun file(f: File, max: Int = 480): ImageBitmap? = cache.getOrPut("file:" + f.path + ":" + max) {
        if (!f.exists()) return@getOrPut null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var s = 1
        while (maxOf(o.outWidth, o.outHeight) / s > max) s *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()
    }
}

@Composable
fun Pic(name: String, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Fit, alpha: Float = 1f, filter: ColorFilter? = null) {
    val ctx = LocalContext.current
    val img = remember(name) { Art.get(ctx, name) } ?: return
    Image(img, null, modifier, contentScale = scale, alpha = alpha, colorFilter = filter)
}

/** The frames on every creature's sheet. */
object Pose {
    const val YOUNG = 0
    const val GROWN = 1
    const val OLD = 2
    const val CARRY = 3
    const val ASLEEP = 4
    const val GLAD = 5
    fun of(stage: Int) = stage.coerceIn(0, 2)
}

/** A creature from its sheet; it breathes slowly unless the screen is still. */
@Composable
fun Creature(species: String, pose: Int, size: Dp, modifier: Modifier = Modifier, filter: ColorFilter? = null, alpha: Float = 1f, breathe: Boolean = true) {
    val k = if (breathe && !Still.on && pose != Pose.CARRY) {
        val t = rememberInfiniteTransition(label = "breath")
        val v by t.animateFloat(1f, if (pose == Pose.ASLEEP) 1.03f else 1.018f, infiniteRepeatable(tween(if (pose == Pose.ASLEEP) 2600 else 1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "k")
        v
    } else 1f
    Box(modifier.size(size), contentAlignment = Alignment.BottomCenter) {
        Pic(
            "pet_${species}_$pose",
            Modifier.size(size).alpha(alpha).graphicsLayer { scaleY = k; transformOrigin = TransformOrigin(0.5f, 1f) },
            filter = filter,
        )
    }
}

/** An unmet guest: a dark shape in the grass. */
val Shadow = ColorFilter.tint(Color(0xFF2E2A22), androidx.compose.ui.graphics.BlendMode.SrcIn)

private fun grey(sat: Float, dim: Float, tint: FloatArray = floatArrayOf(0f, 0f, 0f)): ColorFilter {
    val m = ColorMatrix().apply { setToSaturation(sat) }
    val v = m.values.copyOf()
    for (r in 0..2) {
        for (c in 0..2) v[r * 5 + c] *= dim
        v[r * 5 + 4] += tint[r]
    }
    return ColorFilter.colorMatrix(ColorMatrix(v))
}

/** How a treasure looks: bright when fresh or polished, greyer with dust, blue-white with frost. */
fun dustFilter(d: Dust): ColorFilter? = when (d) {
    Dust.FRESH, Dust.BRIGHT -> null
    Dust.DUSTY -> grey(0.55f, 0.92f, floatArrayOf(14f, 12f, 8f))
    Dust.GREY -> grey(0.2f, 0.82f, floatArrayOf(30f, 28f, 24f))
    Dust.FROST -> grey(0.1f, 0.75f, floatArrayOf(48f, 62f, 78f))
}

/** A treasure of a find, by its art index (Kind.item, COIN, FOSSIL). */
@Composable
fun Treasure(index: Int, size: Dp, modifier: Modifier = Modifier, dust: Dust = Dust.FRESH) {
    Pic("item_$index", modifier.size(size), filter = dustFilter(dust))
}

fun season(month: Int) = when (month) { 2, 3, 4 -> "spring"; 5, 6, 7 -> "summer"; 8, 9, 10 -> "autumn"; else -> "winter" }
