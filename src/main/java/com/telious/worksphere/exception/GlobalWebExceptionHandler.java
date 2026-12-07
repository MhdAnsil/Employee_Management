package com.telious.worksphere.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Centralised error handling for the Thymeleaf (MVC) side of the app.
 *
 * <p>SECURITY: we log the real exception for ourselves but render a generic
 * error page to the user - stack traces and internal messages are never shown.
 * This advice targets only {@code @Controller} beans (the web package); the REST
 * API has its own JSON handler ({@link RestExceptionHandler}).
 */
@ControllerAdvice(basePackages = "com.telious.worksphere.web")
public class GlobalWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalWebExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public String handleNotFound(ResourceNotFoundException ex, Model model) {
        log.warn("Resource not found: {}", ex.getMessage());
        model.addAttribute("message", "The item you requested could not be found.");
        return "error/404";
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccessDenied(AccessDeniedException ex, Model model) {
        // IDOR / forbidden access attempts land here.
        log.warn("Access denied: {}", ex.getMessage());
        model.addAttribute("message", "You do not have permission to perform this action.");
        return "error/403";
    }

    @ExceptionHandler(BusinessException.class)
    public String handleBusiness(BusinessException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "error/400";
    }

    @ExceptionHandler(Exception.class)
    public String handleGeneric(Exception ex, Model model) {
        // Full detail to the server log only.
        log.error("Unexpected error", ex);
        model.addAttribute("message", "Something went wrong. Please try again later.");
        return "error/500";
    }
}
