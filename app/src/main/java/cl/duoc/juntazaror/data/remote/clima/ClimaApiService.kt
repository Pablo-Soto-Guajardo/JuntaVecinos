package cl.duoc.juntazaror.data.remote.clima

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API EXTERNA PÚBLICA: Open-Meteo (https://open-meteo.com), pronóstico del tiempo.
 * - Es gratuita y no necesita clave (API key) ni token.
 * - NO pasa por nuestro api-gateway ni usa JWT: es un servicio de terceros en Internet.
 *
 * Ejemplo de la petición que arma Retrofit:
 * https://api.open-meteo.com/v1/forecast?latitude=-33.49&longitude=-70.71
 *   &current=temperature_2m,weather_code
 *   &daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max
 *   &timezone=America/Santiago&forecast_days=16
 */
interface ClimaApiService {

    @GET("v1/forecast")
    suspend fun getPronostico(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variablesActuales: String,
        @Query("daily") variablesDiarias: String,
        @Query("timezone") zonaHoraria: String,
        @Query("forecast_days") dias: Int
    ): PronosticoDto
}
