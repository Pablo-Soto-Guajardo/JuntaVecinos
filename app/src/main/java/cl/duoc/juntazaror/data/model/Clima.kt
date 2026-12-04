package cl.duoc.juntazaror.data.model

import java.time.LocalDate

/**
 * Condición del tiempo según el código WMO que entrega Open-Meteo.
 *
 * POO (herencia y polimorfismo):
 *  - CondicionClima es la clase base (sealed) con un método abstracto recomendacion().
 *  - ClimaFavorable y ClimaAdverso HEREDAN de ella y cada una implementa recomendacion() distinto.
 *  - Tormenta vuelve a SOBRESCRIBIR recomendacion() con un mensaje más estricto.
 * La pantalla solo llama condicion.recomendacion(dependencia): no necesita saber qué clima es (polimorfismo).
 */
sealed class CondicionClima(val descripcion: String) {

    /** ¿Se puede usar la multicancha (al aire libre) con este clima? */
    abstract val aptoParaExterior: Boolean

    /** Consejo para el vecino según la dependencia que quiere arrendar. */
    abstract fun recomendacion(dependencia: Dependencia?): String

    data object Despejado : ClimaFavorable("Despejado")
    data object Nublado : ClimaFavorable("Nublado")
    data object Niebla : ClimaFavorable("Niebla")
    data object Llovizna : ClimaAdverso("Llovizna")
    data object Lluvia : ClimaAdverso("Lluvia")
    data object Nieve : ClimaAdverso("Nieve")
    data object Tormenta : ClimaAdverso("Tormenta eléctrica") {
        override fun recomendacion(dependencia: Dependencia?): String =
            "Alerta de tormenta: evita actividades al aire libre y revisa la fecha con la directiva."
    }

    /** Código desconocido o día sin pronóstico. */
    data object SinDatos : CondicionClima("Sin información") {
        override val aptoParaExterior: Boolean = true
        override fun recomendacion(dependencia: Dependencia?): String =
            "No hay pronóstico disponible para esa fecha."
    }

    companion object {
        /** Tabla de códigos WMO (documentación de Open-Meteo) agrupada en nuestras condiciones. */
        fun desdeCodigoWmo(codigo: Int?): CondicionClima {
            if (codigo == null) return SinDatos
            return when (codigo) {
                0 -> Despejado
                1, 2, 3 -> Nublado
                45, 48 -> Niebla
                in 51..57 -> Llovizna
                in 61..67, in 80..82 -> Lluvia
                in 71..77, 85, 86 -> Nieve
                in 95..99 -> Tormenta
                else -> SinDatos
            }
        }
    }
}

/** Clima que no impide usar la multicancha. */
sealed class ClimaFavorable(descripcion: String) : CondicionClima(descripcion) {
    override val aptoParaExterior: Boolean = true

    override fun recomendacion(dependencia: Dependencia?): String =
        if (dependencia == Dependencia.MULTICANCHA) "Buen clima para usar la multicancha."
        else "Buen clima para tu actividad."
}

/** Clima con precipitaciones: se sugiere una dependencia techada en vez de la multicancha. */
sealed class ClimaAdverso(descripcion: String) : CondicionClima(descripcion) {
    override val aptoParaExterior: Boolean = false

    override fun recomendacion(dependencia: Dependencia?): String =
        if (dependencia == Dependencia.MULTICANCHA)
            "Se pronostica ${descripcion.lowercase()} y la multicancha es al aire libre. " +
                "Te recomendamos el ${Dependencia.SALON_PRINCIPAL.nombre}."
        else "Se pronostica ${descripcion.lowercase()}, pero ${dependencia?.nombre ?: "la dependencia"} es techada."
}

/** Pronóstico de un día. Temperaturas en °C y probabilidad de lluvia en %. */
data class PronosticoDia(
    val fecha: LocalDate,
    val condicion: CondicionClima,
    val maxima: Double?,
    val minima: Double?,
    val probabilidadLluvia: Int?
)

data class ClimaActual(val temperatura: Double, val condicion: CondicionClima)

/** Resultado completo de la API externa: clima de ahora + pronóstico de los próximos días. */
data class PronosticoClima(val actual: ClimaActual?, val dias: List<PronosticoDia>) {

    /** Pronóstico del día elegido en el formulario de reserva (null si está fuera del rango). */
    fun paraFecha(fecha: LocalDate?): PronosticoDia? =
        if (fecha == null) null else dias.firstOrNull { it.fecha == fecha }
}
