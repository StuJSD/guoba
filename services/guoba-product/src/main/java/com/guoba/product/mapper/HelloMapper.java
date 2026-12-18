package com.guoba.product.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface HelloMapper {

    @Select("SELECT NOW()")
    LocalDateTime hello();
}
