package com.callsign.desk.ui

import androidx.compose.ui.graphics.Color

enum class SignMode(
    val shortLabel: String,
    val defaultHeadline: String,
    val defaultSubline: String,
    val accentColor: Color
) {
    AUTO("AUTO", "AUTO", "Sincronizado con calendario", Color(0xFF00E676)),
    ON_CALL("LLAMADA", "EN LLAMADA", "Por favor espera", Color(0xFFFF1744)),
    RECORDING("GRABANDO", "AL AIRE", "Micrófono activo", Color(0xFFFF1744)),
    FOCUS("ENFOQUE", "NO INTERRUMPIR", "Trabajo profundo", Color(0xFFFFB300)),
    AWAY("AUSENTE", "REGRESO PRONTO", "Vuelvo en unos minutos", Color(0xFF40C4FF)),
    FREE("LIBRE", "DISPONIBLE", "Adelante, puedes pasar", Color(0xFF00E676))
}

enum class SignStyle(val label: String) {
    MINIMAL_OLED("Minimal OLED"),
    BROADCAST("Broadcast ON AIR"),
    TACTICAL("Tactical HUD")
}

data class ResolvedSign(
    val headline: String,
    val subline: String,
    val accent: Color,
    val isBusy: Boolean,
    val progress: Float?,
    val footerInfo: String?
)
