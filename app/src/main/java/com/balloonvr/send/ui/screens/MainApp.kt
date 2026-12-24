package com.balloonvr.send.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.balloonvr.send.ui.viewmodel.ArenaViewModel
import com.balloonvr.send.ui.viewmodel.AuthViewModel

@Composable
fun MainApp(
    authViewModel: AuthViewModel = viewModel(),
    arenaViewModel: ArenaViewModel = viewModel()
) {
    val authUiState by authViewModel.uiState.collectAsState()
    val isLoggedIn = authUiState.isLoggedIn

    LaunchedEffect(authUiState.operatorSession, authUiState.currentUser) {
        val session = authUiState.operatorSession
        val user = authUiState.currentUser
        if (session != null) {
            arenaViewModel.setOperatorScope(session.arenaId, session.username)
        } else if (user != null && !user.isAnonymous) {
            arenaViewModel.resetToAdminScope(user.email)
        }
    }

    Crossfade(
        targetState = isLoggedIn,
        animationSpec = tween(durationMillis = 300),
        label = "AuthCrossfade",
        modifier = Modifier.fillMaxSize()
    ) { loggedIn ->
        if (loggedIn) {
            ArenaDashboardScreen(
                userEmail = authUiState.effectiveEmail,
                viewModel = arenaViewModel,
                onLogoutClick = {
                    authViewModel.logout()
                    arenaViewModel.resetToAdminScope(null)
                }
            )
        } else {
            LoginScreen(
                uiState = authUiState,
                onTabSelected = { authViewModel.onTabSelected(it) },
                onEmailChanged = { authViewModel.onEmailChanged(it) },
                onPasswordChanged = { authViewModel.onPasswordChanged(it) },
                onTogglePasswordVisibility = { authViewModel.onTogglePasswordVisibility() },
                onToggleRememberPassword = { authViewModel.onToggleRememberPassword(it) },
                onLoginClick = { authViewModel.login() }
            )
        }
    }
}

