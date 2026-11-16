package com.yojak.backend.exception;

public class AccountLockedException extends RuntimeException {

    private final long retryAfterSeconds;

    public AccountLockedException(long retryAfterSeconds, boolean justLocked) {
        super(buildMessage(retryAfterSeconds, justLocked));
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    private static String buildMessage(long seconds, boolean justLocked) {
        String duration = humanize(seconds);
        if (justLocked) {
            return "Too many failed attempts. Your account is locked for " + duration + ".";
        }
        return "Your account is temporarily locked. Try again in " + duration + ".";
    }

    private static String humanize(long seconds) {
        long minutes = (seconds + 59) / 60;
        if (minutes <= 1) return "1 minute";
        if (minutes % 60 == 0) {
            long hours = minutes / 60;
            return hours + (hours == 1 ? " hour" : " hours");
        }
        return minutes + " minutes";
    }
}