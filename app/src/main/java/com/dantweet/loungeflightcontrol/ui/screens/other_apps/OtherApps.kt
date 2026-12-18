package com.dantweet.loungeflightcontrol.ui.screens.other_apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dantweet.loungeflightcontrol.R

/**
 * AJUSTE (Outros Aplicativos): lista fixa dos outros apps do desenvolvedor,
 * exibida em Configurações → Outros Aplicativos. Fica no código (sem rede).
 */
data class OtherApp(
    val name: String,
    val packageName: String,
    @StringRes val subtitleRes: Int,
    @DrawableRes val iconRes: Int
)

object OtherApps {
    val all: List<OtherApp> = listOf(
        OtherApp(
            name = "Split2U",
            packageName = "com.split2u.app",
            subtitleRes = R.string.other_apps_split2u_sub,
            iconRes = R.drawable.ic_app_split2u
        )
    )

    fun marketUri(packageName: String): Uri = Uri.parse("market://details?id=$packageName")
    fun webUri(packageName: String): Uri = Uri.parse("https://play.google.com/store/apps/details?id=$packageName")

    /** Abre a página do app no app da Play Store; sem loja instalada, abre no navegador. */
    fun openStore(context: Context, packageName: String) {
        val flags = if (context is android.app.Activity) 0 else Intent.FLAG_ACTIVITY_NEW_TASK
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, marketUri(packageName)).addFlags(flags))
        } catch (_: ActivityNotFoundException) {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri(packageName)).addFlags(flags))
        }
    }
}
