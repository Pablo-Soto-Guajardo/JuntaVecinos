package cl.duoc.juntazaror.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.juntazaror.ui.components.BotonCarga
import cl.duoc.juntazaror.ui.components.CampoTextoValidado
import cl.duoc.juntazaror.ui.components.MensajeError
import cl.duoc.juntazaror.ui.components.MensajeExito
import cl.duoc.juntazaror.ui.components.PantallaConBarra
import cl.duoc.juntazaror.viewmodel.AuthViewModel
import cl.duoc.juntazaror.viewmodel.MainViewModel

/**
 * Recuperación de contraseña: el vecino demuestra quién es con su correo y su RUT
 * y define una nueva contraseña. Toda la validación está en AuthViewModel + Validaciones.
 */
@Composable
fun RecuperarClaveScreen(authViewModel: AuthViewModel, mainViewModel: MainViewModel) {
    val estado by authViewModel.recuperar.collectAsState()
    val foco = LocalFocusManager.current
    val volver = {
        authViewModel.limpiarRecuperar()
        mainViewModel.navigateBack()
    }

    PantallaConBarra(titulo = "Recuperar contraseña", onVolver = volver) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Ingresa el correo y el RUT con que te registraste. Si coinciden, podrás crear una nueva contraseña.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                CampoTextoValidado(
                    valor = estado.correo,
                    onValorChange = authViewModel::onRecuperarCorreoChange,
                    etiqueta = "Correo electrónico",
                    icono = Icons.Filled.Email,
                    error = estado.errores.correo,
                    tipoTeclado = KeyboardType.Email
                )
                CampoTextoValidado(
                    valor = estado.rut,
                    onValorChange = authViewModel::onRecuperarRutChange,
                    etiqueta = "RUT",
                    icono = Icons.Filled.Badge,
                    error = estado.errores.rut,
                    textoAyuda = "Ej: 12.345.678-5"
                )
                CampoTextoValidado(
                    valor = estado.clave,
                    onValorChange = authViewModel::onRecuperarClaveChange,
                    etiqueta = "Nueva contraseña",
                    icono = Icons.Filled.Lock,
                    error = estado.errores.clave,
                    tipoTeclado = KeyboardType.Password,
                    esClave = true,
                    textoAyuda = "Mínimo 6 caracteres, con letras y números"
                )
                CampoTextoValidado(
                    valor = estado.confirmarClave,
                    onValorChange = authViewModel::onRecuperarConfirmarChange,
                    etiqueta = "Repetir nueva contraseña",
                    icono = Icons.Outlined.Lock,
                    error = estado.errores.confirmarClave,
                    tipoTeclado = KeyboardType.Password,
                    accionIme = ImeAction.Done,
                    esClave = true
                )

                MensajeError(estado.errorGeneral, modifier = Modifier.padding(top = 8.dp))
                MensajeExito(estado.mensajeExito, modifier = Modifier.padding(top = 8.dp))

                if (estado.mensajeExito == null) {
                    BotonCarga(
                        texto = "Cambiar contraseña",
                        cargando = estado.cargando,
                        onClick = {
                            foco.clearFocus()
                            authViewModel.recuperarClave()
                        },
                        icono = Icons.Filled.LockReset,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else {
                    FilledTonalButton(onClick = volver, modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                        Text("  Volver a iniciar sesión")
                    }
                }
            }
        }
    }
}
