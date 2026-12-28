package com.aldo.planning_service.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.aldo.planning_service.exception.ApiError.ApiError;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> manejarErroresValidacion(MethodArgumentNotValidException ex) {

        List<String> errores = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .toList();

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validación",
                errores
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneral(Exception ex) {

        log.error("Se produjo un error interno no controlado", ex);

        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno en el servidor",
                List.of("Ha ocurrido un error inesperado. Inténtalo de nuevo más tarde")
        );
    }

    /*@ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> manejarMensajeNoLegible(HttpMessageNotReadableException ex) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud contiene datos inválidos",
                null
        );
    }*/

    @ExceptionHandler(PresupuestoNoEncontradoException.class)
    public ResponseEntity<ApiError> handlePresupuestoNoEncontrado(PresupuestoNoEncontradoException ex) {

        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "Presupuesto no encontrado",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(PresupuestoDatosInvalidosException.class)
    public ResponseEntity<ApiError> handlePresupuestoDatosInvalidos(PresupuestoDatosInvalidosException ex) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Datos del presupuesto inválidos",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(PresupuestoSuperpuestoException.class)
    public ResponseEntity<ApiError> handlePresupuestoSuperpuesto(PresupuestoSuperpuestoException ex) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Superposicion de presupuesto",
                List.of(ex.getMessage())
        );
    }

    private ResponseEntity<ApiError> construirRespuesta(
            HttpStatus estado,
            String mensaje,
            List<String> errores) {

        ApiError respuesta = new ApiError(
                estado.value(),
                mensaje,
                errores
        );

        return ResponseEntity.status(estado).body(respuesta);
    }
}
