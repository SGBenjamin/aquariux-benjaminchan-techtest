package com.aquariux.technical.assessment.trade.mapper;

import com.aquariux.technical.assessment.trade.dto.internal.UserWalletDto;
import com.aquariux.technical.assessment.trade.entity.*;
import org.apache.ibatis.annotations.*;

import java.math.*;
import java.util.List;

@Mapper
public interface UserWalletMapper {
    
    @Select("""
            SELECT s.symbol, s.name, uw.balance 
            FROM symbols s 
            INNER JOIN user_wallets uw ON s.id = uw.symbol_id AND uw.user_id = #{userId} 
            ORDER BY s.symbol
            """)
    List<UserWalletDto> findByUserId(Long userId);

    @Update("""
        UPDATE user_wallets
        SET balance = balance - #{amount}, updated_at = CURRENT_TIMESTAMP
        WHERE user_id = #{userId} AND symbol_id = #{symbolId} AND balance >= #{amount}
        """)
    int debit(@Param("userId") Long userId, @Param("symbolId") Long symbolId, @Param("amount") BigDecimal amount);

    @Update("""
        UPDATE user_wallets
        SET balance = balance + #{amount}, updated_at = CURRENT_TIMESTAMP
        WHERE user_id = #{userId} AND symbol_id = #{symbolId}
        """)
    int credit(@Param("userId") Long userId, @Param("symbolId") Long symbolId, @Param("amount") BigDecimal amount);

    @Insert("""
        INSERT INTO user_wallets (user_id, symbol_id, balance)
        VALUES (#{userId}, #{symbolId}, #{balance})
        """)
    void insertWallet(UserWallet wallet);

}