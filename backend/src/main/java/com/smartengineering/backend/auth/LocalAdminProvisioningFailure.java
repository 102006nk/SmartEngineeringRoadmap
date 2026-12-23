package com.smartengineering.backend.auth;

final class LocalAdminProvisioningFailure extends IllegalStateException {

    enum Category {
        SECURE_INPUT_UNAVAILABLE,
        EMPTY_PASSWORD,
        PASSWORD_MISMATCH,
        INVALID_ACCOUNT_INPUT,
        DUPLICATE_EMAIL,
        DATABASE_CHECK,
        PASSWORD_PROCESSING,
        DATABASE_WRITE,
        INITIALIZATION_OR_GUARD
    }

    private final Category category;

    LocalAdminProvisioningFailure(Category category) {
        super(category.name());
        this.category = category;
    }

    Category category() {
        return category;
    }
}
