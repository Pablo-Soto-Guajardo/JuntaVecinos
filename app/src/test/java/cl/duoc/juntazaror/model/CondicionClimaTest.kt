package cl.duoc.juntazaror.model

import cl.duoc.juntazaror.data.model.ClimaAdverso
import cl.duoc.juntazaror.data.model.ClimaFavorable
import cl.duoc.juntazaror.data.model.CondicionClima
import cl.duoc.juntazaror.data.model.Dependencia
import cl.duoc.juntazaror.data.model.PronosticoClima
import cl.duoc.juntazaror.data.model.PronosticoDia
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import java.time.LocalDate

/** Pruebas del modelo del clima: tabla de códigos WMO y POLIMORFISMO de recomendacion(). */
class CondicionClimaTest : StringSpec({

    "los códigos WMO se traducen a la condición correcta" {
        CondicionClima.desdeCodigoWmo(0) shouldBe CondicionClima.Despejado
        CondicionClima.desdeCodigoWmo(2) shouldBe CondicionClima.Nublado
        CondicionClima.desdeCodigoWmo(45) shouldBe CondicionClima.Niebla
        CondicionClima.desdeCodigoWmo(53) shouldBe CondicionClima.Llovizna
        CondicionClima.desdeCodigoWmo(63) shouldBe CondicionClima.Lluvia
        CondicionClima.desdeCodigoWmo(81) shouldBe CondicionClima.Lluvia
        CondicionClima.desdeCodigoWmo(75) shouldBe CondicionClima.Nieve
        CondicionClima.desdeCodigoWmo(95) shouldBe CondicionClima.Tormenta
    }

    "un código desconocido o nulo no rompe la app" {
        CondicionClima.desdeCodigoWmo(null) shouldBe CondicionClima.SinDatos
        CondicionClima.desdeCodigoWmo(1234) shouldBe CondicionClima.SinDatos
    }

    "herencia: lluvia es un clima adverso y despejado uno favorable" {
        CondicionClima.Lluvia.shouldBeInstanceOf<ClimaAdverso>()
        CondicionClima.Despejado.shouldBeInstanceOf<ClimaFavorable>()
        CondicionClima.Lluvia.aptoParaExterior shouldBe false
        CondicionClima.Despejado.aptoParaExterior shouldBe true
    }

    "polimorfismo: con lluvia se recomienda el salón en vez de la multicancha" {
        val condicion: CondicionClima = CondicionClima.Lluvia
        condicion.recomendacion(Dependencia.MULTICANCHA) shouldContain Dependencia.SALON_PRINCIPAL.nombre
        condicion.recomendacion(Dependencia.SALA_REUNIONES) shouldContain "techada"
    }

    "polimorfismo: con buen clima se aprueba la multicancha" {
        val condicion: CondicionClima = CondicionClima.Despejado
        condicion.recomendacion(Dependencia.MULTICANCHA) shouldBe "Buen clima para usar la multicancha."
        condicion.recomendacion(null) shouldBe "Buen clima para tu actividad."
    }

    "polimorfismo: la tormenta sobrescribe la recomendación de los climas adversos" {
        CondicionClima.Tormenta.recomendacion(Dependencia.SALON_PRINCIPAL) shouldContain "Alerta de tormenta"
        CondicionClima.SinDatos.recomendacion(null) shouldContain "No hay pronóstico"
    }

    "paraFecha() busca el día pedido y devuelve null fuera del rango" {
        val hoy = LocalDate.of(2026, 12, 10)
        val pronostico = PronosticoClima(
            actual = null,
            dias = listOf(PronosticoDia(hoy, CondicionClima.Lluvia, 18.0, 9.0, 80))
        )

        pronostico.paraFecha(hoy)?.condicion shouldBe CondicionClima.Lluvia
        pronostico.paraFecha(hoy.plusDays(30)).shouldBeNull()
        pronostico.paraFecha(null).shouldBeNull()
    }
})
