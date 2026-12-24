package com.balloonvr.send.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.balloonvr.send.ui.components.BalloonLogo
import com.balloonvr.send.ui.theme.BalloonOrange
import com.balloonvr.send.ui.theme.StatusError
import com.balloonvr.send.ui.theme.StatusErrorContainer
import com.balloonvr.send.ui.theme.StatusErrorText
import com.balloonvr.send.ui.theme.TextMuted
import com.balloonvr.send.ui.theme.TextPrimary
import com.balloonvr.send.ui.theme.TextPureWhite
import com.balloonvr.send.ui.theme.TextSecondary
import com.balloonvr.send.ui.theme.VrCardBorder
import com.balloonvr.send.ui.theme.VrCardSurface
import com.balloonvr.send.ui.theme.VrCyanPrimary
import com.balloonvr.send.ui.theme.VrCyanPrimaryDark
import com.balloonvr.send.ui.theme.VrDarkSurface
import com.balloonvr.send.ui.theme.VrDeepNavy
import com.balloonvr.send.ui.viewmodel.AuthUiState
import com.balloonvr.send.ui.viewmodel.LoginTab

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onTabSelected: (LoginTab) -> Unit,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleRememberPassword: (Boolean) -> Unit = {},
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VrDeepNavy)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = VrDarkSurface
            ),
            border = BorderStroke(1.dp, VrCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Brand Logo / Icon
                BalloonLogo(size = 64.dp)

                Spacer(modifier = Modifier.height(18.dp))

                // Title
                Text(
                    text = "BALLOON VR",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    ),
                    color = VrCyanPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (uiState.selectedTab == LoginTab.BALLOON_VR)
                        "Acesso Administrativo Global (Firebase Auth)"
                    else
                        "Acesso do Operador da Arena",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // TABS: BalloonVR / Arena
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(VrCardSurface)
                        .border(1.dp, VrCardBorder, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // BalloonVR Tab
                    val isBalloonSelected = uiState.selectedTab == LoginTab.BALLOON_VR
                    Surface(
                        onClick = { onTabSelected(LoginTab.BALLOON_VR) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isBalloonSelected) VrCyanPrimaryDark else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isBalloonSelected) TextPureWhite else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "BalloonVR (Admin)",
                                fontSize = 13.sp,
                                fontWeight = if (isBalloonSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isBalloonSelected) TextPureWhite else TextSecondary
                            )
                        }
                    }

                    // Arena Tab
                    val isArenaSelected = uiState.selectedTab == LoginTab.ARENA
                    Surface(
                        onClick = { onTabSelected(LoginTab.ARENA) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isArenaSelected) VrCyanPrimaryDark else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = if (isArenaSelected) TextPureWhite else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Arena (Operador)",
                                fontSize = 13.sp,
                                fontWeight = if (isArenaSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isArenaSelected) TextPureWhite else TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Error Banner
                if (uiState.errorMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        color = StatusErrorContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Erro",
                                tint = StatusErrorText,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = StatusErrorText
                            )
                        }
                    }
                }

                // Email / User field
                OutlinedTextField(
                    value = uiState.emailInput,
                    onValueChange = onEmailChanged,
                    label = {
                        Text(
                            if (uiState.selectedTab == LoginTab.BALLOON_VR) "E-mail do Administrador" else "Usuário / E-mail da Arena",
                            color = TextSecondary
                        )
                    },
                    placeholder = {
                        Text(
                            if (uiState.selectedTab == LoginTab.BALLOON_VR) "admin@balloonvr.com" else "Ex: operador1@balloonvr.com",
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (uiState.selectedTab == LoginTab.BALLOON_VR) Icons.Filled.Email else Icons.Filled.Person,
                            contentDescription = "Usuário",
                            tint = VrCyanPrimary
                        )
                    },
                    textStyle = TextStyle(
                        color = TextPureWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (uiState.selectedTab == LoginTab.BALLOON_VR) KeyboardType.Email else KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPureWhite,
                        unfocusedTextColor = TextPureWhite,
                        focusedContainerColor = VrCardSurface,
                        unfocusedContainerColor = VrCardSurface,
                        focusedBorderColor = VrCyanPrimary,
                        unfocusedBorderColor = VrCardBorder,
                        focusedLabelColor = VrCyanPrimary,
                        unfocusedLabelColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Password field
                OutlinedTextField(
                    value = uiState.passwordInput,
                    onValueChange = onPasswordChanged,
                    label = {
                        Text(
                            if (uiState.selectedTab == LoginTab.BALLOON_VR) "Senha do Administrador" else "Senha da Arena",
                            color = TextSecondary
                        )
                    },
                    placeholder = { Text("••••••••", color = TextMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Senha",
                            tint = VrCyanPrimary
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = onTogglePasswordVisibility,
                            enabled = !uiState.isLoading
                        ) {
                            Icon(
                                imageVector = if (uiState.isPasswordVisible)
                                    Icons.Filled.VisibilityOff
                                else
                                    Icons.Filled.Visibility,
                                contentDescription = if (uiState.isPasswordVisible) "Ocultar" else "Mostrar",
                                tint = TextSecondary
                            )
                        }
                    },
                    visualTransformation = if (uiState.isPasswordVisible)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    textStyle = TextStyle(
                        color = TextPureWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onLoginClick()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPureWhite,
                        unfocusedTextColor = TextPureWhite,
                        focusedContainerColor = VrCardSurface,
                        unfocusedContainerColor = VrCardSurface,
                        focusedBorderColor = VrCyanPrimary,
                        unfocusedBorderColor = VrCardBorder,
                        focusedLabelColor = VrCyanPrimary,
                        unfocusedLabelColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Remember Operator Password Checkbox (when in Arena tab)
                if (uiState.selectedTab == LoginTab.ARENA) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = uiState.rememberOperatorPassword,
                            onCheckedChange = onToggleRememberPassword,
                            colors = CheckboxDefaults.colors(
                                checkedColor = VrCyanPrimary,
                                uncheckedColor = TextSecondary,
                                checkmarkColor = TextPureWhite
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Salvar senha do operador neste aparelho",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Login Button
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onLoginClick()
                    },
                    enabled = !uiState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VrCyanPrimaryDark,
                        contentColor = TextPureWhite
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 8.dp
                    )
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            color = TextPureWhite,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = if (uiState.selectedTab == LoginTab.BALLOON_VR)
                                "ENTRAR COMO ADMIN"
                            else
                                "ENTRAR NA ARENA",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = TextPureWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (uiState.selectedTab == LoginTab.BALLOON_VR)
                        "Painel de controle com visão de todas as arenas"
                    else
                        "Acesso direto e exclusivo à sua arena",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
