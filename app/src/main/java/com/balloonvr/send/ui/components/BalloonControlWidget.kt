package com.balloonvr.send.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.balloonvr.send.R

/**
 * Widget discreto no canto superior direito para exibir e alternar o balão ativo no VR.
 *
 * Contrato Firestore:
 * - Documento: control/balloon
 * - Campo: index
 *   - 0 = Air Balloon
 *   - 1 = Balão Cria Amigos
 */
@Composable
fun BalloonControlWidget(
    balloonIndex: Int,
    isUpdating: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCriaAmigos = balloonIndex == 1
    val rotationAngle by animateFloatAsState(
        targetValue = if (isUpdating) 360f else 0f,
        label = "BalloonSyncRotation"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp)
        ) {
            // Miniatura e indicador discreto do balão atual
            AnimatedContent(
                targetState = balloonIndex,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "BalloonIndicatorTransition"
            ) { currentIndex ->
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentIndex == 1) {
                        // 1 = Balão Cria Amigos
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFEF3C7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Celebration,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cria Amigos",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB45309)
                        )
                    } else {
                        // 0 = Air Balloon (padrão)
                        Image(
                            painter = painterResource(id = R.drawable.hot_air_balloon),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Air Balloon",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Botão pequeno de ícone (sem texto) para alternar
            IconButton(
                onClick = onToggle,
                enabled = !isUpdating,
                modifier = Modifier.size(28.dp)
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = BrandNavy,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Trocar Balão no VR",
                        tint = if (isCriaAmigos) Color(0xFFD97706) else BrandNavy,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(rotationAngle)
                    )
                }
            }
        }
    }
}
