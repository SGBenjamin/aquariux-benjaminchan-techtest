package com.aquariux.technical.assessment.trade.dto.response;

import com.aquariux.technical.assessment.trade.enums.*;
import lombok.Data;

import java.math.*;
import java.time.*;

@Data
public class TradeResponse {
    private Long tradeId;
    private Long userId;
    private TradeType tradeType;
    private String pairName;
    private BigDecimal tradeQuantity;
    private BigDecimal tradePrice;
    private BigDecimal totalTradeAmount;
    private LocalDateTime tradeCompletionTime;
}