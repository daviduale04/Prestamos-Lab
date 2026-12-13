package ec.edu.upse.equipos.adapters.in.web;

import ec.edu.upse.equipos.application.OperacionRechazadaException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OperacionRechazadaException.class)
    public ResponseEntity<?> manejarOperacionRechazada(OperacionRechazadaException ex) {
        return ResponseEntity.status(ex.getCodigoHttp()).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<?> manejarValidacion(Exception ex) {
        String msg = (ex instanceof MethodArgumentNotValidException m)
                ? m.getBindingResult().getAllErrors().get(0).getDefaultMessage()
                : ex.getMessage();
        return ResponseEntity.badRequest().body(Map.of("error", msg != null ? msg : "Datos inválidos"));
    }
}