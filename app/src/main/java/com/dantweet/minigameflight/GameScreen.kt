package com.dantweet.minigameflight

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaPlayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.dantweet.minigameflight.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun playOnce(context: Context, res: Int) {
    MediaPlayer.create(context, res)?.apply {
        setVolume(0.7f, 0.7f)
        setOnCompletionListener { it.release() }
        start()
    }
}

@Composable
fun GameScreen(prefs: SharedPreferences) {
    val context = LocalContext.current
    val game = remember {
        Game(prefs).apply {
            onStart = { playOnce(context, R.raw.airplane) }
            onCrash = { playOnce(context, R.raw.explosion) }
        }
    }
    val density = LocalDensity.current.density
    val planePainter = rememberVectorPainter(Icons.Rounded.Flight)
    val accent = MaterialTheme.colorScheme.primary
    val mono = FontFamily.Monospace

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { n ->
                if (last != 0L) game.update(((n - last) / 1_000_000_000f).coerceAtMost(0.05f))
                last = n
                game.tick++
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Background, SurfaceDark, Surface2Dark, Surface3Dark)))
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { game.setSize(it.width.toFloat(), it.height.toFloat(), density) }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        if (game.over) {
                            game.onTap()
                            return@awaitEachGesture
                        }
                        do {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.first()
                            game.onDrag(c.positionChange().x)
                            c.consume()
                        } while (ev.changes.any { it.pressed })
                    }
                }
        ) {
            game.tick
            drawGame(game, planePainter, accent)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space16, vertical = Space12),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                "HI " + game.hi.toString().padStart(5, '0'),
                fontFamily = mono, fontSize = 14.sp, letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            Text(
                "SCORE " + game.scoreInt.toString().padStart(5, '0'),
                fontFamily = mono, fontSize = 14.sp, letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = Space20)
            )
        }

        if (game.showOver) {
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space8)
            ) {
                Text("GAME OVER", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "SCORE " + game.scoreInt.toString().padStart(5, '0'),
                    fontFamily = mono, fontSize = 18.sp, color = accent
                )
                if (game.newHi) Text("NEW HI!", fontFamily = mono, fontSize = 14.sp, color = WarningColor)
                Text(
                    "Toque para reiniciar",
                    style = AppTextStyles.overline,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = Space16)
                )
            }
        }
    }
}

private fun DrawScope.drawGame(g: Game, plane: Painter, accent: Color) {
    val d = g.d
    for (c in g.clouds) {
        val col = Color.White.copy(alpha = 0.035f + c.layer * 0.02f)
        val s = c.scale * d
        drawCircle(col, 16f * s, Offset(c.x, c.y))
        drawCircle(col, 22f * s, Offset(c.x + 22f * s, c.y - 6f * s))
        drawCircle(col, 15f * s, Offset(c.x + 44f * s, c.y))
        drawRoundRect(col, Offset(c.x - 12f * s, c.y), Size(70f * s, 14f * s), CornerRadius(7f * s))
    }
    for (o in g.obstacles) drawObstacle(o, plane, g.time, d)
    if (!g.over) drawPlayer(g, plane, accent) else drawExplosion(g, accent)
}

private fun DrawScope.drawIcon(p: Painter, cx: Float, cy: Float, size: Float, color: Color, rot: Float) {
    rotate(rot, Offset(cx, cy)) {
        translate(cx - size / 2, cy - size / 2) {
            with(p) { draw(Size(size, size), colorFilter = ColorFilter.tint(color)) }
        }
    }
}

private fun DrawScope.drawPlayer(g: Game, plane: Painter, accent: Color) {
    val d = g.d
    val x = g.playerX
    val y = g.playerY
    // smoke puffs trailing behind the plane, as in the launch easter egg
    repeat(6) { i ->
        val age = (g.time * 1.6f + i / 6f) % 1f
        drawCircle(
            OnSurfaceVariantDark.copy(alpha = (1f - age) * 0.35f),
            (4f + age * 8f) * d,
            Offset(x, y + (18f + age * 60f) * d)
        )
    }
    drawIcon(plane, x, y, 56f * d, accent, g.tilt)
}

private fun DrawScope.drawExplosion(g: Game, accent: Color) {
    val d = g.d
    val t = (g.overTime / 0.7f).coerceIn(0f, 1f)
    val fade = 1f - t
    val c = Offset(g.hitX, g.hitY)
    drawCircle(WarningColor.copy(alpha = 0.6f * fade), (10f + 50f * t) * d, c)
    drawCircle(AccentOrangeGol.copy(alpha = 0.7f * fade), (6f + 32f * t) * d, c)
    drawCircle(Color.White.copy(alpha = 0.9f * fade), (4f + 14f * t) * d, c)
    drawCircle(accent.copy(alpha = fade), (20f + 70f * t) * d, c, style = Stroke(3f * d))
    for (i in 0 until 8) {
        val a = i * (PI / 4).toFloat()
        val r0 = (12f + 20f * t) * d
        val r1 = (20f + 55f * t) * d
        drawLine(
            WarningColor.copy(alpha = fade),
            Offset(c.x + cos(a) * r0, c.y + sin(a) * r0),
            Offset(c.x + cos(a) * r1, c.y + sin(a) * r1),
            strokeWidth = 3f * d, cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawObstacle(o: Obstacle, plane: Painter, time: Float, d: Float) {
    val x = o.x
    val y = o.y
    when (o.kind) {
        Kind.PLANE -> drawIcon(plane, x, y, 52f * d, OnSurfaceVariantDark, 180f)
        Kind.BALLOON -> {
            drawLine(OnSurfaceVariantDark, Offset(x - 12f * d, y + 6f * d), Offset(x - 5f * d, y + 22f * d), 1.5f * d)
            drawLine(OnSurfaceVariantDark, Offset(x + 12f * d, y + 6f * d), Offset(x + 5f * d, y + 22f * d), 1.5f * d)
            drawCircle(AccentGold, 21f * d, Offset(x, y - 6f * d))
            drawOval(Color.Black.copy(alpha = 0.18f), Offset(x - 8f * d, y - 27f * d), Size(16f * d, 42f * d))
            drawRoundRect(OnSurfaceVariantDark, Offset(x - 6f * d, y + 22f * d), Size(12f * d, 9f * d), CornerRadius(2f * d))
        }
        Kind.HELI -> {
            val col = TripBadgeText
            drawRect(col, Offset(x - 2.5f * d, y - 32f * d), Size(5f * d, 30f * d))
            drawRect(col, Offset(x - 7f * d, y - 34f * d), Size(14f * d, 4f * d))
            drawOval(col, Offset(x - 11f * d, y - 17f * d), Size(22f * d, 36f * d))
            drawOval(Background.copy(alpha = 0.55f), Offset(x - 6f * d, y + 3f * d), Size(12f * d, 12f * d))
            rotate((time * 1400f) % 360f, Offset(x, y)) {
                drawLine(White65, Offset(x - 32f * d, y), Offset(x + 32f * d, y), 3f * d, StrokeCap.Round)
                drawLine(White65, Offset(x, y - 32f * d), Offset(x, y + 32f * d), 3f * d, StrokeCap.Round)
            }
            drawCircle(OnSurfaceVariantDark, 3.5f * d, Offset(x, y))
        }
        Kind.BIRDS -> {
            val offs = arrayOf(0f to 0f, -22f to -16f, 22f to -16f)
            for ((i, of) in offs.withIndex()) {
                val bx = x + of.first * d
                val by = y + of.second * d
                val flap = sin(time * 11f + i * 1.7f + o.phase) * 6f * d
                val p = Path().apply {
                    moveTo(bx - 12f * d, by - 2f * d + flap)
                    lineTo(bx, by + 3f * d)
                    lineTo(bx + 12f * d, by - 2f * d + flap)
                }
                drawPath(p, White65, style = Stroke(3f * d, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
