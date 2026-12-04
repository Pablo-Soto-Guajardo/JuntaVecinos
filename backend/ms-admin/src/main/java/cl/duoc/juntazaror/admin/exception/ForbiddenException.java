package cl.duoc.juntazaror.admin.exception;

/** 403: el usuario tiene sesión, pero su rol no le permite hacer esta acción. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
