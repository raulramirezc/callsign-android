package com.callsign.desk.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.window.layout.FoldingFeature
import com.callsign.desk.data.CalendarSnapshot
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CallsignScreen(
    hasCalendarPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    snapshot: CalendarSnapshot,
    onRefreshCalendar: () -> Unit,
    foldingFeature: FoldingFeature?,
    hingeAngle: Float?,
    ignoreAllDay: Boolean,
    onToggleIgnoreAllDay: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(SignMode.AUTO) }
    var selectedStyle by remember { mutableStateOf(SignStyle.MINIMAL_OLED) }
    var isFlipped180 by remember { mutableStateOf(false) }
    var showEventTitle by remember { mutableStateOf(false) }
    var oledOpacity by remember { mutableFloatStateOf(0.95f) }
    var customHeadline by remember { mutableStateOf("") }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    var driftStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(45_000L)
            driftStep = (driftStep + 1) % 12
        }
    }
    val angleRad = driftStep * (Math.PI / 6.0)
    val driftX by animateDpAsState(
        targetValue = (cos(angleRad) * 10.0).dp,
        animationSpec = tween(durationMillis = 2500),
        label = "driftX"
    )
    val driftY by animateDpAsState(
        targetValue = (sin(angleRad) * 8.0).dp,
        animationSpec = tween(durationMillis = 2500),
        label = "driftY"
    )

    val isTabletopMode = foldingFeature != null &&
        foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
        foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL

    LaunchedEffect(showControls, isTabletopMode, showCustomDialog) {
        if (showControls && !isTabletopMode && !showCustomDialog) {
            delay(6_000L)
            showControls = false
        }
    }

    val resolvedSign = remember(
        selectedMode,
        snapshot,
        nowMillis,
        showEventTitle,
        customHeadline,
        hasCalendarPermission
    ) {
        resolveCurrentSign(
            mode = selectedMode,
            snapshot = snapshot,
            nowMillis = nowMillis,
            showEventTitle = showEventTitle,
            customHeadline = customHeadline,
            hasCalendarPermission = hasCalendarPermission
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        if (isTabletopMode) {
            Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer { rotationZ = if (isFlipped180) 180f else 0f },
                    contentAlignment = Alignment.Center
                ) {
                    SignCanvas(
                        sign = resolvedSign,
                        style = selectedStyle,
                        oledOpacity = oledOpacity,
                        driftX = driftX,
                        driftY = driftY,
                        compact = true
                    )
                }

                HorizontalDivider(color = Color(0xFF1F1F1F), thickness = 1.dp)

                ControlPanel(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    selectedMode = selectedMode,
                    onSelectMode = {
                        selectedMode = it
                        customHeadline = ""
                    },
                    selectedStyle = selectedStyle,
                    onCycleStyle = {
                        val all = SignStyle.entries
                        selectedStyle = all[(all.indexOf(selectedStyle) + 1) % all.size]
                    },
                    isFlipped180 = isFlipped180,
                    onToggleFlip = { isFlipped180 = !isFlipped180 },
                    showEventTitle = showEventTitle,
                    onToggleShowTitle = { showEventTitle = !showEventTitle },
                    ignoreAllDay = ignoreAllDay,
                    onToggleIgnoreAllDay = onToggleIgnoreAllDay,
                    oledOpacity = oledOpacity,
                    onOpacityChange = { oledOpacity = it },
                    hasCalendarPermission = hasCalendarPermission,
                    onRequestCalendarPermission = onRequestCalendarPermission,
                    onRefreshCalendar = onRefreshCalendar,
                    onOpenCustomText = { showCustomDialog = true },
                    hingeAngle = hingeAngle
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showControls = !showControls }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = if (isFlipped180) 180f else 0f },
                    contentAlignment = Alignment.Center
                ) {
                    SignCanvas(
                        sign = resolvedSign,
                        style = selectedStyle,
                        oledOpacity = oledOpacity,
                        driftX = driftX,
                        driftY = driftY,
                        compact = false
                    )
                }

                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xEB0E0E0E)),
                        border = BorderStroke(1.dp, Color(0xFF262626)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ControlPanel(
                            modifier = Modifier.padding(14.dp),
                            selectedMode = selectedMode,
                            onSelectMode = {
                                selectedMode = it
                                customHeadline = ""
                            },
                            selectedStyle = selectedStyle,
                            onCycleStyle = {
                                val all = SignStyle.entries
                                selectedStyle = all[(all.indexOf(selectedStyle) + 1) % all.size]
                            },
                            isFlipped180 = isFlipped180,
                            onToggleFlip = { isFlipped180 = !isFlipped180 },
                            showEventTitle = showEventTitle,
                            onToggleShowTitle = { showEventTitle = !showEventTitle },
                            ignoreAllDay = ignoreAllDay,
                            onToggleIgnoreAllDay = onToggleIgnoreAllDay,
                            oledOpacity = oledOpacity,
                            onOpacityChange = { oledOpacity = it },
                            hasCalendarPermission = hasCalendarPermission,
                            onRequestCalendarPermission = onRequestCalendarPermission,
                            onRefreshCalendar = onRefreshCalendar,
                            onOpenCustomText = { showCustomDialog = true },
                            hingeAngle = hingeAngle
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var draftText by remember { mutableStateOf(customHeadline) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = Color(0xFF121212),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCCCCCC),
            title = { Text("Texto personalizado") },
            text = {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it.take(28) },
                    placeholder = { Text("Ej. EN JUNTA DIRECTIVA") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFF1744),
                        unfocusedBorderColor = Color(0xFF444444)
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    customHeadline = draftText.trim().uppercase()
                    if (customHeadline.isNotEmpty() && selectedMode == SignMode.AUTO) {
                        selectedMode = SignMode.ON_CALL
                    }
                    showCustomDialog = false
                }) {
                    Text("Aplicar", color = Color(0xFFFF1744))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    customHeadline = ""
                    showCustomDialog = false
                }) {
                    Text("Restablecer", color = Color(0xFF999999))
                }
            }
        )
    }
}

@Composable
private fun SignCanvas(
    sign: ResolvedSign,
    style: SignStyle,
    oledOpacity: Float,
    driftX: Dp,
    driftY: Dp,
    compact: Boolean
) {
    val headlineSize = when {
        compact -> 38.sp
        style == SignStyle.BROADCAST -> 56.sp
        else -> 48.sp
    }

    val containerModifier = when (style) {
        SignStyle.MINIMAL_OLED -> Modifier
            .border(1.5.dp, sign.accent.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
            .padding(horizontal = 32.dp, vertical = if (compact) 20.dp else 32.dp)

        SignStyle.BROADCAST -> Modifier
            .background(sign.accent.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .border(3.dp, sign.accent, RoundedCornerShape(18.dp))
            .padding(horizontal = 36.dp, vertical = if (compact) 22.dp else 36.dp)

        SignStyle.TACTICAL -> Modifier
            .border(1.dp, sign.accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 28.dp, vertical = if (compact) 18.dp else 28.dp)
    }

    Column(
        modifier = Modifier
            .offset(x = driftX, y = driftY)
            .alpha(oledOpacity)
            .padding(24.dp)
            .then(containerModifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(sign.accent)
            )
            Text(
                text = if (sign.isBusy) "OCUPADO" else "LIBRE",
                color = sign.accent,
                fontSize = 13.sp,
                letterSpacing = 3.sp,
                fontFamily = if (style == SignStyle.TACTICAL) FontFamily.Monospace else FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = sign.headline,
            color = if (style == SignStyle.BROADCAST) sign.accent else Color.White,
            fontSize = headlineSize,
            lineHeight = headlineSize * 1.08f,
            fontWeight = when (style) {
                SignStyle.MINIMAL_OLED -> FontWeight.Light
                SignStyle.BROADCAST -> FontWeight.Black
                SignStyle.TACTICAL -> FontWeight.Bold
            },
            fontFamily = if (style == SignStyle.TACTICAL) FontFamily.Monospace else FontFamily.SansSerif,
            letterSpacing = if (style == SignStyle.TACTICAL) 4.sp else 2.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = sign.subline,
            color = Color(0xFFB0B0B0),
            fontSize = if (compact) 15.sp else 18.sp,
            fontFamily = if (style == SignStyle.TACTICAL) FontFamily.Monospace else FontFamily.SansSerif,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (sign.progress != null) {
            Spacer(modifier = Modifier.height(18.dp))
            LinearProgressIndicator(
                progress = { sign.progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = sign.accent,
                trackColor = Color(0xFF222222)
            )
        }

        if (!sign.footerInfo.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = sign.footerInfo,
                color = Color(0xFF7A7A7A),
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ControlPanel(
    modifier: Modifier,
    selectedMode: SignMode,
    onSelectMode: (SignMode) -> Unit,
    selectedStyle: SignStyle,
    onCycleStyle: () -> Unit,
    isFlipped180: Boolean,
    onToggleFlip: () -> Unit,
    showEventTitle: Boolean,
    onToggleShowTitle: () -> Unit,
    ignoreAllDay: Boolean,
    onToggleIgnoreAllDay: () -> Unit,
    oledOpacity: Float,
    onOpacityChange: (Float) -> Unit,
    hasCalendarPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    onRefreshCalendar: () -> Unit,
    onOpenCustomText: () -> Unit,
    hingeAngle: Float?
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!hasCalendarPermission) {
            OutlinedButton(
                onClick = onRequestCalendarPermission,
                border = BorderStroke(1.dp, Color(0xFFFFB300)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Event, contentDescription = null, tint = Color(0xFFFFB300))
                Spacer(Modifier.width(8.dp))
                Text("Conceder permiso de Calendario (local)", color = Color(0xFFFFB300))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SignMode.entries.forEach { mode ->
                val active = selectedMode == mode
                FilterChip(
                    selected = active,
                    onClick = { onSelectMode(mode) },
                    label = { Text(mode.shortLabel, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = mode.accentColor.copy(alpha = 0.22f),
                        selectedLabelColor = mode.accentColor,
                        containerColor = Color(0xFF181818),
                        labelColor = Color(0xFFBBBBBB)
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = Color(0xFF333333),
                        selectedBorderColor = mode.accentColor
                    )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = onToggleFlip,
                label = { Text(if (isFlipped180) "180° ON" else "Girar 180°", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(
                        Icons.Default.ScreenRotation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    labelColor = if (isFlipped180) Color(0xFFFF1744) else Color.White,
                    leadingIconContentColor = if (isFlipped180) Color(0xFFFF1744) else Color.White
                )
            )

            AssistChip(
                onClick = onCycleStyle,
                label = { Text(selectedStyle.label, fontSize = 12.sp) },
                leadingIcon = {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = AssistChipDefaults.assistChipColors(
                    labelColor = Color.White,
                    leadingIconContentColor = Color.White
                )
            )

            AssistChip(
                onClick = onOpenCustomText,
                label = { Text("Texto", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = AssistChipDefaults.assistChipColors(
                    labelColor = Color.White,
                    leadingIconContentColor = Color.White
                )
            )

            AssistChip(
                onClick = onToggleShowTitle,
                label = { Text(if (showEventTitle) "Título: Sí" else "Título: Oculto", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(
                        if (showEventTitle) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    labelColor = Color.White,
                    leadingIconContentColor = Color.White
                )
            )

            AssistChip(
                onClick = onToggleIgnoreAllDay,
                label = { Text(if (ignoreAllDay) "Sin todo el día" else "Incl. todo el día", fontSize = 12.sp) },
                colors = AssistChipDefaults.assistChipColors(labelColor = Color(0xFFCCCCCC))
            )

            IconButton(onClick = onRefreshCalendar) {
                Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = Color(0xFFCCCCCC))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Default.Brightness6,
                contentDescription = "Atenuación OLED",
                tint = Color(0xFF888888),
                modifier = Modifier.size(18.dp)
            )
            Slider(
                value = oledOpacity,
                onValueChange = onOpacityChange,
                valueRange = 0.25f..1.0f,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFF1744),
                    activeTrackColor = Color(0xFFFF1744),
                    inactiveTrackColor = Color(0xFF2B2B2B)
                )
            )
            if (hingeAngle != null) {
                Text(
                    text = "${hingeAngle.toInt()}°",
                    color = Color(0xFF777777),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

private fun resolveCurrentSign(
    mode: SignMode,
    snapshot: CalendarSnapshot,
    nowMillis: Long,
    showEventTitle: Boolean,
    customHeadline: String,
    hasCalendarPermission: Boolean
): ResolvedSign {
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    if (mode != SignMode.AUTO) {
        val isBusy = mode != SignMode.FREE
        return ResolvedSign(
            headline = customHeadline.ifBlank { mode.defaultHeadline },
            subline = mode.defaultSubline,
            accent = mode.accentColor,
            isBusy = isBusy,
            progress = null,
            footerInfo = "Modo manual • ${timeFormat.format(Date(nowMillis))}"
        )
    }

    if (!hasCalendarPermission) {
        return ResolvedSign(
            headline = "SIN CALENDARIO",
            subline = "Toca la pantalla para activar modo AUTO o elige un estado",
            accent = Color(0xFFFFB300),
            isBusy = false,
            progress = null,
            footerInfo = timeFormat.format(Date(nowMillis))
        )
    }

    val active = snapshot.activeEvent
    val next = snapshot.nextEvent

    return if (active != null) {
        val total = (active.endMillis - active.startMillis).coerceAtLeast(1L).toFloat()
        val elapsed = (nowMillis - active.startMillis).coerceIn(0L, total.toLong()).toFloat()
        val minsLeft = ((active.endMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
        val endStr = timeFormat.format(Date(active.endMillis))

        ResolvedSign(
            headline = "EN LLAMADA",
            subline = if (showEventTitle) active.title else "Libre a las $endStr (faltan $minsLeft min)",
            accent = Color(0xFFFF1744),
            isBusy = true,
            progress = elapsed / total,
            footerInfo = if (next != null) {
                "Siguiente reunión: ${timeFormat.format(Date(next.startMillis))}"
            } else {
                "Termina $endStr"
            }
        )
    } else {
        val nextText = if (next != null) {
            "Siguiente junta a las ${timeFormat.format(Date(next.startMillis))}"
        } else {
            "Sin más reuniones programadas hoy"
        }
        ResolvedSign(
            headline = "DISPONIBLE",
            subline = "Adelante, puedes pasar",
            accent = Color(0xFF00E676),
            isBusy = false,
            progress = null,
            footerInfo = "$nextText • ${timeFormat.format(Date(nowMillis))}"
        )
    }
}
