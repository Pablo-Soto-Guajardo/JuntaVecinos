package cl.duoc.juntazaror.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Datos del formulario "¿Olvidaste tu contraseña?" de la app.
 * Para comprobar la identidad se pide el correo Y el RUT registrados (los dos deben coincidir).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecuperarClaveRequest {

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Formato de correo inválido")
    private String correo;

    @NotBlank(message = "El RUT es obligatorio")
    private String rut;

    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
    private String nuevaClave;
}
