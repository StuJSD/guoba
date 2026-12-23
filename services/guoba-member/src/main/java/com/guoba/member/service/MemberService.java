package com.guoba.member.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.member.entity.Member;
import com.guoba.member.mapper.MemberMapper;
import org.springframework.stereotype.Service;

/**
 * member 全局会员主表服务。
 */
@Service
public class MemberService extends ServiceImpl<MemberMapper, Member> {
}
