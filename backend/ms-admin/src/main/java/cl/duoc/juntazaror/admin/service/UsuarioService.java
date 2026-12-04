package cl.duoc.juntazaror.admin.service;

import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import cl.duoc.juntazaror.admin.dto.ActualizarUsuarioRequest;
import cl.duoc.juntazaror.admin.dto.LoginResponse;
import cl.duoc.juntazaror.admin.dto.RecuperarClaveRequest;
import cl.duoc.juntazaror.admin.dto.RegistroRequest;
import cl.duoc.juntazaror.admin.dto.UsuarioDTO;
import cl.duoc.juntazaror.admin.exception.BadRequestException;
import cl.duoc.juntazaror.admin.exception.ConflictException;
import cl.duoc.juntazaror.admin.exception.ForbiddenException;
import cl.duoc.juntazaror.admin.exception.ResourceNotFoundException;
import cl.duoc.juntazaror.admin.model.Usuario;
import cl.duoc.juntazaror.admin.repository.UsuarioRepository;

/** Reglas de negocio de usuarios: login, registro, recuperación de contraseña, perfil y roles. */
@Service
public class UsuarioService {

    public static final String ROL_VECINO = "VECINO";
    public static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";
    /** Los 4 roles del sistema, cada uno con privilegios distintos. */
    public static final Set<String> ROLES = Set.of("VECINO", "DIRECTIVA", "TESORERIA", "ADMINISTRADOR");

    private static final Logger logger = LoggerFactory.getLogger(UsuarioService.class);

    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;
    private final HashService hashService;

    public UsuarioService(UsuarioRepository usuarioRepository, JwtService jwtService, HashService hashService) {
        this.usuarioRepository = usuarioRepository;
        this.jwtService = jwtService;
        this.hashService = hashService;
    }

    /** Compara el hash de la clave ingresada con el guardado. Si coincide entrega un token. */
    public LoginResponse login(String correo, String clave) {
        String correoNormalizado = correo == null ? "" : correo.trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByCorreo(correoNormalizado);
        if (usuario == null || clave == null || !hashService.sha1(clave).equals(usuario.getClave())) {
            logger.warn("Login fallido para {}", correoNormalizado);
            return LoginResponse.error("Correo o contraseña incorrectos");
        }
        logger.info("Login correcto para {}", correoNormalizado);
        String token = jwtService.generateToken(usuario.getCorreo(), usuario.getRol());
        return LoginResponse.ok(token, UsuarioDTO.fromModel(usuario));
    }

    /** Regla de negocio: no pueden existir dos cuentas con el mismo correo. Siempre crea un VECINO. */
    public LoginResponse registrar(RegistroRequest datos) {
        String correo = datos.getCorreo().trim().toLowerCase();
        if (usuarioRepository.findByCorreo(correo) != null) {
            throw new ConflictException("Este correo ya está registrado");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(datos.getNombre().trim());
        usuario.setRut(datos.getRut().trim());
        usuario.setCorreo(correo);
        usuario.setTelefono(datos.getTelefono().trim());
        usuario.setDireccion(datos.getDireccion().trim());
        usuario.setClave(hashService.sha1(datos.getClave()));
        usuario.setRol(ROL_VECINO);

        Usuario guardado = usuarioRepository.save(usuario);
        logger.info("Usuario registrado id={}", guardado.getId());
        String token = jwtService.generateToken(guardado.getCorreo(), guardado.getRol());
        return LoginResponse.ok(token, UsuarioDTO.fromModel(guardado));
    }

    public List<Usuario> listar() {
        return usuarioRepository.findAll();
    }

    /** La lista completa (con RUT y teléfono) solo la puede ver un ADMINISTRADOR. */
    public List<Usuario> listarParaAdministrador(String token) {
        validarAdministrador(token);
        return listar();
    }

    private void validarAdministrador(String token) {
        if (!ROL_ADMINISTRADOR.equals(jwtService.getRolFromToken(token))) {
            throw new ForbiddenException("Solo un administrador puede gestionar usuarios");
        }
    }

    public Usuario obtenerPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no existe"));
    }

    public Usuario actualizar(Long id, ActualizarUsuarioRequest datos) {
        Usuario existente = obtenerPorId(id);
        existente.setNombre(datos.getNombre().trim());
        existente.setTelefono(datos.getTelefono().trim());
        existente.setDireccion(datos.getDireccion().trim());
        return usuarioRepository.save(existente);
    }

    /**
     * Recuperación de contraseña: si el correo Y el RUT coinciden con una cuenta,
     * se guarda el hash de la nueva clave. Si no coinciden se responde 400 sin decir
     * cuál de los dos está mal (así nadie puede adivinar correos registrados).
     */
    public void recuperarClave(RecuperarClaveRequest datos) {
        String correo = datos.getCorreo().trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByCorreo(correo);
        if (usuario == null || !normalizarRut(usuario.getRut()).equals(normalizarRut(datos.getRut()))) {
            logger.warn("Recuperación de clave rechazada para {}", correo);
            throw new BadRequestException("El correo y el RUT no coinciden con ninguna cuenta");
        }
        usuario.setClave(hashService.sha1(datos.getNuevaClave()));
        usuarioRepository.save(usuario);
        logger.info("Contraseña restablecida para el usuario id={}", usuario.getId());
    }

    /**
     * Solo un ADMINISTRADOR puede cambiar el rol de otra persona.
     * El servidor lee el rol desde el token (no confía en lo que diga la app).
     */
    public Usuario cambiarRol(Long id, String nuevoRol, String token) {
        validarAdministrador(token);
        String rol = nuevoRol == null ? "" : nuevoRol.trim().toUpperCase();
        if (!ROLES.contains(rol)) {
            throw new BadRequestException("Rol inválido: use VECINO, DIRECTIVA, TESORERIA o ADMINISTRADOR");
        }
        Usuario usuario = obtenerPorId(id);
        if (usuario.getCorreo().equals(jwtService.getCorreoFromToken(token))) {
            throw new BadRequestException("No puedes cambiar tu propio rol");
        }
        usuario.setRol(rol);
        logger.info("Rol del usuario id={} cambiado a {}", id, rol);
        return usuarioRepository.save(usuario);
    }

    /** "12.345.678-k" -> "12345678K" para comparar RUT escritos de distinta forma. */
    static String normalizarRut(String rut) {
        return rut == null ? "" : rut.replace(".", "").replace("-", "").replace(" ", "").toUpperCase();
    }

    public boolean existePorId(Long id) {
        return usuarioRepository.existsById(id);
    }
}
