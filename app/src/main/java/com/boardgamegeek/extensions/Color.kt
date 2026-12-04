package com.boardgamegeek.extensions

import android.graphics.Color
import java.util.Locale

fun String?.isKnownColor(): Boolean {
    return this != null && BggColors.colorNameMap.containsKey(this.formatColorKey())
}

fun String?.asColorRgb(): Int {
    return when {
        this == null -> Color.TRANSPARENT
        isBlank() -> Color.TRANSPARENT
        this[0] == '#' -> if (length == 7 || length == 9) {
            // Use a long to avoid rollovers on #ffXXXXXX
            var color = substring(1).toLong(16)
            if (length == 7) {
                // Set the alpha value
                color = color or -0x1000000
            }
            color.toInt()
        } else {
            Color.TRANSPARENT
        }
        else -> BggColors.colorNameMap[this.formatColorKey()] ?: Color.TRANSPARENT
    }
}

internal fun String.formatColorKey() = lowercase(Locale.US)

/**
 * Static methods for modifying and applying colors to views.
 */
object BggColors {
    val standardColorList = listOf(
        "Red" to 0xFF_FF_00_00.toInt(),
        "Yellow" to 0xFF_FF_FF_00.toInt(),
        "Blue" to 0xFF_00_00_FF.toInt(),
        "Green" to 0xFF_00_80_00.toInt(),
        "Purple" to 0xFF_80_00_80.toInt(),
        "Orange" to 0xFF_E5_94_00.toInt(),
        "White" to 0xFF_FF_FF_FF.toInt(),
        "Black" to 0xFF_00_00_00.toInt(),
        "Natural" to 0xFF_E9_C2_A6.toInt(),
        "Brown" to 0xFF_A5_2A_2A.toInt(),
    )

    val colorList = standardColorList + listOf(
        "Tan" to 0xFF_DB_93_70.toInt(),
        "Gray" to 0xFF_88_88_88.toInt(),
        "Gold" to 0xFF_FF_D7_00.toInt(),
        "Silver" to 0xFF_C0_C0_C0.toInt(),
        "Bronze" to 0xFF_8C_78_53.toInt(),
        "Ivory" to 0xFF_FF_FF_F0.toInt(),
        "Rose" to 0xFF_FF_00_7F.toInt(),
        "Pink" to 0xFF_CD_91_9E.toInt(),
        "Teal" to 0xFF_00_80_80.toInt(),
        // "Light Gray" to 0xFF_CC_CC_CC,
        // "Dark Gray" to 0xFF_44_44_44,
        // "Cyan" = 0xFF_00_FF_FF,
        // "Magenta"" = 0xFF_FF_00_FF,
        // "Aqua" to 0xFF_66_CC_CC,
    )

    // TODO remove this and rename fiveStageColors2
    val fiveStageColors = listOf(
        // 0xFFDB303B - alternate red color
        0xFF249563.toInt(),
        0xFF2FC482.toInt(),
        0xFF1D8ACC.toInt(),
        0xFF5369A2.toInt(),
        0xFFDF4751.toInt(),
    )

    val fiveStageColors2 = listOf(
        androidx.compose.ui.graphics.Color(0xFF249563),
        androidx.compose.ui.graphics.Color(0xFF2FC482),
        androidx.compose.ui.graphics.Color(0xFF1D8ACC),
        androidx.compose.ui.graphics.Color(0xFF5369A2),
        androidx.compose.ui.graphics.Color(0xFFDF4751),
        // 0xFFDB303B - alternate red color
    )

    /** 12 contrasting colors useful in charts showing up to 12 data points */
    val twelveStageColors = listOf(
        0xFFDFEBCB.toInt(),
        0xFFBBDCCD.toInt(),
        0xFF98CBCC.toInt(),
        0xFF78BCCF.toInt(),
        0xFF60A8CA.toInt(),
        0xFF5290B9.toInt(),
        0xFF4576A8.toInt(),
        0xFF385E98.toInt(),
        0xFF2B4488.toInt(),
        0xFF1E2C79.toInt(),
        0xFF182160.toInt(),
        0xFF121847.toInt(),
    )

    internal val colorNameMap = colorList.associate { it.first.formatColorKey() to it.second }
}
