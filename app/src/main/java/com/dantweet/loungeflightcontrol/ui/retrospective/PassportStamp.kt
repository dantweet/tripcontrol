package com.dantweet.loungeflightcontrol.ui.retrospective

import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dantweet.loungeflightcontrol.R

/**
 * Carimbo de passaporte da "viagem do ano" (tela 5 e pôster).
 * Aros em VectorDrawable (retro_stamp_frame); textos em código porque mudam por ano e idioma.
 *
 * @param destination ex.: "Lisboa"
 * @param country ex.: "Portugal" (nome já localizado)
 * @param monthShort ex.: "JUL" (abreviação localizada, em caixa alta)
 * @param year ano da retrospectiva (nunca fixo)
 */
@Composable
fun PassportStamp(
    destination: String,
    country: String,
    days: Int,
    monthShort: String,
    year: Int,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    rotationDeg: Float = -10f
) {
    val frame = rememberVectorPainter(ImageVector.vectorResource(R.drawable.retro_stamp_frame))
    val plane = rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_retro_plane))
    val daysLabel = pluralStringResource(R.plurals.retro_stamp_days, days)
    val ring = remember(destination, country) { "${destination.uppercase()} · ${country.uppercase()} · " }
    val argb = color.toArgb()
    val paints = remember(argb) {
        fun p(sizeUnits: Float, spacing: Float, bold: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = argb; textAlign = Paint.Align.CENTER
            typeface = if (Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.DEFAULT, bold, false) else Typeface.DEFAULT_BOLD
            letterSpacing = spacing; textSize = sizeUnits
        }
        Triple(p(11f, 0.27f, 700), p(44f, -0.02f, 800), p(10f, 0.2f, 700))
    }

    Canvas(modifier.size(size).semantics { contentDescription = "$destination, $country · $days $daysLabel · $monthShort $year" }) {
        val k = this.size.width / 200f
        rotate(rotationDeg) {
            with(frame) { draw(this@Canvas.size, colorFilter = ColorFilter.tint(color)) }
            drawIntoCanvasScaled(k) { c ->
                val (arc, big, small) = paints
                // texto circular (raio 70); repete até completar a volta
                val circle = android.graphics.Path().apply { addCircle(100f, 100f, 70f, android.graphics.Path.Direction.CW) }
                val circumference = (2 * Math.PI * 70).toFloat()
                val text = buildString { while (arc.measureText(this.toString() + ring) <= circumference) append(ring) }.ifEmpty { ring }
                c.drawTextOnPath(text, circle, -circumference / 4f, 4f, arc)
                c.drawText(days.toString(), 100f, 100f, big)
                c.drawText(daysLabel, 100f, 116f, small)
                c.drawText("$monthShort $year", 100f, 140f, small)
            }
            // avião pequeno acima do número (14dp)
            val pw = 14f * k
            translate(100f * k - pw / 2, 46f * k) {
                with(plane) { draw(Size(pw, pw), colorFilter = ColorFilter.tint(color)) }
            }
        }
    }
}

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIntoCanvasScaled(
    k: Float,
    crossinline block: (android.graphics.Canvas) -> Unit
) {
    drawContext.canvas.nativeCanvas.let { c ->
        c.save(); c.scale(k, k); block(c); c.restore()
    }
}
