package cl.duoc.juntazaror.utils

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.LocalDate

/**
 * Cubre los demás campos de los formularios (registro, recuperación de contraseña,
 * perfil, reserva y movimiento). Cada regla se prueba con un caso válido y uno inválido.
 */
class ValidacionesFormulariosTest : StringSpec({

    val hoy = LocalDate.of(2026, 12, 10)

    "nombre: obligatorio, mínimo 3 letras y sin números" {
        Validaciones.validarNombre("Camila Rojas").shouldBeNull()
        Validaciones.validarNombre("") shouldBe "El nombre es obligatorio"
        Validaciones.validarNombre("Al") shouldBe "Debe tener al menos 3 caracteres"
        Validaciones.validarNombre("Camila123") shouldBe "Solo se permiten letras y espacios"
    }

    "contraseña de registro y recuperación: 6 caracteres con letras y números" {
        Validaciones.validarClave("junta123").shouldBeNull()
        Validaciones.validarClave("").shouldNotBeNull()
        Validaciones.validarClave("ab1") shouldBe "Debe tener al menos 6 caracteres"
        Validaciones.validarClave("123456") shouldBe "Debe incluir al menos una letra"
        Validaciones.validarClave("abcdef") shouldBe "Debe incluir al menos un número"
        Validaciones.validarClaveLogin("").shouldNotBeNull()
        Validaciones.validarClaveLogin("x").shouldBeNull()
    }

    "confirmación de contraseña" {
        Validaciones.validarConfirmacionClave("junta123", "junta123").shouldBeNull()
        Validaciones.validarConfirmacionClave("junta123", "") shouldBe "Debes repetir la contraseña"
        Validaciones.validarConfirmacionClave("junta123", "junta124") shouldBe "Las contraseñas no coinciden"
    }

    "RUT: formato y dígito verificador" {
        Validaciones.validarRut("14.141.414-3").shouldBeNull()
        Validaciones.validarRut("").shouldNotBeNull()
        Validaciones.validarRut("12-3").shouldNotBeNull()
        Validaciones.validarRut("1234567X").shouldNotBeNull()
        Validaciones.calcularDigitoVerificador("12345678") shouldBe '5'
    }

    "teléfono: 9 dígitos que comienzan con 9 (acepta +56)" {
        Validaciones.validarTelefono("+56 911111111").shouldBeNull()
        Validaciones.validarTelefono("").shouldNotBeNull()
        Validaciones.validarTelefono("9abc") shouldBe "Solo se permiten números"
        Validaciones.validarTelefono("91111") shouldBe "Debe tener 9 dígitos (ej: 912345678)"
        Validaciones.validarTelefono("811111111") shouldBe "Debe comenzar con 9"
    }

    "dirección: completa y con numeración" {
        Validaciones.validarDireccion("Los Jazmines 425").shouldBeNull()
        Validaciones.validarDireccion("").shouldNotBeNull()
        Validaciones.validarDireccion("Av 1") shouldBe "Ingresa una dirección más completa"
        Validaciones.validarDireccion("Los Jazmines") shouldBe "Incluye la numeración (ej: Los Jazmines 425)"
    }

    "términos y selecciones obligatorias" {
        Validaciones.validarTerminos(true).shouldBeNull()
        Validaciones.validarTerminos(false).shouldNotBeNull()
        Validaciones.validarSeleccion(null, "una categoría") shouldBe "Selecciona una categoría"
        Validaciones.validarSeleccion("CUOTA", "una categoría").shouldBeNull()
    }

    "fecha de reserva: desde hoy y hasta 90 días" {
        Validaciones.validarFechaReserva(hoy.plusDays(5), hoy).shouldBeNull()
        Validaciones.validarFechaReserva(null, hoy) shouldBe "Selecciona una fecha"
        Validaciones.validarFechaReserva(hoy.plusDays(91), hoy).shouldNotBeNull()
    }

    "asistentes y motivo del arriendo" {
        Validaciones.validarAsistentes("30", 80).shouldBeNull()
        Validaciones.validarAsistentes("", 80).shouldNotBeNull()
        Validaciones.validarAsistentes("treinta", 80) shouldBe "Ingresa solo números"
        Validaciones.validarAsistentes("0", 80) shouldBe "Debe haber al menos 1 asistente"
        Validaciones.validarMotivo("Reunión de vecinos del pasaje").shouldBeNull()
        Validaciones.validarMotivo("").shouldNotBeNull()
        Validaciones.validarMotivo("Fiesta") shouldBe "Describe el motivo con al menos 10 caracteres"
        Validaciones.validarMotivo("a".repeat(201)) shouldBe "Máximo 200 caracteres"
    }

    "monto, fecha y descripción de un movimiento" {
        Validaciones.validarMonto("15000").shouldBeNull()
        Validaciones.validarMonto("").shouldNotBeNull()
        Validaciones.validarMonto("15.000") shouldBe "Ingresa solo números, sin puntos"
        Validaciones.validarMonto("99999999").shouldNotBeNull()
        Validaciones.validarFechaMovimiento(hoy, hoy).shouldBeNull()
        Validaciones.validarFechaMovimiento(hoy.plusDays(1), hoy) shouldBe "La fecha no puede ser futura"
        Validaciones.validarFechaMovimiento(hoy.minusYears(2), hoy).shouldNotBeNull()
        Validaciones.validarDescripcion("Pago de luz").shouldBeNull()
        Validaciones.validarDescripcion("").shouldNotBeNull()
        Validaciones.validarDescripcion("Luz") shouldBe "Debe tener al menos 5 caracteres"
        Validaciones.validarDescripcion("a".repeat(151)) shouldBe "Máximo 150 caracteres"
    }
})
