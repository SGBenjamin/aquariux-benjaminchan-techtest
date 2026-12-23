package com.aquariux.technical.assessment.trade.service.impl;

import com.aquariux.technical.assessment.trade.dto.request.*;
import com.aquariux.technical.assessment.trade.dto.response.*;
import com.aquariux.technical.assessment.trade.entity.*;
import com.aquariux.technical.assessment.trade.enums.*;
import com.aquariux.technical.assessment.trade.exception.*;
import com.aquariux.technical.assessment.trade.mapper.*;
import com.aquariux.technical.assessment.trade.service.*;
import lombok.*;
import org.springframework.http.*;
import org.springframework.stereotype.*;
import org.springframework.transaction.annotation.*;

import java.math.*;
import java.time.*;

@Service
@RequiredArgsConstructor
public class TradeServiceImpl implements TradeServiceInterface {

    private final TradeMapper tradeMapper;
    // Add additional beans here if needed for your implementation
    private final CryptoPairMapper cryptoPairMapper;
    private final CryptoPriceMapper cryptoPriceMapper;
    private final UserWalletMapper userWalletMapper;
    private final UserMapper userMapper;
    private static final Duration MAX_PRICE_AGE = Duration.ofSeconds(60);

    @Override
    @Transactional
    //to make sure that all database changes succeed or all will be rolled back to initial state
    public TradeResponse executeTrade(TradeRequest tradeRequest) {

        // validate the request before any query/transactions are to be carried out.
        validateRequest(tradeRequest);

        //lock the user row so that no simultaneous changes for the user can happen
        if (userMapper.lockUserById(tradeRequest.getUserId()) == null) {
            throw new TradeException(HttpStatus.NOT_FOUND, "User not found");
        }

        //check that the cryptoPair is found
        CryptoPair cryptoPair =
                cryptoPairMapper.findCryptoPairByPairName(tradeRequest.getPairName());
        if (cryptoPair == null) {
            throw new TradeException(HttpStatus.NOT_FOUND, "Crypto Pair " +
                    "not found");
        }
        //get current price based on trade type and pair name
        BigDecimal price = getCurrentPrice(tradeRequest);
        //calculate total transaction amount
        BigDecimal totalAmount = (price.multiply(tradeRequest.getTradeQuantity())).setScale(8,
                RoundingMode.HALF_UP);
        if (totalAmount.signum() == 0) {
            throw new TradeException(HttpStatus.BAD_REQUEST, "Transaction Amount is too small");
        }

        boolean toBuy = tradeRequest.getTradeType() == TradeType.BUY;
        Long debitSymbolId = toBuy ? cryptoPair.getQuoteSymbolId() : cryptoPair.getBaseSymbolId();
        Long creditSymbolId = toBuy ? cryptoPair.getBaseSymbolId() : cryptoPair.getQuoteSymbolId();
        BigDecimal debitAmount = toBuy ? totalAmount : tradeRequest.getTradeQuantity();
        BigDecimal creditAmount = toBuy ? tradeRequest.getTradeQuantity() : totalAmount;

        if (userWalletMapper.debit(tradeRequest.getUserId(), debitSymbolId, debitAmount) == 0) {
            throw new TradeException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient Funds");
        }
        if (userWalletMapper.credit(tradeRequest.getUserId(), creditSymbolId, creditAmount) == 0) {
            UserWallet wallet = new UserWallet();
            wallet.setUserId(tradeRequest.getUserId());
            wallet.setSymbolId(creditSymbolId);
            wallet.setBalance(creditAmount);
            userWalletMapper.insertWallet(wallet);
        }
        Trade trade = new Trade();
        trade.setUserId(tradeRequest.getUserId());
        trade.setCryptoPairId(cryptoPair.getId());
        trade.setTradeType(tradeRequest.getTradeType().name());
        trade.setTradeTime(LocalDateTime.now());
        trade.setQuantity(tradeRequest.getTradeQuantity());
        trade.setPrice(price);
        trade.setTotalAmount(totalAmount);
        tradeMapper.insertTrade(trade);
        TradeResponse response = new TradeResponse();
        response.setTradeId(trade.getId());
        response.setPairName(tradeRequest.getPairName());
        response.setTotalTradeAmount(totalAmount);
        response.setTradeCompletionTime(trade.getTradeTime());
        response.setTradePrice(trade.getPrice());
        response.setTradeQuantity(trade.getQuantity());
        response.setUserId(trade.getUserId());
        response.setTradeType(tradeRequest.getTradeType());

        return response;
    }


    private BigDecimal getCurrentPrice(TradeRequest tradeRequest) {
        CryptoPrice pairPrice =
                cryptoPriceMapper.findLatestPriceForPairName(tradeRequest.getPairName());
        LocalDateTime oldestAllowed = LocalDateTime.now().minus(MAX_PRICE_AGE);
        if (pairPrice == null || pairPrice.getCreatedAt().isBefore(oldestAllowed)) {
            throw new TradeException(HttpStatus.SERVICE_UNAVAILABLE, "No Current price available " +
                    "or price has expired");
        }
        return tradeRequest.getTradeType() == TradeType.BUY ? pairPrice.getAskPrice() :
                pairPrice.getBidPrice();
    }

    private void validateRequest(TradeRequest tradeRequest) {
        //check that request fields are not null
        if (tradeRequest.getPairName() == null ||
                tradeRequest.getTradeQuantity() == null ||
                tradeRequest.getTradeType() == null ||
                tradeRequest.getUserId() == null) {
            throw new TradeException(HttpStatus.BAD_REQUEST, "One or more request fields are null");
        }
        //check that trade quantity is more than zero
        if (tradeRequest.getTradeQuantity().signum() <= 0) {
            throw new TradeException(HttpStatus.BAD_REQUEST, "Trade Quantity must be more than 0");
        }
        //check that trade quantity does not contain more than 8 decimal place digits
        BigDecimal normalizedTradeQuant = tradeRequest.getTradeQuantity().stripTrailingZeros();
        if (normalizedTradeQuant.scale() > 8 ||
                normalizedTradeQuant.precision() - normalizedTradeQuant.scale() > 12) {
            throw new TradeException(HttpStatus.BAD_REQUEST, "Trade Quantity can only have 12 " +
                    "whole digits and 8 decimal place digits");
        }
    }
}