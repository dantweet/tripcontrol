package com.dantweet.loungeflightcontrol.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val RadiusXS = 4.dp
val RadiusS = 8.dp
val RadiusSM = 10.dp
val RadiusM = 12.dp
val RadiusL = 14.dp
val RadiusXL = 16.dp
val RadiusFull = 999.dp

val ShapeXS = RoundedCornerShape(RadiusXS)
val ShapeS = RoundedCornerShape(RadiusS)
val ShapeSM = RoundedCornerShape(RadiusSM)
val ShapeM = RoundedCornerShape(RadiusM)
val ShapeL = RoundedCornerShape(RadiusL)
val ShapeXL = RoundedCornerShape(RadiusXL)
val ShapeFull = RoundedCornerShape(RadiusFull)

val AppShapes = Shapes(
    extraSmall = ShapeXS,
    small = ShapeS,
    medium = ShapeM,
    large = ShapeL,
    extraLarge = ShapeXL
)
