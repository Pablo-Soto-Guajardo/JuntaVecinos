package cl.duoc.juntazaror.repository

import cl.duoc.juntazaror.data.model.CondicionClima
import cl.duoc.juntazaror.data.remote.clima.ClimaActualDto
import cl.duoc.juntazaror.data.remote.clima.ClimaApiService
import cl.duoc.juntazaror.data.remote.clima.ClimaDiarioDto
import cl.duoc.juntazaror.data.remote.clima.PronosticoDto
import cl.duoc.juntazaror.data.repository.ClimaRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.time.LocalDate

/**
 * Pruebas del repositorio de la API EXTERNA.
 * Se "mockea" ClimaApiService: la prueba no usa internet y siempre da el mismo resultado.
 */
class ClimaRepositoryTest : StringSpec({

    /** Respuesta falsa con la misma forma del JSON real de Open-Meteo. */
    val respuestaOpenMeteo = PronosticoDto(
        timezone = "America/Santiago",
        current = ClimaActualDto(time = "2026-12-10T12:00", temperatura = 24.6, codigo = 0),
        daily = ClimaDiarioDto(
            time = listOf("2026-12-10", "2026-12-11"),
            codigos = listOf(0, 63),
            maximas = listOf(29.1, 21.0),
            minimas = listOf(12.4, 11.0),
            probabilidadLluvia = listOf(0, 85)
        )
    )

    "obtenerPronostico() pide el clima de Cerrillos y convierte el JSON a modelos de la app" {
        val api = mockk<ClimaApiService>()
        coEvery { api.getPronostico(any(), any(), any(), any(), any(), any()) } returns respuestaOpenMeteo
        val repo = ClimaRepository(api)

        runTest {
            val pronostico = repo.obtenerPronostico()

            pronostico.actual?.temperatura shouldBe 24.6
            pronostico.actual?.condicion shouldBe CondicionClima.Despejado
            pronostico.dias shouldHaveSize 2
            pronostico.dias[1].fecha shouldBe LocalDate.of(2026, 12, 11)
            pronostico.dias[1].condicion shouldBe CondicionClima.Lluvia
            pronostico.dias[1].probabilidadLluvia shouldBe 85
            coVerify {
                api.getPronostico(
                    ClimaRepository.LATITUD_CERRILLOS, ClimaRepository.LONGITUD_CERRILLOS,
                    ClimaRepository.VARIABLES_ACTUALES, ClimaRepository.VARIABLES_DIARIAS,
                    "America/Santiago", 16
                )
            }
        }
    }

    "si al JSON le faltan datos se usan valores seguros en vez de fallar" {
        val api = mockk<ClimaApiService>()
        coEvery { api.getPronostico(any(), any(), any(), any(), any(), any()) } returns PronosticoDto(
            current = null,
            daily = ClimaDiarioDto(time = listOf("2026-12-10", "fecha-mala"), codigos = null)
        )
        val repo = ClimaRepository(api)

        runTest {
            val pronostico = repo.obtenerPronostico()
            pronostico.actual.shouldBeNull()
            pronostico.dias shouldHaveSize 1                     // la fecha mala se descarta
            pronostico.dias[0].condicion shouldBe CondicionClima.SinDatos
            pronostico.dias[0].maxima.shouldBeNull()
        }
    }

    "sin internet la excepción llega al ViewModel" {
        val api = mockk<ClimaApiService>()
        coEvery { api.getPronostico(any(), any(), any(), any(), any(), any()) } throws IOException("Sin conexión")
        val repo = ClimaRepository(api)

        runTest {
            shouldThrow<IOException> { repo.obtenerPronostico() }
        }
    }
})
