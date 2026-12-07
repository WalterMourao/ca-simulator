package com.controlaccess.controllers.advice;

import com.controlaccess.controllers.controlId.ControlIdSimulationController;
import com.controlaccess.controllers.hikvision.HikvisionSimulationController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice(assignableTypes = {ControlIdSimulationController.class})
public class SimulationExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationExceptions(MethodArgumentNotValidException ex) {
        StringBuilder errors = new StringBuilder("Missing/invalid mandatory parameters: ");
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.append("[").append(error.getField()).append("] ");
        }

        Map<String, String> response = new HashMap<>();
        response.put("error", "validation_failed");
        response.put("message", errors.toString().trim());

        // We use BAD_REQUEST or UNAUTHORIZED depending on context, but BAD_REQUEST is standard for validation
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<?> handleMissingParams(MissingServletRequestParameterException ex) {
        Map<String, String> response = new HashMap<>();
        response.put("error", "validation_failed");
        response.put("message", "Missing mandatory parameter: [" + ex.getParameterName() + "]");
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<?> handleMissingBody(HttpMessageNotReadableException ex) {
        Map<String, String> response = new HashMap<>();
        response.put("error", "validation_failed");
        response.put("message", "Missing or invalid request body");
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
}
