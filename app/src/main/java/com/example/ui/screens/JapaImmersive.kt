package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.audio.BeadPlayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Saffron = Color(0xFFF2A33A)
private val GoldLight = Color(0xFFFFE08A)
private val DivineGold = Color(0xFFFFD54F)

/** The kinds of mala a devotee can choose; each has its own bead look. */
data class MalaType(
    val id: String,
    val nameEn: String,
    val nameHi: String,
    val light: Color,
    val base: Color,
    val dark: Color,
    val ridged: Boolean = false,
    val gloss: Float = 0.5f,
    val bgTop: Color = Color(0xFF0E0612),
    val bgBottom: Color = Color(0xFF3B1608),
    val accent: Color = Color(0xFFF2A33A),
    val flow: Color = Color(0xFFFF9EC4),
    val size: Float = 1f
)

val malaTypes = listOf(
    MalaType("rudraksha", "Rudraksha", "रुद्राक्ष", Color(0xFFC08A55), Color(0xFF7A4B24), Color(0xFF3E2210), ridged = true, gloss = 0.28f, bgTop = Color(0xFF0E0612), bgBottom = Color(0xFF3B1608), accent = Color(0xFFF2A33A), flow = Color(0xFFFF9EC4), size = 1.1f),
    MalaType("tulsi", "Tulsi", "तुलसी", Color(0xFFB59A62), Color(0xFF6E5530), Color(0xFF33260F), gloss = 0.35f, bgTop = Color(0xFF050F08), bgBottom = Color(0xFF1B3D1C), accent = Color(0xFF8BC34A), flow = Color(0xFFC8F7D0), size = 0.82f),
    MalaType("chandan", "Chandan (Sandalwood)", "चंदन", Color(0xFFF3DEB0), Color(0xFFD1A867), Color(0xFF8C6530), gloss = 0.5f, bgTop = Color(0xFF160F06), bgBottom = Color(0xFF5C3E1A), accent = Color(0xFFF3DEB0), flow = Color(0xFFFFB3A7), size = 0.95f),
    MalaType("sphatik", "Sphatik (Crystal)", "स्फटिक", Color(0xFFFFFFFF), Color(0xFFCFE4F2), Color(0xFF7FA6C2), gloss = 0.95f, bgTop = Color(0xFF040A16), bgBottom = Color(0xFF12335A), accent = Color(0xFF8FD3FF), flow = Color(0xFFFFE9A8)),
    MalaType("kamalgatta", "Kamal Gatta (Lotus seed)", "कमलगट्टा", Color(0xFF7C7469), Color(0xFF3F3A33), Color(0xFF16130F), gloss = 0.4f, bgTop = Color(0xFF10081A), bgBottom = Color(0xFF3C1B47), accent = Color(0xFFD98AE8), flow = Color(0xFFFFD180), size = 1.05f),
    MalaType("moonga", "Moonga (Coral)", "मूँगा", Color(0xFFFF8A78), Color(0xFFD1301F), Color(0xFF6E0E06), gloss = 0.7f, bgTop = Color(0xFF160303), bgBottom = Color(0xFF5A0F0B), accent = Color(0xFFFF7A5C), flow = Color(0xFFFFE0B2), size = 0.9f)
)

data class JapaMantraOption(val id: String, val title: String, val verse: String)

/**
 * Full-screen Japa mala: a big 3D ring of beads seen from the front, with the bead nearest you in the
 * thumb's hold. Every tap (or small drag) draws one bead through; the whole ring slides along its thread,
 * the thumb presses, a wooden click and a haptic pulse follow. When a mala completes, the phone vibrates
 * for about a second and the deity of the chosen mantra is greeted by name.
 */
@Composable
fun JapaImmersive(
    isEng: Boolean,
    malaTypeId: String,
    onMalaType: (String) -> Unit,
    mantraOptions: List<JapaMantraOption>,
    selectedMantraId: String,
    onMantra: (String) -> Unit,
    mantraTitle: String,
    mantraVerse: String,
    customMantraText: String,
    onCustomText: (String) -> Unit,
    count: Int,
    beadsPerMala: Int,
    targetMalas: Int,
    onTap: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { BeadPlayer.init(context) }

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val beads = beadsPerMala.coerceAtLeast(1)
    val inMala = count % beads
    val malasDone = count / beads
    val total = beads * targetMalas.coerceAtLeast(1)
    val mala = malaTypes.firstOrNull { it.id == malaTypeId } ?: malaTypes.first()
    // The whole screen takes the colours of the chosen mala, fading from the old look to the new one
    val themeSpec = tween<Color>(900, easing = FastOutSlowInEasing)
    val bgTop by androidx.compose.animation.animateColorAsState(mala.bgTop, themeSpec, label = "bgTop")
    val bgBottom by androidx.compose.animation.animateColorAsState(mala.bgBottom, themeSpec, label = "bgBottom")
    val accent by androidx.compose.animation.animateColorAsState(mala.accent, themeSpec, label = "accent")
    val flow by androidx.compose.animation.animateColorAsState(mala.flow, themeSpec, label = "flow")
    // A ring of light spreads out from the centre whenever the mala is changed
    val burst = remember { Animatable(1f) }
    var firstMala by remember { mutableStateOf(true) }
    LaunchedEffect(malaTypeId) {
        if (firstMala) { firstMala = false } else { burst.snapTo(0f); burst.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    }

    // Ring position in beads. It follows the count with a little overshoot so every bead "clicks" into place.
    val pos = remember { Animatable(count.toFloat()) }
    LaunchedEffect(count) {
        pos.animateTo(count.toFloat(), spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
    }
    // The thumb presses down as it draws a bead
    val press = remember { Animatable(0f) }
    LaunchedEffect(count) {
        press.snapTo(1f)
        press.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
    }

    // Completed-mala greeting
    var prevCount by remember { mutableIntStateOf(count) }
    var showGreeting by remember { mutableStateOf(false) }
    LaunchedEffect(count) {
        if (count > prevCount && count > 0 && count % beads == 0) showGreeting = true
        prevCount = count
    }

    fun draw() {
        BeadPlayer.click()
        onTap()
    }

    val infinite = rememberInfiniteTransition(label = "ambient")
    val drift by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(90_000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )
    val embers = remember { List(30) { i -> floatArrayOf(((i * 37) % 100) / 100f, ((i * 53) % 100) / 100f, 0.4f + ((i * 17) % 60) / 100f, 2f + (i % 5)) } }

    var targetPos by remember { mutableStateOf(Offset.Unspecified) }
    // Areas that are controls (buttons, pickers, the mantra box) never count a bead
    val blocked = remember { mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }
    var malaMenu by remember { mutableStateOf(false) }
    var mantraMenu by remember { mutableStateOf(false) }
    var menuClosedAt by remember { mutableLongStateOf(0L) }
    val arrive = remember { Animatable(0f) }
    val arriveScope = rememberCoroutineScope()
    val verseColor = androidx.compose.ui.graphics.lerp(androidx.compose.ui.graphics.lerp(Color.White, accent, 0.22f), DivineGold, arrive.value)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(bgTop.dim(0.7f), bgTop, bgBottom, bgTop.dim(0.5f))))
                .pointerInput(Unit) {
                    // One touch is one count, however long it is held. A long swipe across the screen
                    // draws one extra bead for each stretch of finger travel.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val onControl = blocked.values.any { it.contains(down.position) } ||
                            malaMenu || mantraMenu || System.currentTimeMillis() - menuClosedAt < 400
                        if (onControl) {
                            // wait for the finger to lift without counting anything
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (ev.changes.all { it.changedToUpIgnoreConsumed() || !it.pressed }) break
                            }
                            return@awaitEachGesture
                        }
                        var total = 0f
                        var last = down.position
                        var counted = 0
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (ch.changedToUpIgnoreConsumed()) { if (counted == 0) draw(); break }
                            val d = ch.position - last
                            total += abs(d.x) + abs(d.y)
                            last = ch.position
                            while (total >= 160f * (counted + 1)) { counted++; draw() }
                            if (total > viewConfiguration.touchSlop) ch.consume()
                        }
                    }
                }
        ) {
            // Background: a slowly turning lotus mandala and rising embers, both quietly alive
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height * 0.46f)
                val maxR = size.minDimension * 0.62f
                drawCircle(
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.16f + 0.1f * press.value), Color.Transparent), center = c, radius = maxR * 1.3f),
                    radius = maxR * 1.3f, center = c
                )
                if (burst.value < 1f) drawCircle(accent.copy(alpha = (1f - burst.value) * 0.6f), radius = maxR * (0.2f + 1.3f * burst.value), center = c, style = Stroke(width = 6f + 10f * (1f - burst.value)))
                val spin = drift * 360f * 2f + pos.value * 1.5f
                for (ring in 0..2) {
                    val petals = 12 + ring * 6
                    val len = maxR * (0.55f + ring * 0.2f)
                    val wid = len * (0.2f - ring * 0.03f)
                    for (k in 0 until petals) {
                        rotate(degrees = spin * (if (ring % 2 == 0) 1f else -1f) * 0.5f + k * 360f / petals, pivot = c) {
                            val p = Path().apply {
                                moveTo(c.x, c.y - len * 0.25f)
                                quadraticTo(c.x + wid, c.y - len * 0.65f, c.x, c.y - len)
                                quadraticTo(c.x - wid, c.y - len * 0.65f, c.x, c.y - len * 0.25f)
                                close()
                            }
                            drawPath(p, GoldLight.copy(alpha = 0.07f - ring * 0.012f), style = Stroke(width = 1.6f))
                        }
                    }
                }
                for (e in embers) {
                    val prog = ((drift * 40f * e[2] + e[1]) % 1f)
                    val y = size.height * (1f - prog)
                    val x = size.width * e[0] + sin((prog * 6f + e[1] * 9f).toDouble()).toFloat() * 18f
                    val a = (sin(prog * PI).toFloat()).coerceIn(0f, 1f) * 0.55f
                    drawCircle(GoldLight.copy(alpha = a), radius = e[3], center = Offset(x, y))
                }
            }

            Column(
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth().onGloballyPositioned { blocked["top"] = it.boundsInRoot() }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White) }
                    Spacer(Modifier.weight(1f))
                    // Which mala
                    Box {
                        SelectorChip((if (isEng) "Mala: " else "माला: ") + (if (isEng) mala.nameEn.substringBefore(" (") else mala.nameHi) + "  ▾") { malaMenu = true }
                        DropdownMenu(expanded = malaMenu, onDismissRequest = { malaMenu = false; menuClosedAt = System.currentTimeMillis() }) {
                            malaTypes.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(if (isEng) m.nameEn else m.nameHi) },
                                    onClick = { onMalaType(m.id); malaMenu = false; menuClosedAt = System.currentTimeMillis() }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                // Which mantra
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.onGloballyPositioned { blocked["picker"] = it.boundsInRoot() }) {
                Box {
                    SelectorChip((if (selectedMantraId == "custom") "✎ " else "") + "$mantraTitle  ▾") { mantraMenu = true }
                    DropdownMenu(expanded = mantraMenu, onDismissRequest = { mantraMenu = false; menuClosedAt = System.currentTimeMillis() }) {
                        mantraOptions.forEach { m ->
                            DropdownMenuItem(text = { Text(m.title) }, onClick = { onMantra(m.id); mantraMenu = false; menuClosedAt = System.currentTimeMillis() })
                        }
                    }
                }
                if (selectedMantraId != "custom") {
                    SelectorChip(if (isEng) "✎ Custom" else "✎ अपना मंत्र") { onMantra("custom") }
                }
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { val sc = 1f + 0.06f * arrive.value; scaleX = sc; scaleY = sc }
                        .onGloballyPositioned { c ->
                            blocked["mantra"] = c.boundsInRoot()
                            val o = c.positionInWindow()
                            targetPos = Offset(o.x + c.size.width / 2f, o.y + c.size.height / 2f)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedMantraId == "custom") {
                        androidx.compose.foundation.text.BasicTextField(
                            value = customMantraText,
                            onValueChange = onCustomText,
                            textStyle = androidx.compose.ui.text.TextStyle(color = verseColor, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 22.sp, shadow = androidx.compose.ui.graphics.Shadow(DivineGold, blurRadius = 4f + 56f * arrive.value)),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.Center) {
                                    if (customMantraText.isEmpty()) Text(
                                        if (isEng) "Tap here and type your mantra or name" else "यहाँ अपना मंत्र या नाम लिखें",
                                        color = Color.White.copy(alpha = 0.45f), fontSize = 14.sp, textAlign = TextAlign.Center
                                    )
                                    inner()
                                }
                            }
                        )
                    } else if (mantraVerse.isNotBlank()) {
                        Text(
                            mantraVerse,
                            color = verseColor,
                            style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(DivineGold, blurRadius = 4f + 56f * arrive.value)),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 21.sp,
                            maxLines = 3,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    } else Spacer(Modifier.height(24.dp))
                }

                // The mala
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawMala(mala, beads, pos.value, press.value, accent, if (count > 0 && inMala == 0) beads else inMala)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.offset(y = (-22).dp)) {
                        Text(
                            text = "$inMala",
                            color = Color.White,
                            fontSize = (68f + 6f * press.value).sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEng) "of $beads  ·  Mala ${malasDone + 1} of $targetMalas" else "$beads में  ·  माला ${malasDone + 1} / $targetMalas",
                            color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isEng) "$count of $total chants" else "$count / $total जप",
                            color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp
                        )
                    }
                }

                Text(
                    text = if (isEng) "Tap anywhere, or draw your finger across, to turn a bead" else "मनका सरकाने के लिए कहीं भी छुएँ या उँगली फिराएँ",
                    color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.onGloballyPositioned { blocked["bottom"] = it.boundsInRoot() }) {
                    SmallAction(if (isEng) "Undo one" else "एक वापस", onUndo)
                    SmallAction(if (isEng) "Reset" else "रीसेट", onReset)
                }
            }

            FloatingNames(flow = flow, count = count, text = if (selectedMantraId == "custom") customMantraText.ifBlank { mantraTitle } else mantraTitle, target = targetPos, onArrive = { arriveScope.launch { arrive.snapTo(1f); arrive.animateTo(0f, tween(900)) } })

            if (showGreeting) {
                val (title, subtitle) = greetingFor(selectedMantraId, customMantraText, isEng)
                MalaGreeting(
                    title = title,
                    subtitle = subtitle,
                    footer = if (isEng) "Mala ${count / beads} complete" else "माला ${count / beads} पूर्ण",
                    shareLabel = if (isEng) "Share" else "साझा करें",
                    mantraLine = mantraTitle,
                    onDismiss = { showGreeting = false }
                )
            }
        }
    }
}

/**
 * Draws the mala as a ring seen from the front and slightly above: the bead in the thumb's hold is at the
 * bottom, nearest and biggest; beads shrink and dim as they travel round the back. The first bead is the
 * larger guru (Sumeru) bead with its tassel, and it travels with the ring.
 */
private fun DrawScope.drawMala(mala: MalaType, beads: Int, pos: Float, press: Float, accent: Color, counted: Int) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    val rx = size.width * 0.43f
    val ry = (size.height * 0.40f).coerceAtMost(size.width * 0.52f)
    val step = (2 * PI / beads).toFloat()
    // bead size so neighbours just touch at the front, where the ring is widest-spaced
    val frontSpacing = 2f * PI.toFloat() * rx / beads
    val baseR = (frontSpacing * 0.5f * mala.size).coerceIn(9f, size.width * 0.052f)

    // Thumb, behind the front beads: it presses down as a bead is drawn
    val thumbTop = cy + ry - baseR * 1.6f + press * baseR * 0.9f
    rotate(degrees = -7f, pivot = Offset(cx, thumbTop + baseR * 3f)) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFD59A72).copy(alpha = 0.92f), Color(0xFF9C6341).copy(alpha = 0.92f), Color(0xFF5E3822).copy(alpha = 0.0f)),
                startY = thumbTop, endY = thumbTop + baseR * 9f
            ),
            topLeft = Offset(cx - baseR * 2.4f, thumbTop),
            size = Size(baseR * 4.8f, baseR * 9f),
            cornerRadius = CornerRadius(baseR * 2.4f, baseR * 2.4f)
        )
    }

    // thread
    drawOval(
        color = accent.dim(0.45f),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 3f)
    )

    // Beads, back to front so near ones overlap far ones
    data class B(val i: Int, val x: Float, val y: Float, val depth: Float)
    val list = ArrayList<B>(beads)
    for (i in 0 until beads) {
        val phi = (i - pos) * step + (PI / 2).toFloat()
        val s = sin(phi)
        list.add(B(i, cx + rx * cos(phi), cy + ry * s, (s + 1f) / 2f))
    }
    list.sortBy { it.depth }
    for (b in list) {
        val scale = 0.46f + 1.15f * b.depth.pow(1.7f)
        val guru = b.i == 0
        // the quarter-marker beads (every 27th of 108) are small and coloured, so you can see which quarter you are in
        val marker = beads % 4 == 0 && !guru && b.i % (beads / 4) == 0
        val r = baseR * scale * (if (guru) 1.5f else if (marker) 0.72f else 1f)
        val c = Offset(b.x, b.y)

        // soft contact shadow
        drawCircle(Color.Black.copy(alpha = 0.18f + 0.3f * b.depth), radius = r * 1.04f, center = c + Offset(r * 0.14f, r * 0.24f))
        // body, lit from the upper left
        val shade = 0.55f + 0.45f * b.depth
        drawCircle(
            brush = Brush.radialGradient(
                if (marker) listOf(accent.dim(shade), accent.dim(shade * 0.8f), accent.dim(shade * 0.45f)) else listOf(mala.light.dim(shade), mala.base.dim(shade), mala.dark.dim(shade)),
                center = c - Offset(r * 0.32f, r * 0.34f), radius = r * 1.55f
            ),
            radius = r, center = c
        )
        if (mala.ridged && r > 6f) {
            // a rudraksha seed: deep fissures (mukhi lines) running from pole to pole, and a rough pitted skin
            for (deg in intArrayOf(-62, -31, 0, 31, 62)) {
                val aW = r * sin(abs(deg) * (PI / 180.0)).toFloat()
                val lw = max(1.2f, r * 0.11f)
                if (deg == 0) {
                    drawLine(mala.dark.copy(alpha = 0.9f), Offset(c.x, c.y - r * 0.93f), Offset(c.x, c.y + r * 0.93f), strokeWidth = lw)
                } else {
                    val start = if (deg > 0) -90f else 90f
                    drawArc(mala.dark.copy(alpha = 0.9f), start, 180f, false, Offset(c.x - aW, c.y - r * 0.93f), Size(aW * 2f, r * 1.86f), style = Stroke(width = lw))
                    drawArc(mala.light.copy(alpha = 0.35f), start, 180f, false, Offset(c.x - aW + lw, c.y - r * 0.93f), Size(aW * 2f, r * 1.86f), style = Stroke(width = max(1f, lw * 0.4f)))
                }
            }
            for (k in 0 until 9) {
                val ang = b.i * 2.1f + k * 1.9f
                val rad = r * 0.7f * (((k * 53) % 10) / 10f)
                drawCircle(mala.dark.copy(alpha = 0.55f), radius = r * 0.045f, center = c + Offset(rad * cos(ang), rad * sin(ang)))
            }
            drawCircle(mala.dark, radius = r * 0.09f, center = Offset(c.x, c.y - r * 0.9f))
            drawCircle(mala.dark, radius = r * 0.09f, center = Offset(c.x, c.y + r * 0.9f))
        }
        // each kind of bead has its own surface, so the chosen mala really looks different
        when (mala.id) {
            "tulsi" -> {
                for (k in -1..1) drawArc(mala.dark.copy(alpha = 0.35f), -170f, 160f, false, Offset(c.x - r * 0.8f, c.y + k * r * 0.34f - r * 0.2f), Size(r * 1.6f, r * 0.4f), style = Stroke(width = max(1f, r * 0.05f)))
            }
            "chandan" -> {
                for (k in -2..2) drawArc(mala.dark.copy(alpha = 0.3f), 200f, 140f, false, Offset(c.x - r * 0.85f, c.y + k * r * 0.3f - r * 0.5f), Size(r * 1.7f, r * 1.0f), style = Stroke(width = max(1f, r * 0.04f)))
            }
            "sphatik" -> {
                for (k in 0 until 6) {
                    val ang = (k * 60f + b.i * 7f) * (PI / 180f).toFloat()
                    drawLine(Color.White.copy(alpha = 0.3f * shade), c, Offset(c.x + r * 0.92f * cos(ang), c.y + r * 0.92f * sin(ang)), strokeWidth = max(1f, r * 0.04f))
                }
                drawCircle(Color.White.copy(alpha = 0.35f * shade), radius = r * 0.5f, center = c + Offset(r * 0.18f, r * 0.2f), style = Stroke(width = max(1f, r * 0.06f)))
            }
            "kamalgatta" -> {
                for (k in 0 until 7) {
                    val ang = b.i * 1.7f + k * 2.3f
                    val rad = r * 0.62f * (((k * 37) % 10) / 10f)
                    drawCircle(mala.dark.copy(alpha = 0.7f), radius = r * (0.07f + 0.02f * (k % 3)), center = c + Offset(rad * cos(ang), rad * sin(ang)))
                }
            }
            "moonga" -> {
                drawCircle(Color.White.copy(alpha = 0.25f * shade), radius = r * 0.42f, center = c + Offset(r * 0.3f, r * 0.34f), style = Stroke(width = max(1f, r * 0.08f)))
            }
        }
        // beads already drawn in this round glow softly; the rest stay plain, so the position is always visible
        val isCounted = counted > 0 && ((b.i in 1..counted) || (counted >= beads && guru))
        if (isCounted) drawCircle(accent.copy(alpha = 0.55f * shade), radius = r * 1.1f, center = c, style = Stroke(width = max(1.5f, r * 0.14f)))
        // highlight
        drawCircle(Color.White.copy(alpha = 0.6f * mala.gloss * shade), radius = r * 0.2f, center = c - Offset(r * 0.4f, r * 0.45f))

        if (guru) {
            // tassel hangs from the guru bead
            val ty = c.y + r * 0.9f
            for (k in -2..2) {
                drawLine(
                    color = if (k % 2 == 0) Color(0xFFC62828) else Saffron,
                    start = Offset(c.x + k * r * 0.12f, ty),
                    end = Offset(c.x + k * r * 0.34f, ty + r * 2.3f),
                    strokeWidth = max(2f, r * 0.1f), cap = StrokeCap.Round
                )
            }
            drawCircle(Saffron, radius = r * 0.3f, center = Offset(c.x, ty))
        }
    }

    // glow around the bead in the thumb's hold
    drawCircle(
        accent.copy(alpha = 0.3f + 0.3f * press), radius = baseR * 2.15f,
        center = Offset(cx, cy + ry), style = Stroke(width = 3f)
    )
}

private fun Color.dim(f: Float) = Color(red * f, green * f, blue * f, alpha)

@Composable
private fun SelectorChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Saffron.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Saffron.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}

/** Golden bloom with falling petals and the deity's greeting, shown when a mala is complete. */
@Composable
private fun MalaGreeting(title: String, subtitle: String, footer: String, shareLabel: String, mantraLine: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(700))
        delay(7000)
        fade.animateTo(0f, tween(500))
        onDismiss()
    }
    val infinite = rememberInfiniteTransition(label = "petals")
    val fall by infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "fall")
    val petals = remember { List(26) { i -> floatArrayOf(((i * 41) % 100) / 100f, ((i * 29) % 100) / 100f, 0.6f + ((i * 13) % 70) / 100f) } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f * fade.value))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            for (k in 0 until 3) {
                val p = ((fall + k / 3f) % 1f)
                drawCircle(Saffron.copy(alpha = (1f - p) * 0.35f * fade.value), radius = size.minDimension * (0.2f + p * 0.5f), center = c, style = Stroke(width = 4f))
            }
            for (pt in petals) {
                val p = (fall * pt[2] + pt[1]) % 1f
                val x = size.width * pt[0] + sin((p * 8f + pt[1] * 6f).toDouble()).toFloat() * 26f
                val y = size.height * p
                rotate(degrees = p * 360f * pt[2], pivot = Offset(x, y)) {
                    drawOval(
                        Color(0xFFFFB347).copy(alpha = 0.8f * fade.value),
                        topLeft = Offset(x - 6f, y - 11f), size = Size(12f, 22f)
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Text("🙏", fontSize = 44.sp, modifier = Modifier.padding(bottom = 8.dp))
            Text(title, color = GoldLight.copy(alpha = fade.value), fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 40.sp)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(subtitle, color = Color.White.copy(alpha = 0.85f * fade.value), fontSize = 16.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
            Text(footer, color = Saffron.copy(alpha = fade.value), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, GoldLight.copy(alpha = 0.7f * fade.value), RoundedCornerShape(20.dp))
                    .clickable { com.example.utils.ShareCard.share(ctx, title, "$footer\n$mantraLine", "Jai Sanatan 🙏", shareLabel) }
                    .padding(horizontal = 22.dp, vertical = 9.dp)
            ) { Text(shareLabel, color = GoldLight.copy(alpha = fade.value), fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** The greeting for the deity of the mantra being chanted (a custom mantra is matched by the names in its text). */
internal fun greetingFor(mantraId: String, customText: String, isEng: Boolean): Pair<String, String> {
    fun g(hi: String, en: String, subHi: String, subEn: String) = if (isEng) en to subEn else hi to subHi
    when (mantraId) {
        "gayatri" -> return g("जय माँ गायत्री", "Jai Maa Gayatri", "आपकी गायत्री माला पूर्ण हुई", "Your Gayatri mala is complete")
        "mrityunjaya" -> return g("हर हर महादेव", "Har Har Mahadev", "महामृत्युंजय माला पूर्ण हुई", "Your Maha Mrityunjaya mala is complete")
        "harekrishna" -> return g("हरे कृष्ण! जय श्री कृष्ण", "Hare Krishna! Jai Shri Krishna", "महामंत्र की माला पूर्ण हुई", "Your Maha Mantra mala is complete")
        "omnamahshivaya" -> return g("ॐ नमः शिवाय · हर हर महादेव", "Om Namah Shivaya · Har Har Mahadev", "आपकी शिव माला पूर्ण हुई", "Your Shiva mala is complete")
        "omnamobhagavate" -> return g("जय श्री हरि · जय वासुदेव", "Jai Shri Hari · Jai Vasudev", "आपकी वासुदेव माला पूर्ण हुई", "Your Vasudev mala is complete")
    }
    val t = customText.lowercase()
    fun has(vararg k: String) = k.any { t.contains(it) }
    return when {
        has("hanuman", "बजरंग", "हनुमान") -> g("जय बजरंगबली", "Jai Bajrangbali", "आपकी हनुमान माला पूर्ण हुई", "Your Hanuman mala is complete")
        has("shiv", "mahadev", "शिव", "महादेव", "rudra", "रुद्र") -> g("हर हर महादेव", "Har Har Mahadev", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("radha", "राधा") -> g("जय श्री राधे", "Jai Shri Radhe", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("krishna", "govind", "gopal", "कृष्ण", "गोविंद", "गोपाल") -> g("जय श्री कृष्ण", "Jai Shri Krishna", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("sita", "सीता", "ram", "राम") -> g("जय श्री राम", "Jai Shri Ram", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("ganesh", "ganpati", "गणेश", "गणपति") -> g("गणपति बप्पा मोरया", "Ganpati Bappa Morya", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("durga", "devi", "mata", "ambe", "दुर्गा", "देवी", "माता", "अम्बे") -> g("जय माता दी", "Jai Mata Di", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("kali", "काली") -> g("जय माँ काली", "Jai Maa Kali", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("lakshmi", "लक्ष्मी") -> g("जय माँ लक्ष्मी", "Jai Maa Lakshmi", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("saraswati", "सरस्वती") -> g("जय माँ सरस्वती", "Jai Maa Saraswati", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("surya", "सूर्य") -> g("जय सूर्य देव", "Jai Surya Dev", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("vishnu", "narayan", "hari", "विष्णु", "नारायण", "हरि") -> g("जय श्री हरि", "Jai Shri Hari", "आपकी माला पूर्ण हुई", "Your mala is complete")
        has("sai", "साई") -> g("ॐ साईं राम", "Om Sai Ram", "आपकी माला पूर्ण हुई", "Your mala is complete")
        else -> g("प्रणाम, साधक", "Pranam, Sadhak", "आपकी माला पूर्ण हुई", "Your mala is complete")
    }
}


private class FloatingName(val id: Int, val startX: Float, val sway: Float)

/**
 * Each chant releases the name from the lower part of the screen. It floats up in a gentle curve and
 * flows into the mantra text at the top, as if the name were being offered into the mantra.
 */
@Composable
private fun FloatingNames(count: Int, text: String, target: Offset, flow: Color, onArrive: () -> Unit) {
    val items = remember { mutableStateListOf<FloatingName>() }
    var seq by remember { mutableIntStateOf(0) }
    var prev by remember { mutableIntStateOf(count) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(count) {
        if (count > prev) {
            seq++
            val r = ((seq * 7919) % 100) / 100f
            items.add(FloatingName(seq, (r - 0.5f) * 0.5f, if (seq % 2 == 0) 1f else -1f))
            if (items.size > 6) items.removeAt(0)
        }
        prev = count
    }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val tx = if (target.isSpecified) target.x - origin.x else wPx / 2f
        val ty = if (target.isSpecified) target.y - origin.y else hPx * 0.2f
        items.toList().forEach { item ->
            key(item.id) {
                val p = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    p.animateTo(1f, tween(1500, easing = FastOutSlowInEasing))
                    onArrive()
                    items.remove(item)
                }
                val t = p.value
                val sx = wPx * (0.5f + item.startX)
                val sy = hPx * 0.86f
                val x = sx + (tx - sx) * t + item.sway * sin(t * 3.1416f * 2f) * wPx * 0.07f * (1f - t)
                val y = sy + (ty - sy) * t
                val a = when { t < 0.12f -> t / 0.12f; t > 0.85f -> ((1f - t) / 0.15f).coerceIn(0f, 1f); else -> 1f }
                Text(
                    text = text,
                    color = flow.copy(alpha = a),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(240.dp).graphicsLayer {
                        translationX = x - 120.dp.toPx()
                        translationY = y - 12.dp.toPx()
                        val sc = 1f - 0.4f * t
                        scaleX = sc; scaleY = sc
                    }
                )
            }
        }
    }
}
