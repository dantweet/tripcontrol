package com.dantweet.loungeflightcontrol.ui.screens.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * AJUSTE (Retrospectiva Anual — imagem-resumo): gera, 100% no dispositivo
 * (Canvas/Bitmap nativos do Android, sem IA/serviço externo, funciona sem
 * internet), uma imagem PNG com os principais indicadores da retrospectiva —
 * só dados reais já calculados em [com.dantweet.loungeflightcontrol.domain.util.buildRetrospectiveData]/
 * [com.dantweet.loungeflightcontrol.domain.util.buildRetrospectiveCards], nada
 * inventado aqui. A altura do bitmap se adapta à quantidade de linhas
 * disponíveis (nunca um layout fixo que corte conteúdo ou sobre espaço vazio).
 */
object RetrospectiveImageGenerator {

    private const val WIDTH = 1080
    private const val PADDING = 64f

    /**
     * [summaryLines] é (título do cartão, primeira frase já resolvida/localizada
     * daquele cartão) — a mesma lista que a UI já exibe, nunca recalculada aqui.
     * Retorna `null` se a imagem não puder ser salva (ex.: armazenamento cheio) —
     * a experiência principal nunca trava por causa disso.
     */
    fun generate(
        context: Context,
        appName: String,
        heading: String,
        summaryLines: List<Pair<String, String>>,
        closingMessage: String,
        backgroundColor: Int,
        surfaceColor: Int,
        primaryColor: Int,
        onBackgroundColor: Int,
        onSurfaceVariantColor: Int,
        fileSuffix: String
    ): Uri? = runCatching {
        val density = context.resources.displayMetrics.density
        val titlePaint = textPaint(onBackgroundColor, 30f * density, bold = true)
        val headingPaint = textPaint(primaryColor, 54f * density, bold = true)
        val cardTitlePaint = textPaint(primaryColor, 26f * density, bold = true)
        val linePaint = textPaint(onBackgroundColor, 30f * density, bold = false)
        val closingPaint = textPaint(onSurfaceVariantColor, 24f * density, bold = false)
        val footerPaint = textPaint(onSurfaceVariantColor, 22f * density, bold = false)

        val contentWidth = WIDTH * density - 2 * PADDING * density
        val cardSpacing = 36f * density
        val linesWithinCard = 10f * density

        var height = (PADDING * density) * 2 +
            titlePaint.textSize + 24f * density +
            headingPaint.textSize + 56f * density
        val wrappedPerCard = summaryLines.map { (cardTitle, line) ->
            val wrapped = wrapText(line, linePaint, contentWidth)
            height += cardTitlePaint.textSize + 12f * density
            height += wrapped.size * (linePaint.textSize + 10f * density)
            height += cardSpacing
            cardTitle to wrapped
        }
        val wrappedClosing = wrapText(closingMessage, closingPaint, contentWidth)
        height += 24f * density + wrappedClosing.size * (closingPaint.textSize + 8f * density)
        height += 48f * density + footerPaint.textSize + PADDING * density

        val bitmap = Bitmap.createBitmap(WIDTH, height.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)

        var y = PADDING * density + titlePaint.textSize
        canvas.drawText(appName, PADDING * density, y, titlePaint)

        y += 24f * density + headingPaint.textSize
        canvas.drawText(heading, PADDING * density, y, headingPaint)
        y += 56f * density

        val cardBg = Paint().apply { color = surfaceColor; isAntiAlias = true }
        wrappedPerCard.forEach { (cardTitle, wrapped) ->
            val cardTop = y - cardTitlePaint.textSize
            val cardHeight = cardTitlePaint.textSize + 12f * density + wrapped.size * (linePaint.textSize + 10f * density) + 20f * density
            canvas.drawRoundRect(
                PADDING * density - 20f * density,
                cardTop - 12f * density,
                WIDTH - PADDING * density + 20f * density,
                cardTop - 12f * density + cardHeight,
                20f * density,
                20f * density,
                cardBg
            )
            canvas.drawText(cardTitle, PADDING * density, y, cardTitlePaint)
            y += cardTitlePaint.textSize + 12f * density
            wrapped.forEach { line ->
                canvas.drawText(line, PADDING * density, y, linePaint)
                y += linePaint.textSize + 10f * density
            }
            y += cardSpacing - 8f * density
        }

        y += 24f * density
        wrappedClosing.forEach { line ->
            canvas.drawText(line, PADDING * density, y, closingPaint)
            y += closingPaint.textSize + 8f * density
        }

        val dir = File(context.cacheDir, "retrospective").apply { mkdirs() }
        // Nome fixo por ano (nunca acumula arquivos antigos indefinidamente — cada
        // nova geração sobrescreve a imagem anterior do mesmo ano).
        val file = File(dir, "retrospectiva_$fileSuffix.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        bitmap.recycle()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    private fun textPaint(colorInt: Int, size: Float, bold: Boolean) = Paint().apply {
        color = colorInt
        textSize = size
        isAntiAlias = true
        typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) > maxWidth && current.isNotEmpty()) {
                lines.add(current.toString())
                current = StringBuilder(word)
            } else {
                current = StringBuilder(candidate)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines.ifEmpty { listOf("") }
    }
}
