package com.smartengineering.backend.auth;

public interface PasswordResetEmailSender {

    String configurationProblem();

    void sendPasswordResetCode(String email, String code);
}
