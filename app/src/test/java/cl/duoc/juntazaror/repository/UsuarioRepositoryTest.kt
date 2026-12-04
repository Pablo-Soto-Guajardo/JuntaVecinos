package cl.duoc.juntazaror.repository

import cl.duoc.juntazaror.data.local.dao.UsuarioDao
import cl.duoc.juntazaror.data.model.Rol
import cl.duoc.juntazaror.data.model.Usuario
import cl.duoc.juntazaror.data.remote.ApiService
import cl.duoc.juntazaror.data.remote.dto.ActualizarUsuarioRequest
import cl.duoc.juntazaror.data.remote.dto.CambiarRolRequest
import cl.duoc.juntazaror.data.remote.dto.LoginRequest
import cl.duoc.juntazaror.data.remote.dto.LoginResponse
import cl.duoc.juntazaror.data.remote.dto.MensajeResponse
import cl.duoc.juntazaror.data.remote.dto.RecuperarClaveRequest
import cl.duoc.juntazaror.data.remote.dto.RegistroRequest
import cl.duoc.juntazaror.data.remote.dto.UsuarioDto
import cl.duoc.juntazaror.data.repository.UsuarioRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** Pruebas del login contra la API (mock) y de la copia del usuario en Room (mock). */
class UsuarioRepositoryTest : StringSpec({

    val usuarioDto = UsuarioDto(1, "Camila Rojas", "11.111.111-1", "vecino@zaror.cl", "911111111", "Los Aromos 120", "VECINO")

    "login correcto guarda el usuario en Room y entrega el token" {
        val dao = mockk<UsuarioDao>(relaxed = true)
        val api = mockk<ApiService>()
        // El repositorio debe enviar el correo sin espacios y en minúsculas
        coEvery { api.login(LoginRequest("vecino@zaror.cl", "junta123")) } returns
            LoginResponse("ok", "token123", "Sesión iniciada", usuarioDto)
        coEvery { dao.obtenerPorId(1) } returns null
        val repo = UsuarioRepository(dao, api)

        runTest {
            val sesion = repo.iniciarSesion("  Vecino@Zaror.cl ", "junta123")

            sesion.shouldNotBeNull()
            sesion.token shouldBe "token123"
            sesion.usuario.rol shouldBe Rol.VECINO
            coVerify { dao.insertar(sesion.usuario) }
        }
    }

    "login con credenciales incorrectas devuelve null y no guarda nada" {
        val dao = mockk<UsuarioDao>(relaxed = true)
        val api = mockk<ApiService>()
        coEvery { api.login(any()) } returns LoginResponse("error", "", "Correo o contraseña incorrectos", null)
        val repo = UsuarioRepository(dao, api)

        runTest {
            repo.iniciarSesion("vecino@zaror.cl", "mala").shouldBeNull()
            coVerify(exactly = 0) { dao.insertar(any()) }
        }
    }

    "al volver a iniciar sesión se conserva la foto de perfil guardada en el teléfono" {
        val dao = mockk<UsuarioDao>(relaxed = true)
        val api = mockk<ApiService>()
        coEvery { api.login(any()) } returns LoginResponse("ok", "token123", null, usuarioDto)
        coEvery { dao.obtenerPorId(1) } returns Usuario(
            id = 1, nombre = "Camila Rojas", rut = "11.111.111-1", correo = "vecino@zaror.cl",
            telefono = "911111111", direccion = "Los Aromos 120", rol = Rol.VECINO, fotoUri = "content://foto.jpg"
        )
        val repo = UsuarioRepository(dao, api)

        runTest {
            val sesion = repo.iniciarSesion("vecino@zaror.cl", "junta123")
            sesion?.usuario?.fotoUri shouldBe "content://foto.jpg"
        }
    }

    "registrarVecino() envía los datos normalizados y deja la sesión iniciada" {
        val dao = mockk<UsuarioDao>(relaxed = true)
        val api = mockk<ApiService>()
        coEvery { dao.obtenerPorId(1) } returns null
        // El RUT se formatea con puntos y guion, y el teléfono sin +56
        coEvery {
            api.registrar(
                RegistroRequest("Camila Rojas", "11.111.111-1", "vecino@zaror.cl", "911111111", "Los Aromos 120", "clave123")
            )
        } returns LoginResponse("ok", "token-nuevo", null, usuarioDto)
        val repo = UsuarioRepository(dao, api)

        runTest {
            val sesion = repo.registrarVecino(" Camila Rojas ", "111111111", "Vecino@Zaror.cl", "+56911111111", "Los Aromos 120", "clave123")
            sesion?.token shouldBe "token-nuevo"
            coVerify { dao.insertar(any()) }
        }
    }

    "actualizarDatos() hace PUT y actualiza la copia de Room conservando la foto" {
        val dao = mockk<UsuarioDao>(relaxed = true)
        val api = mockk<ApiService>()
        val local = Usuario(1, "Camila Rojas", "11.111.111-1", "vecino@zaror.cl", "911111111", "Los Aromos 999", Rol.VECINO, "content://foto.jpg")
        coEvery { api.actualizarUsuario("Bearer t", 1, ActualizarUsuarioRequest("Camila Rojas", "911111111", "Los Aromos 999")) } returns
            usuarioDto.copy(direccion = "Los Aromos 999")
        val repo = UsuarioRepository(dao, api)

        runTest {
            val actualizado = repo.actualizarDatos(local, "Bearer t")
            actualizado.direccion shouldBe "Los Aromos 999"
            actualizado.fotoUri shouldBe "content://foto.jpg"
            coVerify { dao.actualizar(actualizado) }
        }
    }

    // ======================= Recuperar contraseña =======================

    "recuperarClave() envía correo en minúsculas y RUT formateado, y devuelve el mensaje del servidor" {
        val api = mockk<ApiService>()
        coEvery { api.recuperarClave(RecuperarClaveRequest("vecino@zaror.cl", "11.111.111-1", "nueva123")) } returns
            MensajeResponse("ok", "Contraseña actualizada. Ya puedes iniciar sesión.")
        val repo = UsuarioRepository(mockk(relaxed = true), api)

        runTest {
            repo.recuperarClave(" Vecino@Zaror.cl", "111111111", "nueva123") shouldBe
                "Contraseña actualizada. Ya puedes iniciar sesión."
        }
    }

    "recuperarClave() con correo y RUT que no coinciden propaga el error 400" {
        val api = mockk<ApiService>()
        val cuerpo = "{\"status\":400,\"message\":\"El correo y el RUT no coinciden con ninguna cuenta\"}"
            .toResponseBody("application/json".toMediaTypeOrNull())
        coEvery { api.recuperarClave(any()) } throws HttpException(Response.error<MensajeResponse>(400, cuerpo))
        val repo = UsuarioRepository(mockk(relaxed = true), api)

        runTest {
            shouldThrow<HttpException> { repo.recuperarClave("vecino@zaror.cl", "12.345.678-5", "nueva123") }.code() shouldBe 400
        }
    }

    // ======================= Administrador =======================

    "listarUsuarios() convierte la respuesta y la ordena por nombre" {
        val api = mockk<ApiService>()
        coEvery { api.listarUsuarios("Bearer admin") } returns listOf(
            usuarioDto.copy(id = 2, nombre = "Patricia Soto", rol = "TESORERIA"),
            usuarioDto.copy(id = 4, nombre = "Andrés Vega", rol = "ADMINISTRADOR")
        )
        val repo = UsuarioRepository(mockk(relaxed = true), api)

        runTest {
            val lista = repo.listarUsuarios("Bearer admin")
            lista.map { it.nombre } shouldBe listOf("Andrés Vega", "Patricia Soto")
            lista[0].rol shouldBe Rol.ADMINISTRADOR
        }
    }

    "cambiarRol() envía el nombre del rol y devuelve el usuario actualizado" {
        val api = mockk<ApiService>()
        val vecina = Usuario(1, "Camila Rojas", "11.111.111-1", "vecino@zaror.cl", "911111111", "Los Aromos 120", Rol.VECINO)
        coEvery { api.cambiarRol("Bearer admin", 1, CambiarRolRequest("TESORERIA")) } returns usuarioDto.copy(rol = "TESORERIA")
        val repo = UsuarioRepository(mockk(relaxed = true), api)

        runTest {
            repo.cambiarRol(vecina, Rol.TESORERIA, "Bearer admin").rol shouldBe Rol.TESORERIA
        }
    }

    "si un rol sin permiso intenta cambiar roles, el servidor responde 403" {
        val api = mockk<ApiService>()
        val vecina = Usuario(1, "Camila Rojas", "11.111.111-1", "vecino@zaror.cl", "911111111", "Los Aromos 120", Rol.VECINO)
        val cuerpo = "{\"status\":403}".toResponseBody("application/json".toMediaTypeOrNull())
        coEvery { api.cambiarRol(any(), any(), any()) } throws HttpException(Response.error<Any>(403, cuerpo))
        val repo = UsuarioRepository(mockk(relaxed = true), api)

        runTest {
            shouldThrow<HttpException> { repo.cambiarRol(vecina, Rol.ADMINISTRADOR, "Bearer vecino") }.code() shouldBe 403
        }
    }
})
