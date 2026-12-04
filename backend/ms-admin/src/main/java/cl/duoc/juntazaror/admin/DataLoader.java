package cl.duoc.juntazaror.admin;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import cl.duoc.juntazaror.admin.model.Usuario;
import cl.duoc.juntazaror.admin.repository.UsuarioRepository;
import cl.duoc.juntazaror.admin.service.HashService;

/**
 * Carga un usuario de prueba por cada uno de los 4 roles (datos FICTICIOS).
 * Si un correo ya existe no lo vuelve a crear, así las bases de datos antiguas
 * también reciben al nuevo ADMINISTRADOR. Contraseña de todos: junta123
 */
@Component
public class DataLoader implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final HashService hashService;

    DataLoader(UsuarioRepository usuarioRepository, HashService hashService) {
        this.usuarioRepository = usuarioRepository;
        this.hashService = hashService;
    }

    @Override
    public void run(String... args) {
        String clave = hashService.sha1("junta123");
        crearSiNoExiste(new Usuario(null, "Camila Rojas", "11.111.111-1", "vecino@zaror.cl",
                "911111111", "Los Aromos 120", clave, "VECINO"));
        crearSiNoExiste(new Usuario(null, "Jorge Muñoz", "12.345.678-5", "directiva@zaror.cl",
                "922222222", "Los Jazmines 425", clave, "DIRECTIVA"));
        crearSiNoExiste(new Usuario(null, "Patricia Soto", "13.131.313-6", "tesoreria@zaror.cl",
                "933333333", "Las Violetas 88", clave, "TESORERIA"));
        crearSiNoExiste(new Usuario(null, "Andrés Vega", "14.141.414-3", "admin@zaror.cl",
                "944444444", "Los Jazmines 425", clave, "ADMINISTRADOR"));
    }

    private void crearSiNoExiste(Usuario usuario) {
        if (usuarioRepository.findByCorreo(usuario.getCorreo()) == null) {
            usuarioRepository.save(usuario);
        }
    }
}
