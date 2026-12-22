package com.dantweet.loungeflightcontrol.ui.screens.other_apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dantweet.loungeflightcontrol.R
import java.text.Collator
import java.util.Locale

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
    /**
     * Rodada 03: a tela mostra a lista em ordem alfabética pelo nome exibido
     * ([sortedByName]), então a ordem aqui não importa.
     */
    val all: List<OtherApp> = listOf(
        OtherApp(
            name = "Split2U",
            packageName = "com.split2u.app",
            subtitleRes = R.string.other_apps_split2u_sub,
            iconRes = R.drawable.ic_app_split2u
        ),
        OtherApp(
            name = "Katuco",
            packageName = "app.katuco",
            subtitleRes = R.string.other_apps_katuco_sub,
            iconRes = R.drawable.ic_app_katuco
        ),
        OtherApp(
            name = "desconecta",
            packageName = "dantweet.desconecta",
            subtitleRes = R.string.other_apps_desconecta_sub,
            iconRes = R.drawable.ic_app_desconecta
        ),
        OtherApp(
            name = "Sossego",
            packageName = "app.sossego.filtro",
            subtitleRes = R.string.other_apps_sossego_sub,
            iconRes = R.drawable.ic_app_sossego
        )
    )

    /** Ordem alfabética sem diferenciar maiúsculas/minúsculas nem acentos. */
    fun sortedByName(apps: List<OtherApp> = all, locale: Locale = Locale.getDefault()): List<OtherApp> {
        val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
        return apps.sortedWith { a, b -> collator.compare(a.name, b.name) }
    }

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
