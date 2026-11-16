package com.yojak.backend.exception;

public class InvalidLoginException extends RuntimeException {

    private final int attemptsRemaining;

    public InvalidLoginException(int attemptsRemaining) {
        super(buildMessage(attemptsRemaining));
        this.attemptsRemaining = attemptsRemaining;
    }

    public int getAttemptsRemaining() {
        return attemptsRemaining;
    }

    private static String buildMessage(int remaining) {
        if (remaining == 1) {
            return "Invalid email or password. 1 attempt remaining before your account is temporarily locked.";
        }
        return "Invalid email or password. " + remaining + " attempts remaining.";
    }
}