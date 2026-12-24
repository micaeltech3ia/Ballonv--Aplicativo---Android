package com.balloonvr.send.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.balloonvr.send.R
import com.balloonvr.send.data.model.DeviceInfo
import com.balloonvr.send.data.model.DeviceStatus
import com.balloonvr.send.data.model.DestinationInfo

// Theme & Palette Colors
val BgDashboard = Color(0xFFF1F5F9)       // Clean slate light background
val SurfaceWhite = Color(0xFFFFFFFF)     // Pure white surface
val BorderLight = Color(0xFFE2E8F0)      // Subtle card border
val BorderSelected = Color(0xFF2563EB)   // Highlighted border
val TextDark = Color(0xFF0F172A)         // 900 slate text
val TextMutedGray = Color(0xFF64748B)    // 500 slate text
val BrandNavy = Color(0xFF0A3A82)        // Deep rich navy for primary buttons
val BrandNavyDark = Color(0xFF07295D)
val BrandBlueLight = Color(0xFFEBF2FF)   // Active navigation background
val StatusGreen = Color(0xFF16A34A)      // Online / Playing / Ready
val StatusGreenBg = Color(0xFFDCFCE7)    // Soft green container
val StatusGray = Color(0xFF94A3B8)       // Disconnected
val StatusGrayBg = Color(0xFFF1F5F9)

@Composable
fun appTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextDark,
    unfocusedTextColor = TextDark,
    focusedContainerColor = SurfaceWhite,
    unfocusedContainerColor = SurfaceWhite,
    focusedBorderColor = BrandNavy,
    unfocusedBorderColor = BorderLight,
    cursorColor = BrandNavy,
    focusedPlaceholderColor = TextMutedGray,
    unfocusedPlaceholderColor = TextMutedGray
)

/**
 * Balloon VR Logo - Uses custom hot-air-balloon icon.
 */
@Composable
fun BalloonLogo(modifier: Modifier = Modifier, size: Dp = 36.dp) {
    Image(
        painter = painterResource(id = R.drawable.hot_air_balloon),
        contentDescription = "Balloon VR Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Meta Quest VR Headset graphic - Uses custom Oculos Icon.
 */
@Composable
fun VrHeadsetIcon(modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Image(
        painter = painterResource(id = R.drawable.oculos_icon),
        contentDescription = "Meta Quest Icon",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Individual Device / Headset Card matching the image design with Height Adjustment.
 */
@Composable
fun DeviceCard(
    device: DeviceInfo,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    onChooseDestination: (String) -> Unit,
    onHeightModeChange: (com.balloonvr.send.data.model.HeightMode) -> Unit,
    onHeightFineChange: (Int) -> Unit = {},
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isPlaying = device.isPlaying
    val isPromptingSoon = device.isPromptingSoon
    val isChoosing = device.isChoosing
    val isChoosingOrPrompting = device.isChoosingOrPrompting
    val isStopped = device.isStopped
    val isDisconnected = !device.isOnline

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) BorderSelected else BorderLight,
                shape = RoundedCornerShape(14.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth()
        ) {
            // Header Row: Headset Icon + Title/Status + Battery + Checkbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VrHeadsetIcon(modifier = Modifier.size(38.dp))

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.displayName.ifEmpty { "Quest ${device.code}" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextDark
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = device.formattedStatus,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                isDisconnected -> StatusGray
                                isPlaying -> StatusGreen
                                isPromptingSoon -> Color(0xFFD97706)
                                isChoosing -> Color(0xFFEA580C)
                                isStopped -> Color(0xFFDC2626)
                                else -> BrandNavy
                            }
                        )

                        if (device.batteryLevel in 1..100) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "•  ⚡ ${device.batteryLevel}%",
                                fontSize = 11.sp,
                                color = TextMutedGray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Status circle dot
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDisconnected -> StatusGray
                                isPlaying -> StatusGreen
                                isPromptingSoon -> Color(0xFFD97706)
                                isChoosing -> Color(0xFFEA580C)
                                isStopped -> Color(0xFFDC2626)
                                else -> BrandNavy
                            }
                        )
                )

                // Botão de Excluir óculos offline (apenas se estiver desconectado / offline)
                if (onDeleteClick != null && !device.isOnline) {
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Excluir óculos fantasma",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Checkbox
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = BrandNavy,
                        uncheckedColor = Color(0xFFCBD5E1),
                        checkmarkColor = Color.White
                    ),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body Info Row: Status-specific UI
            when {
                // 1. PERGUNTA EM BREVE ou ESCOLHENDO: Mostra status e destino selecionado de forma limpa (sem duplicar os cards)
                isChoosingOrPrompting -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChoosing) Color(0xFFFFEDD5) else Color(0xFFFEF3C7),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isChoosing) Color(0xFFFB923C) else Color(0xFFFCD34D)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isChoosing) Icons.Default.Explore else Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = if (isChoosing) Color(0xFFEA580C) else Color(0xFFD97706),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isChoosing) "🎯 Escolha Aberta no Óculos!" else "⚡ Pergunta em Breve no Óculos!",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isChoosing) Color(0xFFC2410C) else Color(0xFFB45309)
                                    )
                                }
                                Text(
                                    text = "${device.elapsedSeconds}s / ${device.totalSeconds}s",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDark
                                )
                            }
                        }

                        // Destino Atual ou Indicação para Escolher no Painel Lateral
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = if (device.currentDestination.isNotBlank()) StatusGreen else Color(0xFFF59E0B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (device.currentDestination.isNotBlank()) "Destino: ${device.currentDestination}"
                                else "Selecione o destino no painel ao lado ▶",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (device.currentDestination.isNotBlank()) Color(0xFF166534) else TextMutedGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFE2E8F0))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = device.progressFraction.coerceIn(0.02f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (isChoosing) Color(0xFFEA580C) else Color(0xFFD97706))
                            )
                        }
                    }
                }

                // 2. TOCANDO: Mostra barra de progresso, destino, aviso de próxima escolha e tempo
                isPlaying -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Reproduzindo",
                            fontSize = 11.sp,
                            color = StatusGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${device.elapsedSeconds}s / ${device.totalSeconds}s (${device.formattedTime})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = device.currentDestination.ifBlank { "Gramado 360°" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val percent = (device.progressFraction * 100).toInt()
                        Text(
                            text = "$percent%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandNavy
                        )
                    }

                    // AVISO DE PRÓXIMA ESCOLHA (quando interactionAt > 0)
                    if (device.interactionAt > 0) {
                        val remaining = device.interactionAt - device.elapsedSeconds
                        val minAt = device.interactionAt / 60
                        val secAt = device.interactionAt % 60
                        val formattedTimeAt = "%02d:%02d".format(minAt, secAt)

                        if (remaining > 0) {
                            val leadSec = if (device.interactionLeadSeconds > 0) device.interactionLeadSeconds else 15
                            val isImminent = remaining <= leadSec

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isImminent) Color(0xFFFEF3C7) else Color(0xFFEFF6FF),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isImminent) Color(0xFFF59E0B) else Color(0xFF93C5FD)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isImminent) Icons.Default.Bolt else Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = if (isImminent) Color(0xFFD97706) else Color(0xFF2563EB),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isImminent) "⚡ Próxima escolha em ${remaining}s! (aos $formattedTimeAt)"
                                        else "⏳ Próxima escolha aos $formattedTimeAt (em ${remaining}s)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isImminent) Color(0xFFB45309) else Color(0xFF1E40AF)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF0FDF4),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF86EFAC)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = StatusGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Escolha realizada aos $formattedTimeAt",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF166534)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Linha do Tempo / Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFE2E8F0))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = device.progressFraction.coerceIn(0.02f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(BrandNavy)
                        )
                    }
                }

                // 3. MENU / PARADO / DESCONECTADO
                else -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isStopped) "Status: Parado" else (if (isDisconnected) "Status: Desconectado" else "Status: Menu Principal"),
                            fontSize = 12.sp,
                            color = TextMutedGray
                        )
                        Text(
                            text = if (isDisconnected) device.formattedLastSeen
                            else if (device.currentDestination.isNotBlank()) "Destino atual: ${device.currentDestination}"
                            else "Pronto para iniciar",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // --- SEÇÃO DE AJUSTE DE ALTURA ---
            HorizontalDivider(
                color = BorderLight,
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Altura do Jogador",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    if (isDisconnected) {
                        Text(
                            text = "Offline (salvo)",
                            fontSize = 10.sp,
                            color = TextMutedGray,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 4 Chips de modo: Criança, Adolescente, Adulto, Sentado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    com.balloonvr.send.data.model.HeightMode.entries.forEach { mode ->
                        val isSelectedMode = device.currentHeightMode == mode
                        Surface(
                            onClick = { onHeightModeChange(mode) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelectedMode) BrandNavy else BgDashboard,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelectedMode) BrandNavy else BorderLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelectedMode) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelectedMode) Color.White else TextDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer Action Button: Alterna dinamicamente entre Iniciar (Play) e Parar (Stop) com animação
            val isRunning = device.isPlaying || device.canStop || device.status.equals("tocando", ignoreCase = true) || device.status.equals("playing", ignoreCase = true)
            val btnColor by animateColorAsState(
                targetValue = if (isRunning) Color(0xFFDC2626) else BrandNavy,
                animationSpec = tween(250),
                label = "DeviceBtnColor_${device.code}"
            )

            Button(
                onClick = {
                    if (isRunning) onStopClick() else onPlayClick()
                },
                enabled = device.isOnline || isRunning || device.code.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnColor,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFF1F5F9),
                    disabledContentColor = Color(0xFF94A3B8)
                ),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                AnimatedContent(
                    targetState = isRunning,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.85f)) togetherWith
                                (fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.85f))
                    },
                    label = "DevicePlayStopTransition_${device.code}"
                ) { running ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (running) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (running) "Parar" else "Iniciar",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dynamic rich color palettes for destination cards received from VR headsets.
 */
val PaletteGradients = listOf(
    listOf(Color(0xFF0D47A1), Color(0xFF1976D2), Color(0xFF0288D1)), // Azul Vibrante
    listOf(Color(0xFF004D40), Color(0xFF00796B), Color(0xFF009688)), // Verde Esmeralda / Teal
    listOf(Color(0xFF880E4F), Color(0xFFAD1457), Color(0xFFC2185B)), // Magenta / Berry
    listOf(Color(0xFFBF360C), Color(0xFFE65100), Color(0xFFF57C00)), // Laranja / Âmbar
    listOf(Color(0xFF4A148C), Color(0xFF6A1B9A), Color(0xFF7C3AED)), // Roxo / Violeta
    listOf(Color(0xFF065F46), Color(0xFF047857), Color(0xFF10B981)), // Floresta / Verde Claro
    listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF475569)), // Slate Escuro
    listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF3B82F6)), // Indigo / Azul Real
    listOf(Color(0xFF701A75), Color(0xFF86198F), Color(0xFFA21CAF)), // Fuchsia
    listOf(Color(0xFF9A3412), Color(0xFFC2410C), Color(0xFFEA580C))  // Rust / Terracota
)

fun getDestinationGradient(name: String): List<Color> {
    val clean = name.trim()
    if (clean.isBlank()) return PaletteGradients[0]
    val hash = Math.abs(clean.hashCode())
    return PaletteGradients[hash % PaletteGradients.size]
}

fun getDestinationTag(name: String): String {
    val clean = name.trim()
    return if (clean.isNotBlank()) "Destino VR • 360°" else "Experiência • 360°"
}

/**
 * Colorful destination choice card with gradient background and checkmark when selected.
 */
@Composable
fun DestinationChoiceCard(
    title: String,
    tag: String = getDestinationTag(title),
    gradientColors: List<Color> = getDestinationGradient(title),
    isSelected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .then(
                if (isSelected) Modifier.border(2.dp, Color.White, RoundedCornerShape(12.dp))
                else Modifier
            ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(gradientColors))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tag,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selecionado",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Destination Thumbnail Card in Right Column with Gradient, Selection Checkmark and Play Button.
 */
@Composable
fun DestinationCard(
    destination: DestinationInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradient = if (destination.gradientColors.isNotEmpty()) {
        destination.gradientColors.map { Color(it) }
    } else {
        getDestinationGradient(destination.name)
    }
    val tag = destination.tag.ifBlank { getDestinationTag(destination.name) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .then(
                if (isSelected) Modifier.border(2.dp, Color.White, RoundedCornerShape(12.dp))
                else Modifier
            ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(gradient))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = destination.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tag,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selecionado",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Botão de Play na Experiência
                    Surface(
                        onClick = onPlayClick,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.95f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Iniciar esta experiência em todos",
                                tint = BrandNavy,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
