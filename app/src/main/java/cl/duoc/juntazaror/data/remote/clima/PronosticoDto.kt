package cl.duoc.juntazaror.data.remote.clima

import cl.duoc.juntazaror.data.model.ClimaActual
import cl.duoc.juntazaror.data.model.CondicionClima
import cl.duoc.juntazaror.data.model.PronosticoClima
import cl.duoc.juntazaror.data.model.PronosticoDia
import com.google.gson.annotations.SerializedName
import java.time.LocalDate

/**
 * JSON que responde Open-Meteo. @SerializedName conecta el nombre del JSON (inglés)
 * con nuestro nombre en español. Todo es nullable porque es un servicio externo:
 * si falta un campo, la app no se cae.
 */
data class PronosticoDto(
    val timezone: String? = null,
    val current: ClimaActualDto? = null,
    val daily: ClimaDiarioDto? = null
)

data class ClimaActualDto(
    val time: String? = null,
    @SerializedName("temperature_2m") val temperatura: Double? = null,
    @SerializedName("weather_code") val codigo: Int? = null
)

/** Open-Meteo entrega listas paralelas: la posición i de cada lista corresponde al día time[i]. */
data class ClimaDiarioDto(
    val time: List<String>? = null,
    @SerializedName("weather_code") val codigos: List<Int?>? = null,
    @SerializedName("temperature_2m_max") val maximas: List<Double?>? = null,
    @SerializedName("temperature_2m_min") val minimas: List<Double?>? = null,
    @SerializedName("precipitation_probability_max") val probabilidadLluvia: List<Int?>? = null
)

/** Convierte el JSON externo en los modelos de la app (así la UI no depende del formato de Open-Meteo). */
fun PronosticoDto.aPronosticoClima(): PronosticoClima {
    val actual = current?.temperatura?.let { temp ->
        ClimaActual(temperatura = temp, condicion = CondicionClima.desdeCodigoWmo(current.codigo))
    }
    val fechas = daily?.time.orEmpty()
    val dias = fechas.mapIndexedNotNull { i, textoFecha ->
        val fecha = runCatching { LocalDate.parse(textoFecha) }.getOrNull() ?: return@mapIndexedNotNull null
        PronosticoDia(
            fecha = fecha,
            condicion = CondicionClima.desdeCodigoWmo(daily?.codigos?.getOrNull(i)),
            maxima = daily?.maximas?.getOrNull(i),
            minima = daily?.minimas?.getOrNull(i),
            probabilidadLluvia = daily?.probabilidadLluvia?.getOrNull(i)
        )
    }
    return PronosticoClima(actual = actual, dias = dias)
}
