package com.balloonvr.send.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balloonvr.send.data.ArenaRepository
import com.balloonvr.send.data.BalloonControlRepository
import com.balloonvr.send.data.FirestoreBalloonControlRepository
import com.balloonvr.send.data.HybridArenaRepository
import com.balloonvr.send.data.model.ArenaInfo
import com.balloonvr.send.data.model.AvailableVideoItem
import com.balloonvr.send.data.model.DeviceInfo
import com.balloonvr.send.data.model.DeviceStatus
import com.balloonvr.send.data.model.DestinationInfo
import com.balloonvr.send.data.model.HeightMode
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NavSection(val title: String) {
    DASHBOARD("Dashboard"),
    ARENAS("Arenas"),
    OCULOS_VR("Óculos VR"),
    DESTINOS("Destinos"),
    RELATORIOS("Relatórios"),
    CONFIGURACOES("Configurações")
}

data class ArenaUiState(
    val arenas: List<ArenaInfo> = emptyList(),
    val selectedArenaId: String = "",
    val arena: ArenaInfo? = null,
    val allDevices: List<DeviceInfo> = emptyList(),
    val arenaDevices: List<DeviceInfo> = emptyList(),
    val destinations: List<DestinationInfo> = emptyList(),
    val selectedDestination: DestinationInfo? = null,
    val selectedDeviceCodes: Set<String> = emptySet(),
    val searchQuery: String = "",
    val statusFilter: DeviceStatus = DeviceStatus.TODOS,
    val isFilterDropdownExpanded: Boolean = false,
    val isArenaDropdownExpanded: Boolean = false,
    val isCreateArenaDialogOpen: Boolean = false,
    val newArenaNameInput: String = "",
    val newArenaMapsUrlInput: String = "",
    val newArenaMaxDevicesInput: String = "4",
    val newArenaInitialCodesInput: String = "",
    val newArenaOperatorUserInput: String = "",
    val newArenaOperatorPasswordInput: String = "",
    val createArenaError: String? = null,
    val isLinkDeviceDialogOpen: Boolean = false,
    val linkDeviceDisplayNameInput: String = "",
    val linkDeviceCodeInput: String = "",
    val linkDeviceTargetArenaId: String = "",
    val linkDeviceError: String? = null,
    val isBatchHeightDialogOpen: Boolean = false,
    val batchHeightMode: HeightMode = HeightMode.ADULTO,
    val batchHeightFineCm: Int = 0,
    val isEditOperatorDialogOpen: Boolean = false,
    val editOperatorArena: ArenaInfo? = null,
    val editOperatorUserInput: String = "",
    val editOperatorPasswordInput: String = "",
    val isOperatorScoped: Boolean = false,
    val isChooseAllDialogOpen: Boolean = false,
    val isInsideArena: Boolean = false,
    val isActionInProgress: Boolean = false,
    val activelyPlayingCodes: Set<String> = emptySet(),
    val isCollectivePlaying: Boolean = false,
    val balloonIndex: Int = 0,
    val isBalloonUpdating: Boolean = false,
    val toastMessage: String? = null,
    val activeNavSection: NavSection = NavSection.DASHBOARD,
    val operatorName: String = "Administrador",
    val currentDateFormatted: String = ""
) {
    val totalCadastrados: Int get() = arenaDevices.size
    val totalConectados: Int get() = arenaDevices.count { it.isOnline }
    val totalReproduzindo: Int get() = arenaDevices.count { it.isPlaying || it.status.equals("tocando", ignoreCase = true) }
    val totalEscolhendo: Int get() = arenaDevices.count { it.isChoosingOrPrompting }
    val totalProntos: Int get() = arenaDevices.count { it.isOnline && !it.isPlaying && !it.isChoosingOrPrompting && !it.isStopped && !it.status.equals("tocando", ignoreCase = true) }
    val totalDesconectados: Int get() = arenaDevices.count { !it.isOnline }

    val isPlayingAny: Boolean
        get() = isCollectivePlaying || activelyPlayingCodes.isNotEmpty() || totalReproduzindo > 0 || arenaDevices.any { it.isPlaying || it.status.equals("tocando", ignoreCase = true) || it.status.equals("playing", ignoreCase = true) }

    val filteredArenaDevices: List<DeviceInfo>
        get() = arenaDevices.filter { device ->
            val matchesSearch = searchQuery.isBlank() ||
                    device.displayName.contains(searchQuery, ignoreCase = true) ||
                    device.code.contains(searchQuery, ignoreCase = true) ||
                    device.currentDestination.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (statusFilter) {
                DeviceStatus.TODOS -> true
                DeviceStatus.CONECTADOS -> device.isOnline
                DeviceStatus.TOCANDO -> device.isPlaying
                DeviceStatus.PERGUNTA_EM_BREVE -> device.isPromptingSoon
                DeviceStatus.ESCOLHENDO -> device.isChoosing
                DeviceStatus.MENU -> device.isMenu
                DeviceStatus.PARADO -> device.isStopped
                DeviceStatus.DESCONECTADO -> !device.isOnline
            }

            matchesSearch && matchesFilter
        }

    val filteredAllDevices: List<DeviceInfo>
        get() = allDevices.filter { device ->
            val matchesSearch = searchQuery.isBlank() ||
                    device.displayName.contains(searchQuery, ignoreCase = true) ||
                    device.code.contains(searchQuery, ignoreCase = true) ||
                    (device.arenaName ?: "").contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (statusFilter) {
                DeviceStatus.TODOS -> true
                DeviceStatus.CONECTADOS -> device.isOnline
                DeviceStatus.TOCANDO -> device.isPlaying
                DeviceStatus.PERGUNTA_EM_BREVE -> device.isPromptingSoon
                DeviceStatus.ESCOLHENDO -> device.isChoosing
                DeviceStatus.MENU -> device.isMenu
                DeviceStatus.PARADO -> device.isStopped
                DeviceStatus.DESCONECTADO -> !device.isOnline
            }

            matchesSearch && matchesFilter
        }
}

class ArenaViewModel(
    private val arenaRepository: ArenaRepository = HybridArenaRepository(),
    private val balloonControlRepository: BalloonControlRepository = FirestoreBalloonControlRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArenaUiState())
    val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

    private var activeArenaJob: Job? = null
    private var arenaDevicesJob: Job? = null
    private var balloonJob: Job? = null
    private val timeFormat = SimpleDateFormat("dd/MM • HH:mm", Locale.getDefault())

    init {
        loadDestinations()
        updateDateTime()
        observeArenas()
        observeAllDevices()
        startHeartbeatTicker()
        observeBalloonControl()
    }

    private fun updateDateTime() {
        val dateStr = timeFormat.format(Date())
        _uiState.update { it.copy(currentDateFormatted = "Data de hoje • $dateStr") }
    }

    private fun loadDestinations() {
        val destinations = arenaRepository.getAvailableDestinations()
        _uiState.update {
            it.copy(
                destinations = destinations,
                selectedDestination = destinations.firstOrNull()
            )
        }
    }

    private fun observeArenas() {
        viewModelScope.launch {
            arenaRepository.observeArenas().collectLatest { arenas ->
                _uiState.update { current ->
                    val selectedId = if (current.selectedArenaId.isNotBlank() && arenas.any { it.id == current.selectedArenaId }) {
                        current.selectedArenaId
                    } else {
                        arenas.firstOrNull()?.id ?: ""
                    }
                    current.copy(arenas = arenas, selectedArenaId = selectedId)
                }

                val currentSelected = _uiState.value.selectedArenaId
                if (currentSelected.isNotBlank()) {
                    selectArena(currentSelected)
                }
            }
        }
    }

    fun resetToAdminScope(adminEmail: String? = null) {
        activeArenaJob?.cancel()
        arenaDevicesJob?.cancel()
        _uiState.update { current ->
            current.copy(
                isOperatorScoped = false,
                isInsideArena = false,
                selectedArenaId = "",
                arena = null,
                arenaDevices = emptyList(),
                selectedDeviceCodes = emptySet(),
                operatorName = adminEmail?.substringBefore("@") ?: "Administrador",
                activeNavSection = NavSection.DASHBOARD
            )
        }
    }

    fun setOperatorScope(arenaId: String, username: String) {
        activeArenaJob?.cancel()
        arenaDevicesJob?.cancel()
        _uiState.update { current ->
            val arena = current.arenas.find { it.id == arenaId }
            current.copy(
                isOperatorScoped = true,
                isInsideArena = true,
                selectedArenaId = arenaId,
                arena = arena,
                operatorName = username.substringBefore("@"),
                activeNavSection = NavSection.ARENAS
            )
        }
        selectArena(arenaId)
    }

    fun deleteArena(arenaId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = arenaRepository.deleteArena(arenaId)
            _uiState.update { current ->
                val nextSelected = current.arenas.firstOrNull { it.id != arenaId }?.id ?: ""
                current.copy(
                    isActionInProgress = false,
                    isInsideArena = if (current.selectedArenaId == arenaId) false else current.isInsideArena,
                    selectedArenaId = nextSelected,
                    toastMessage = if (result.isSuccess) "Arena excluída com sucesso! Os óculos vinculados ficaram sem arena."
                    else "Erro ao excluir arena: ${result.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    /** Admin clicks a card in the Arena List → enters that arena's control view. */
    fun enterArena(arenaId: String) {
        _uiState.update { it.copy(isInsideArena = true) }
        selectArena(arenaId)
    }

    /** Back button from control view → returns to the Arena List. */
    fun exitArena() {
        _uiState.update {
            it.copy(
                isInsideArena = false,
                selectedArenaId = "",
                arena = null,
                arenaDevices = emptyList(),
                selectedDeviceCodes = emptySet()
            )
        }
        activeArenaJob?.cancel()
        arenaDevicesJob?.cancel()
    }

    private fun extractDestinationsFromDevices(devices: List<DeviceInfo>): List<DestinationInfo> {
        val options = devices
            .flatMap { it.destinationOptions }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        return options.map { opt ->
            DestinationInfo(
                id = "opt_${opt.lowercase().replace(" ", "_")}",
                name = opt,
                duration = "VR 360°",
                totalSeconds = 0,
                description = "Destino recebido em tempo real do óculos Meta Quest",
                tag = "Destino VR",
                gradientColors = emptyList()
            )
        }
    }

    private fun observeAllDevices() {
        viewModelScope.launch {
            arenaRepository.observeAllDevices().collectLatest { devices ->
                _uiState.update { current ->
                    val dynamicDests = extractDestinationsFromDevices(devices)
                    val newDests = if (current.destinations.isEmpty() && dynamicDests.isNotEmpty()) dynamicDests else current.destinations
                    val selected = if (newDests.any { it.name == current.selectedDestination?.name }) current.selectedDestination else newDests.firstOrNull()
                    current.copy(allDevices = devices, destinations = newDests, selectedDestination = selected)
                }
            }
        }
    }

    fun selectArena(arenaId: String) {
        _uiState.update { it.copy(selectedArenaId = arenaId, isArenaDropdownExpanded = false) }
        observeBalloonControl(arenaId)

        activeArenaJob?.cancel()
        activeArenaJob = viewModelScope.launch {
            arenaRepository.observeArena(arenaId).collectLatest { arena ->
                _uiState.update { it.copy(arena = arena) }
                arena?.let { listenToArenaDevices(it.id, it.deviceCodes) } ?: run {
                    _uiState.update { it.copy(arenaDevices = emptyList()) }
                }
            }
        }
    }

    private fun listenToArenaDevices(arenaId: String, codes: List<String>) {
        arenaDevicesJob?.cancel()
        arenaDevicesJob = viewModelScope.launch {
            arenaRepository.observeDevicesForArena(arenaId, codes).collectLatest { devices ->
                _uiState.update { current ->
                    val validSelected = current.selectedDeviceCodes.filter { code ->
                        devices.any { it.code == code }
                    }.toSet()
                    val dynamicDests = extractDestinationsFromDevices(devices)
                    val updatedDests = if (dynamicDests.isNotEmpty()) dynamicDests else extractDestinationsFromDevices(current.allDevices)
                    val updatedSelected = if (updatedDests.any { it.name == current.selectedDestination?.name }) {
                        current.selectedDestination
                    } else {
                        updatedDests.firstOrNull()
                    }
                    // Mescla o status de reprodução ativo para garantir que os botões não voltem para Play
                    val mergedDevices = devices.map { dev ->
                        if (current.activelyPlayingCodes.contains(dev.code)) {
                            if (dev.status.equals("parado", ignoreCase = true) || dev.status.equals("stopped", ignoreCase = true)) {
                                dev
                            } else {
                                dev.copy(status = "tocando")
                            }
                        } else {
                            dev
                        }
                    }

                    val anyPlaying = mergedDevices.any { it.isPlaying || it.status.equals("tocando", ignoreCase = true) }
                    val collectivePlaying = if (current.isCollectivePlaying) {
                        current.activelyPlayingCodes.isNotEmpty() || anyPlaying
                    } else {
                        anyPlaying
                    }

                    current.copy(
                        arenaDevices = mergedDevices,
                        selectedDeviceCodes = validSelected,
                        destinations = updatedDests,
                        selectedDestination = updatedSelected,
                        isCollectivePlaying = collectivePlaying
                    )
                }
            }
        }
    }

    private fun startHeartbeatTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { state ->
                    val updated = state.arenaDevices.map { device ->
                        if (device.isOnline && device.isPlaying) {
                            val nextElapsed = if (device.elapsedSeconds + 1 >= device.totalSeconds) 0 else device.elapsedSeconds + 1
                            device.copy(elapsedSeconds = nextElapsed)
                        } else device
                    }
                    state.copy(arenaDevices = updated)
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onStatusFilterChange(filter: DeviceStatus) {
        _uiState.update { it.copy(statusFilter = filter, isFilterDropdownExpanded = false) }
    }

    fun setFilterDropdownExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isFilterDropdownExpanded = expanded) }
    }

    fun setArenaDropdownExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isArenaDropdownExpanded = expanded) }
    }

    fun toggleSelectDevice(deviceCode: String) {
        _uiState.update { current ->
            val updated = if (current.selectedDeviceCodes.contains(deviceCode)) {
                current.selectedDeviceCodes - deviceCode
            } else {
                current.selectedDeviceCodes + deviceCode
            }
            current.copy(selectedDeviceCodes = updated)
        }
    }

    fun selectAllDevices() {
        _uiState.update { current ->
            val allCodes = current.filteredArenaDevices.map { it.code }.toSet()
            val newSelected = if (current.selectedDeviceCodes.size == allCodes.size && allCodes.isNotEmpty()) {
                emptySet()
            } else {
                allCodes
            }
            current.copy(selectedDeviceCodes = newSelected)
        }
    }

    fun deselectAllDevices() {
        _uiState.update { it.copy(selectedDeviceCodes = emptySet()) }
    }

    fun selectDestination(destination: DestinationInfo) {
        _uiState.update {
            it.copy(
                selectedDestination = destination,
                toastMessage = "Destino selecionado: ${destination.name}"
            )
        }
    }

    // --- AJUSTE DE ALTURA ---

    fun setDeviceHeightMode(device: DeviceInfo, mode: HeightMode) {
        viewModelScope.launch {
            // Zerar o heightFineCm ao mudar de modo, conforme especificação
            val result = arenaRepository.updateDeviceHeight(device.code, mode.id, 0)
            _uiState.update { current ->
                val updated = current.arenaDevices.map {
                    if (it.code == device.code) it.copy(heightMode = mode.id, heightFineCm = 0)
                    else it
                }
                current.copy(
                    arenaDevices = updated,
                    toastMessage = if (result.isSuccess) "Altura de ${device.displayName}: ${mode.label}"
                    else "Erro ao ajustar altura: ${result.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    fun setDeviceHeightFine(device: DeviceInfo, fineCm: Int) {
        val clamped = fineCm.coerceIn(-30, 30)
        viewModelScope.launch {
            val result = arenaRepository.updateDeviceHeight(device.code, device.heightMode, clamped)
            _uiState.update { current ->
                val updated = current.arenaDevices.map {
                    if (it.code == device.code) it.copy(heightFineCm = clamped)
                    else it
                }
                current.copy(
                    arenaDevices = updated,
                    toastMessage = if (result.isSuccess) "Ajuste fino (${device.displayName}): ${if (clamped > 0) "+$clamped" else "$clamped"} cm"
                    else "Erro ao salvar ajuste fino."
                )
            }
        }
    }

    fun openBatchHeightDialog() {
        _uiState.update {
            it.copy(
                isBatchHeightDialogOpen = true,
                batchHeightMode = HeightMode.ADULTO,
                batchHeightFineCm = 0
            )
        }
    }

    fun closeBatchHeightDialog() {
        _uiState.update { it.copy(isBatchHeightDialogOpen = false) }
    }

    fun onBatchHeightModeChange(mode: HeightMode) {
        _uiState.update { it.copy(batchHeightMode = mode, batchHeightFineCm = 0) }
    }

    fun onBatchHeightFineChange(fineCm: Int) {
        _uiState.update { it.copy(batchHeightFineCm = fineCm.coerceIn(-30, 30)) }
    }

    fun applyBatchHeightToArena() {
        val current = _uiState.value
        val arena = current.arena ?: return
        val mode = current.batchHeightMode
        val fine = current.batchHeightFineCm

        if (arena.deviceCodes.isEmpty()) {
            _uiState.update {
                it.copy(
                    isBatchHeightDialogOpen = false,
                    toastMessage = "Nenhum óculos vinculado nesta arena para ajustar."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = arenaRepository.updateArenaDevicesHeight(arena.deviceCodes, mode.id, fine)
            _uiState.update { state ->
                val updated = state.arenaDevices.map {
                    it.copy(heightMode = mode.id, heightFineCm = fine)
                }
                state.copy(
                    isActionInProgress = false,
                    isBatchHeightDialogOpen = false,
                    arenaDevices = updated,
                    toastMessage = result.fold(
                        onSuccess = { count -> "Altura '${mode.label}' (${if (fine > 0) "+$fine" else "$fine"} cm) aplicada a $count óculos!" },
                        onFailure = { "Erro ao aplicar altura coletiva." }
                    )
                )
            }
        }
    }

    // --- REPRODUÇÃO E CONTROLES ---

    fun playDevice(device: DeviceInfo) {
        _uiState.update { current ->
            val updated = current.arenaDevices.map {
                if (it.code == device.code) it.copy(status = "tocando") else it
            }
            current.copy(
                activelyPlayingCodes = current.activelyPlayingCodes + device.code,
                arenaDevices = updated,
                isActionInProgress = true
            )
        }
        viewModelScope.launch {
            val videoId = _uiState.value.arena?.fixedVideoId?.ifBlank { null }
            val result = arenaRepository.playDevice(device.code, videoId)
            _uiState.update { current ->
                current.copy(
                    isActionInProgress = false,
                    toastMessage = if (result.isSuccess) "Comando 'play' enviado para ${device.displayName.ifBlank { device.code }}"
                    else "Falha ao enviar comando para ${device.displayName.ifBlank { device.code }}"
                )
            }
        }
    }

    fun stopDevice(device: DeviceInfo) {
        _uiState.update { current ->
            val updated = current.arenaDevices.map {
                if (it.code == device.code) it.copy(status = "parado") else it
            }
            val remainingActive = current.activelyPlayingCodes - device.code
            current.copy(
                activelyPlayingCodes = remainingActive,
                isCollectivePlaying = if (remainingActive.isEmpty()) false else current.isCollectivePlaying,
                arenaDevices = updated,
                isActionInProgress = true
            )
        }
        viewModelScope.launch {
            val result = arenaRepository.stopDevice(device.code)
            _uiState.update { current ->
                current.copy(
                    isActionInProgress = false,
                    toastMessage = if (result.isSuccess) "Comando 'stop' enviado para ${device.displayName.ifBlank { device.code }}"
                    else "Falha ao parar ${device.displayName.ifBlank { device.code }}"
                )
            }
        }
    }

    fun chooseDestination(device: DeviceInfo, destination: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = arenaRepository.chooseDestination(device.code, destination)
            _uiState.update { current ->
                current.copy(
                    isActionInProgress = false,
                    toastMessage = if (result.isSuccess) "Destino '$destination' enviado para ${device.displayName}!"
                    else "Falha ao escolher destino para ${device.displayName}"
                )
            }
        }
    }

    // 1. Obtém apenas os vídeos que TODOS os óculos da arena possuem
    fun getCommonVideosForArena(devices: List<DeviceInfo>): List<AvailableVideoItem> {
        val targetDevices = devices.filter { it.isOnline }.ifEmpty { devices }
        if (targetDevices.isEmpty()) return emptyList()
        val maps = targetDevices.map { it.parsedAvailableVideos.associateBy { v -> v.id } }
        val commonIds = maps.map { it.keys }.reduceOrNull { acc, set -> acc.intersect(set) } ?: emptySet()
        return commonIds.mapNotNull { id -> maps.first()[id] }
    }

    // 2. Define o vídeo fixo da arena e notifica os óculos dela
    fun setArenaFixedVideo(videoId: String) {
        val arena = _uiState.value.arena ?: return
        viewModelScope.launch {
            balloonControlRepository.setArenaFixedConfig(
                arenaName = arena.name,
                balloonIndex = arena.fixedBalloonIndex,
                videoId = videoId
            )
            try {
                FirebaseFirestore.getInstance().collection("arenas").document(arena.id).update("fixedVideoId", videoId)
            } catch (_: Exception) { }
            _uiState.update { current ->
                current.copy(
                    arena = current.arena?.copy(fixedVideoId = videoId),
                    toastMessage = "Vídeo fixo da arena atualizado!"
                )
            }
        }
    }

    // 3. Define o balão fixo da arena (0 = Air Balloon, 1 = Cria Amigos)
    fun setArenaFixedBalloon(balloonIndex: Int) {
        val arena = _uiState.value.arena ?: return
        viewModelScope.launch {
            balloonControlRepository.setArenaFixedConfig(
                arenaName = arena.name,
                balloonIndex = balloonIndex,
                videoId = arena.fixedVideoId
            )
            try {
                FirebaseFirestore.getInstance().collection("arenas").document(arena.id).update("fixedBalloonIndex", balloonIndex)
            } catch (_: Exception) { }
            _uiState.update { current ->
                current.copy(
                    arena = current.arena?.copy(fixedBalloonIndex = balloonIndex),
                    balloonIndex = balloonIndex,
                    toastMessage = if (balloonIndex == 1) "Balão fixo: Cria Amigos" else "Balão fixo: Air Balloon"
                )
            }
        }
    }

    fun playCollective() {
        val current = _uiState.value
        val arena = current.arena

        val targetCodes = if (current.selectedDeviceCodes.isNotEmpty()) {
            current.selectedDeviceCodes.toList()
        } else {
            val allCodes = current.arenaDevices.map { it.code }
            if (allCodes.isNotEmpty()) allCodes else current.arena?.deviceCodes ?: emptyList()
        }

        val codesToActivate = if (targetCodes.isNotEmpty()) targetCodes else current.arenaDevices.map { it.code }

        // Atualiza imediatamente o estado para rodando (isCollectivePlaying = true) e os óculos para "tocando"
        _uiState.update { state ->
            val updated = state.arenaDevices.map { dev ->
                if (codesToActivate.isEmpty() || codesToActivate.contains(dev.code)) dev.copy(status = "tocando") else dev
            }
            state.copy(
                isCollectivePlaying = true,
                activelyPlayingCodes = state.activelyPlayingCodes + codesToActivate,
                isActionInProgress = true,
                arenaDevices = updated
            )
        }

        if (arena == null || targetCodes.isEmpty()) {
            if (targetCodes.isEmpty()) {
                _uiState.update { it.copy(isActionInProgress = false, toastMessage = "Nenhum óculos cadastrado nesta arena para iniciar.") }
            }
            return
        }

        viewModelScope.launch {
            val videoId = arena.fixedVideoId.ifBlank { null }
            val result = arenaRepository.playCollective(arena.id, targetCodes, videoId)
            _uiState.update { state ->
                state.copy(
                    isActionInProgress = false,
                    toastMessage = result.fold(
                        onSuccess = { count ->
                            if (count > 0) "Comando 'play' enviado para $count óculos da arena!"
                            else "Falha ao enviar comando para os óculos. Verifique permissões."
                        },
                        onFailure = { "Erro ao disparar reprodução coletiva: ${it.localizedMessage}" }
                    )
                )
            }
        }
    }

    fun stopCollective() {
        val current = _uiState.value
        val arena = current.arena

        val targetCodes = if (current.selectedDeviceCodes.isNotEmpty()) {
            current.selectedDeviceCodes.toList()
        } else {
            val allCodes = current.arenaDevices.map { it.code }
            if (allCodes.isNotEmpty()) allCodes else current.arena?.deviceCodes ?: emptyList()
        }

        // Atualiza imediatamente o estado para parado (isCollectivePlaying = false) e os óculos para "parado"
        _uiState.update { state ->
            val updated = state.arenaDevices.map { dev ->
                if (targetCodes.isEmpty() || targetCodes.contains(dev.code)) dev.copy(status = "parado") else dev
            }
            state.copy(
                isCollectivePlaying = false,
                activelyPlayingCodes = emptySet(),
                isActionInProgress = true,
                arenaDevices = updated
            )
        }

        if (arena == null || targetCodes.isEmpty()) {
            if (targetCodes.isEmpty()) {
                _uiState.update { it.copy(isActionInProgress = false, toastMessage = "Nenhum óculos para parar.") }
            }
            return
        }

        viewModelScope.launch {
            val result = arenaRepository.stopCollective(arena.id, targetCodes)
            _uiState.update { state ->
                state.copy(
                    isActionInProgress = false,
                    toastMessage = if (result.isSuccess) "Comando 'stop' enviado para todos os óculos da arena!" else "Falha ao parar atração."
                )
            }
        }
    }

    fun openChooseAllDialog() {
        _uiState.update { it.copy(isChooseAllDialogOpen = true) }
    }

    fun closeChooseAllDialog() {
        _uiState.update { it.copy(isChooseAllDialogOpen = false) }
    }

    fun chooseCollective(destination: String) {
        val current = _uiState.value
        val arena = current.arena ?: return
        val targetCodes = if (current.selectedDeviceCodes.isNotEmpty()) {
            current.selectedDeviceCodes.toList()
        } else {
            val allCodes = current.arenaDevices.map { it.code }
            if (allCodes.isNotEmpty()) allCodes else current.arena.deviceCodes
        }

        if (targetCodes.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Nenhum óculos para escolher destino.", isChooseAllDialogOpen = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, isChooseAllDialogOpen = false) }
            val result = arenaRepository.chooseCollective(arena.id, targetCodes, destination)
            _uiState.update { state ->
                state.copy(
                    isActionInProgress = false,
                    toastMessage = if (result.isSuccess) "Destino '$destination' enviado para ${targetCodes.size} óculos!" else "Falha ao enviar destino."
                )
            }
        }
    }

    // --- CRIAR ARENA COM OPERADOR ---

    fun openCreateArenaDialog() {
        _uiState.update {
            it.copy(
                isCreateArenaDialogOpen = true,
                newArenaNameInput = "",
                newArenaMapsUrlInput = "",
                newArenaMaxDevicesInput = "4",
                newArenaInitialCodesInput = "",
                newArenaOperatorUserInput = "",
                newArenaOperatorPasswordInput = "",
                createArenaError = null
            )
        }
    }

    fun closeCreateArenaDialog() {
        _uiState.update { it.copy(isCreateArenaDialogOpen = false, createArenaError = null) }
    }

    fun onNewArenaNameChange(name: String) = _uiState.update { it.copy(newArenaNameInput = name) }
    fun onNewArenaMapsUrlChange(url: String) = _uiState.update { it.copy(newArenaMapsUrlInput = url) }
    fun onNewArenaMaxDevicesChange(max: String) = _uiState.update { it.copy(newArenaMaxDevicesInput = max.filter { c -> c.isDigit() }) }
    fun onIncrementMaxDevices() {
        val current = _uiState.value.newArenaMaxDevicesInput.toIntOrNull() ?: 4
        if (current < 30) {
            _uiState.update { it.copy(newArenaMaxDevicesInput = (current + 1).toString()) }
        }
    }
    fun onDecrementMaxDevices() {
        val current = _uiState.value.newArenaMaxDevicesInput.toIntOrNull() ?: 4
        if (current > 1) {
            _uiState.update { it.copy(newArenaMaxDevicesInput = (current - 1).toString()) }
        }
    }
    fun onNewArenaInitialCodesChange(codes: String) = _uiState.update { it.copy(newArenaInitialCodesInput = codes) }
    fun onNewArenaOperatorUserChange(user: String) = _uiState.update { it.copy(newArenaOperatorUserInput = user) }
    fun onNewArenaOperatorPasswordChange(pass: String) = _uiState.update { it.copy(newArenaOperatorPasswordInput = pass) }

    fun submitCreateArena() {
        val name = _uiState.value.newArenaNameInput.trim()
        val mapsUrl = _uiState.value.newArenaMapsUrlInput.trim()
        val maxDevices = _uiState.value.newArenaMaxDevicesInput.toIntOrNull() ?: 4
        val rawCodes = _uiState.value.newArenaInitialCodesInput
        val operatorUser = _uiState.value.newArenaOperatorUserInput.trim()
        val operatorPass = _uiState.value.newArenaOperatorPasswordInput.trim()

        if (name.isBlank()) {
            _uiState.update { it.copy(createArenaError = "Digite o nome da arena.") }
            return
        }

        val initialCodes = rawCodes.split(',', ' ', '\n')
            .map { it.trim().uppercase() }
            .filter { it.length == 6 && isValidCode(it) }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = arenaRepository.createArena(name, mapsUrl, maxDevices, initialCodes, operatorUser, operatorPass)
            _uiState.update { current ->
                result.fold(
                    onSuccess = { newArena ->
                        current.copy(
                            isActionInProgress = false,
                            isCreateArenaDialogOpen = false,
                            selectedArenaId = newArena.id,
                            toastMessage = "Arena '${newArena.name}' criada com sucesso!",
                            createArenaError = null
                        )
                    },
                    onFailure = { error ->
                        current.copy(
                            isActionInProgress = false,
                            createArenaError = "Erro ao criar arena: ${error.localizedMessage}"
                        )
                    }
                )
            }
            result.getOrNull()?.let { selectArena(it.id) }
        }
    }

    // --- EDITAR OPERADOR DA ARENA ---

    fun openEditOperatorDialog(arena: ArenaInfo) {
        _uiState.update {
            it.copy(
                isEditOperatorDialogOpen = true,
                editOperatorArena = arena,
                editOperatorUserInput = arena.operatorUsername,
                editOperatorPasswordInput = arena.operatorPassword
            )
        }
    }

    fun closeEditOperatorDialog() {
        _uiState.update { it.copy(isEditOperatorDialogOpen = false, editOperatorArena = null) }
    }

    fun onEditOperatorUserChange(user: String) = _uiState.update { it.copy(editOperatorUserInput = user) }
    fun onEditOperatorPasswordChange(pass: String) = _uiState.update { it.copy(editOperatorPasswordInput = pass) }

    fun submitEditOperator() {
        val arena = _uiState.value.editOperatorArena ?: return
        val user = _uiState.value.editOperatorUserInput.trim()
        val pass = _uiState.value.editOperatorPasswordInput.trim()

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = arenaRepository.updateArenaOperator(arena.id, user, pass)
            _uiState.update { current ->
                current.copy(
                    isActionInProgress = false,
                    isEditOperatorDialogOpen = false,
                    editOperatorArena = null,
                    toastMessage = if (result.isSuccess) "Credenciais do operador da ${arena.name} atualizadas!" else "Erro ao salvar credenciais."
                )
            }
        }
    }

    // --- VINCULAR / CADASTRAR ÓCULOS ---

    fun openLinkDeviceDialog(
        initialCode: String? = null,
        initialDisplayName: String? = null,
        targetArenaId: String? = null
    ) {
        val defaultArenaId = targetArenaId?.takeIf { it.isNotBlank() }
            ?: _uiState.value.selectedArenaId.ifEmpty {
                _uiState.value.arenas.firstOrNull()?.id ?: ""
            }
        val currentCount = _uiState.value.arenaDevices.size + 1
        val defaultDisplayName = initialDisplayName?.takeIf { it.isNotBlank() } ?: "Óculos %02d".format(currentCount)

        _uiState.update {
            it.copy(
                isLinkDeviceDialogOpen = true,
                linkDeviceDisplayNameInput = defaultDisplayName,
                linkDeviceCodeInput = initialCode ?: "",
                linkDeviceTargetArenaId = defaultArenaId,
                linkDeviceError = null
            )
        }
    }

    fun closeLinkDeviceDialog() {
        _uiState.update { it.copy(isLinkDeviceDialogOpen = false, linkDeviceError = null) }
    }

    fun onLinkDeviceDisplayNameChange(name: String) {
        _uiState.update { it.copy(linkDeviceDisplayNameInput = name) }
    }

    fun onLinkDeviceCodeChange(rawInput: String) {
        val filtered = rawInput.uppercase().filter { char ->
            char.isLetterOrDigit() && char !in listOf('I', 'L', 'O', '0', '1')
        }.take(6)
        _uiState.update { it.copy(linkDeviceCodeInput = filtered, linkDeviceError = null) }
    }

    fun onLinkDeviceTargetArenaChange(arenaId: String) {
        _uiState.update { it.copy(linkDeviceTargetArenaId = arenaId) }
    }

    fun submitLinkDevice() {
        val code = _uiState.value.linkDeviceCodeInput.trim()
        val displayName = _uiState.value.linkDeviceDisplayNameInput.trim()
        val targetArenaId = _uiState.value.linkDeviceTargetArenaId.ifEmpty {
            _uiState.value.arenas.firstOrNull()?.id ?: ""
        }

        if (code.length < 6 || !isValidCode(code)) {
            _uiState.update { it.copy(linkDeviceError = "O código deve ter exatamente 6 caracteres válidos.") }
            return
        }

        if (targetArenaId.isBlank()) {
            _uiState.update { it.copy(linkDeviceError = "Crie uma arena primeiro para poder vincular óculos.") }
            return
        }

        val targetArenaName = _uiState.value.arenas.find { it.id == targetArenaId }?.name ?: "Arena"

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = arenaRepository.linkDeviceToArena(code, targetArenaId, targetArenaName, displayName)
            _uiState.update { current ->
                result.fold(
                    onSuccess = {
                        val nameMsg = if (displayName.isNotBlank()) "$displayName ($code)" else "Óculos $code"
                        current.copy(
                            isActionInProgress = false,
                            isLinkDeviceDialogOpen = false,
                            toastMessage = "$nameMsg vinculado à arena $targetArenaName com sucesso!",
                            linkDeviceError = null
                        )
                    },
                    onFailure = { error ->
                        current.copy(
                            isActionInProgress = false,
                            linkDeviceError = error.localizedMessage ?: "Erro ao vincular óculos."
                        )
                    }
                )
            }
        }
    }

    fun unlinkDevice(code: String, arenaId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = arenaRepository.unlinkDeviceFromArena(code, arenaId)
            _uiState.update { current ->
                current.copy(
                    isActionInProgress = false,
                    toastMessage = if (result.isSuccess) "Óculos $code desvinculado da arena." else "Falha ao desvincular."
                )
            }
        }
    }

    fun deleteDevice(device: DeviceInfo) {
        if (_uiState.value.isOperatorScoped) {
            _uiState.update { it.copy(toastMessage = "Apenas o Administrador pode excluir óculos.") }
            return
        }

        if (device.isOnline) {
            _uiState.update { it.copy(toastMessage = "Não é possível excluir um óculos online. Apenas óculos offline podem ser excluídos.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            val result = arenaRepository.deleteDevice(device.code, device.arenaId)
            _uiState.update { current ->
                val nameDisplay = device.displayName.ifBlank { "Quest ${device.code}" }
                current.copy(
                    isActionInProgress = false,
                    toastMessage = if (result.isSuccess) "Óculos $nameDisplay (${device.code}) excluído com sucesso!"
                    else "Erro ao excluir óculos: ${result.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    fun openGoogleMaps(context: Context, url: String) {
        if (url.isBlank()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            _uiState.update { it.copy(toastMessage = "Não foi possível abrir o link do Google Maps.") }
        }
    }

    private fun isValidCode(code: String): Boolean {
        val regex = Regex("^[A-HJKMNP-Z2-9]{6}$")
        return regex.matches(code)
    }

    private fun observeBalloonControl(targetId: String = "balloon") {
        balloonJob?.cancel()
        balloonJob = viewModelScope.launch {
            balloonControlRepository.observeBalloonIndex(targetId).collectLatest { result ->
                result.fold(
                    onSuccess = { index ->
                        _uiState.update { it.copy(balloonIndex = index) }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                toastMessage = "Erro ao sincronizar balão VR: ${error.localizedMessage ?: "Falha de conexão"}"
                            )
                        }
                    }
                )
            }
        }
    }

    fun toggleBalloonIndex() {
        val current = _uiState.value
        if (current.isBalloonUpdating) return

        val currentIndex = current.balloonIndex
        val nextIndex = if (currentIndex == 0) 1 else 0
        val arenaId = current.arena?.id ?: current.selectedArenaId
        val deviceCodes = current.arena?.deviceCodes ?: emptyList()

        viewModelScope.launch {
            _uiState.update { it.copy(isBalloonUpdating = true) }
            val result = balloonControlRepository.setBalloonIndex(
                newIndex = nextIndex,
                arenaId = arenaId.ifBlank { null },
                deviceCodes = deviceCodes
            )
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBalloonUpdating = false,
                            balloonIndex = nextIndex
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBalloonUpdating = false,
                            toastMessage = "Erro ao alternar balão no VR: ${error.localizedMessage ?: "Falha de conexão"}"
                        )
                    }
                }
            )
        }
    }

    fun dismissToast() = _uiState.update { it.copy(toastMessage = null) }
    fun setActiveNavSection(section: NavSection) = _uiState.update { it.copy(activeNavSection = section) }
}
