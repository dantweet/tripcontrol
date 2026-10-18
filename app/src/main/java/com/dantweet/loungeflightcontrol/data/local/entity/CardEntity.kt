package com.dantweet.loungeflightcontrol.data.local.entity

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
    val createdAt: Long = System.currentTimeMillis()
)
