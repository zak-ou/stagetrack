package io.stagetrack.common.error;

import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// Spring MVC fournit les réponses ProblemDetail pour les exceptions HTTP standard.
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
}
