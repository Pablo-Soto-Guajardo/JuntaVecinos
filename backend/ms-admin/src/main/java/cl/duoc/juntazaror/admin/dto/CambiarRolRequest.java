package cl.duoc.juntazaror.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** JSON de PUT /usuarios/{id}/rol  { "rol": "TESORERIA" }. Solo lo puede usar un ADMINISTRADOR. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CambiarRolRequest {

    @NotBlank(message = "El rol es obligatorio")
    private String rol;
}
