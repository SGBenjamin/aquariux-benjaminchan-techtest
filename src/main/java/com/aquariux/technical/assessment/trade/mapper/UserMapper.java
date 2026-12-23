package com.aquariux.technical.assessment.trade.mapper;

import org.apache.ibatis.annotations.*;

@Mapper
public interface UserMapper {
    // Locks the user row so one user's trades run one at a time; other users are unaffected
    @Select("SELECT id FROM users WHERE id = #{userId} FOR UPDATE")
    Long lockUserById(Long userId);
}