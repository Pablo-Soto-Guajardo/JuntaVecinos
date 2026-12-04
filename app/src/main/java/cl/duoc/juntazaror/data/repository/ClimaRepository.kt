package cl.duoc.juntazaror.data.repository

import cl.duoc.juntazaror.data.model.PronosticoClima
import cl.duoc.juntazaror.data.remote.clima.ClimaApiService
import cl.duoc.juntazaror.data.remote.clima.ClimaRetrofitInstance
import cl.duoc.juntazaror.data.remote.clima.aPronosticoClima

/**
 * Repositorio de la API EXTERNA (Open-Meteo).
 * No usa Room ni nuestros microservicios: el clima no se guarda, se consulta cada vez,
 * así no se mezcla con los datos locales ni con los de la junta.
 * La API se recibe por parámetro para reemplazarla por un mock en las pruebas.
 */
open class ClimaRepository(
    private val api: ClimaApiService = ClimaRetrofitInstance.api
) {

    open suspend fun obtenerPronostico(): PronosticoClima =
        api.getPronostico(
            latitud = LATITUD_CERRILLOS,
            longitud = LONGITUD_CERRILLOS,
            variablesActuales = VARIABLES_ACTUALES,
            variablesDiarias = VARIABLES_DIARIAS,
            zonaHoraria = ZONA_HORARIA,
            dias = DIAS_PRONOSTICO
        ).aPronosticoClima()

    companion object {
        // Sede de la junta: Los Jazmines 425, Cerrillos (coordenadas aproximadas)
        const val LATITUD_CERRILLOS = -33.49
        const val LONGITUD_CERRILLOS = -70.71
        const val VARIABLES_ACTUALES = "temperature_2m,weather_code"
        const val VARIABLES_DIARIAS =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
        const val ZONA_HORARIA = "America/Santiago"
        /** Open-Meteo entrega como máximo 16 días de pronóstico. */
        const val DIAS_PRONOSTICO = 16
    }
}
