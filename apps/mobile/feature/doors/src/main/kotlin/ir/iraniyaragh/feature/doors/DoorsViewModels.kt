package ir.iraniyaragh.feature.doors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.DoorAttachmentDownload
import ir.iraniyaragh.core.model.DoorCatalogView
import ir.iraniyaragh.core.model.DoorHole
import ir.iraniyaragh.core.model.DoorItem
import ir.iraniyaragh.core.model.DoorManufacturing
import ir.iraniyaragh.core.model.DoorOrderDetail
import ir.iraniyaragh.core.model.DoorQuotePreview
import ir.iraniyaragh.core.model.DoorRepository
import ir.iraniyaragh.core.model.DoorSelection
import ir.iraniyaragh.core.model.PaymentHandoffLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DoorDesignerUiState(
    val visibility: Boolean? = null,
    val catalog: DoorCatalogView? = null,
    val modelId: String = "",
    val width: String = "",
    val height: String = "",
    val quantity: String = "1",
    val notes: String = "",
    val selections: Map<String, String> = emptyMap(),
    val profileColor: String = "",
    val handleModel: String = "",
    val handleSide: String = "",
    val hingeSide: String = "",
    val drillingMode: String = "",
    val quote: DoorQuotePreview? = null,
    val isLoading: Boolean = false,
    val isActing: Boolean = false,
    val error: AppError? = null,
    val errorLabelKey: Int? = null,
    val messageKey: Int? = null,
    val createdOrderId: String? = null,
)

@HiltViewModel
class DoorDesignerViewModel @Inject constructor(
    private val repository: DoorRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(DoorDesignerUiState())
    val state: StateFlow<DoorDesignerUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, errorLabelKey = null) }
            when (val result = repository.visibility()) {
                is AppResult.Success -> _state.update { it.copy(visibility = result.data) }
                is AppResult.Failure -> _state.update { it.copy(error = result.error) }
            }
            when (val result = repository.catalog()) {
                is AppResult.Success -> _state.update {
                    val first = result.data.models.firstOrNull()?.id.orEmpty()
                    it.copy(
                        catalog = result.data,
                        modelId = it.modelId.ifBlank { first },
                        selections = it.selections.ifEmpty { defaultSelections(result.data, first) },
                        isLoading = false,
                    )
                }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun selectModel(id: String) {
        _state.update { it.copy(modelId = id, selections = defaultSelections(it.catalog, id), quote = null) }
    }

    fun setWidth(value: String) = _state.update { it.copy(width = value, quote = null) }

    fun setHeight(value: String) = _state.update { it.copy(height = value, quote = null) }

    fun setQuantity(value: String) = _state.update { it.copy(quantity = value, quote = null) }

    fun setNotes(value: String) = _state.update { it.copy(notes = value, quote = null) }

    fun selectMaterial(slot: String, materialId: String) = _state.update {
        it.copy(selections = it.selections + (slot to materialId), quote = null)
    }

    fun setProfileColor(value: String) = _state.update { it.copy(profileColor = value, quote = null) }

    fun setHandleModel(value: String) = _state.update { it.copy(handleModel = value, quote = null) }

    fun setHandleSide(value: String) = _state.update { it.copy(handleSide = value, quote = null) }

    fun setHingeSide(value: String) = _state.update { it.copy(hingeSide = value, quote = null) }

    fun setDrillingMode(value: String) = _state.update { it.copy(drillingMode = value, quote = null) }

    fun preview() {
        val item = buildItem(_state.value)
        if (item == null) {
            rejectFields()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null, errorLabelKey = null) }
            when (val result = repository.preview(listOf(item))) {
                is AppResult.Success -> _state.update { it.copy(quote = result.data, isActing = false) }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun create() {
        val item = buildItem(_state.value)
        if (item == null) {
            rejectFields()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null, errorLabelKey = null) }
            when (val result = repository.create(listOf(item))) {
                is AppResult.Success -> _state.update {
                    it.copy(isActing = false, createdOrderId = result.data.id, messageKey = R.string.doors_order_created)
                }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun createDraft() {
        val item = buildItem(_state.value)
        if (item == null) {
            rejectFields()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null, errorLabelKey = null) }
            when (val result = repository.createDraft(listOf(item))) {
                is AppResult.Success -> _state.update {
                    it.copy(isActing = false, createdOrderId = result.data.id, messageKey = R.string.doors_draft_created)
                }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null, errorLabelKey = null) }
    }

    fun dismissMessage() {
        _state.update { it.copy(messageKey = null) }
    }

    private fun rejectFields() {
        _state.update {
            it.copy(
                error = AppError(AppErrorKind.VALIDATION),
                errorLabelKey = R.string.doors_validation_fields,
            )
        }
    }

    private fun buildItem(state: DoorDesignerUiState): DoorItem? {
        val model = state.catalog?.models?.firstOrNull { it.id == state.modelId } ?: return null
        val width = state.width.toIntOrNull() ?: return null
        val height = state.height.toIntOrNull() ?: return null
        val quantity = state.quantity.toIntOrNull() ?: return null
        if (width < model.technical?.minWidthMm ?: 1) return null
        if (width > (model.technical?.maxWidthMm ?: Int.MAX_VALUE)) return null
        if (height < (model.technical?.minHeightMm ?: 1)) return null
        if (height > (model.technical?.maxHeightMm ?: Int.MAX_VALUE)) return null
        if (quantity !in 1..1000) return null
        val selections = model.slots.mapNotNull { slot ->
            val materialId = state.selections[slot.key]
            if (slot.required && materialId.isNullOrBlank()) return null
            materialId?.takeIf { it.isNotBlank() }?.let { DoorSelection(slot.key, it) }
        }
        val manufacturing = if (
            state.profileColor.isBlank() &&
            state.handleModel.isBlank() &&
            state.handleSide.isBlank() &&
            state.hingeSide.isBlank() &&
            state.drillingMode.isBlank()
        ) {
            null
        } else {
            DoorManufacturing(
                profileColor = state.profileColor,
                handleModel = state.handleModel.takeIf { it.isNotBlank() },
                handleSide = state.handleSide,
                hingeSide = state.hingeSide,
                drillingMode = state.drillingMode,
                holes = emptyList<DoorHole>(),
            )
        }
        return DoorItem(
            modelId = model.id,
            widthMm = width,
            heightMm = height,
            quantity = quantity,
            selections = selections,
            manufacturing = manufacturing,
            notes = state.notes,
        )
    }

    private fun defaultSelections(catalog: DoorCatalogView?, modelId: String): Map<String, String> {
        val model = catalog?.models?.firstOrNull { it.id == modelId } ?: return emptyMap()
        return model.slots.mapNotNull { slot ->
            val material = catalog.materials.firstOrNull { it.id in slot.materialIds }
            material?.id?.let { slot.key to it }
        }.toMap()
    }
}

data class DoorOrdersUiState(
    val items: List<DoorOrderDetail> = emptyList(),
    val detail: DoorOrderDetail? = null,
    val message: String = "",
    val isLoading: Boolean = false,
    val isActing: Boolean = false,
    val isUploadingAttachment: Boolean = false,
    val downloadingAttachmentId: String? = null,
    val attachmentDownload: DoorAttachmentDownload? = null,
    val error: AppError? = null,
    val errorLabelKey: Int? = null,
    val noticeKey: Int? = null,
)

@HiltViewModel
class DoorOrdersViewModel @Inject constructor(
    private val repository: DoorRepository,
    private val paymentHandoff: PaymentHandoffLauncher,
) : ViewModel() {
    private val _state = MutableStateFlow(DoorOrdersUiState())
    val state: StateFlow<DoorOrdersUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, errorLabelKey = null) }
            when (val result = repository.list()) {
                is AppResult.Success -> _state.update { it.copy(items = result.data, isLoading = false) }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun loadDetail(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, errorLabelKey = null) }
            when (val result = repository.detail(id)) {
                is AppResult.Success -> _state.update {
                    it.copy(detail = result.data, isLoading = false, message = "")
                }
                is AppResult.Failure -> _state.update { it.copy(isLoading = false, error = result.error) }
            }
        }
    }

    fun setMessage(value: String) {
        _state.update { it.copy(message = value) }
    }

    fun draft(id: String, version: Int, items: List<DoorItem>) = runCommand {
        repository.editDraft(id, version, items)
    }

    fun submit(id: String, version: Int) = runCommand { repository.submit(id, version) }

    fun accept(id: String, version: Int) = runCommand { repository.accept(id, version) }

    fun cancel(id: String, version: Int, reason: String) = runCommand {
        repository.cancel(id, version, reason)
    }

    fun sendMessage(id: String) {
        val text = _state.value.message
        if (text.isBlank()) {
            _state.update {
                it.copy(
                    error = AppError(AppErrorKind.VALIDATION),
                    errorLabelKey = R.string.doors_message_required,
                )
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null, errorLabelKey = null) }
            when (val result = repository.message(id, text)) {
                is AppResult.Success -> _state.update { it.copy(detail = result.data, isActing = false, message = "") }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun uploadAttachment(id: String, fileName: String, mime: String, bytes: ByteArray) {
        viewModelScope.launch {
            _state.update { it.copy(isUploadingAttachment = true, error = null, errorLabelKey = null) }
            when (val result = repository.uploadAttachment(id, fileName, mime, bytes)) {
                is AppResult.Success -> {
                    val refreshed = repository.detail(id)
                    _state.update { state ->
                        state.copy(
                            isUploadingAttachment = false,
                            detail = (refreshed as? AppResult.Success)?.data ?: state.detail?.let { detail ->
                                detail.copy(attachments = (detail.attachments + result.data).distinctBy { it.id })
                            },
                            noticeKey = R.string.doors_attachment_uploaded,
                            error = (refreshed as? AppResult.Failure)?.error,
                        )
                    }
                }
                is AppResult.Failure -> _state.update { it.copy(isUploadingAttachment = false, error = result.error) }
            }
        }
    }

    fun downloadAttachment(id: String, attachmentId: String, fallbackName: String) {
        viewModelScope.launch {
            _state.update { it.copy(downloadingAttachmentId = attachmentId, error = null, errorLabelKey = null) }
            when (val result = repository.downloadAttachment(id, attachmentId, fallbackName)) {
                is AppResult.Success -> _state.update {
                    it.copy(downloadingAttachmentId = null, attachmentDownload = result.data)
                }
                is AppResult.Failure -> _state.update { it.copy(downloadingAttachmentId = null, error = result.error) }
            }
        }
    }

    fun consumeAttachmentDownload() {
        _state.update { it.copy(attachmentDownload = null) }
    }

    fun pay(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null, errorLabelKey = null) }
            when (val result = repository.initiatePayment(id)) {
                is AppResult.Success -> {
                    val handoff = paymentHandoff.launch(result.data.redirectUrl)
                    _state.update {
                        it.copy(
                            isActing = false,
                            noticeKey = when (handoff) {
                                is AppResult.Success -> R.string.doors_payment_notice
                                is AppResult.Failure -> R.string.doors_payment_open_failed
                            },
                            error = when (handoff) {
                                is AppResult.Success -> null
                                is AppResult.Failure -> handoff.error
                            },
                        )
                    }
                }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null, errorLabelKey = null) }
    }

    fun dismissNotice() {
        _state.update { it.copy(noticeKey = null) }
    }

    private fun runCommand(call: suspend () -> AppResult<DoorOrderDetail>) {
        viewModelScope.launch {
            _state.update { it.copy(isActing = true, error = null, errorLabelKey = null) }
            when (val result = call()) {
                is AppResult.Success -> _state.update { it.copy(detail = result.data, isActing = false) }
                is AppResult.Failure -> _state.update { it.copy(isActing = false, error = result.error) }
            }
        }
    }
}
