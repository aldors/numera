package com.aldo.finance_service.exception;

import com.aldo.finance_service.exception.ApiError.ApiError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiError> handleValidationErrors(MethodArgumentNotValidException ex) {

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
                "Error interno del servidor",
                List.of("Ha ocurrido un error inesperado. Inténtalo de nuevo más tarde")
        );
    }

    // 400 - JSON incorrecto, campos con tipos incompatibles o enums inválidos
    /*@ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> manejarMensajeNoLegible(HttpMessageNotReadableException ex) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud contiene datos inválidos",
                null
        );
    }*/

    //Excepciones personalizadas

    @ExceptionHandler(CuentaNoEncontradaException.class)
    public ResponseEntity<ApiError> handleCuentaNoEncontrada(CuentaNoEncontradaException ex) {

        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "Cuenta no encontrada",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(CategoriaNoEncontradaException.class)
    public ResponseEntity<ApiError> handleCategoriaNoEncontradaException(CategoriaNoEncontradaException ex) {

        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "Categoría no encontrada",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(CategoriaPredeterminadaException.class)
    public ResponseEntity<ApiError> handleCategoriaPredeterminadaException(CategoriaPredeterminadaException ex) {

        return construirRespuesta(
                HttpStatus.FORBIDDEN,
                "No se permite modificar categorias predeterminadas",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(DeudaInsuficienteException.class)
    public ResponseEntity<ApiError> handleDeudaInsuficienteException(DeudaInsuficienteException ex) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Deuda insuficiente",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(LimiteCreditoExcedidoException.class)
    public ResponseEntity<ApiError> handleLimiteCreditoExcedidoException(LimiteCreditoExcedidoException ex) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Límite de crédito excedido",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(SaldoInsuficienteException.class)
    public ResponseEntity<ApiError> handleSaldoInsuficienteException(SaldoInsuficienteException ex) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Saldo insuficiente",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(CategoriaNombreDuplicadoException.class)
    public ResponseEntity<ApiError> handleCategoriaNombreDuplicadoException(CategoriaNombreDuplicadoException ex) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Categoría duplicada",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(CategoriaConMovimientosException.class)
    public ResponseEntity<ApiError> handleCategoriaConMovimientosException(CategoriaConMovimientosException ex) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Categoría con movimientos",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(CuentaConMovimientosException.class)
    public ResponseEntity<ApiError> handleCuentaConMovimientosException(CuentaConMovimientosException ex) {

        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Cuenta con movimientos",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(DatosCuentaInvalidosException.class)
    public ResponseEntity<ApiError> handleDatosCuentaInvalidos(DatosCuentaInvalidosException ex) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Datos de la cuenta inválidos",
                List.of(ex.getMessage())
        );
    }

    @ExceptionHandler(MovimientoDatosInvalidosException.class)
    public ResponseEntity<ApiError> manejarDatosInvalidos(MovimientoDatosInvalidosException ex) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Datos del movimiento inválidos",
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