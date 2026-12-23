package com.aquariux.technical.assessment.trade.exception;


import lombok.*;
import org.springframework.http.*;

@Getter
public class TradeException extends RuntimeException {
    private final HttpStatus status;

    public TradeException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

}
