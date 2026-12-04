package cl.duoc.juntazaror.model

import cl.duoc.juntazaror.data.model.Rol
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

/** Los 4 roles deben tener privilegios distintos (requisito de la EFT). */
class RolTest : StringSpec({

    "existen 4 roles" {
        Rol.entries shouldHaveSize 4
    }

    "solo la directiva confirma o rechaza reservas" {
        Rol.entries.filter { it.puedeGestionarReservas } shouldBe listOf(Rol.DIRECTIVA)
    }

    "directiva y tesorería registran movimientos; vecino y administrador no" {
        Rol.entries.filter { it.puedeRegistrarMovimientos } shouldBe listOf(Rol.DIRECTIVA, Rol.TESORERIA)
    }

    "solo el administrador gestiona usuarios" {
        Rol.entries.filter { it.puedeGestionarUsuarios } shouldBe listOf(Rol.ADMINISTRADOR)
    }

    "solo el vecino ve únicamente sus propias reservas" {
        Rol.VECINO.veSoloSusReservas shouldBe true
        Rol.ADMINISTRADOR.veSoloSusReservas shouldBe false
    }

    "desdeTexto() acepta mayúsculas/minúsculas y usa VECINO si el rol es desconocido" {
        Rol.desdeTexto("administrador") shouldBe Rol.ADMINISTRADOR
        Rol.desdeTexto(" TESORERIA ") shouldBe Rol.TESORERIA
        Rol.desdeTexto("PRESIDENTE") shouldBe Rol.VECINO
        Rol.desdeTexto(null) shouldBe Rol.VECINO
    }
})
