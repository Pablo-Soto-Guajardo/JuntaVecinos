package cl.duoc.juntazaror.data.remote.clima

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Segunda instancia de Retrofit, SOLO para la API externa de Open-Meteo.
 * Se separa de RetrofitInstance (nuestro backend) porque:
 *  - tiene otra dirección base (Internet, HTTPS) en vez del api-gateway local (puerto 9090);
 *  - no lleva token JWT;
 *  - si la API externa falla, los microservicios propios siguen funcionando igual.
 */
object ClimaRetrofitInstance {

    const val BASE_URL = "https://api.open-meteo.com/"

    val api: ClimaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApiService::class.java)
    }
}
