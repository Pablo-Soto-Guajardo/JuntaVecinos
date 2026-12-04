package cl.duoc.juntazaror.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Respuesta simple con un mensaje para mostrar en la app (ej: recuperación de contraseña). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MensajeResponse {
    private String status;
    private String mensaje;
}
