package com.aquariux.technical.assessment.trade.service.impl;


import com.aquariux.technical.assessment.trade.dto.request.*;
import com.aquariux.technical.assessment.trade.dto.response.*;
import com.aquariux.technical.assessment.trade.entity.*;
import com.aquariux.technical.assessment.trade.enums.*;
import com.aquariux.technical.assessment.trade.exception.*;
import com.aquariux.technical.assessment.trade.mapper.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.*;
import org.mockito.*;
import org.mockito.junit.jupiter.*;

import java.math.*;
import java.time.*;

import static org.assertj.core.api.AssertionsForClassTypes.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TradeServiceImplTest {
    @Mock
    private TradeMapper tradeMapper;
    @Mock
    private CryptoPairMapper cryptoPairMapper;
    @Mock
    private CryptoPriceMapper cryptoPriceMapper;
    @Mock
    private UserWalletMapper userWalletMapper;
    @Mock
    private UserMapper userMapper;
    @InjectMocks
    private TradeServiceImpl tradeService;

    @Test
    void executeTrade_Buy() {
        // Given
        mockMarket(LocalDateTime.now());
        when(userWalletMapper.debit(1L, 3L, new BigDecimal("4500.00000000"))).thenReturn(1);
        when(userWalletMapper.credit(1L, 1L, new BigDecimal("0.1"))).thenReturn(1);
        // When
        TradeResponse response = tradeService.executeTrade(request(TradeType.BUY, "0.1"));
        // Then
        assertThat(response.getTradePrice()).isEqualByComparingTo("45000");
        assertThat(response.getTotalTradeAmount()).isEqualByComparingTo("4500");
        verify(tradeMapper).insertTrade(any(Trade.class));
    }

    @Test
    void executeTrade_Sell() {
        // Given
        mockMarket(LocalDateTime.now());
        when(userWalletMapper.debit(1L, 1L, new BigDecimal("0.1"))).thenReturn(1);
        when(userWalletMapper.credit(1L, 3L, new BigDecimal("4490.00000000"))).thenReturn(1);
        // When
        TradeResponse response = tradeService.executeTrade(request(TradeType.SELL, "0.1"));
        // Then
        assertThat(response.getTradePrice()).isEqualByComparingTo("44900");
        assertThat(response.getTotalTradeAmount()).isEqualByComparingTo("4490");
        verify(tradeMapper).insertTrade(any(Trade.class));
    }

    @Test
    void executeTrade_InsufficientFunds_ShouldThrowAndNotSaveTrade() {
        mockMarket(LocalDateTime.now());
        when(userWalletMapper.debit(1L, 3L, new BigDecimal("4500.00000000"))).thenReturn(0);
        assertThatThrownBy(() -> tradeService.executeTrade(request(TradeType.BUY, "0.1")))
                .isInstanceOf(TradeException.class)
                .hasMessage("Insufficient Funds");
        verify(tradeMapper, never()).insertTrade(any());
    }

    @Test
    void executeTrade_FirstPurchase_ShouldCreateWallet() {
        mockMarket(LocalDateTime.now());
        when(userWalletMapper.debit(1L, 3L, new BigDecimal("4500.00000000"))).thenReturn(1);
        when(userWalletMapper.credit(1L, 1L, new BigDecimal("0.1"))).thenReturn(0);

        tradeService.executeTrade(request(TradeType.BUY, "0.1"));

        UserWallet expected = new UserWallet();
        expected.setUserId(1L);
        expected.setSymbolId(1L);
        expected.setBalance(new BigDecimal("0.1"));
        verify(userWalletMapper).insertWallet(expected);
    }

    private TradeRequest request(TradeType type, String quantity) {
        TradeRequest request = new TradeRequest();
        request.setUserId(1L);
        request.setTradeType(type);
        request.setPairName("BTCUSDT");
        request.setTradeQuantity(new BigDecimal(quantity));
        return request;
    }


    // BTC = symbol 1, USDT = symbol 3, bid 44900, ask 45000
    private void mockMarket(LocalDateTime priceTime) {
        CryptoPair pair = new CryptoPair();
        pair.setId(1L);
        pair.setBaseSymbolId(1L);
        pair.setQuoteSymbolId(3L);
        CryptoPrice price = new CryptoPrice();
        price.setBidPrice(new BigDecimal("44900"));
        price.setAskPrice(new BigDecimal("45000"));
        price.setCreatedAt(priceTime);
        when(userMapper.lockUserById(1L)).thenReturn(1L);
        when(cryptoPairMapper.findCryptoPairByPairName("BTCUSDT")).thenReturn(pair);
        when(cryptoPriceMapper.findLatestPriceForPairName("BTCUSDT")).thenReturn(price);
    }
}
