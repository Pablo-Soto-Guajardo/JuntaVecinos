package cl.duoc.juntazaror.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.juntazaror.data.model.PronosticoClima
import cl.duoc.juntazaror.data.model.PronosticoDia
import cl.duoc.juntazaror.data.repository.ClimaRepository
import com.google.gson.JsonParseException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate

/** Estados posibles de la consulta a la API externa (la UI usa un "when" sobre ellos). */
sealed class ClimaUiState {
    data object Cargando : ClimaUiState()
    data class Exito(val pronostico: PronosticoClima) : ClimaUiState()
    data class Error(val mensaje: String) : ClimaUiState()
}

/**
 * ViewModel de la API externa de clima.
 * Captura cada tipo de excepción por separado (try-catch) y la convierte en un mensaje claro.
 * Si Open-Meteo falla, solo esta tarjeta muestra el error: el resto de la app sigue funcionando.
 */
class ClimaViewModel(
    private val repository: ClimaRepository = ClimaRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<ClimaUiState>(ClimaUiState.Cargando)
    val estado: StateFlow<ClimaUiState> = _estado

    init {
        cargarPronostico()
    }

    fun cargarPronostico() {
        viewModelScope.launch {
            _estado.value = ClimaUiState.Cargando
            _estado.value = try {
                ClimaUiState.Exito(repository.obtenerPronostico())
            } catch (e: IOException) {
                // Sin internet, DNS o tiempo de espera agotado
                ClimaUiState.Error(MENSAJE_SIN_CONEXION)
            } catch (e: HttpException) {
                // Open-Meteo respondió con un código de error (4xx / 5xx)
                ClimaUiState.Error("El servicio del clima respondió con un error (${e.code()}).")
            } catch (e: JsonParseException) {
                // La respuesta no tiene el formato esperado
                ClimaUiState.Error("No se pudo leer el pronóstico recibido.")
            } catch (e: Exception) {
                ClimaUiState.Error("No se pudo obtener el pronóstico del tiempo.")
            }
        }
    }

    /** Pronóstico para la fecha elegida en el formulario de reserva (null si no hay datos). */
    fun pronosticoPara(fecha: LocalDate?): PronosticoDia? =
        (_estado.value as? ClimaUiState.Exito)?.pronostico?.paraFecha(fecha)

    companion object {
        const val MENSAJE_SIN_CONEXION = "Sin conexión con el servicio del clima (Open-Meteo)."
    }
}
