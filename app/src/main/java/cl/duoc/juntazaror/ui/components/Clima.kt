package cl.duoc.juntazaror.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.juntazaror.data.model.CondicionClima
import cl.duoc.juntazaror.data.model.Dependencia
import cl.duoc.juntazaror.data.model.PronosticoDia
import cl.duoc.juntazaror.viewmodel.ClimaUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val FORMATO_DIA = DateTimeFormatter.ofPattern("EEE d", Locale.forLanguageTag("es-CL"))

/** Ícono de Material para cada condición del tiempo. */
fun CondicionClima.icono(): ImageVector = when (this) {
    CondicionClima.Despejado -> Icons.Filled.WbSunny
    CondicionClima.Nublado, CondicionClima.Niebla -> Icons.Filled.Cloud
    CondicionClima.Llovizna -> Icons.Filled.Grain
    CondicionClima.Lluvia -> Icons.Filled.Umbrella
    CondicionClima.Nieve -> Icons.Filled.AcUnit
    CondicionClima.Tormenta -> Icons.Filled.Thunderstorm
    else -> Icons.Filled.QuestionMark
}

private fun Double?.grados(): String = if (this == null) "--°" else "${roundToInt()}°"

private fun etiquetaDia(fecha: LocalDate): String =
    if (fecha == LocalDate.now()) "Hoy" else fecha.format(FORMATO_DIA).replaceFirstChar { it.uppercase() }

/**
 * Tarjeta de la pantalla de Inicio con los datos de la API externa (Open-Meteo):
 * clima actual de Cerrillos y el pronóstico de los próximos 7 días en una fila deslizable.
 */
@Composable
fun TarjetaClima(estado: ClimaUiState, onReintentar: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Clima en Cerrillos", style = MaterialTheme.typography.titleMedium)

            // Transición suave entre cargando / error / datos
            AnimatedContent(
                targetState = estado,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "estado_clima"
            ) { actual ->
                when (actual) {
                    ClimaUiState.Cargando -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                        Text("  Consultando el pronóstico…", style = MaterialTheme.typography.bodyMedium)
                    }

                    is ClimaUiState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            "  ${actual.mensaje}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onReintentar) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Reintentar")
                        }
                    }

                    is ClimaUiState.Exito -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        actual.pronostico.actual?.let { ahora ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    ahora.condicion.icono(),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        ahora.temperatura.grados(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Ahora · ${ahora.condicion.descripcion}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(actual.pronostico.dias.take(7), key = { it.fecha.toEpochDay() }) { dia ->
                                DiaPronostico(dia)
                            }
                        }
                        Text(
                            "Fuente: Open-Meteo (API pública)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaPronostico(dia: PronosticoDia) {
    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(etiquetaDia(dia.fecha), style = MaterialTheme.typography.labelMedium)
            Icon(dia.condicion.icono(), contentDescription = dia.condicion.descripcion, tint = MaterialTheme.colorScheme.primary)
            Text("${dia.maxima.grados()} / ${dia.minima.grados()}", style = MaterialTheme.typography.labelMedium)
            dia.probabilidadLluvia?.let {
                Text("$it% lluvia", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Pronóstico para la fecha elegida en el formulario de reserva.
 * Usa POLIMORFISMO: condicion.recomendacion(dependencia) entrega un consejo distinto
 * según el tipo de clima, sin que esta pantalla tenga que preguntar cuál es.
 */
@Composable
fun TarjetaPronosticoReserva(
    estado: ClimaUiState,
    fecha: LocalDate,
    pronostico: PronosticoDia?,
    dependencia: Dependencia?,
    modifier: Modifier = Modifier
) {
    val adverso = pronostico != null && !pronostico.condicion.aptoParaExterior
    Surface(
        color = if (adverso) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(pronostico?.condicion?.icono() ?: Icons.Filled.Cloud, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when {
                    pronostico != null -> {
                        Text(
                            "Pronóstico ${etiquetaDia(fecha).lowercase()}: ${pronostico.condicion.descripcion}, " +
                                "${pronostico.maxima.grados()} / ${pronostico.minima.grados()}" +
                                (pronostico.probabilidadLluvia?.let { " · $it% lluvia" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(pronostico.condicion.recomendacion(dependencia), style = MaterialTheme.typography.bodySmall)
                    }
                    estado is ClimaUiState.Error -> Text(estado.mensaje, style = MaterialTheme.typography.bodySmall)
                    estado is ClimaUiState.Cargando -> Text("Consultando el pronóstico…", style = MaterialTheme.typography.bodySmall)
                    else -> Text(
                        "El pronóstico se publica con hasta 16 días de anticipación.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
