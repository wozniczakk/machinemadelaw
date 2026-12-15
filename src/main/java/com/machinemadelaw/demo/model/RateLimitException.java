package com.machinemadelaw.demo.model;

/** The provider kept refusing requests (rate limit or overload), e.g. because the daily quota is used up. */
public class RateLimitException extends RuntimeException {

    public RateLimitException(String message) {
        super(message);
    }
}
