package ir.iraniyaragh.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CustomerProject
import ir.iraniyaragh.core.model.CustomerProjectsRepository
import ir.iraniyaragh.core.model.ProjectQuantity
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerProjectsState(
    val identity: SessionIdentity? = null,
    val projects: List<CustomerProject>? = null,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val loadError: AppError? = null,
    val actionError: AppError? = null,
    val titleDraft: String = "",
    val savedTitle: String? = null,
    val addedTitle: String? = null,
    val addedProjectId: String? = null,
    val projectChange: ProjectChange? = null,
    val changeCounter: Int = 0,
)

enum class ProjectChange { EDITED, COPIED, REMOVED }

@HiltViewModel
class CustomerProjectsViewModel @Inject constructor(
    private val repository: CustomerProjectsRepository,
    private val cart: CartRepository,
    sessions: SessionManager,
) : ViewModel() {
    val identity = sessions.sessionState
    private val _state = MutableStateFlow(CustomerProjectsState())
    val state = _state.asStateFlow()
    private var activeCall: Job? = null

    init {
        viewModelScope.launch {
            identity.collect { newIdentity ->
                if (_state.value.identity != newIdentity) {
                    activeCall?.cancel()
                    _state.value = CustomerProjectsState(identity = newIdentity)
                    reload()
                }
            }
        }
    }

    fun reload() {
        val session = identity.value ?: return
        val current = _state.value
        if (session != current.identity || current.loading || current.busy) return
        _state.update { it.copy(loading = true, loadError = null, actionError = null) }
        activeCall = viewModelScope.launch {
            val result = repository.projects()
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.copy(projects = result.data, loading = false)
                    is AppResult.Failure -> it.copy(loadError = result.error, loading = false)
                }
            }
        }
    }

    fun clearActionError() {
        _state.update { it.copy(actionError = null) }
    }

    fun onTitle(value: String) {
        if (value.length <= 100) _state.update { it.copy(titleDraft = value, actionError = null) }
    }

    fun saveCart() {
        val session = identity.value ?: return
        val title = _state.value.titleDraft.trim()
        if (title.isBlank()) return
        mutate(
            request = {
                when (val cartResult = cart.get()) {
                    is AppResult.Failure -> AppResult.Failure(cartResult.error)
                    is AppResult.Success -> {
                        if (identity.value != session) AppResult.Failure(AppError(AppErrorKind.UNAUTHORIZED))
                        else if (cartResult.data.lines.isEmpty()) AppResult.Failure(AppError(AppErrorKind.VALIDATION, "CART_EMPTY"))
                        else repository.saveCart(title, cartResult.data.version)
                    }
                }
            },
            apply = { project ->
                copy(projects = listOf(project) + projects.orEmpty().filterNot { it.id == project.id },
                    savedTitle = project.title, titleDraft = "")
            },
        )
    }

    fun addToCart(id: String) {
        val current = _state.value
        if (current.addedProjectId == id) return
        val project = current.projects?.firstOrNull { it.id == id } ?: return
        if (project.items.isEmpty() || project.items.any { it.productSlug == null }) return
        mutate(
            request = { repository.addToCart(project.id, project.version) },
            apply = { copy(addedTitle = project.title, addedProjectId = project.id) },
        )
    }

    fun duplicate(project: CustomerProject, title: String) {
        if (_state.value.projects?.any { it.id == project.id && it.version == project.version } != true) return
        mutate(
            request = { repository.duplicate(project.id, project.version, title) },
            apply = { copy(projects = listOf(it) + projects.orEmpty(), projectChange = ProjectChange.COPIED,
                changeCounter = changeCounter + 1) },
        )
    }

    fun edit(project: CustomerProject, title: String, items: List<ProjectQuantity>) {
        if (_state.value.projects?.any { it.id == project.id && it.version == project.version } != true) return
        mutate(
            request = { repository.edit(project.id, project.version, title, items) },
            apply = { copy(projects = listOf(it) + projects.orEmpty().filterNot { row -> row.id == project.id },
                projectChange = ProjectChange.EDITED, changeCounter = changeCounter + 1) },
        )
    }

    fun remove(project: CustomerProject) {
        if (_state.value.projects?.any { it.id == project.id && it.version == project.version } != true) return
        mutate(
            request = { repository.remove(project.id, project.version) },
            apply = { copy(projects = projects.orEmpty().filterNot { it.id == project.id },
                projectChange = ProjectChange.REMOVED, changeCounter = changeCounter + 1) },
        )
    }

    private fun <T> mutate(
        request: suspend () -> AppResult<T>,
        apply: CustomerProjectsState.(T) -> CustomerProjectsState,
    ) {
        val session = identity.value ?: return
        val current = _state.value
        if (current.identity != session || current.loading || current.busy || current.projects == null) return
        _state.update { it.copy(busy = true, actionError = null, savedTitle = null, addedTitle = null, addedProjectId = null, projectChange = null) }
        activeCall = viewModelScope.launch {
            val result = request()
            if (identity.value != session) return@launch
            _state.update {
                when (result) {
                    is AppResult.Success -> it.apply(result.data).copy(busy = false)
                    is AppResult.Failure -> it.copy(busy = false, actionError = result.error)
                }
            }
        }
    }
}
