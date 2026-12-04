package cl.duoc.juntazaror.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Los 4 perfiles de usuario del caso. Cada rol tiene privilegios DISTINTOS:
 *
 * | Rol           | Solicitar arriendo | Confirmar/rechazar | Registrar movimientos | Gestionar usuarios |
 * |---------------|:------------------:|:------------------:|:---------------------:|:------------------:|
 * | VECINO        |         sí         |         no         |          no           |         no         |
 * | DIRECTIVA     |         sí         |         sí         |          sí           |         no         |
 * | TESORERIA     |         sí         |         no         |          sí           |         no         |
 * | ADMINISTRADOR |         sí         |         no         |          no           |         sí         |
 *
 * Los ViewModels y las pantallas preguntan por el privilegio (ej: rol.puedeRegistrarMovimientos)
 * en vez de comparar nombres de roles: si mañana se agrega otro rol, solo se cambia este archivo.
 */
enum class Rol(
    val etiqueta: String,
    val puedeGestionarReservas: Boolean,
    val puedeRegistrarMovimientos: Boolean,
    val puedeGestionarUsuarios: Boolean
) {
    VECINO("Vecino/a", false, false, false),
    DIRECTIVA("Directiva / Secretaría", true, true, false),
    TESORERIA("Tesorería", false, true, false),
    ADMINISTRADOR("Administrador/a", false, false, true);

    /** Solo el vecino ve únicamente sus propias reservas; los demás roles ven todas. */
    val veSoloSusReservas: Boolean get() = this == VECINO

    companion object {
        /** Convierte el texto que manda el servidor; si llega un rol desconocido se trata como VECINO. */
        fun desdeTexto(texto: String?): Rol =
            entries.firstOrNull { it.name.equals(texto?.trim(), ignoreCase = true) } ?: VECINO
    }
}

/**
 * Tabla "usuarios" en Room (SQLite): copia local del usuario que inició sesión.
 * Los datos oficiales están en el microservicio ms-admin; la contraseña NO se guarda
 * en el teléfono (solo el token JWT en DataStore). La foto de perfil es solo local.
 */
@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["correo"], unique = true)]
)
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val rut: String,
    val correo: String,
    val telefono: String,
    val direccion: String,
    val rol: Rol = Rol.VECINO,
    val fotoUri: String? = null
)