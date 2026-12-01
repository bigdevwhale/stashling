package app.stashling.ui.kit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.stashling.data.Growth
import app.stashling.data.Lite
import app.stashling.domain.Kind
import app.stashling.domain.ago
import app.stashling.domain.minutes
import app.stashling.domain.tr

// ——— paper ———

/** A torn-edged paper label: cream, a thin brown rule, a soft drop shadow so it lifts off the picture. */
fun Modifier.label(corner: Dp = 6.dp, fill: Color = C.paper) = this
    .shadow(3.dp, RoundedCornerShape(corner), ambientColor = Color(0x55000000), spotColor = Color(0x55000000))
    .clip(RoundedCornerShape(corner))
    .background(fill)
    .background(Brush.verticalGradient(listOf(Color(0x10FFFFFF), Color(0x14806040))))
    .border(1.dp, C.paperEdge, RoundedCornerShape(corner))

/** A page: the paper of a sheet or a list, with a faint inner rule like a printed border. */
fun Modifier.page(corner: Dp = 14.dp) = this
    .clip(RoundedCornerShape(corner))
    .background(C.paper)
    .border(1.dp, C.paperEdge, RoundedCornerShape(corner))
    .padding(4.dp)
    .border(0.6.dp, C.paperEdge.copy(alpha = 0.6f), RoundedCornerShape(corner - 3.dp))

// ——— buttons ———

/** The main button: moss-green cloth with cream lettering. */
@Composable
fun Btn(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = C.moss, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 50.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(2.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.92f), color)))
            .border(1.dp, Color(0x33000000), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn.copy(color = C.paper), textAlign = TextAlign.Center) }
}

/** The second button: paper with an ink rule. */
@Composable
fun Ghost(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = C.ink, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 46.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(12.dp))
            .background(C.paper2.copy(alpha = 0.6f))
            .border(1.dp, C.paperEdge, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.btn.copy(color = color), textAlign = TextAlign.Center) }
}

/** A round icon button on a paper disc, for over pictures. */
@Composable
fun Round(ic: Ic, modifier: Modifier = Modifier, size: Dp = 44.dp, onClick: () -> Unit) {
    Box(modifier.size(size).label(size / 2).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(ic, C.ink, size * (if (ic.painted != null) 0.44f else 0.5f))
    }
}

/** An action under a picture: an icon over a word. */
@Composable
fun Action(ic: Ic, text: String, modifier: Modifier = Modifier, color: Color = C.ink, on: Boolean = false, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).background(if (on) C.goldLight.copy(alpha = 0.7f) else Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(ic, color, 24.dp)
        Spacer(Modifier.height(3.dp))
        Text(text, style = T.tiny.copy(color = color), textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
fun Link(text: String, modifier: Modifier = Modifier, color: Color = C.ink2, onClick: () -> Unit) {
    Text(text, style = T.small.copy(color = color), modifier = modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp))
}

/** Words to pick one of, underlined when chosen: «Ждут · Все · Начищенные». */
@Composable
fun <K> Tabs(items: List<Pair<K, String>>, cur: K, modifier: Modifier = Modifier, onPick: (K) -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        for ((k, name) in items) {
            val on = k == cur
            Text(
                name,
                style = T.uiM.copy(color = if (on) C.ink else C.faint),
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onPick(k) }
                    .drawBehind { if (on) drawLine(C.rust, Offset(8f, size.height - 6f), Offset(size.width - 8f, size.height - 6f), 3f, StrokeCap.Round) }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
fun <K> Segments(items: List<Pair<K, String>>, cur: K, onPick: (K) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((k, name) in items) {
            val on = cur == k
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (on) C.moss else C.paper2.copy(alpha = 0.6f))
                    .border(1.dp, if (on) C.mossDeep else C.paperEdge, RoundedCornerShape(10.dp))
                    .clickable { onPick(k) },
                contentAlignment = Alignment.Center,
            ) { Text(name, style = T.small.copy(color = if (on) C.paper else C.ink), textAlign = TextAlign.Center) }
        }
    }
}

// ——— top bar, sheet, field ———

@Composable
fun TopBar(title: String = "", sub: String = "", onDark: Boolean = false, right: @Composable () -> Unit = {}, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Round(Ic.BACK, size = 42.dp, onClick = onBack)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            if (title.isNotEmpty()) Text(title, style = T.title.copy(color = if (onDark) C.paper else C.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, style = T.small.copy(color = if (onDark) C.paper2 else C.ink2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        right()
    }
}

/** A page from below over a dim scrim. Back or a tap on the scrim closes it. */
@Composable
fun BoxScope.Sheet(open: Boolean, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (open) BackHandler(onBack = onClose)
    AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(C.scrim).clickable(remember { MutableInteractionSource() }, null, onClick = onClose))
    }
    AnimatedVisibility(open, modifier = Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(C.paper)
                .border(1.dp, C.paperEdge, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(42.dp).height(4.dp).clip(CircleShape).background(C.paperEdge))
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

/** A writing line on paper. */
@Composable
fun Field(
    value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, style: TextStyle = T.body,
    single: Boolean = true, done: ImeAction = ImeAction.Done, onDone: () -> Unit = {},
) {
    Box(
        modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x66FFFFFF)).border(1.dp, C.paperEdge, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (value.isEmpty()) Text(hint, style = style.copy(color = C.faint))
        var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
        if (tfv.text != value) tfv = TextFieldValue(value, TextRange(value.length))
        BasicTextField(
            tfv, { tfv = it; if (it.text != value) onChange(it.text) }, Modifier.fillMaxWidth(), textStyle = style, singleLine = single, maxLines = if (single) 1 else 8,
            cursorBrush = SolidColor(C.rust),
            keyboardOptions = KeyboardOptions(imeAction = done), keyboardActions = KeyboardActions(onAny = { onDone() }),
        )
    }
}

// ——— a find in a list ———

/** A find as a treasure on the shelf: its art (dusty if forgotten), title, site and age. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FindRow(f: Lite, now: Long, modifier: Modifier = Modifier, snippet: String = "", extra: String = "", onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val dust = Growth.dust(f, now)
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Treasure(Growth.item(f), 48.dp, dust = dust)
            if (dust == app.stashling.data.Dust.BRIGHT && f.opened == 0L) Glint(Modifier.align(Alignment.TopEnd))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                f.title.ifBlank { f.host.ifBlank { Kind.of(f.kind).one.replaceFirstChar { it.uppercase() } } },
                style = T.item.copy(color = if (dust >= app.stashling.data.Dust.GREY) C.ink2 else C.ink),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val bits = buildList {
                if (f.host.isNotEmpty()) add(f.host)
                add(ago(f.saved, now))
                if (f.minutes > 0 && Kind.of(f.kind) != Kind.NOTE) add(minutes(f.minutes))
                if (f.lost) add(tr("окаменела", "turned to stone"))
                if (extra.isNotEmpty()) add(extra)
            }
            Text(bits.joinToString(" · "), style = T.tiny, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (snippet.isNotEmpty()) Text(snippet, style = T.italic.copy(fontSize = T.small.fontSize, lineHeight = T.small.lineHeight), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A little four-pointed glint on a fresh treasure. */
@Composable
fun Glint(modifier: Modifier = Modifier, size: Dp = 14.dp, color: Color = C.gold) {
    Canvas(modifier.size(size)) {
        val c = Offset(this.size.width / 2, this.size.height / 2); val r = this.size.minDimension / 2
        val p = Path().apply {
            moveTo(c.x, c.y - r); quadraticTo(c.x, c.y, c.x + r, c.y); quadraticTo(c.x, c.y, c.x, c.y + r)
            quadraticTo(c.x, c.y, c.x - r, c.y); quadraticTo(c.x, c.y, c.x, c.y - r); close()
        }
        drawPath(p, color)
    }
}

/** A header in small capitals between parts of a page. */
@Composable
fun Section(title: String, modifier: Modifier = Modifier) {
    Text(title.uppercase(), style = T.tiny.copy(letterSpacing = T.tiny.fontSize * 0.14f, color = C.ink2), modifier = modifier.padding(top = 16.dp, bottom = 6.dp))
}

/** A thin pen stroke under a word. */
@Composable
fun Rule(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(1.dp).background(C.paperEdge.copy(alpha = 0.7f)))

@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, style = T.italic, modifier = modifier.widthIn(max = 420.dp), textAlign = TextAlign.Center)
}

// ——— line icons ———

/**
 * Icons. Those with a meaning are painted (Codex, res/drawable-nodpi/ic_<name>); the plain signs
 * (back, arrows, close, check, plus) stay as pen lines, crisp at any size and in any colour.
 */
enum class Ic(val painted: String? = null) {
    BACK, LEFT, RIGHT, DOWN, CLOSE, CHECK, PLUS, MORE,
    SEARCH("search"), GEAR("gear"), TENT("tent"), PAW("paw"), OPEN("open"), BOOK("book"), MOVE("move"), RUNE("rune"),
    PEN("pen"), GEM("gem"), BUNDLE("bundle"), SHARE("share"), DROP("drop"), RESTORE("restore"), TRASH("trash"),
    ARCHIVE("archive"), IMPORT("import"), EXPORT("export"), SPARK("spark"), TITLE("title"), HELP("help"),
    GLOBE("globe"), BUG("bug"), IDEA("idea"), BELL("bell"), CHAT("chat"), HEART("heart"), BROOM("broom"),
}

/** A painted icon is drawn a little larger than a pen one: its picture has a margin and softer edges. */
@Composable
fun Icon(ic: Ic, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val img = ic.painted?.let { remember(it) { Art.get(ctx, "ic_$it") } }
    if (img != null) {
        androidx.compose.foundation.Image(img, null, modifier.size(size * 1.4f), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
        return
    }
    Canvas(modifier.size(size)) { drawIcon(ic, color) }
}

private fun DrawScope.drawIcon(ic: Ic, color: Color) {
    val u = size.minDimension / 24f
    val st = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(vararg pts: Float, close: Boolean = false) = Path().apply {
        moveTo(pts[0] * u, pts[1] * u)
        var i = 2
        while (i < pts.size) { lineTo(pts[i] * u, pts[i + 1] * u); i += 2 }
        if (close) close()
    }
    fun line(vararg pts: Float, close: Boolean = false) = drawPath(p(*pts, close = close), color, style = st)
    fun circle(x: Float, y: Float, r: Float) = drawCircle(color, r * u, Offset(x * u, y * u), style = st)
    fun curve(build: Path.() -> Unit) = drawPath(Path().apply(build), color, style = st)
    when (ic) {
        Ic.BACK -> line(15f, 5f, 8f, 12f, 15f, 19f)
        Ic.LEFT -> line(14f, 6f, 8f, 12f, 14f, 18f)
        Ic.RIGHT -> line(10f, 6f, 16f, 12f, 10f, 18f)
        Ic.DOWN -> line(6f, 10f, 12f, 16f, 18f, 10f)
        Ic.SEARCH -> { circle(10.5f, 10.5f, 6f); line(15f, 15f, 20f, 20f) }
        Ic.PLUS -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
        Ic.CLOSE -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
        Ic.CHECK -> line(5f, 12.5f, 10f, 17f, 19f, 7f)
        Ic.MORE -> { drawCircle(color, 1.8f * u, Offset(5f * u, 12f * u)); drawCircle(color, 1.8f * u, Offset(12f * u, 12f * u)); drawCircle(color, 1.8f * u, Offset(19f * u, 12f * u)) }
        Ic.GEAR -> {
            circle(12f, 12f, 3f)
            for (k in 0 until 8) {
                val a = Math.PI * k / 4
                val c = kotlin.math.cos(a).toFloat(); val s = kotlin.math.sin(a).toFloat()
                line(12 + 6f * c, 12 + 6f * s, 12 + 8.6f * c, 12 + 8.6f * s)
            }
            circle(12f, 12f, 6f)
        }
        Ic.TENT -> { line(3f, 20f, 12f, 5f, 21f, 20f, close = true); line(12f, 5f, 12f, 3f); line(9f, 20f, 12f, 14f, 15f, 20f) }
        Ic.PAW -> {
            curve { moveTo(7f * u, 17f * u); cubicTo(7f * u, 12f * u, 17f * u, 12f * u, 17f * u, 17f * u); cubicTo(17f * u, 20.5f * u, 7f * u, 20.5f * u, 7f * u, 17f * u) }
            circle(6f, 10f, 1.8f); circle(10f, 6.5f, 1.8f); circle(14f, 6.5f, 1.8f); circle(18f, 10f, 1.8f)
        }
        Ic.OPEN -> { line(14f, 4f, 20f, 4f, 20f, 10f); line(20f, 4f, 11f, 13f); line(17f, 14f, 17f, 20f, 4f, 20f, 4f, 7f, 10f, 7f) }
        Ic.BOOK -> { line(12f, 6f, 12f, 20f); curve { moveTo(12f * u, 6f * u); cubicTo(9f * u, 4f * u, 5f * u, 4f * u, 3f * u, 5f * u); lineTo(3f * u, 19f * u); cubicTo(5f * u, 18f * u, 9f * u, 18f * u, 12f * u, 20f * u); cubicTo(15f * u, 18f * u, 19f * u, 18f * u, 21f * u, 19f * u); lineTo(21f * u, 5f * u); cubicTo(19f * u, 4f * u, 15f * u, 4f * u, 12f * u, 6f * u) } }
        Ic.MOVE -> { line(4f, 8f, 18f, 8f); line(14f, 4f, 18f, 8f, 14f, 12f); line(20f, 16f, 6f, 16f); line(10f, 12f, 6f, 16f, 10f, 20f) }
        Ic.RUNE -> { line(8f, 3f, 8f, 21f); line(8f, 4f, 16f, 9f, 8f, 13f); line(8f, 13f, 16f, 20f) }
        Ic.PEN -> { line(4f, 20f, 5f, 15f, 16f, 4f, 20f, 8f, 9f, 19f, close = true); line(13f, 7f, 17f, 11f) }
        Ic.GEM -> { line(7f, 4f, 17f, 4f, 21f, 9f, 12f, 20f, 3f, 9f, close = true); line(3f, 9f, 21f, 9f); line(9f, 9f, 12f, 20f, 15f, 9f) }
        Ic.BUNDLE -> {
            curve { moveTo(6f * u, 10f * u); cubicTo(2f * u, 14f * u, 4f * u, 21f * u, 12f * u, 21f * u); cubicTo(20f * u, 21f * u, 22f * u, 14f * u, 18f * u, 10f * u) }
            line(6f, 10f, 18f, 10f); line(9f, 10f, 7f, 4f); line(15f, 10f, 17f, 4f)
        }
        Ic.SHARE -> { circle(18f, 5f, 2.5f); circle(6f, 12f, 2.5f); circle(18f, 19f, 2.5f); line(8.2f, 10.8f, 15.8f, 6.3f); line(8.2f, 13.2f, 15.8f, 17.7f) }
        Ic.DROP -> { line(4f, 6f, 20f, 6f); line(9f, 6f, 9f, 4f, 15f, 4f, 15f, 6f); curve { moveTo(12f * u, 10f * u); lineTo(12f * u, 20f * u) }; line(8f, 16f, 12f, 20f, 16f, 16f) }
        Ic.RESTORE -> { curve { moveTo(5f * u, 12f * u); cubicTo(5f * u, 7f * u, 9f * u, 4f * u, 13f * u, 4f * u); cubicTo(17.5f * u, 4f * u, 20f * u, 8f * u, 20f * u, 12f * u); cubicTo(20f * u, 16f * u, 17f * u, 20f * u, 12f * u, 20f * u) }; line(2f, 9f, 5f, 12f, 8f, 9f) }
        Ic.TRASH -> { line(4f, 6f, 20f, 6f); line(9f, 6f, 9f, 3.5f, 15f, 3.5f, 15f, 6f); line(6f, 6f, 7f, 20f, 17f, 20f, 18f, 6f); line(10f, 10f, 10f, 16f); line(14f, 10f, 14f, 16f) }
        Ic.ARCHIVE -> { curve { moveTo(3f * u, 6f * u); cubicTo(7f * u, 9f * u, 9f * u, 16f * u, 12f * u, 20f * u); cubicTo(15f * u, 16f * u, 17f * u, 9f * u, 21f * u, 6f * u) }; line(10f, 14f, 14f, 14f) }
        Ic.IMPORT -> { line(12f, 3f, 12f, 15f); line(7f, 10f, 12f, 15f, 17f, 10f); line(4f, 17f, 4f, 21f, 20f, 21f, 20f, 17f) }
        Ic.EXPORT -> { line(12f, 15f, 12f, 3f); line(7f, 8f, 12f, 3f, 17f, 8f); line(4f, 17f, 4f, 21f, 20f, 21f, 20f, 17f) }
        Ic.GLOBE, Ic.BUG, Ic.IDEA, Ic.BELL, Ic.CHAT, Ic.HEART, Ic.BROOM -> circle(12f, 12f, 8f)
        Ic.HELP -> { circle(12f, 12f, 9f); curve { moveTo(9.2f * u, 9.5f * u); cubicTo(9.2f * u, 6.2f * u, 14.8f * u, 6.2f * u, 14.8f * u, 9.5f * u); cubicTo(14.8f * u, 11.8f * u, 12f * u, 11.8f * u, 12f * u, 14f * u) }; drawCircle(color, 1.1f * u, Offset(12f * u, 17.3f * u)) }
        Ic.TITLE -> { line(5f, 6f, 5f, 4f, 19f, 4f, 19f, 6f); line(12f, 4f, 12f, 20f); line(9f, 20f, 15f, 20f) }
        Ic.SPARK -> curve {
            moveTo(12f * u, 3f * u); quadraticTo(12f * u, 12f * u, 21f * u, 12f * u); quadraticTo(12f * u, 12f * u, 12f * u, 21f * u)
            quadraticTo(12f * u, 12f * u, 3f * u, 12f * u); quadraticTo(12f * u, 12f * u, 12f * u, 3f * u)
        }
    }
}
