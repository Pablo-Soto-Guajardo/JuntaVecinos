package cl.duoc.juntazaror.viewmodel

import cl.duoc.juntazaror.navigation.NavigationEvent
import cl.duoc.juntazaror.navigation.Screen
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** La navegación se hace con eventos: las pantallas no usan el NavController directamente. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest : StringSpec({

    beforeSpec { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterSpec { Dispatchers.resetMain() }

    "navigateTo, navegarPestana, navigateBack y navigateUp emiten los eventos en orden" {
        runTest {
            val viewModel = MainViewModel()
            val eventos = mutableListOf<NavigationEvent>()
            // Se escucha el flujo de eventos mientras dura la prueba
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.navigationEvents.toList(eventos)
            }

            viewModel.navigateTo(Screen.Login, limpiarPila = true)
            viewModel.navegarPestana(Screen.Reservas)
            viewModel.navigateBack()
            viewModel.navigateUp()

            eventos shouldBe listOf(
                NavigationEvent.NavigateTo(Screen.Login, limpiarPila = true),
                NavigationEvent.NavigateTo(Screen.Reservas, popUpToRoute = Screen.Inicio, singleTop = true),
                NavigationEvent.PopBackStack,
                NavigationEvent.NavigateUp
            )
        }
    }

    "la ruta del detalle de un movimiento incluye su id" {
        Screen.DetalleMovimiento(15).destino shouldBe "detalle_movimiento/15"
        Screen.GestionUsuarios.destino shouldBe "gestion_usuarios"
    }
})
