package com.dantweet.loungeflightcontrol.ui.screens.lounge_detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.dantweet.loungeflightcontrol.R

/**
 * AJUSTE (Rodada 13, item 2): "Reportar erro" no detalhe de uma sala padrão. Abre o aplicativo
 * de e-mail já preenchido; nada é enviado sem o usuário confirmar no próprio aplicativo.
 */
object LoungeErrorReport {
    const val RECIPIENT = "tripcontrol@dantweet.com.br"

    /** Assunto sempre em português, para facilitar a busca na caixa de entrada. */
    fun subject(loungeName: String, loungeId: String): String = "Erro na sala: $loungeName [$loungeId]"

    fun intent(loungeName: String, loungeId: String): Intent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(RECIPIENT))
            putExtra(Intent.EXTRA_SUBJECT, subject(loungeName, loungeId))
        }

    fun open(context: Context, loungeName: String, loungeId: String) {
        try {
            context.startActivity(intent(loungeName, loungeId))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.lounge_report_no_email_app, Toast.LENGTH_SHORT).show()
        }
    }
}
