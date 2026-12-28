package com.dantweet.loungeflightcontrol.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.db.SeedData
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import java.net.URI

/**
 * AJUSTE (Rodada 12, auditoria S07): link de check-in seguro.
 * - Companhia do catálogo usa sempre o link do catálogo (um backup não troca o destino).
 * - Só abre endereço `https://` com servidor; qualquer outro esquema é ignorado.
 */
object CheckinLink {
    private val catalogUrlByIata: Map<String, String?> = SeedData.airlines.associate { it.iata to it.checkinUrl }

    fun resolve(airline: AirlineEntity): String? {
        val url = if (!airline.isCustom && catalogUrlByIata.containsKey(airline.iata)) {
            catalogUrlByIata[airline.iata]
        } else {
            airline.checkinUrl
        }
        return url?.trim()?.takeIf { isSafe(it) }
    }

    fun isSafe(url: String): Boolean {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    }

    /** Abre no navegador; sem navegador no aparelho, avisa em vez de fechar o app. */
    fun open(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.checkin_no_browser, Toast.LENGTH_SHORT).show()
        }
    }
}
