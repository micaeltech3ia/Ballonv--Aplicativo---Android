package com.balloonvr.send.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.balloonvr.send.data.model.ArenaInfo
import com.balloonvr.send.data.model.DeviceInfo
import com.balloonvr.send.data.model.DeviceStatus
import com.balloonvr.send.data.model.HeightMode
import com.balloonvr.send.ui.components.*
import com.balloonvr.send.ui.viewmodel.ArenaViewModel
import com.balloonvr.send.ui.viewmodel.NavSection
import kotlinx.coroutines.launch

@Composable
fun ArenaDashboardScreen(
    userEmail: String?,
    viewModel: ArenaViewModel,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var arenaToDelete by remember { mutableStateOf<ArenaInfo?>(null) }
    var deviceToDelete by remember { mutableStateOf<DeviceInfo?>(null) }

    val configuration = LocalConfiguration.current
    val isCompactScreen = configuration.screenWidthDp < 768 || configuration.smallestScreenWidthDp < 600
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isCompactScreen,
        drawerContent = {
            if (isCompactScreen) {
                ModalDrawerSheet(
                    drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                    drawerContainerColor = SurfaceWhite,
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight()
                ) {
                    LeftSidebar(
                        activeSection = uiState.activeNavSection,
                        onSectionSelected = {
                            viewModel.setActiveNavSection(it)
                            coroutineScope.launch { drawerState.close() }
                        },
                        operatorName = userEmail?.substringBefore("@") ?: uiState.operatorName,
                        currentArenaName = uiState.arena?.name ?: "Sem Arena",
                        isOperatorScoped = uiState.isOperatorScoped,
                        isInsideArena = uiState.isInsideArena,
                        onLogoutClick = {
                            coroutineScope.launch { drawerState.close() }
                            onLogoutClick()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    ) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(BgDashboard)
        ) {
            // 1. LEFT SIDEBAR NAVIGATION (apenas em telas largas como tablets em landscape)
            if (!isCompactScreen) {
                LeftSidebar(
                    activeSection = uiState.activeNavSection,
                    onSectionSelected = { viewModel.setActiveNavSection(it) },
                    operatorName = userEmail?.substringBefore("@") ?: uiState.operatorName,
                    currentArenaName = uiState.arena?.name ?: "Sem Arena",
                    isOperatorScoped = uiState.isOperatorScoped,
                    isInsideArena = uiState.isInsideArena,
                    onLogoutClick = onLogoutClick,
                    modifier = Modifier
                        .width(220.dp)
                        .fillMaxHeight()
                        .background(SurfaceWhite)
                        .border(width = 1.dp, color = BorderLight)
                )
            }

            // 2. MAIN CONTENT AREA (ocupa 100% da tela em celulares)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(
                        horizontal = if (isCompactScreen) 14.dp else 24.dp,
                        vertical = if (isCompactScreen) 12.dp else 18.dp
                    )
            ) {
                // Barra Superior Mobile com Botão Hambúrguer para Celulares
                if (isCompactScreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceWhite)
                                .border(1.dp, BorderLight, RoundedCornerShape(10.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Abrir Menu",
                                tint = BrandNavy,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        BalloonLogo(size = 28.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Balloon VR",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandNavy
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SurfaceWhite,
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight)
                        ) {
                            Text(
                                text = if (uiState.isInsideArena) (uiState.arena?.name ?: "Arena") else uiState.activeNavSection.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandNavy,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            when {
                // 1. DASHBOARD GERAL (Admin)
                !uiState.isOperatorScoped && !uiState.isInsideArena && uiState.activeNavSection == NavSection.DASHBOARD -> {
                    DashboardTab(
                        arenas = uiState.arenas,
                        allDevices = uiState.allDevices,
                        destinations = uiState.destinations,
                        balloonIndex = uiState.balloonIndex,
                        isBalloonUpdating = uiState.isBalloonUpdating,
                        onToggleBalloon = { viewModel.toggleBalloonIndex() },
                        onEnterArena = { arenaId -> viewModel.enterArena(arenaId) },
                        onCreateArenaClick = { viewModel.openCreateArenaDialog() },
                        onRegisterDeviceClick = { viewModel.openLinkDeviceDialog() },
                        onGoToArenas = { viewModel.setActiveNavSection(NavSection.ARENAS) }
                    )
                }
                // 2. GERENCIAMENTO GLOBAL DE ÓCULOS VR (Admin)
                !uiState.isOperatorScoped && !uiState.isInsideArena && uiState.activeNavSection == NavSection.OCULOS_VR -> {
                    OculosVrManagementTab(
                        allDevices = uiState.filteredAllDevices,
                        arenas = uiState.arenas,
                        searchQuery = uiState.searchQuery,
                        statusFilter = uiState.statusFilter,
                        balloonIndex = uiState.balloonIndex,
                        isBalloonUpdating = uiState.isBalloonUpdating,
                        onToggleBalloon = { viewModel.toggleBalloonIndex() },
                        onSearchChange = { viewModel.onSearchQueryChange(it) },
                        onStatusFilterChange = { viewModel.onStatusFilterChange(it) },
                        onOpenRegisterDevice = { viewModel.openLinkDeviceDialog() },
                        onLinkDeviceFor = { device ->
                            viewModel.openLinkDeviceDialog(
                                initialCode = device.code,
                                initialDisplayName = device.displayName,
                                targetArenaId = device.arenaId
                            )
                        },
                        onUnlinkDevice = { code, arenaId -> viewModel.unlinkDevice(code, arenaId) },
                        isAdmin = !uiState.isOperatorScoped,
                        onDeleteDevice = { deviceToDelete = it }
                    )
                }
                // 3. LISTA DE ARENAS (Admin)
                !uiState.isInsideArena -> {
                    ArenaListTab(
                        arenas = uiState.arenas,
                        allDevices = uiState.allDevices,
                        isAdmin = !uiState.isOperatorScoped,
                        balloonIndex = uiState.balloonIndex,
                        isBalloonUpdating = uiState.isBalloonUpdating,
                        onToggleBalloon = { viewModel.toggleBalloonIndex() },
                        onEnterArena = { arenaId -> viewModel.enterArena(arenaId) },
                        onCreateArenaClick = { viewModel.openCreateArenaDialog() },
                        onEditOperatorClick = { arena -> viewModel.openEditOperatorDialog(arena) },
                        onDeleteArenaClick = { arena -> arenaToDelete = arena }
                    )
                }
                // 4. PAINEL DE CONTROLE DA ARENA (Operador ou Admin dentro de uma arena)
                else -> {
                    ArenaControlTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        isAdmin = !uiState.isOperatorScoped,
                        onOpenMaps = { url -> viewModel.openGoogleMaps(context, url) },
                        onBackToList = { viewModel.exitArena() },
                        onDeleteDeviceClick = { deviceToDelete = it }
                    )
                }
            }
        }
    }
}

    // FEEDBACK TOAST / BANNER
    uiState.toastMessage?.let { message ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Snackbar(
                action = {
                    TextButton(onClick = { viewModel.dismissToast() }) {
                        Text("OK", color = Color.White)
                    }
                },
                containerColor = BrandNavy,
                contentColor = Color.White,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(message, fontWeight = FontWeight.Medium)
            }
        }
    }

    // MODAL DIALOG: CRIAR NOVA ARENA
    if (uiState.isCreateArenaDialogOpen) {
        CreateArenaDialog(
            name = uiState.newArenaNameInput,
            mapsUrl = uiState.newArenaMapsUrlInput,
            maxDevices = uiState.newArenaMaxDevicesInput,
            initialCodes = uiState.newArenaInitialCodesInput,
            operatorUser = uiState.newArenaOperatorUserInput,
            operatorPass = uiState.newArenaOperatorPasswordInput,
            errorMessage = uiState.createArenaError,
            isLoading = uiState.isActionInProgress,
            onNameChange = { viewModel.onNewArenaNameChange(it) },
            onMapsUrlChange = { viewModel.onNewArenaMapsUrlChange(it) },
            onMaxDevicesChange = { viewModel.onNewArenaMaxDevicesChange(it) },
            onIncrementMaxDevices = { viewModel.onIncrementMaxDevices() },
            onDecrementMaxDevices = { viewModel.onDecrementMaxDevices() },
            onInitialCodesChange = { viewModel.onNewArenaInitialCodesChange(it) },
            onOperatorUserChange = { viewModel.onNewArenaOperatorUserChange(it) },
            onOperatorPassChange = { viewModel.onNewArenaOperatorPasswordChange(it) },
            onDismiss = { viewModel.closeCreateArenaDialog() },
            onConfirm = { viewModel.submitCreateArena() }
        )
    }

    // MODAL DIALOG: CADASTRAR / VINCULAR ÓCULOS
    if (uiState.isLinkDeviceDialogOpen) {
        LinkDeviceDialog(
            displayName = uiState.linkDeviceDisplayNameInput,
            code = uiState.linkDeviceCodeInput,
            targetArenaId = uiState.linkDeviceTargetArenaId,
            arenas = uiState.arenas,
            errorMessage = uiState.linkDeviceError,
            isLoading = uiState.isActionInProgress,
            onDisplayNameChange = { viewModel.onLinkDeviceDisplayNameChange(it) },
            onCodeChange = { viewModel.onLinkDeviceCodeChange(it) },
            onArenaChange = { viewModel.onLinkDeviceTargetArenaChange(it) },
            onDismiss = { viewModel.closeLinkDeviceDialog() },
            onConfirm = { viewModel.submitLinkDevice() }
        )
    }

    // MODAL DIALOG: AJUSTE DE ALTURA COLETIVO PARA A ARENA
    if (uiState.isBatchHeightDialogOpen) {
        BatchHeightDialog(
            currentMode = uiState.batchHeightMode,
            arenaName = uiState.arena?.name ?: "Arena",
            deviceCount = uiState.arena?.deviceCodes?.size ?: 0,
            isLoading = uiState.isActionInProgress,
            onModeChange = { viewModel.onBatchHeightModeChange(it) },
            onDismiss = { viewModel.closeBatchHeightDialog() },
            onConfirm = { viewModel.applyBatchHeightToArena() }
        )
    }

    // MODAL DIALOG: EDITAR OPERADOR DA ARENA
    if (uiState.isEditOperatorDialogOpen && uiState.editOperatorArena != null) {
        EditOperatorDialog(
            arena = uiState.editOperatorArena!!,
            operatorUser = uiState.editOperatorUserInput,
            operatorPass = uiState.editOperatorPasswordInput,
            isLoading = uiState.isActionInProgress,
            onUserChange = { viewModel.onEditOperatorUserChange(it) },
            onPassChange = { viewModel.onEditOperatorPasswordChange(it) },
            onDismiss = { viewModel.closeEditOperatorDialog() },
            onConfirm = { viewModel.submitEditOperator() }
        )
    }

    // MODAL DIALOG: ESCOLHER DESTINO PARA TODOS OS ÓCULOS
    if (uiState.isChooseAllDialogOpen) {
        val arenaName = uiState.arena?.name ?: "Arena"
        AlertDialog(
            onDismissRequest = { viewModel.closeChooseAllDialog() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Escolher Destino Coletivo", fontWeight = FontWeight.Bold, color = TextDark)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Selecione o destino para enviar a todos os óculos da $arenaName:",
                        fontSize = 13.sp,
                        color = TextMutedGray
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        uiState.destinations.forEach { dest ->
                            DestinationChoiceCard(
                                title = dest.name,
                                tag = dest.tag,
                                gradientColors = if (dest.gradientColors.isNotEmpty()) dest.gradientColors.map { Color(it) } else getDestinationGradient(dest.name),
                                isSelected = uiState.selectedDestination?.name?.equals(dest.name, ignoreCase = true) == true,
                                onClick = { viewModel.chooseCollective(dest.name) }
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { viewModel.closeChooseAllDialog() }) {
                    Text("Cancelar")
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // MODAL DIALOG: CONFIRMAR EXCLUSÃO DE ARENA
    if (arenaToDelete != null) {
        val arena = arenaToDelete!!
        AlertDialog(
            onDismissRequest = { arenaToDelete = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Excluir Arena", fontWeight = FontWeight.Bold, color = TextDark)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Tem certeza de que deseja excluir a arena \"${arena.name}\"?",
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Esta ação removerá a arena. Todos os óculos vinculados (${arena.deviceCodes.size}) continuarão cadastrados no sistema, mas ficarão sem arena associada.",
                        color = TextMutedGray,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = arena.id
                        arenaToDelete = null
                        viewModel.deleteArena(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Excluir Arena", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { arenaToDelete = null }) {
                    Text("Cancelar")
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // Diálogo de confirmação para exclusão de óculos offline (Apenas Admin)
    deviceToDelete?.let { dev ->
        AlertDialog(
            onDismissRequest = { deviceToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Excluir Óculos Fantasma?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tem certeza que deseja excluir o óculos \"${dev.displayName}\" (${dev.code})?",
                        fontSize = 14.sp,
                        color = TextDark
                    )
                    Text(
                        text = "• Status atual: Offline (${dev.formattedLastSeen})\n• Esta ação removerá o registro do Firestore e RTDB.\n• Use isso para limpar códigos antigos após reinstalação no Meta Quest.",
                        fontSize = 12.sp,
                        color = TextMutedGray,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = dev
                        deviceToDelete = null
                        viewModel.deleteDevice(toDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Excluir", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deviceToDelete = null }) {
                    Text("Cancelar")
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

/**
 * Dashboard Operacional — Visão executiva de alto nível para o Admin Balloon VR.
 */
@Composable
private fun DashboardTab(
    arenas: List<ArenaInfo>,
    allDevices: List<DeviceInfo>,
    destinations: List<com.balloonvr.send.data.model.DestinationInfo>,
    balloonIndex: Int,
    isBalloonUpdating: Boolean,
    onToggleBalloon: () -> Unit,
    onEnterArena: (String) -> Unit,
    onCreateArenaClick: () -> Unit,
    onRegisterDeviceClick: () -> Unit,
    onGoToArenas: () -> Unit
) {
    val totalArenas = arenas.size
    val totalDevices = allDevices.size
    val totalOnline = allDevices.count { it.isOnline }
    val totalPlaying = allDevices.count { it.isOnline && it.status.equals("playing", ignoreCase = true) }
    val totalReady = allDevices.count { it.isOnline && !it.status.equals("playing", ignoreCase = true) }
    val totalOffline = allDevices.count { !it.isOnline }
    val totalUnlinked = allDevices.count { it.arenaId.isNullOrBlank() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        val isCompactScreen = LocalConfiguration.current.screenWidthDp < 768

        // Header
        if (isCompactScreen) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = "Dashboard Operacional",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text(
                        text = "Métricas em tempo real de arenas e óculos",
                        fontSize = 12.sp,
                        color = TextMutedGray
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BalloonControlWidget(
                        balloonIndex = balloonIndex,
                        isUpdating = isBalloonUpdating,
                        onToggle = onToggleBalloon
                    )

                    OutlinedButton(
                        onClick = onRegisterDeviceClick,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0284C7)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFF0F9FF),
                            contentColor = Color(0xFF0284C7)
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Óculos", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = onCreateArenaClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Arena", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Dashboard Operacional",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text(
                        text = "Visão geral e métricas em tempo real de todas as arenas e óculos VR",
                        fontSize = 13.sp,
                        color = TextMutedGray,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BalloonControlWidget(
                        balloonIndex = balloonIndex,
                        isUpdating = isBalloonUpdating,
                        onToggle = onToggleBalloon
                    )

                    OutlinedButton(
                        onClick = onRegisterDeviceClick,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0284C7)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFF0F9FF),
                            contentColor = Color(0xFF0284C7)
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cadastrar Óculos", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = onCreateArenaClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Criar Arena", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grid de Métricas Rápidas (KPI Cards)
        if (isCompactScreen) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        title = "Total Arenas",
                        value = "$totalArenas",
                        subtitle = "Cadastradas",
                        icon = Icons.Default.GridView,
                        iconTint = BrandNavy,
                        iconBg = BrandBlueLight,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = "Óculos VR",
                        value = "$totalDevices",
                        subtitle = if (totalUnlinked > 0) "$totalUnlinked s/ arena" else "Vinculados",
                        icon = Icons.Default.Tv,
                        iconTint = Color(0xFF0284C7),
                        iconBg = Color(0xFFE0F2FE),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        title = "Online Agora",
                        value = "$totalOnline",
                        subtitle = if (totalDevices > 0) "${(totalOnline * 100) / totalDevices}% conectados" else "0%",
                        icon = Icons.Default.Wifi,
                        iconTint = StatusGreen,
                        iconBg = StatusGreenBg,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = "Em Reprodução",
                        value = "$totalPlaying",
                        subtitle = "Vídeo ativo",
                        icon = Icons.Default.PlayArrow,
                        iconTint = Color(0xFF9333EA),
                        iconBg = Color(0xFFF3E8FF),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardKpiCard(
                        title = "Prontos / Ociosos",
                        value = "$totalReady",
                        subtitle = "Disponíveis",
                        icon = Icons.Default.CheckCircle,
                        iconTint = Color(0xFF16A34A),
                        iconBg = Color(0xFFDCFCE7),
                        modifier = Modifier.weight(1f)
                    )
                    DashboardKpiCard(
                        title = "Desconectados",
                        value = "$totalOffline",
                        subtitle = if (totalOffline > 0) "Atenção" else "Tudo OK",
                        icon = Icons.Default.Warning,
                        iconTint = if (totalOffline > 0) Color(0xFFDC2626) else TextMutedGray,
                        iconBg = if (totalOffline > 0) Color(0xFFFEE2E2) else Color(0xFFF1F5F9),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DashboardKpiCard(
                    title = "Total de Arenas",
                    value = "$totalArenas",
                    subtitle = "Cadastradas no sistema",
                    icon = Icons.Default.GridView,
                    iconTint = BrandNavy,
                    iconBg = BrandBlueLight,
                    modifier = Modifier.weight(1f)
                )
                DashboardKpiCard(
                    title = "Total de Óculos VR",
                    value = "$totalDevices",
                    subtitle = if (totalUnlinked > 0) "$totalUnlinked sem arena" else "Todos vinculados",
                    icon = Icons.Default.Tv,
                    iconTint = Color(0xFF0284C7),
                    iconBg = Color(0xFFE0F2FE),
                    modifier = Modifier.weight(1f)
                )
                DashboardKpiCard(
                    title = "Online Agora",
                    value = "$totalOnline",
                    subtitle = if (totalDevices > 0) "${(totalOnline * 100) / totalDevices}% conectados" else "Nenhum",
                    icon = Icons.Default.Wifi,
                    iconTint = StatusGreen,
                    iconBg = StatusGreenBg,
                    modifier = Modifier.weight(1f)
                )
                DashboardKpiCard(
                    title = "Em Reprodução",
                    value = "$totalPlaying",
                    subtitle = "Experiência ativa",
                    icon = Icons.Default.PlayArrow,
                    iconTint = Color(0xFF9333EA),
                    iconBg = Color(0xFFF3E8FF),
                    modifier = Modifier.weight(1f)
                )
                DashboardKpiCard(
                    title = "Prontos / Ociosos",
                    value = "$totalReady",
                    subtitle = "Disponíveis para uso",
                    icon = Icons.Default.CheckCircle,
                    iconTint = Color(0xFF16A34A),
                    iconBg = Color(0xFFDCFCE7),
                    modifier = Modifier.weight(1f)
                )
                DashboardKpiCard(
                    title = "Desconectados",
                    value = "$totalOffline",
                    subtitle = if (totalOffline > 0) "Atenção: offline" else "Tudo conectado",
                    icon = Icons.Default.Warning,
                    iconTint = if (totalOffline > 0) Color(0xFFDC2626) else TextMutedGray,
                    iconBg = if (totalOffline > 0) Color(0xFFFEE2E2) else Color(0xFFF1F5F9),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Seção: Status Operacional das Arenas
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, BorderLight, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(if (isCompactScreen) 14.dp else 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = null,
                            tint = BrandNavy,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Arenas em Operação",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    TextButton(onClick = onGoToArenas) {
                        Text("Ver todas as arenas →", color = BrandNavy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                if (arenas.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Nenhuma arena cadastrada no sistema ainda.",
                            color = TextMutedGray,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    arenas.forEachIndexed { index, arena ->
                        val arenaDevices = allDevices.filter { it.arenaId == arena.id }
                        val onlineCount = arenaDevices.count { it.isOnline }
                        val playingCount = arenaDevices.count { it.isOnline && it.status.equals("playing", ignoreCase = true) }

                        if (isCompactScreen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (index % 2 == 0) Color(0xFFF8FAFC) else SurfaceWhite)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(BrandBlueLight),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.GridView, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = arena.name,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDark
                                            )
                                            Text(
                                                text = if (arena.operatorUsername.isNotBlank()) "Op: ${arena.operatorUsername}" else "Sem operador",
                                                fontSize = 11.sp,
                                                color = TextMutedGray
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (onlineCount > 0) StatusGreenBg else Color(0xFFF1F5F9)
                                    ) {
                                        Text(
                                            text = "$onlineCount/${arena.maxDevices} Online",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (onlineCount > 0) StatusGreen else TextMutedGray,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = { onEnterArena(arena.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                    modifier = Modifier.fillMaxWidth().height(36.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Entrar na Arena", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (index % 2 == 0) Color(0xFFF8FAFC) else SurfaceWhite)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1.5f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BrandBlueLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.GridView, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = arena.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark
                                        )
                                        Text(
                                            text = if (arena.operatorUsername.isNotBlank()) "Operador: ${arena.operatorUsername}" else "Sem operador cadastrado",
                                            fontSize = 12.sp,
                                            color = TextMutedGray
                                        )
                                    }
                                }

                                // Óculos vinculados vs Capacidade
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${arenaDevices.size} / ${arena.maxDevices}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandNavy
                                    )
                                    Text(
                                        text = "Óculos (Capacidade)",
                                        fontSize = 11.sp,
                                        color = TextMutedGray
                                    )
                                }

                                // Status Online
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (onlineCount > 0) StatusGreenBg else Color(0xFFF1F5F9)
                                    ) {
                                        Text(
                                            text = "$onlineCount Online ${if (playingCount > 0) "($playingCount em vídeo)" else ""}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (onlineCount > 0) StatusGreen else TextMutedGray,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                // Botão Ação
                                Button(
                                    onClick = { onEnterArena(arena.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Entrar na Arena", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (index < arenas.lastIndex) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, BorderLight, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMutedGray
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = TextMutedGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Main Arena Control Tab.
 */
@Composable
private fun ArenaControlTab(
    uiState: com.balloonvr.send.ui.viewmodel.ArenaUiState,
    viewModel: ArenaViewModel,
    isAdmin: Boolean,
    onOpenMaps: (String) -> Unit,
    onBackToList: () -> Unit,
    onDeleteDeviceClick: (DeviceInfo) -> Unit = {}
) {
    // BACK BUTTON (admin only)
    if (isAdmin) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Surface(
                onClick = onBackToList,
                shape = RoundedCornerShape(8.dp),
                color = Color.Transparent
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Voltar para arenas",
                        tint = BrandNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Arenas",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = BrandNavy
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextMutedGray,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = uiState.arena?.name ?: "Arena",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )
        }
    }
    // TOP HEADER
    TopHeaderBar(
        currentArena = uiState.arena,
        arenas = uiState.arenas,
        isOperatorScoped = uiState.isOperatorScoped,
        isDropdownExpanded = uiState.isArenaDropdownExpanded,
        onToggleDropdown = { viewModel.setArenaDropdownExpanded(it) },
        onSelectArena = { viewModel.selectArena(it) },
        onCreateArenaClick = { viewModel.openCreateArenaDialog() },
        onEditOperatorClick = { arena -> viewModel.openEditOperatorDialog(arena) },
        onOpenMapsClick = onOpenMaps,
        operatorName = uiState.operatorName,
        dateTime = uiState.currentDateFormatted,
        balloonIndex = uiState.balloonIndex,
        isBalloonUpdating = uiState.isBalloonUpdating,
        onToggleBalloon = { viewModel.toggleBalloonIndex() }
    )

    Spacer(modifier = Modifier.height(16.dp))

    // STATS / SUMMARY BAR
    SummaryStatsBar(
        totalCadastrados = uiState.totalCadastrados,
        totalConectados = uiState.totalConectados,
        totalReproduzindo = uiState.totalReproduzindo,
        totalProntos = uiState.totalProntos,
        totalDesconectados = uiState.totalDesconectados
    )

    Spacer(modifier = Modifier.height(14.dp))

    // CONFIGURAÇÃO FIXA DA ARENA (Vídeo e Balão)
    val commonVideos = remember(uiState.arenaDevices) {
        viewModel.getCommonVideosForArena(uiState.arenaDevices)
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
        shape = RoundedCornerShape(12.dp)
    ) {
        val isCompactScreen = LocalConfiguration.current.screenWidthDp < 768

        if (isCompactScreen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text("Configuração Fixa da Arena", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandNavy)
                    Text(
                        text = if (commonVideos.isEmpty()) "Nenhum vídeo em comum entre os óculos"
                               else "Vídeos em comum: ${commonVideos.size}",
                        fontSize = 11.sp,
                        color = if (commonVideos.isEmpty()) Color(0xFFDC2626) else Color(0xFF16A34A)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val next = if (uiState.arena?.fixedBalloonIndex == 0) 1 else 0
                            viewModel.setArenaFixedBalloon(next)
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9), contentColor = BrandNavy)
                    ) {
                        Text(if (uiState.arena?.fixedBalloonIndex == 1) "Balão: Cria Amigos" else "Balão: Air Balloon", fontSize = 11.sp, maxLines = 1)
                    }

                    var expanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { expanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            val currentName = commonVideos.find { it.id == uiState.arena?.fixedVideoId }?.name
                                ?: uiState.arena?.fixedVideoId?.takeIf { it.isNotBlank() }
                                ?: "Selecionar Vídeo"
                            Text("Vídeo: $currentName", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            if (commonVideos.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Nenhum vídeo detectado nos óculos", fontSize = 12.sp) },
                                    onClick = { expanded = false }
                                )
                            } else {
                                commonVideos.forEach { video ->
                                    DropdownMenuItem(
                                        text = { Text(video.name, fontSize = 12.sp) },
                                        onClick = {
                                            viewModel.setArenaFixedVideo(video.id)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Configuração Fixa da Arena", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                    Text(
                        text = if (commonVideos.isEmpty()) "Nenhum vídeo em comum entre os óculos da arena"
                               else "Vídeos disponíveis em comum: ${commonVideos.size}",
                        fontSize = 12.sp,
                        color = if (commonVideos.isEmpty()) Color(0xFFDC2626) else Color(0xFF16A34A)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Seletor de Balão Fixo
                    Button(
                        onClick = {
                            val next = if (uiState.arena?.fixedBalloonIndex == 0) 1 else 0
                            viewModel.setArenaFixedBalloon(next)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9), contentColor = BrandNavy)
                    ) {
                        Text(if (uiState.arena?.fixedBalloonIndex == 1) "Balão: Cria Amigos" else "Balão: Air Balloon", fontSize = 12.sp)
                    }

                    // Seletor de Vídeo Fixo (Exibe o nome do vídeo atual da arena)
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }) {
                            val currentName = commonVideos.find { it.id == uiState.arena?.fixedVideoId }?.name
                                ?: uiState.arena?.fixedVideoId?.takeIf { it.isNotBlank() }
                                ?: "Selecionar Vídeo"
                            Text("Vídeo: $currentName", fontSize = 12.sp)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            if (commonVideos.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Nenhum vídeo detectado nos óculos", fontSize = 12.sp) },
                                    onClick = { expanded = false }
                                )
                            } else {
                                commonVideos.forEach { video ->
                                    DropdownMenuItem(
                                        text = { Text(video.name, fontSize = 12.sp) },
                                        onClick = {
                                            viewModel.setArenaFixedVideo(video.id)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // ACTION & FILTER BAR
    ActionFilterBar(
        searchQuery = uiState.searchQuery,
        onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
        statusFilter = uiState.statusFilter,
        onStatusFilterChange = { viewModel.onStatusFilterChange(it) },
        selectedCount = uiState.selectedDeviceCodes.size,
        totalFilteredCount = uiState.filteredArenaDevices.size,
        isPlayingAny = uiState.isPlayingAny,
        isAdmin = isAdmin,
        onSelectAllClick = { viewModel.selectAllDevices() },
        onCollectivePlayClick = { viewModel.playCollective() },
        onCollectiveStopClick = { viewModel.stopCollective() },
        onCollectiveChooseClick = { viewModel.openChooseAllDialog() },
        onBatchHeightClick = { viewModel.openBatchHeightDialog() },
        onAddDeviceClick = { viewModel.openLinkDeviceDialog() },
        isFilterDropdownExpanded = uiState.isFilterDropdownExpanded,
        onToggleFilterDropdown = { viewModel.setFilterDropdownExpanded(it) }
    )

    Spacer(modifier = Modifier.height(14.dp))

    val isCompactScreen = LocalConfiguration.current.screenWidthDp < 768

    if (isCompactScreen) {
        var compactArenaSubTab by remember { mutableStateOf(0) } // 0: Óculos, 1: Destinos

        // Sub-tabs on mobile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFE2E8F0))
                .padding(3.dp)
        ) {
            Surface(
                onClick = { compactArenaSubTab = 0 },
                shape = RoundedCornerShape(8.dp),
                color = if (compactArenaSubTab == 0) SurfaceWhite else Color.Transparent,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VrHeadsetIcon(size = 18.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Óculos (${uiState.filteredArenaDevices.size})",
                        fontSize = 12.sp,
                        fontWeight = if (compactArenaSubTab == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (compactArenaSubTab == 0) BrandNavy else TextMutedGray
                    )
                }
            }

            Surface(
                onClick = { compactArenaSubTab = 1 },
                shape = RoundedCornerShape(8.dp),
                color = if (compactArenaSubTab == 1) SurfaceWhite else Color.Transparent,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = if (compactArenaSubTab == 1) BrandNavy else TextMutedGray,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Destinos (${uiState.destinations.size})",
                        fontSize = 12.sp,
                        fontWeight = if (compactArenaSubTab == 1) FontWeight.Bold else FontWeight.Medium,
                        color = if (compactArenaSubTab == 1) BrandNavy else TextMutedGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (compactArenaSubTab == 0) {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.filteredArenaDevices.isEmpty()) {
                    EmptyArenaDevicesView(
                        arenaName = uiState.arena?.name ?: "Arena",
                        searchQuery = uiState.searchQuery,
                        isAdmin = isAdmin,
                        onAddClick = { viewModel.openLinkDeviceDialog() }
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(1),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 2000.dp)
                    ) {
                        items(
                            items = uiState.filteredArenaDevices,
                            key = { it.code }
                        ) { device ->
                            DeviceCard(
                                device = device,
                                isSelected = uiState.selectedDeviceCodes.contains(device.code),
                                onToggleSelect = { viewModel.toggleSelectDevice(device.code) },
                                onPlayClick = { viewModel.playDevice(device) },
                                onStopClick = { viewModel.stopDevice(device) },
                                onChooseDestination = { dest -> viewModel.chooseDestination(device, dest) },
                                onHeightModeChange = { mode -> viewModel.setDeviceHeightMode(device, mode) },
                                onHeightFineChange = { fine -> viewModel.setDeviceHeightFine(device, fine) },
                                onDeleteClick = if (!uiState.isOperatorScoped && !device.isOnline) {
                                    { onDeleteDeviceClick(device) }
                                } else null
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceWhite)
                    .border(1.dp, BorderLight, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = BrandNavy,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Destinos do Óculos",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                if (uiState.destinations.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            VrHeadsetIcon(size = 32.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Aguardando opções de destino do óculos...",
                                fontSize = 12.sp,
                                color = TextMutedGray,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 1200.dp)
                    ) {
                        items(
                            items = uiState.destinations,
                            key = { it.id }
                        ) { destination ->
                            val isChosen = uiState.arenaDevices.any { it.currentDestination.equals(destination.name, ignoreCase = true) } ||
                                    uiState.selectedDestination?.name?.equals(destination.name, ignoreCase = true) == true

                            DestinationCard(
                                destination = destination,
                                isSelected = isChosen,
                                onClick = {
                                    viewModel.selectDestination(destination)
                                    viewModel.chooseCollective(destination.name)
                                },
                                onPlayClick = {
                                    viewModel.selectDestination(destination)
                                    viewModel.playCollective()
                                }
                            )
                        }
                    }
                }
            }
        }
    } else {
        // MAIN SPLIT FOR TABLETS / WIDE SCREENS: DEVICES GRID (LEFT) + EXPERIÊNCIAS LIST (RIGHT)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // LEFT: Grid of VR Device Cards in current arena
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                if (uiState.filteredArenaDevices.isEmpty()) {
                    EmptyArenaDevicesView(
                        arenaName = uiState.arena?.name ?: "Arena",
                        searchQuery = uiState.searchQuery,
                        isAdmin = isAdmin,
                        onAddClick = { viewModel.openLinkDeviceDialog() }
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 270.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.filteredArenaDevices,
                            key = { it.code }
                        ) { device ->
                            DeviceCard(
                                device = device,
                                isSelected = uiState.selectedDeviceCodes.contains(device.code),
                                onToggleSelect = { viewModel.toggleSelectDevice(device.code) },
                                onPlayClick = { viewModel.playDevice(device) },
                                onStopClick = { viewModel.stopDevice(device) },
                                onChooseDestination = { dest -> viewModel.chooseDestination(device, dest) },
                                onHeightModeChange = { mode -> viewModel.setDeviceHeightMode(device, mode) },
                                onHeightFineChange = { fine -> viewModel.setDeviceHeightFine(device, fine) },
                                onDeleteClick = if (!uiState.isOperatorScoped && !device.isOnline) {
                                    { onDeleteDeviceClick(device) }
                                } else null
                            )
                        }
                    }
                }
            }

            // RIGHT: Destinos do Óculos column
            Column(
                modifier = Modifier
                    .width(280.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceWhite)
                    .border(1.dp, BorderLight, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = BrandNavy,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Destinos do Óculos",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                if (uiState.destinations.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            VrHeadsetIcon(size = 32.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Aguardando opções de destino do óculos...",
                                fontSize = 12.sp,
                                color = TextMutedGray,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.destinations,
                            key = { it.id }
                        ) { destination ->
                            val isChosen = uiState.arenaDevices.any { it.currentDestination.equals(destination.name, ignoreCase = true) } ||
                                    uiState.selectedDestination?.name?.equals(destination.name, ignoreCase = true) == true

                            DestinationCard(
                                destination = destination,
                                isSelected = isChosen,
                                onClick = {
                                    viewModel.selectDestination(destination)
                                    viewModel.chooseCollective(destination.name)
                                },
                                onPlayClick = {
                                    viewModel.selectDestination(destination)
                                    viewModel.playCollective()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Arena List Tab — shown to admin before entering an arena.
 * Displays cards with arena name, number of devices, maps link.
 */
@Composable
private fun ArenaListTab(
    arenas: List<ArenaInfo>,
    allDevices: List<DeviceInfo>,
    isAdmin: Boolean,
    balloonIndex: Int,
    isBalloonUpdating: Boolean,
    onToggleBalloon: () -> Unit,
    onEnterArena: (String) -> Unit,
    onCreateArenaClick: () -> Unit,
    onEditOperatorClick: (ArenaInfo) -> Unit,
    onDeleteArenaClick: (ArenaInfo) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isCompactScreen = configuration.screenWidthDp < 768

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        if (isCompactScreen) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Arenas",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                        Text(
                            text = "${arenas.size} arena${if (arenas.size != 1) "s" else ""} cadastrada${if (arenas.size != 1) "s" else ""}",
                            fontSize = 12.sp,
                            color = TextMutedGray
                        )
                    }

                    if (isAdmin) {
                        Button(
                            onClick = onCreateArenaClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Criar Arena", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                BalloonControlWidget(
                    balloonIndex = balloonIndex,
                    isUpdating = isBalloonUpdating,
                    onToggle = onToggleBalloon
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Arenas",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text(
                        text = "${arenas.size} arena${if (arenas.size != 1) "s" else ""} cadastrada${if (arenas.size != 1) "s" else ""}",
                        fontSize = 13.sp,
                        color = TextMutedGray,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BalloonControlWidget(
                        balloonIndex = balloonIndex,
                        isUpdating = isBalloonUpdating,
                        onToggle = onToggleBalloon
                    )

                    if (isAdmin) {
                        Button(
                            onClick = onCreateArenaClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Criar Arena", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (arenas.isEmpty()) {
            // Empty state
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.GridView, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Nenhuma Arena cadastrada",
                        fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Crie sua primeira arena para organizar os óculos VR.",
                        fontSize = 13.sp, color = TextMutedGray
                    )
                    if (isAdmin) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onCreateArenaClick,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Criar Minha Primeira Arena")
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = if (isCompactScreen) GridCells.Fixed(1) else GridCells.Adaptive(minSize = 300.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items = arenas, key = { it.id }) { arena ->
                    val deviceCountInArena = arena.deviceCodes.size
                    val onlineCount = allDevices.count { d ->
                        d.arenaId == arena.id && d.isOnline
                    }
                    ArenaCard(
                        arena = arena,
                        deviceCount = deviceCountInArena,
                        onlineCount = onlineCount,
                        isAdmin = isAdmin,
                        onEnter = { onEnterArena(arena.id) },
                        onEditOperator = { onEditOperatorClick(arena) },
                        onDeleteArena = { onDeleteArenaClick(arena) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaCard(
    arena: ArenaInfo,
    deviceCount: Int,
    onlineCount: Int,
    isAdmin: Boolean,
    onEnter: () -> Unit,
    onEditOperator: () -> Unit,
    onDeleteArena: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isCompactScreen = configuration.screenWidthDp < 768

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, BorderLight, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(if (isCompactScreen) 14.dp else 20.dp)) {
            // Arena icon + name + delete button
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BrandBlueLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = BrandNavy,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = arena.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (arena.googleMapsUrl.isNotBlank()) "📍 Ver no mapa disponível" else "Sem localização cadastrada",
                        fontSize = 12.sp,
                        color = if (arena.googleMapsUrl.isNotBlank()) Color(0xFFB45309) else TextMutedGray
                    )
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onDeleteArena,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Excluir Arena",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = BorderLight, thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Total devices
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$deviceCount",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandNavy
                    )
                    Text(
                        text = "Óculos\nVinculados",
                        fontSize = 11.sp,
                        color = TextMutedGray,
                        maxLines = 2
                    )
                }
                // Divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(48.dp)
                        .background(BorderLight)
                )
                // Online devices
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$onlineCount",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StatusGreen
                    )
                    Text(
                        text = "Online\nAgora",
                        fontSize = 11.sp,
                        color = TextMutedGray,
                        maxLines = 2
                    )
                }
                // Divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(48.dp)
                        .background(BorderLight)
                )
                // Capacity
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${arena.maxDevices}",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text(
                        text = "Capacidade\nMáxima",
                        fontSize = 11.sp,
                        color = TextMutedGray,
                        maxLines = 2
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Operator info badge (admin only)
            if (isAdmin && arena.operatorUsername.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF0FDF4)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFF15803D),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Operador: ${arena.operatorUsername}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF15803D)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isAdmin) {
                    OutlinedButton(
                        onClick = onEditOperator,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SurfaceWhite,
                            contentColor = TextMutedGray
                        ),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Operador", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Button(
                    onClick = onEnter,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Entrar na Arena", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Tab for Managing all registered Óculos VR.
 */
@Composable
private fun OculosVrManagementTab(
    allDevices: List<DeviceInfo>,
    arenas: List<ArenaInfo>,
    searchQuery: String,
    statusFilter: DeviceStatus,
    balloonIndex: Int,
    isBalloonUpdating: Boolean,
    isAdmin: Boolean = true,
    onToggleBalloon: () -> Unit,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (DeviceStatus) -> Unit,
    onOpenRegisterDevice: () -> Unit,
    onLinkDeviceFor: (DeviceInfo) -> Unit,
    onUnlinkDevice: (String, String) -> Unit,
    onDeleteDevice: (DeviceInfo) -> Unit = {}
) {
    val isCompact = LocalConfiguration.current.screenWidthDp < 768

    Column(modifier = Modifier.fillMaxSize()) {
        if (isCompact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = "Óculos VR",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text(
                        text = "${allDevices.size} óculos registrados",
                        fontSize = 12.sp,
                        color = TextMutedGray
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BalloonControlWidget(
                        balloonIndex = balloonIndex,
                        isUpdating = isBalloonUpdating,
                        onToggle = onToggleBalloon
                    )

                    Button(
                        onClick = onOpenRegisterDevice,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cadastrar / Vincular", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Gerenciamento de Óculos VR",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text(
                        text = "${allDevices.size} óculos registrados no Firebase Firestore",
                        fontSize = 13.sp,
                        color = TextMutedGray,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BalloonControlWidget(
                        balloonIndex = balloonIndex,
                        isUpdating = isBalloonUpdating,
                        onToggle = onToggleBalloon
                    )

                    Button(
                        onClick = onOpenRegisterDevice,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cadastrar / Vincular Óculos", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search & Filter
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Buscar por código, modelo ou arena...", fontSize = 13.sp, color = TextMutedGray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMutedGray) },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                shape = RoundedCornerShape(10.dp),
                colors = appTextFieldColors(),
                modifier = if (isCompact) Modifier.fillMaxWidth().height(48.dp) else Modifier.width(320.dp).height(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (allDevices.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VrHeadsetIcon(size = 64.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Nenhum óculos registrado ainda no Firestore",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Abra o app no Meta Quest para que ele gere o código de 6 dígitos e registre o dispositivo.",
                        fontSize = 13.sp,
                        color = TextMutedGray
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items = allDevices, key = { it.code }) { device ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BorderLight, RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        if (isCompact) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        VrHeadsetIcon(size = 32.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = device.displayName.ifBlank { "Óculos ${device.code}" },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = TextDark
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (device.isOnline) StatusGreenBg else StatusGrayBg
                                    ) {
                                        Text(
                                            text = if (device.isOnline) "ONLINE" else "OFFLINE",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (device.isOnline) StatusGreen else StatusGray,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "Código: ${device.code} • ${device.deviceModel} • Altura: ${device.currentHeightMode.label}",
                                    fontSize = 11.sp,
                                    color = TextMutedGray
                                )

                                HorizontalDivider(color = BorderLight, thickness = 1.dp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (device.arenaId.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFFEF3C7)
                                        ) {
                                            Text(
                                                text = "Sem Arena",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFB45309),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isAdmin && !device.isOnline) {
                                                IconButton(
                                                    onClick = { onDeleteDevice(device) },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "Excluir óculos offline",
                                                        tint = Color(0xFFDC2626),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }

                                            Button(
                                                onClick = { onLinkDeviceFor(device) },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Vincular", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Arena: ${device.arenaName ?: device.arenaId}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandNavy
                                        )

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onLinkDeviceFor(device) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Editar",
                                                    tint = BrandNavy,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            if (isAdmin && !device.isOnline) {
                                                IconButton(
                                                    onClick = { onDeleteDevice(device) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "Excluir",
                                                        tint = Color(0xFFDC2626),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            TextButton(
                                                onClick = { onUnlinkDevice(device.code, device.arenaId) },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                            ) {
                                                Text("Desvincular", fontSize = 11.sp, color = Color(0xFFDC2626))
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    VrHeadsetIcon(size = 40.dp)
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = device.displayName.ifBlank { "Óculos ${device.code}" },
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = TextDark
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (device.isOnline) StatusGreenBg else StatusGrayBg
                                            ) {
                                                Text(
                                                    text = if (device.isOnline) "ONLINE" else "OFFLINE",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (device.isOnline) StatusGreen else StatusGray,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "Código: ${device.code} • Modelo: ${device.deviceModel} • Versão: ${device.appVersion} • Altura: ${device.currentHeightMode.label}",
                                            fontSize = 12.sp,
                                            color = TextMutedGray
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (device.arenaId.isNullOrBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFFFEF3C7)
                                            ) {
                                                Text(
                                                    text = "Sem Arena",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFB45309),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }

                                            if (isAdmin && !device.isOnline) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                IconButton(
                                                    onClick = { onDeleteDevice(device) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "Excluir óculos offline",
                                                        tint = Color(0xFFDC2626),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { onLinkDeviceFor(device) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = BrandNavy,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Link,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Vincular", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "Arena: ${device.arenaName ?: device.arenaId}",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandNavy
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                IconButton(
                                                    onClick = { onLinkDeviceFor(device) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = "Alterar vínculo ou nome",
                                                        tint = BrandNavy,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                if (isAdmin && !device.isOnline) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    IconButton(
                                                        onClick = { onDeleteDevice(device) },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DeleteOutline,
                                                            contentDescription = "Excluir óculos offline",
                                                            tint = Color(0xFFDC2626),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            TextButton(
                                                onClick = { onUnlinkDevice(device.code, device.arenaId) },
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                Text("Desvincular", fontSize = 12.sp, color = Color(0xFFDC2626))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Left Sidebar Navigation Component.
 */
@Composable
private fun LeftSidebar(
    activeSection: NavSection,
    onSectionSelected: (NavSection) -> Unit,
    operatorName: String,
    currentArenaName: String,
    isOperatorScoped: Boolean,
    isInsideArena: Boolean,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(vertical = 20.dp, horizontal = 12.dp)
    ) {
        // Logo Balloon VR
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            BalloonLogo(size = 32.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Balloon VR",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BrandNavy
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Navigation Items
        val navItems = when {
            isOperatorScoped -> {
                // Operator: only sees their arena control, no navigation
                listOf(NavSection.ARENAS to Icons.Default.Dashboard)
            }
            isInsideArena -> {
                // Admin inside arena: show back to list option + global items
                listOf(
                    NavSection.DASHBOARD to Icons.Default.Dashboard,
                    NavSection.ARENAS to Icons.Default.GridView,
                    NavSection.OCULOS_VR to Icons.Default.Tv,
                    NavSection.DESTINOS to Icons.Default.LocationOn,
                    NavSection.RELATORIOS to Icons.Default.BarChart,
                    NavSection.CONFIGURACOES to Icons.Default.Settings
                )
            }
            else -> {
                // Admin on arena list / dashboard: show all
                listOf(
                    NavSection.DASHBOARD to Icons.Default.Dashboard,
                    NavSection.ARENAS to Icons.Default.GridView,
                    NavSection.OCULOS_VR to Icons.Default.Tv,
                    NavSection.DESTINOS to Icons.Default.LocationOn,
                    NavSection.RELATORIOS to Icons.Default.BarChart,
                    NavSection.CONFIGURACOES to Icons.Default.Settings
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            navItems.forEach { (section, icon) ->
                val isActive = activeSection == section
                SidebarNavItem(
                    title = section.title,
                    icon = icon,
                    isActive = isActive,
                    onClick = { onSectionSelected(section) }
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        // Bottom User Profile Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = BgDashboard),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(10.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BrandNavy),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = operatorName.take(2).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = operatorName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentArenaName,
                        fontSize = 11.sp,
                        color = TextMutedGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onLogoutClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = "Sair",
                        tint = TextMutedGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    title: String,
    icon: ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) BrandBlueLight else Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isActive) BrandNavy else TextMutedGray,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = if (isActive) BrandNavy else TextMutedGray
            )
        }
    }
}

/**
 * Top Header Bar with Arena Switcher and Google Maps Link.
 */
@Composable
private fun TopHeaderBar(
    currentArena: ArenaInfo?,
    arenas: List<ArenaInfo>,
    isOperatorScoped: Boolean,
    isDropdownExpanded: Boolean,
    onToggleDropdown: (Boolean) -> Unit,
    onSelectArena: (String) -> Unit,
    onCreateArenaClick: () -> Unit,
    onEditOperatorClick: (ArenaInfo) -> Unit,
    onOpenMapsClick: (String) -> Unit,
    operatorName: String,
    dateTime: String,
    balloonIndex: Int,
    isBalloonUpdating: Boolean,
    onToggleBalloon: () -> Unit
) {
    val isCompact = LocalConfiguration.current.screenWidthDp < 768

    if (isCompact) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Title + Arena Selector + Balloon Widget
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "Controle",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    if (!isOperatorScoped) {
                        Box {
                            Surface(
                                onClick = { onToggleDropdown(!isDropdownExpanded) },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = currentArena?.name ?: "Selecionar Arena",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = BrandNavy,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = isDropdownExpanded,
                                onDismissRequest = { onToggleDropdown(false) },
                                modifier = Modifier.background(SurfaceWhite)
                            ) {
                                arenas.forEach { arena ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${arena.name} (${arena.deviceCodes.size} óculos)",
                                                fontWeight = if (arena.id == currentArena?.id) FontWeight.Bold else FontWeight.Normal,
                                                color = if (arena.id == currentArena?.id) BrandNavy else TextDark
                                            )
                                        },
                                        onClick = { onSelectArena(arena.id) }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = BrandNavy) },
                                    text = { Text("+ Criar Nova Arena", color = BrandNavy, fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        onToggleDropdown(false)
                                        onCreateArenaClick()
                                    }
                                )
                            }
                        }

                        if (currentArena != null) {
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onEditOperatorClick(currentArena) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VpnKey,
                                    contentDescription = "Gerenciar Operador da Arena",
                                    tint = BrandNavy,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BrandBlueLight
                        ) {
                            Text(
                                text = currentArena?.name ?: "Arena",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandNavy,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                BalloonControlWidget(
                    balloonIndex = balloonIndex,
                    isUpdating = isBalloonUpdating,
                    onToggle = onToggleBalloon
                )
            }

            // Row 2: Location Subtitle + Map + Status System
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = currentArena?.locationSubtitle ?: "Nenhuma arena selecionada",
                        fontSize = 12.sp,
                        color = TextMutedGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!currentArena?.googleMapsUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = { onOpenMapsClick(currentArena.googleMapsUrl) },
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFEF3C7)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Ver no mapa",
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "Mapa",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB45309)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StatusGreenBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusGreen.copy(alpha = 0.3f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = null,
                            tint = StatusGreen,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Sistema",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusGreen
                        )
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Controle da Arena",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    if (!isOperatorScoped) {
                        // Admin Arena Selector Dropdown
                        Box {
                            Surface(
                                onClick = { onToggleDropdown(!isDropdownExpanded) },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = currentArena?.name ?: "Selecionar Arena",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandNavy
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = BrandNavy,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = isDropdownExpanded,
                                onDismissRequest = { onToggleDropdown(false) },
                                modifier = Modifier.background(SurfaceWhite)
                            ) {
                                arenas.forEach { arena ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${arena.name} (${arena.deviceCodes.size} óculos)",
                                                fontWeight = if (arena.id == currentArena?.id) FontWeight.Bold else FontWeight.Normal,
                                                color = if (arena.id == currentArena?.id) BrandNavy else TextDark
                                            )
                                        },
                                        onClick = { onSelectArena(arena.id) }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = BrandNavy) },
                                    text = { Text("+ Criar Nova Arena", color = BrandNavy, fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        onToggleDropdown(false)
                                        onCreateArenaClick()
                                    }
                                )
                            }
                        }

                        if (currentArena != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { onEditOperatorClick(currentArena) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VpnKey,
                                    contentDescription = "Gerenciar Operador da Arena",
                                    tint = BrandNavy,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else {
                        // Operator Scoped: Display Arena name badge
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BrandBlueLight
                        ) {
                            Text(
                                text = currentArena?.name ?: "Arena",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandNavy,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = currentArena?.locationSubtitle ?: "Nenhuma arena selecionada",
                        fontSize = 13.sp,
                        color = TextMutedGray
                    )

                    // Google Maps link if available
                    if (!currentArena?.googleMapsUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = { onOpenMapsClick(currentArena.googleMapsUrl) },
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFEF3C7)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Ver no mapa",
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Ver no Mapa",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB45309)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Balloon Switcher & Discrete Indicator
                BalloonControlWidget(
                    balloonIndex = balloonIndex,
                    isUpdating = isBalloonUpdating,
                    onToggle = onToggleBalloon
                )

                // Status Online "Sistema" pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StatusGreenBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusGreen.copy(alpha = 0.3f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = null,
                            tint = StatusGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sistema",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusGreen
                        )
                    }
                }

                // Operator badge
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = TextMutedGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = operatorName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = dateTime,
                            fontSize = 11.sp,
                            color = TextMutedGray
                        )
                    }
                }
            }
        }
    }
}

/**
 * Summary Stats Bar.
 */
@Composable
private fun SummaryStatsBar(
    totalCadastrados: Int,
    totalConectados: Int,
    totalReproduzindo: Int,
    totalProntos: Int,
    totalDesconectados: Int
) {
    val configuration = LocalConfiguration.current
    val isCompactScreen = configuration.screenWidthDp < 768

    if (isCompactScreen) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(
                text = "Dispositivos da Arena",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$totalCadastrados vinculados • $totalConectados online • $totalReproduzindo tocando • $totalDesconectados off",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextMutedGray
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Dispositivos",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$totalCadastrados óculos vinculados  •  $totalConectados conectados  •  $totalReproduzindo reproduzindo  •  $totalProntos prontos  •  $totalDesconectados desconectado",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMutedGray
                )
            }
        }
    }
}

/**
 * Action & Filter Bar.
 */
@Composable
private fun ActionFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    statusFilter: DeviceStatus,
    onStatusFilterChange: (DeviceStatus) -> Unit,
    selectedCount: Int,
    totalFilteredCount: Int,
    isPlayingAny: Boolean,
    isAdmin: Boolean,
    onSelectAllClick: () -> Unit,
    onCollectivePlayClick: () -> Unit,
    onCollectiveStopClick: () -> Unit,
    onCollectiveChooseClick: () -> Unit,
    onBatchHeightClick: () -> Unit,
    onAddDeviceClick: () -> Unit,
    isFilterDropdownExpanded: Boolean,
    onToggleFilterDropdown: (Boolean) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isCompactScreen = configuration.screenWidthDp < 768

    val isRunningState = isPlayingAny
    val collectiveBtnColor by animateColorAsState(
        targetValue = if (isRunningState) Color(0xFFDC2626) else BrandNavy,
        animationSpec = tween(200),
        label = "CollectiveBtnColor"
    )

    if (isCompactScreen) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Linha 1: Campo de Busca com largura total
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Buscar óculos...", fontSize = 13.sp, color = TextMutedGray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = TextMutedGray, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                shape = RoundedCornerShape(10.dp),
                colors = appTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )

            // Linha 2: Dropdown de Filtro + Contador de selecionados
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    OutlinedButton(
                        onClick = { onToggleFilterDropdown(!isFilterDropdownExpanded) },
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = TextDark),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(text = "Filtro: ${statusFilter.label}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                    }

                    DropdownMenu(
                        expanded = isFilterDropdownExpanded,
                        onDismissRequest = { onToggleFilterDropdown(false) },
                        modifier = Modifier.background(SurfaceWhite)
                    ) {
                        DeviceStatus.entries.forEach { status ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = status.label,
                                        fontWeight = if (status == statusFilter) FontWeight.Bold else FontWeight.Normal,
                                        color = if (status == statusFilter) BrandNavy else TextDark
                                    )
                                },
                                onClick = { onStatusFilterChange(status) }
                            )
                        }
                    }
                }

                Text(
                    text = "$selectedCount selecionados",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMutedGray
                )
            }

            // Linha 3: Grid 2x2 dos botões de ação coletiva
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onBatchHeightClick,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0D9488)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFFF0FDFA),
                        contentColor = Color(0xFF0F766E)
                    ),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Icon(Icons.Default.Height, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Altura Geral", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onSelectAllClick,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BrandNavy),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = BrandNavy),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text(
                        text = if (selectedCount == totalFilteredCount && totalFilteredCount > 0) "Desmarcar" else "Sel. Todos",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (isRunningState) onCollectiveStopClick() else onCollectivePlayClick()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = collectiveBtnColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    AnimatedContent(
                        targetState = isRunningState,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.9f)) togetherWith
                                    (fadeOut(animationSpec = tween(120)) + scaleOut(targetScale = 0.9f))
                        },
                        label = "CollectivePlayStopTransition"
                    ) { isRunning ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRunning) "Stop Geral" else "Play Geral",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isAdmin) {
                    OutlinedButton(
                        onClick = onAddDeviceClick,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0284C7)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF0F9FF), contentColor = Color(0xFF0284C7)),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Vincular", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Busca de dispositivos", fontSize = 13.sp, color = TextMutedGray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = TextMutedGray, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                shape = RoundedCornerShape(10.dp),
                colors = appTextFieldColors(),
                modifier = Modifier
                    .width(210.dp)
                    .height(48.dp)
            )

            // Filter Dropdown
            Box {
                OutlinedButton(
                    onClick = { onToggleFilterDropdown(!isFilterDropdownExpanded) },
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = TextDark),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text(text = "Filtro: ${statusFilter.label}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                }

                DropdownMenu(
                    expanded = isFilterDropdownExpanded,
                    onDismissRequest = { onToggleFilterDropdown(false) },
                    modifier = Modifier.background(SurfaceWhite)
                ) {
                    DeviceStatus.entries.forEach { status ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = status.label,
                                    fontWeight = if (status == statusFilter) FontWeight.Bold else FontWeight.Normal,
                                    color = if (status == statusFilter) BrandNavy else TextDark
                                )
                            },
                            onClick = { onStatusFilterChange(status) }
                        )
                    }
                }
            }

            Text(
                text = "$selectedCount selecionados",
                fontSize = 13.sp,
                color = TextMutedGray,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Botão Ajustar Altura Geral
            OutlinedButton(
                onClick = onBatchHeightClick,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0D9488)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFF0FDFA),
                    contentColor = Color(0xFF0F766E)
                ),
                modifier = Modifier.height(44.dp)
            ) {
                Icon(Icons.Default.Height, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Altura da Arena", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onSelectAllClick,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BrandNavy),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = BrandNavy),
                modifier = Modifier.height(44.dp)
            ) {
                Text(
                    text = if (selectedCount == totalFilteredCount && totalFilteredCount > 0) "Desmarcar todos" else "Selecionar todos",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    if (isRunningState) onCollectiveStopClick() else onCollectivePlayClick()
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = collectiveBtnColor,
                    contentColor = Color.White
                ),
                modifier = Modifier.height(44.dp)
            ) {
                AnimatedContent(
                    targetState = isRunningState,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.9f)) togetherWith
                                (fadeOut(animationSpec = tween(120)) + scaleOut(targetScale = 0.9f))
                    },
                    label = "CollectivePlayStopTransition"
                ) { isRunning ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) "Stop Geral" else "Play Geral",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isAdmin) {
                OutlinedButton(
                    onClick = onAddDeviceClick,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0284C7)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF0F9FF), contentColor = Color(0xFF0284C7)),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Vincular", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Empty State when no Arenas exist in database.
 */
@Composable
private fun NoArenasEmptyState(onCreateArenaClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.GridView, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(56.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Nenhuma Arena cadastrada",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Crie sua primeira arena para organizar os óculos VR e iniciar as experiências.",
                fontSize = 13.sp,
                color = TextMutedGray
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onCreateArenaClick,
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Criar Minha Primeira Arena")
            }
        }
    }
}

/**
 * Empty State when an Arena has no devices linked yet.
 */
@Composable
private fun EmptyArenaDevicesView(
    arenaName: String,
    searchQuery: String,
    isAdmin: Boolean,
    onAddClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VrHeadsetIcon(size = 64.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (searchQuery.isNotBlank()) "Nenhum óculos encontrado para '$searchQuery'" else "Nenhum óculos vinculado a '$arenaName'",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isAdmin) "Vincule os códigos de 6 caracteres dos óculos Meta Quest a esta arena."
                else "Esta arena ainda não possui óculos vinculados. Solicite a um administrador para cadastrá-los.",
                fontSize = 13.sp,
                color = TextMutedGray
            )
            if (isAdmin) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vincular Óculos a esta Arena")
                }
            }
        }
    }
}

/**
 * Dialog to Apply Height to All Devices in Current Arena.
 */
@Composable
private fun BatchHeightDialog(
    currentMode: HeightMode,
    arenaName: String,
    deviceCount: Int,
    isLoading: Boolean,
    onModeChange: (HeightMode) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .width(440.dp)
                .clip(RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Height, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = "Altura Coletiva da Arena", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
                        Text(text = "Aplicar a todos os $deviceCount óculos de '$arenaName'", fontSize = 12.sp, color = TextMutedGray)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text("Selecione o modo de altura:", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HeightMode.entries.forEach { mode ->
                        val isSelectedMode = currentMode == mode
                        Surface(
                            onClick = { onModeChange(mode) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelectedMode) BrandNavy else BgDashboard,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelectedMode) BrandNavy else BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelectedMode) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelectedMode) Color.White else TextDark
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isLoading) {
                        Text("Cancelar", color = TextMutedGray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy, contentColor = Color.White)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Aplicar a Todos")
                    }
                }
            }
        }
    }
}

/**
 * Dialog to Create a New Arena with Operator Credentials.
 */
@Composable
private fun CreateArenaDialog(
    name: String,
    mapsUrl: String,
    maxDevices: String,
    initialCodes: String,
    operatorUser: String,
    operatorPass: String,
    errorMessage: String?,
    isLoading: Boolean,
    onNameChange: (String) -> Unit,
    onMapsUrlChange: (String) -> Unit,
    onMaxDevicesChange: (String) -> Unit,
    onIncrementMaxDevices: () -> Unit,
    onDecrementMaxDevices: () -> Unit,
    onInitialCodesChange: (String) -> Unit,
    onOperatorUserChange: (String) -> Unit,
    onOperatorPassChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .width(480.dp)
                .clip(RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Criar Nova Arena",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
                Text(
                    text = "Cadastre uma arena e credenciais de acesso do operador",
                    fontSize = 12.sp,
                    color = TextMutedGray
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text("Nome da Arena *", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    placeholder = { Text("Ex: Arena 01 - Gramado Experience", color = TextMutedGray) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                    shape = RoundedCornerShape(10.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text("Endereço / Google Maps (Opcional)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = mapsUrl,
                    onValueChange = onMapsUrlChange,
                    placeholder = { Text("Ex: Av. Borges de Medeiros, 1234 ou link Maps", color = TextMutedGray) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                    shape = RoundedCornerShape(10.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text("Quantidade de Óculos (Padrão 4)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .background(BgDashboard, RoundedCornerShape(10.dp))
                                .border(1.dp, BorderLight, RoundedCornerShape(10.dp))
                                .padding(horizontal = 6.dp)
                        ) {
                            IconButton(
                                onClick = onDecrementMaxDevices,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Diminuir", tint = BrandNavy)
                            }

                            Text(
                                text = "$maxDevices óculos",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextDark,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )

                            IconButton(
                                onClick = onIncrementMaxDevices,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Aumentar", tint = BrandNavy)
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Códigos Iniciais", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = initialCodes,
                            onValueChange = onInitialCodesChange,
                            placeholder = { Text("Ex: K7M2QX", color = TextMutedGray) },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                            shape = RoundedCornerShape(10.dp),
                            colors = appTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Acesso do Operador desta Arena (Opcional)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Usuário / Email", fontSize = 12.sp, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = operatorUser,
                            onValueChange = onOperatorUserChange,
                            placeholder = { Text("operador1@balloonvr.com", color = TextMutedGray) },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 13.sp),
                            shape = RoundedCornerShape(10.dp),
                            colors = appTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Senha", fontSize = 12.sp, color = TextDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = operatorPass,
                            onValueChange = onOperatorPassChange,
                            placeholder = { Text("Senha", color = TextMutedGray) },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 13.sp),
                            shape = RoundedCornerShape(10.dp),
                            colors = appTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = errorMessage, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isLoading) {
                        Text("Cancelar", color = TextMutedGray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        enabled = name.isNotBlank() && !isLoading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy, contentColor = Color.White)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Criar Arena")
                    }
                }
            }
        }
    }
}

/**
 * Dialog to Edit Arena Operator Credentials.
 */
@Composable
private fun EditOperatorDialog(
    arena: ArenaInfo,
    operatorUser: String,
    operatorPass: String,
    isLoading: Boolean,
    onUserChange: (String) -> Unit,
    onPassChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = "Operador da ${arena.name}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
                        Text(text = "Credenciais exclusivas de acesso a esta arena", fontSize = 12.sp, color = TextMutedGray)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Usuário / Email do Operador:", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = operatorUser,
                    onValueChange = onUserChange,
                    placeholder = { Text("Ex: operador1@balloonvr.com", color = TextMutedGray) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                    shape = RoundedCornerShape(10.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("Senha de Acesso:", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = operatorPass,
                    onValueChange = onPassChange,
                    placeholder = { Text("Digite a senha do operador", color = TextMutedGray) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                    shape = RoundedCornerShape(10.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isLoading) {
                        Text("Cancelar", color = TextMutedGray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy, contentColor = Color.White)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Salvar Credenciais")
                    }
                }
            }
        }
    }
}

/**
 * Dialog to Link a Quest Device to an Arena.
 */
@Composable
private fun LinkDeviceDialog(
    displayName: String,
    code: String,
    targetArenaId: String,
    arenas: List<ArenaInfo>,
    errorMessage: String?,
    isLoading: Boolean,
    onDisplayNameChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onArenaChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var isArenaMenuOpen by remember { mutableStateOf(false) }
    val selectedArena = arenas.find { it.id == targetArenaId } ?: arenas.firstOrNull()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VrHeadsetIcon(size = 36.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = "Cadastrar / Vincular Óculos VR", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
                        Text(text = "Defina o nome e o código gerado no óculos", fontSize = 12.sp, color = TextMutedGray)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(text = "Nome do Óculos:", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    placeholder = { Text("Ex: Óculos 01", color = TextMutedGray) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 14.sp),
                    shape = RoundedCornerShape(10.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "Código de Identificação do Produto (6 caracteres):", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = onCodeChange,
                    placeholder = { Text("Ex: K7M2QX", color = TextMutedGray) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(color = TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    shape = RoundedCornerShape(10.dp),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "Selecionar Arena de Destino:", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextDark)
                Spacer(modifier = Modifier.height(4.dp))

                Box {
                    OutlinedButton(
                        onClick = { isArenaMenuOpen = !isArenaMenuOpen },
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = TextDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = selectedArena?.name ?: "Nenhuma arena disponível", color = TextDark, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextDark)
                    }

                    DropdownMenu(
                        expanded = isArenaMenuOpen,
                        onDismissRequest = { isArenaMenuOpen = false },
                        modifier = Modifier.background(SurfaceWhite)
                    ) {
                        arenas.forEach { arena ->
                            DropdownMenuItem(
                                text = { Text(arena.name, color = TextDark) },
                                onClick = {
                                    onArenaChange(arena.id)
                                    isArenaMenuOpen = false
                                }
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = errorMessage, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isLoading) {
                        Text("Cancelar", color = TextMutedGray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        enabled = code.length == 6 && selectedArena != null && !isLoading,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy, contentColor = Color.White)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Vincular à Arena")
                    }
                }
            }
        }
    }
}
