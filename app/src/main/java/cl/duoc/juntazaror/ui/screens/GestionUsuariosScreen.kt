package cl.duoc.juntazaror.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.juntazaror.data.model.Rol
import cl.duoc.juntazaror.data.model.Usuario
import cl.duoc.juntazaror.ui.components.EstadoVacio
import cl.duoc.juntazaror.ui.components.MensajeError
import cl.duoc.juntazaror.ui.components.MensajeExito
import cl.duoc.juntazaror.ui.components.PantallaConBarra
import cl.duoc.juntazaror.ui.components.SelectorDesplegable
import cl.duoc.juntazaror.viewmodel.GestionUsuariosViewModel
import cl.duoc.juntazaror.viewmodel.MainViewModel
import kotlinx.coroutines.delay

/** Pantalla del ADMINISTRADOR: ve a todos los usuarios y asigna sus roles. */
@Composable
fun GestionUsuariosScreen(viewModel: GestionUsuariosViewModel, mainViewModel: MainViewModel) {
    val usuarios by viewModel.usuarios.collectAsState()
    val miId by viewModel.miId.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val error by viewModel.error.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()

    // El mensaje de éxito se oculta solo después de 3 segundos
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            delay(3000)
            viewModel.limpiarMensaje()
        }
    }

    PantallaConBarra(
        titulo = "Gestión de usuarios",
        subtitulo = "Solo administrador",
        onVolver = { mainViewModel.navigateBack() },
        acciones = {
            IconButton(onClick = viewModel::cargarUsuarios) {
                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar lista")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                cargando && usuarios.isEmpty() -> CircularProgressIndicator(Modifier.padding(32.dp))
                usuarios.isEmpty() && error == null -> EstadoVacio(
                    icono = Icons.Filled.Groups,
                    titulo = "Sin usuarios",
                    descripcion = "Aún no hay usuarios registrados"
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MensajeError(error)
                        MensajeExito(mensaje)
                    }
                    items(usuarios, key = { it.id }) { usuario ->
                        TarjetaUsuario(
                            usuario = usuario,
                            esUnoMismo = usuario.id == miId,
                            onCambiarRol = { rol -> viewModel.cambiarRol(usuario, rol) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaUsuario(
    usuario: Usuario,
    esUnoMismo: Boolean,
    onCambiarRol: (Rol) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(usuario.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${usuario.correo} · ${usuario.rut}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (esUnoMismo) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                        Text("Tú", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
            SelectorDesplegable(
                etiqueta = "Rol",
                opciones = Rol.entries,
                seleccion = usuario.rol,
                textoOpcion = { it.etiqueta },
                onSeleccion = onCambiarRol,
                icono = Icons.Filled.AdminPanelSettings,
                error = null,
                // No puedes quitarte a ti mismo el rol de administrador
                opcionHabilitada = { !esUnoMismo },
                textoAyuda = if (esUnoMismo) "No puedes cambiar tu propio rol" else null
            )
        }
    }
}
