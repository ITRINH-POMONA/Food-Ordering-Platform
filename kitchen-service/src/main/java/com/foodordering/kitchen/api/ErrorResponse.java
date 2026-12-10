package com.foodordering.kitchen.api;

/** The JSON body of every error response: {"reason": "..."}, the same shape as the other services. */
public record ErrorResponse(String reason) {
}
