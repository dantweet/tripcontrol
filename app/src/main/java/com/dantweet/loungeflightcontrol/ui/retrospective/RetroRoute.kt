package com.dantweet.loungeflightcontrol.ui.retrospective

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.dantweet.loungeflightcontrol.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sin

/*
 * RetroRoute: a rota JAN→DEZ que substitui a barra de progresso dos stories.
 *
 * Geometria em unidades de 320×56 (escaladas para a largura real):
 *   curva quadrática M10,38 Q160,2 310,38 (sobe 18dp no meio).
 * Paradas a distâncias iguais AO LONGO do arco (PathMeasure), uma por tela da sequência.
 */

private const val VB_W = 320f
private const val PLANE_SCALE_AIR = 1f
private const val PLANE_SCALE_GROUND = 0.88f

/**
 * @param stops número de telas da sequência (≥ 2)
 * @param index tela atual
 * @param autoFraction 0..1 do avanço automático (pinta o próximo trecho a 35%); 0 = desligado
 * @param reduceMotion pula animações (ANIMATOR_DURATION_SCALE == 0)
 */
@Composable
fun RetroRoute(
    stops: Int,
    index: Int,
    colors: RetroColors,
    modifier: Modifier = Modifier,
    autoFraction: Float = 0f,
    reduceMotion: Boolean = false,
    screenName: String = ""
) {
    val n = stops.coerceAtLeast(2)
    val pos = remember { Animatable(index.toFloat()) }
    var flightFrom by remember { mutableFloatStateOf(index.toFloat()) }
    var flightTo by remember { mutableFloatStateOf(index.toFloat()) }
    val pulse = remember { Animatable(0f) }

    LaunchedEffect(index, n) {
        val from = pos.value
        val to = index.toFloat()
        flightFrom = from; flightTo = to
        if (reduceMotion || from == to) { pos.snapTo(to); return@LaunchedEffect }
        val forward = to > from
        val landing = forward && index == n - 1
        val duration = when { !forward -> RetroMotion.BACK_MS; landing -> RetroMotion.LANDING_MS; else -> RetroMotion.FLIGHT_MS }
        pos.animateTo(to, tween(duration, easing = FastOutSlowInEasing))
        if (landing) repeat(2) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(RetroMotion.PULSE_MS, easing = LinearOutSlowInEasing))
        }
        pulse.snapTo(0f)
    }

    val plane = rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_retro_plane))
    val measurer = rememberTextMeasurer()
    val startLabel = stringResource(R.string.retro_route_start)
    val endLabel = stringResource(R.string.retro_route_end)
    val a11y = stringResource(R.string.retro_a11y_progress, index + 1, n, screenName)

    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(VB_W / 56f)
            .semantics {
                contentDescription = a11y
                progressBarRangeInfo = ProgressBarRangeInfo((index + 1).toFloat(), 1f..n.toFloat(), steps = (n - 2).coerceAtLeast(0))
            }
    ) {
        val k = size.width / VB_W                // px por unidade do viewBox
        fun u(v: Float) = v * k
        val path = Path().apply { moveTo(u(10f), u(38f)); quadraticBezierTo(u(160f), u(2f), u(310f), u(38f)) }
        val pm = PathMeasure().apply { setPath(path, false) }
        val total = pm.length
        fun lenAt(i: Float) = total * i / (n - 1)

        val flown = lenAt(pos.value).coerceIn(0f, total)

        // pista (origem)
        drawLine(colors.routeDash, Offset(u(2f), u(46f)), Offset(u(22f), u(46f)), strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
        // trecho não voado
        drawPath(path, colors.routeDash, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))))
        // pré-rota do avanço automático
        if (autoFraction > 0f && index < n - 1) {
            val seg = Path(); val a = lenAt(index.toFloat())
            pm.getSegment(a, a + (lenAt(index + 1f) - a) * autoFraction.coerceIn(0f, 1f), seg, true)
            drawPath(seg, colors.inkSoft, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        // trecho voado
        if (flown > 0f) {
            val seg = Path(); pm.getSegment(0f, flown, seg, true)
            drawPath(seg, colors.ink, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        // paradas
        for (i in 0 until n) {
            val p = pm.getPosition(lenAt(i.toFloat()))
            val reached = lenAt(i.toFloat()) <= flown + 0.5f
            if (i == index) {
                drawCircle(colors.groundTop, 4.dp.toPx(), p)
                drawCircle(colors.ink, 4.dp.toPx(), p, style = Stroke(2.dp.toPx()))
            } else if (reached) {
                drawCircle(colors.ink, 3.dp.toPx(), p)
            } else {
                drawCircle(colors.groundTop, 3.dp.toPx(), p)
                drawCircle(colors.routeDash, 3.dp.toPx(), p, style = Stroke(1.2.dp.toPx()))
            }
        }
        // anel de pouso
        if (pulse.value > 0f) {
            drawCircle(colors.ink.copy(alpha = 0.8f * (1f - pulse.value)), (4f + 12f * pulse.value).dp.toPx(),
                Offset(u(310f), u(38f)), style = Stroke(1.5.dp.toPx()))
        }
        // rótulos JAN / DEZ
        val landed = index == n - 1 && flown >= total - 0.5f
        val ls = measurer.measure(startLabel, RetroType.RouteLabel.copy(color = colors.text))
        val le = measurer.measure(endLabel, RetroType.RouteLabel.copy(color = if (landed) colors.text else colors.text2))
        drawText(ls, topLeft = Offset(u(10f), u(56f) - ls.size.height))
        drawText(le, topLeft = Offset(u(310f) - le.size.width, u(56f) - le.size.height))

        // avião: altitude 0 nas pontas (no chão) → 1 em cruzeiro
        val p = pm.getPosition(flown)
        val tan = pm.getTangent(flown)
        val tangentDeg = (atan2(tan.y, tan.x) * 180f / PI).toFloat()
        val alt = (min(flown, total - flown) / (total * 0.08f)).coerceIn(0f, 1f)
        val span = flightTo - flightFrom
        val t = if (span == 0f) 0f else ((pos.value - flightFrom) / span).coerceIn(0f, 1f)
        val forward = span > 0f
        val bankMax = when {
            !forward -> 0f
            flightFrom == 0f -> -8f              // decolagem
            flightTo == (n - 1).toFloat() -> 8f  // pouso
            else -> -3f
        }
        val angle = tangentDeg * alt + sin(PI.toFloat() * t) * bankMax
        val scale = PLANE_SCALE_GROUND + (PLANE_SCALE_AIR - PLANE_SCALE_GROUND) * alt
        val lift = 3.dp.toPx() * alt

        // sombra (indica altitude)
        val sw = (12f - 4f * alt).dp.toPx(); val sh = 4.4.dp.toPx()
        drawOval(colors.shadow.copy(alpha = 0.15f + 0.2f * alt),
            topLeft = Offset(p.x + 2.dp.toPx() * alt - sw / 2, p.y + (3f + 3f * alt).dp.toPx() - sh / 2), size = Size(sw, sh))

        val planePx = RetroDimens.Plane.toPx()
        translate(p.x, p.y - lift) {
            rotate(angle, pivot = Offset.Zero) {
                scale(scale, pivot = Offset.Zero) {
                    drawCircle(colors.groundTop, RetroDimens.PlaneHalo.toPx() / 2, Offset.Zero)
                    translate(-planePx / 2, -planePx / 2) {
                        with(plane) { draw(Size(planePx, planePx), colorFilter = ColorFilter.tint(colors.ink)) }
                    }
                }
            }
        }
    }
}
