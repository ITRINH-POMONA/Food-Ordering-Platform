package com.foodordering.order.validation;

public record ValidationResult(boolean valid, String reason) {

    private static final ValidationResult OK = new ValidationResult(true, null);

    public static ValidationResult ok() {
        return OK;
    }

    public static ValidationResult fail(String reason) {
        return new ValidationResult(false, reason);
    }
}
