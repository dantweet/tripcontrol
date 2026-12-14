package com.dantweet.loungeflightcontrol.ui.retrospective

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Fundo das telas: gradiente vertical (topo tingido → ground em 72%) + glow radial atrás do conteúdo. */
@Composable
fun RetroBackground(colors: RetroColors, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .background(Brush.verticalGradient(0f to colors.groundTop, 0.72f to colors.ground, 1f to colors.ground))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.56f, 300.dp.toPx())
            drawCircle(
                Brush.radialGradient(listOf(colors.glow, Color.Transparent), center = center, radius = 280.dp.toPx()),
                radius = 280.dp.toPx(), center = center
            )
        }
        content()
    }
}

private val EnterEasing = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)

/** Entrada escalonada: fade + 16dp para cima, 420ms, 120ms + 70ms × ordem. */
@Composable
fun Modifier.retroEnter(order: Int, animate: Boolean): Modifier {
    val p = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            delay((RetroMotion.ENTER_BASE_DELAY_MS + order * RetroMotion.ENTER_STAGGER_MS).toLong())
            p.animateTo(1f, tween(RetroMotion.ENTER_MS, easing = EnterEasing))
        }
    }
    val dy = with(LocalDensity.current) { 16.dp.toPx() }
    return graphicsLayer { alpha = p.value; translationY = (1f - p.value) * dy }
}

/** Número que conta de 0 ao valor (800ms, ease-out cúbico, 300ms após a troca de tela). */
@Composable
fun CountUpText(value: Int, style: TextStyle, color: Color, modifier: Modifier = Modifier, animate: Boolean = true) {
    val v = remember { Animatable(if (animate && value >= 2) 0f else value.toFloat()) }
    LaunchedEffect(value) {
        if (animate && value >= 2) {
            delay(RetroMotion.COUNT_UP_DELAY_MS.toLong())
            v.animateTo(value.toFloat(), tween(RetroMotion.COUNT_UP_MS, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)))
        } else v.snapTo(value.toFloat())
    }
    Text(v.value.toInt().toString(), style = style, color = color, modifier = modifier)
}

@Composable
fun Overline(text: String, colors: RetroColors, modifier: Modifier = Modifier, color: Color = colors.text2) =
    Text(text.uppercase(), style = RetroType.Overline, color = color, modifier = modifier)

@Composable
fun Headline(text: String, colors: RetroColors, modifier: Modifier = Modifier) {
    // en/es podem ficar ~30% maiores: passou de 4 linhas, cai para 24/30sp (nunca menor).
    var style by remember(text) { mutableStateOf(RetroType.Headline) }
    Text(
        text, style = style, color = colors.text,
        modifier = modifier.widthIn(max = 312.dp),
        onTextLayout = { if (it.lineCount > 4 && style == RetroType.Headline) style = RetroType.HeadlineLong }
    )
}

@Composable
fun HeroNumber(value: Int, label: String, colors: RetroColors, animate: Boolean, modifier: Modifier = Modifier) {
    Column(modifier) {
        CountUpText(value, if (value >= 100) RetroType.HeroLong else RetroType.Hero, colors.ink, animate = animate)
        Text(label, style = RetroType.Body.copy(fontWeight = FontWeight.W600, fontSize = 16.sp), color = colors.text2, modifier = Modifier.padding(start = 3.dp, top = 6.dp))
    }
}

@Composable
fun StatPair(colors: RetroColors, animate: Boolean, vararg items: Pair<Int, String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        items.forEach { (n, label) ->
            Column {
                CountUpText(n, RetroType.Stat, colors.text, animate = animate)
                Text(label, style = RetroType.Caption, color = colors.text2, modifier = Modifier.width(140.dp))
            }
        }
    }
}

@Composable
fun IconDisc(icon: ImageVector, colors: RetroColors) {
    Box(Modifier.size(RetroDimens.IconDisc).background(colors.tint, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun RetroCard(colors: RetroColors, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(RetroDimens.CardRadius))
            .border(BorderStroke(1.dp, colors.hairline), RoundedCornerShape(RetroDimens.CardRadius))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
fun RetroChip(text: String, colors: RetroColors) {
    Text(
        text, style = RetroType.Caption.copy(fontWeight = FontWeight.W600), color = colors.ink,
        modifier = Modifier.background(colors.tint, RoundedCornerShape(999.dp)).padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
fun PrimaryButton(text: String, colors: RetroColors, onClick: () -> Unit, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(RetroDimens.ButtonHeight),
        shape = RoundedCornerShape(RetroDimens.CardRadius),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = colors.fill, contentColor = colors.onFill)
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = RetroType.Button)
    }
}

@Composable
fun GhostButton(text: String, colors: RetroColors, onClick: () -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(RetroDimens.ButtonHeight),
        shape = RoundedCornerShape(RetroDimens.CardRadius),
        border = BorderStroke(1.dp, colors.hairlineStrong),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = colors.text)
    ) { Text(text, style = RetroType.Button) }
}

/** Faixa de 12 meses; o mês destacado sobe para 40dp em accent-fill. */
@Composable
/** [highlights]: índices (0–11) dos meses em destaque — mais de um em caso de empate. */
fun MonthStrip(highlights: Set<Int>, initials: List<String>, colors: RetroColors) {
    Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        initials.forEachIndexed { i, m ->
            val on = i in highlights
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.width(8.dp).height(if (on) 40.dp else 18.dp).background(if (on) colors.fill else colors.hairlineStrong, RoundedCornerShape(4.dp)))
                Text(m, style = RetroType.RouteLabel.copy(letterSpacing = 0.5.sp), color = if (on) colors.text else colors.text2)
            }
        }
    }
}

@Composable
fun FlagDisc(emoji: String, colors: RetroColors, size: Dp = 60.dp) {
    Box(
        Modifier.size(size).background(colors.surface, CircleShape).border(1.dp, colors.hairline, CircleShape),
        contentAlignment = Alignment.Center
    ) { Text(emoji, style = TextStyle(fontSize = (size.value * 0.56f).sp)) }
}

/** Selo tracejado "PRIMEIRA VEZ" (inclinado −3°). */
@Composable
fun VisaChip(label: String, name: String, year: Int, colors: RetroColors) {
    Column(
        Modifier
            .rotate(-3f)
            .drawDashedBorder(colors.ink, 10.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Overline(label, colors, color = colors.ink)
        Text(name, style = RetroType.Title.copy(fontSize = 18.sp), color = colors.text)
        Text(year.toString(), style = RetroType.Overline, color = colors.text2)
    }
}

fun Modifier.drawDashedBorder(color: Color, radius: Dp): Modifier = drawBehind {
    drawRoundRect(
        color, cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
    )
}

/** Mini-trajeto "BSB ----✈---- GRU". */
@Composable
fun MiniRoute(origin: String, destination: String, colors: RetroColors, modifier: Modifier = Modifier, planeSize: Dp = 14.dp) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(origin, style = RetroType.Iata, color = colors.text)
        DashLine(colors, Modifier.weight(1f))
        Icon(Icons.Rounded.Flight, null, tint = colors.ink, modifier = Modifier.size(planeSize).rotate(90f))
        DashLine(colors, Modifier.weight(1f))
        Text(destination, style = RetroType.Iata, color = colors.text)
    }
}

@Composable
fun DashLine(colors: RetroColors, modifier: Modifier = Modifier) {
    Canvas(modifier.height(2.dp)) {
        drawLine(colors.routeDash, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
    }
}

/**
 * Forma do cartão de embarque: retângulo arredondado com meias-luas nas laterais, na altura da perfuração.
 * `notchY` = distância do topo até a perfuração (Float.NaN = sem recorte).
 */
class TicketShape(private val corner: Dp, private val notch: Dp, private val notchY: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { corner.toPx() }
        val n = with(density) { notch.toPx() }
        val base = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(r))) }
        if (notchY.isNaN()) return Outline.Generic(base)
        val cuts = Path().apply {
            addOval(Rect(Offset(0f, notchY), n))
            addOval(Rect(Offset(size.width, notchY), n))
        }
        return Outline.Generic(Path().apply { op(base, cuts, PathOperation.Difference) })
    }
}

/**
 * Cartão consolidado (tela Final e pôster). `top` = cabeçalho + grade; `bottom` = viagem do ano (opcional).
 * A perfuração tracejada e os recortes ficam entre as duas partes.
 */
@Composable
fun PassCard(colors: RetroColors, modifier: Modifier = Modifier, top: @Composable ColumnScope.() -> Unit, bottom: (@Composable ColumnScope.() -> Unit)?) {
    var perfY by remember { mutableFloatStateOf(Float.NaN) }
    val shape = TicketShape(RetroDimens.PassRadius, RetroDimens.Notch, if (bottom == null) Float.NaN else perfY)
    Column(modifier.fillMaxWidth().background(colors.surfaceStrong, shape)) {
        Column(
            Modifier.fillMaxWidth().onGloballyPositioned { perfY = it.size.height.toFloat() }.padding(horizontal = 16.dp, vertical = 14.dp),
            content = top
        )
        if (bottom != null) {
            DashLine(colors, Modifier.fillMaxWidth().padding(horizontal = 14.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = bottom)
        }
    }
}

@Composable
fun CenteredCaption(text: String, colors: RetroColors, modifier: Modifier = Modifier) =
    Text(text, style = RetroType.Caption, color = colors.text2, textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth())
