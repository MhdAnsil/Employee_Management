package com.telious.worksphere.exception;

/**
 * Thrown when a business rule is violated, e.g. applying for more days than the
 * remaining leave balance, or a duplicate attendance entry. The PL/SQL
 * procedure's user-defined error (-20001) is translated into this exception so
 * the UI/API can show a clean message instead of a raw database error.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
