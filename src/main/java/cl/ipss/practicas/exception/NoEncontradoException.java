package cl.ipss.practicas.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * El registro pedido no existe (o no le pertenece al estudiante que lo pide).
 * @ResponseStatus hace que Spring responda 404 y muestre la página templates/error/404.html.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class NoEncontradoException extends RuntimeException {

    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
