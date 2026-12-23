package com.guoba.member.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.member.entity.MemberAddress;
import com.guoba.member.mapper.MemberAddressMapper;
import org.springframework.stereotype.Service;

/**
 * member_address 服务。
 */
@Service
public class MemberAddressService extends ServiceImpl<MemberAddressMapper, MemberAddress> {
}
