package cl.duoc.juntazaror.viewmodel

import cl.duoc.juntazaror.data.model.ClimaActual
import cl.duoc.juntazaror.data.model.CondicionClima
import cl.duoc.juntazaror.data.model.PronosticoClima
import cl.duoc.juntazaror.data.model.PronosticoDia
import cl.duoc.juntazaror.data.repository.ClimaRepository
import com.google.gson.JsonParseException
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate

/**
 * Pruebas del ViewModel de la API externa.
 * - Se mockea ClimaRepository (no hay internet en la prueba).
 * - Dispatchers.setMain reemplaza el hilo principal de Android por uno de prueba,
 *   así viewModelScope.launch se ejecuta al instante dentro del test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ClimaViewModelTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    val manana = LocalDate.now().plusDays(1)
    val pronosticoFalso = PronosticoClima(
        actual = ClimaActual(22.0, CondicionClima.Despejado),
        dias = listOf(PronosticoDia(manana, CondicionClima.Lluvia, 18.0, 10.0, 90))
    )

    "al crearse carga el pronóstico y queda en estado Exito" {
        val repo = mockk<ClimaRepository>()
        coEvery { repo.obtenerPronostico() } returns pronosticoFalso

        val viewModel = ClimaViewModel(repo)

        viewModel.estado.value shouldBe ClimaUiState.Exito(pronosticoFalso)
        coVerify(exactly = 1) { repo.obtenerPronostico() }
    }

    "pronosticoPara() entrega el día elegido en el formulario de reserva" {
        val repo = mockk<ClimaRepository>()
        coEvery { repo.obtenerPronostico() } returns pronosticoFalso

        val viewModel = ClimaViewModel(repo)

        viewModel.pronosticoPara(manana)?.condicion shouldBe CondicionClima.Lluvia
        viewModel.pronosticoPara(manana.plusDays(40)).shouldBeNull()
    }

    "sin internet (IOException) muestra un mensaje claro" {
        val repo = mockk<ClimaRepository>()
        coEvery { repo.obtenerPronostico() } throws IOException("timeout")

        val viewModel = ClimaViewModel(repo)

        viewModel.estado.value shouldBe ClimaUiState.Error(ClimaViewModel.MENSAJE_SIN_CONEXION)
        viewModel.pronosticoPara(manana).shouldBeNull()
    }

    "si la API externa responde un error HTTP se informa el código" {
        val repo = mockk<ClimaRepository>()
        val cuerpo = "{\"error\":true}".toResponseBody("application/json".toMediaTypeOrNull())
        coEvery { repo.obtenerPronostico() } throws HttpException(Response.error<Any>(503, cuerpo))

        val viewModel = ClimaViewModel(repo)

        val estado = viewModel.estado.value
        estado.shouldBeInstanceOf<ClimaUiState.Error>()
        estado.mensaje shouldContain "503"
    }

    "si el JSON viene mal formado se muestra un error de lectura" {
        val repo = mockk<ClimaRepository>()
        coEvery { repo.obtenerPronostico() } throws JsonParseException("json inválido")

        val viewModel = ClimaViewModel(repo)

        viewModel.estado.value shouldBe ClimaUiState.Error("No se pudo leer el pronóstico recibido.")
    }

    "cualquier otro error muestra un mensaje genérico" {
        val repo = mockk<ClimaRepository>()
        coEvery { repo.obtenerPronostico() } throws IllegalStateException("inesperado")

        val viewModel = ClimaViewModel(repo)

        viewModel.estado.value shouldBe ClimaUiState.Error("No se pudo obtener el pronóstico del tiempo.")
    }

    "reintentar después de un error vuelve a consultar y muestra los datos" {
        val repo = mockk<ClimaRepository>()
        coEvery { repo.obtenerPronostico() } throws IOException("sin red") andThen pronosticoFalso

        val viewModel = ClimaViewModel(repo)
        viewModel.estado.value.shouldBeInstanceOf<ClimaUiState.Error>()

        viewModel.cargarPronostico()

        viewModel.estado.value shouldBe ClimaUiState.Exito(pronosticoFalso)
        coVerify(exactly = 2) { repo.obtenerPronostico() }
    }
})
