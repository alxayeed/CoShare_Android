package com.raindropstudio.coshare.feature.project.createedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.core.ui.theme.normalizeHexOrNull
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.CreateProjectInput
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.UpdateProjectInput
import com.raindropstudio.coshare.domain.repository.PreferencesRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CreateEditProjectViewModel @Inject constructor(
  private val projectRepository: ProjectRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(CreateEditProjectUiState())
  val uiState: StateFlow<CreateEditProjectUiState> = _uiState.asStateFlow()

  private val _events = Channel<CreateEditProjectEvent>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  private var initializedForId: String? = null
  private var hasInitialized = false
  private var hasUserSelectedCurrency = false
  private var pendingCoverBytes: ByteArray? = null

  fun init(projectId: String?) {
    if (hasInitialized && initializedForId == projectId) return
    hasInitialized = true
    initializedForId = projectId
    hasUserSelectedCurrency = false
    pendingCoverBytes = null
    if (projectId == null) {
      _uiState.value = CreateEditProjectUiState(isEditMode = false)
      viewModelScope.launch {
        val preferredCurrency = preferencesRepository.preferences.first().defaultCurrency
        _uiState.update { state ->
          if (!state.isEditMode && !hasUserSelectedCurrency) {
            state.copy(currency = preferredCurrency)
          } else {
            state
          }
        }
      }
    } else {
      loadForEdit(projectId)
    }
  }

  fun onAction(action: CreateEditProjectAction) {
    when (action) {
      CreateEditProjectAction.Back -> {
        viewModelScope.launch { _events.send(CreateEditProjectEvent.NavigateBack) }
      }
      CreateEditProjectAction.RetryLoad -> {
        val id = _uiState.value.projectId ?: return
        loadForEdit(id)
      }
      is CreateEditProjectAction.UpdateName -> {
        _uiState.update { it.copy(name = action.value, nameError = null) }
      }
      is CreateEditProjectAction.UpdateDescription -> {
        _uiState.update { it.copy(description = action.value) }
      }
      CreateEditProjectAction.OpenCurrencyPicker -> {
        if (!_uiState.value.isEditMode) {
          _uiState.update { it.copy(showCurrencyPicker = true) }
        }
      }
      CreateEditProjectAction.DismissCurrencyPicker -> {
        _uiState.update { it.copy(showCurrencyPicker = false) }
      }
      is CreateEditProjectAction.SelectCurrency -> {
        hasUserSelectedCurrency = true
        _uiState.update { it.copy(currency = action.currency, showCurrencyPicker = false) }
      }
      is CreateEditProjectAction.UpdateTargetCapital -> {
        _uiState.update { it.copy(targetCapitalInput = action.value, targetCapitalError = null) }
      }
      is CreateEditProjectAction.UpdatePartnerCount -> {
        _uiState.update { it.copy(partnerCountInput = action.value.filter(Char::isDigit).take(3), partnerCountError = null) }
      }
      CreateEditProjectAction.OpenDatePicker -> {
        _uiState.update { it.copy(showDatePicker = true) }
      }
      CreateEditProjectAction.DismissDatePicker -> {
        _uiState.update { it.copy(showDatePicker = false) }
      }
      is CreateEditProjectAction.SelectTargetEndDate -> {
        _uiState.update { it.copy(targetEndDate = action.date, showDatePicker = false) }
      }
      CreateEditProjectAction.ClearTargetEndDate -> {
        _uiState.update { it.copy(targetEndDate = null, showDatePicker = false) }
      }
      is CreateEditProjectAction.SelectPresetColor -> {
        _uiState.update { it.copy(colorHex = action.hex.uppercase()) }
      }
      CreateEditProjectAction.OpenCustomColorDialog -> {
        _uiState.update {
          it.copy(
            showCustomColorDialog = true,
            customColorInput = it.colorHex,
            customColorError = null,
          )
        }
      }
      CreateEditProjectAction.DismissCustomColorDialog -> {
        _uiState.update { it.copy(showCustomColorDialog = false, customColorError = null) }
      }
      is CreateEditProjectAction.UpdateCustomColorHex -> {
        _uiState.update { it.copy(customColorInput = action.value, customColorError = null) }
      }
      CreateEditProjectAction.ConfirmCustomColor -> {
        val normalized = normalizeHexOrNull(_uiState.value.customColorInput)
        if (normalized == null) {
          _uiState.update {
            it.copy(customColorError = UiText.StringResource(R.string.create_project_custom_color_error))
          }
        } else {
          _uiState.update {
            it.copy(
              colorHex = normalized,
              showCustomColorDialog = false,
              customColorError = null,
            )
          }
        }
      }
      is CreateEditProjectAction.CoverPhotoPicked -> {
        pendingCoverBytes = action.bytes
        _uiState.update { it.copy(pendingCoverUriString = action.uriString) }
      }
      CreateEditProjectAction.ClearPickedCoverPhoto -> {
        pendingCoverBytes = null
        _uiState.update { it.copy(pendingCoverUriString = null) }
      }
      CreateEditProjectAction.Submit -> submit()
    }
  }

  private fun loadForEdit(projectId: String) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(isEditMode = true, projectId = projectId, isLoading = true, loadError = null)
      }
      when (val result = projectRepository.getProjectEditable(projectId)) {
        is AppResult.Success -> {
          val editable = result.data
          _uiState.update {
            it.copy(
              isLoading = false,
              name = editable.name,
              description = editable.description.orEmpty(),
              currency = editable.currency,
              colorHex = editable.colorHex.uppercase(),
              existingCoverPhotoKey = editable.coverPhotoKey,
              targetCapitalInput = editable.targetCapital?.stripTrailingZeros()?.toPlainString().orEmpty(),
              targetEndDate = editable.targetEndDate,
              partnerCountInput = editable.partnerCount?.toString().orEmpty(),
            )
          }
          val key = editable.coverPhotoKey
          if (!key.isNullOrBlank()) {
            val signed = projectRepository.getSignedPhotoUrl(projectId, key)
            if (signed is AppResult.Success) {
              _uiState.update { it.copy(existingCoverPhotoUrl = signed.data) }
            }
          }
        }
        is AppResult.Error -> {
          _uiState.update { it.copy(isLoading = false, loadError = result.error.toUiText()) }
        }
      }
    }
  }

  private fun submit() {
    val state = _uiState.value
    if (state.isSaving || state.isLoading) return

    val cleanName = state.name.trim()
    if (cleanName.isEmpty()) {
      _uiState.update { it.copy(nameError = UiText.StringResource(R.string.create_project_name_error)) }
      return
    }

    val rawCapital = state.targetCapitalInput.trim()
    val parsedCapital: BigDecimal? = if (rawCapital.isEmpty()) {
      null
    } else {
      val parsed = MoneyFormatter.parseOrNull(rawCapital)
      if (parsed == null || parsed <= BigDecimal.ZERO) {
        _uiState.update {
          it.copy(targetCapitalError = UiText.StringResource(R.string.create_project_target_capital_error))
        }
        return
      }
      parsed
    }

    val partners: Int? = state.partnerCountInput.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
    if (partners == null || partners < 1) {
      _uiState.update {
        it.copy(partnerCountError = UiText.StringResource(R.string.create_project_partner_count_error))
      }
      return
    }

    val bytesToUpload = pendingCoverBytes
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      if (!state.isEditMode) {
        createNewProject(
          name = cleanName,
          description = state.description.trim().takeIf { it.isNotEmpty() },
          currency = state.currency,
          colorHex = state.colorHex,
          targetCapital = parsedCapital,
          targetEndDate = state.targetEndDate,
          partnerCount = partners,
          pendingBytes = bytesToUpload,
        )
      } else {
        val projectId = state.projectId ?: return@launch
        saveEditedProject(
          projectId = projectId,
          name = cleanName,
          description = state.description.trim(),
          colorHex = state.colorHex,
          targetCapital = parsedCapital,
          targetEndDate = state.targetEndDate,
          partnerCount = partners,
          pendingBytes = bytesToUpload,
        )
      }
    }
  }

  private suspend fun createNewProject(
    name: String,
    description: String?,
    currency: String,
    colorHex: String,
    targetCapital: BigDecimal?,
    targetEndDate: LocalDate?,
    partnerCount: Int,
    pendingBytes: ByteArray?,
  ) {
    val createResult = projectRepository.createProject(
      CreateProjectInput(
        name = name,
        description = description,
        currency = currency,
        colorHex = colorHex,
        targetCapital = targetCapital,
        targetEndDate = targetEndDate,
        partnerCount = partnerCount,
      ),
    )

    when (createResult) {
      is AppResult.Error -> {
        _uiState.update { it.copy(isSaving = false) }
        _events.send(CreateEditProjectEvent.ShowMessage(createResult.error.toUiText()))
      }
      is AppResult.Success -> {
        val newId = createResult.data.id
        if (pendingBytes != null) {
          val uploadRes = projectRepository.uploadCoverPhoto(newId, pendingBytes)
          if (uploadRes is AppResult.Success) {
            projectRepository.updateProject(newId, UpdateProjectInput(coverPhotoKey = uploadRes.data))
          } else {
            _events.send(
              CreateEditProjectEvent.ShowMessage(
                UiText.StringResource(R.string.create_project_cover_upload_failed),
              ),
            )
          }
        }
        _uiState.update { it.copy(isSaving = false) }
        _events.send(CreateEditProjectEvent.NavigateToProject(newId, isNewProject = true))
      }
    }
  }

  private suspend fun saveEditedProject(
    projectId: String,
    name: String,
    description: String,
    colorHex: String,
    targetCapital: BigDecimal?,
    targetEndDate: LocalDate?,
    partnerCount: Int,
    pendingBytes: ByteArray?,
  ) {
    var uploadedKey: String? = null
    if (pendingBytes != null) {
      when (val uploadRes = projectRepository.uploadCoverPhoto(projectId, pendingBytes)) {
        is AppResult.Success -> uploadedKey = uploadRes.data
        is AppResult.Error -> {
          _uiState.update { it.copy(isSaving = false) }
          _events.send(CreateEditProjectEvent.ShowMessage(uploadRes.error.toUiText()))
          return
        }
      }
    }

    val updateRes = projectRepository.updateProject(
      projectId = projectId,
      input = UpdateProjectInput(
        name = name,
        description = description,
        colorHex = colorHex,
        coverPhotoKey = uploadedKey,
        targetCapital = targetCapital,
        targetEndDate = targetEndDate,
        partnerCount = partnerCount,
      ),
    )
    when (updateRes) {
      is AppResult.Success -> {
        _uiState.update { it.copy(isSaving = false) }
        _events.send(CreateEditProjectEvent.NavigateToProject(projectId, isNewProject = false))
      }
      is AppResult.Error -> {
        _uiState.update { it.copy(isSaving = false) }
        _events.send(CreateEditProjectEvent.ShowMessage(updateRes.error.toUiText()))
      }
    }
  }
}
