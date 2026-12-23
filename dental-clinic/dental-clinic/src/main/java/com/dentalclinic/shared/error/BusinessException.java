package com.dentalclinic.shared.error;

import lombok.Getter;

/**
 * A request that is understood but not allowed by the rules of the clinic.
 * {@code code} is part of the API contract; the message is text for the user.
 */
@Getter
public class BusinessException extends RuntimeException {

    public enum Kind { INVALID, UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, CONFLICT, RATE_LIMITED, UNAVAILABLE }

    private final Kind kind;
    private final String code;

    private BusinessException(Kind kind, String code, String message) {
        super(message);
        this.kind = kind;
        this.code = code;
    }

    public static BusinessException invalid(String code, String message) {
        return new BusinessException(Kind.INVALID, code, message);
    }

    public static BusinessException unauthenticated(String code, String message) {
        return new BusinessException(Kind.UNAUTHENTICATED, code, message);
    }

    public static BusinessException forbidden(String code, String message) {
        return new BusinessException(Kind.FORBIDDEN, code, message);
    }

    public static BusinessException notFound(String code, String message) {
        return new BusinessException(Kind.NOT_FOUND, code, message);
    }

    public static BusinessException conflict(String code, String message) {
        return new BusinessException(Kind.CONFLICT, code, message);
    }

    public static BusinessException rateLimited(String code, String message) {
        return new BusinessException(Kind.RATE_LIMITED, code, message);
    }

    /** A part of the clinic's setup, such as an email provider, is missing. */
    public static BusinessException unavailable(String code, String message) {
        return new BusinessException(Kind.UNAVAILABLE, code, message);
    }
}
