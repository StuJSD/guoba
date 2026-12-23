package com.guoba.member.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.guoba.member.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * audit_log Mapper。
 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
