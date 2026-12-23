package com.guoba.member.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.member.entity.AuditLog;
import com.guoba.member.mapper.AuditLogMapper;
import org.springframework.stereotype.Service;

/**
 * audit_log 服务。
 */
@Service
public class AuditLogService extends ServiceImpl<AuditLogMapper, AuditLog> {
}
