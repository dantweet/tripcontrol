package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bank: String,
    val network: String,
    val last4: String,
    val gradientStart: String,
    val gradientEnd: String,
    val accentColor: String,
    val observacoes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * AJUSTE (ordenar cartões arrastando): posição escolhida pelo usuário na tela de
     * Cartões (menor = mais acima). Vale só para essa tela; os seletores de cartão das
     * outras telas continuam pela data de cadastro. Empates (ex.: backup antigo, sem o
     * campo) caem na ordem anterior: mais recente primeiro.
     */
    @ColumnInfo(defaultValue = "0")
    val sortOrder: Int = 0
)
