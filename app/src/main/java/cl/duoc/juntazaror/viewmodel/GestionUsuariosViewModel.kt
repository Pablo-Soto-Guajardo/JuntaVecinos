package cl.duoc.juntazaror.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.juntazaror.data.local.AppDatabase
import cl.duoc.juntazaror.data.local.SesionDataStore
import cl.duoc.juntazaror.data.model.Rol
import cl.duoc.juntazaror.data.model.Usuario
import cl.duoc.juntazaror.data.remote.ErroresApi
import cl.duoc.juntazaror.data.repository.SesionRepository
import cl.duoc.juntazaror.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de la pantalla del ADMINISTRADOR: lista los usuarios (GET /usuarios)
 * y les cambia el rol (PUT /usuarios/{id}/rol).
 * El servidor vuelve a revisar el rol del token: si otro rol llegara aquí, respondería 403.
 */
class GestionUsuariosViewModel(application: Application) : AndroidViewModel(application) {

    private val baseDeDatos = AppDatabase.obtener(application)
    private val usuarioRepository = UsuarioRepository(baseDeDatos.usuarioDao())
    private val sesionRepository = SesionRepository(SesionDataStore(application))

    private val _usuarios = MutableStateFlow<List<Usuario>>(emptyList())
    val usuarios: StateFlow<List<Usuario>> = _usuarios

    private val _miId = MutableStateFlow<Long?>(null)
    val miId: StateFlow<Long?> = _miId

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    init {
        cargarUsuarios()
    }

    fun cargarUsuarios() {
        viewModelScope.launch {
            _cargando.value = true
            _error.value = null
            _miId.value = sesionRepository.obtenerUsuarioId()
            try {
                _usuarios.value = usuarioRepository.listarUsuarios(sesionRepository.obtenerAuthHeader())
            } catch (e: Exception) {
                _error.value = ErroresApi.mensaje(e)
            }
            _cargando.value = false
        }
    }

    fun cambiarRol(usuario: Usuario, nuevoRol: Rol) {
        if (usuario.rol == nuevoRol || usuario.id == _miId.value) return
        viewModelScope.launch {
            _error.value = null
            try {
                val actualizado = usuarioRepository.cambiarRol(usuario, nuevoRol, sesionRepository.obtenerAuthHeader())
                _usuarios.update { lista -> lista.map { if (it.id == actualizado.id) actualizado else it } }
                _mensaje.value = "${actualizado.nombre} ahora es ${actualizado.rol.etiqueta}"
            } catch (e: Exception) {
                _error.value = ErroresApi.mensaje(e)
            }
        }
    }

    fun limpiarMensaje() {
        _mensaje.value = null
    }
}
