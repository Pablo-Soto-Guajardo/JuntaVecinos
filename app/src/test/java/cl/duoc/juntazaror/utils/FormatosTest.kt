package cl.duoc.juntazaror.utils

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDate

/** Formatos chilenos que se muestran en la interfaz. */
class FormatosTest : StringSpec({

    "pesos() usa punto como separador de miles y el signo $" {
        Formatos.pesos(35000) shouldBe "\$35.000"
        Formatos.pesos(1250000) shouldBe "\$1.250.000"
        Formatos.pesos(-61400) shouldBe "-\$61.400"
        Formatos.pesos(0) shouldBe "\$0"
    }

    "rut() agrega puntos y guion y deja la K en mayúscula" {
        Formatos.rut("123456785") shouldBe "12.345.678-5"
        Formatos.rut("9876543k") shouldBe "9.876.543-K"
        Formatos.rut("1") shouldBe "1"
    }

    "fechaCorta() usa el formato dd-MM-yyyy" {
        Formatos.fechaCorta(LocalDate.of(2026, 12, 4)) shouldBe "04-12-2026"
        Formatos.fechaCorta(LocalDate.of(2026, 1, 15).toEpochDay()) shouldBe "15-01-2026"
    }
})
