package com.guoba.member.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.guoba.member.entity.Member;
import org.apache.ibatis.annotations.Mapper;

/**
 * member 全局会员主表 Mapper（插件白名单豁免）。
 */
@Mapper
public interface MemberMapper extends BaseMapper<Member> {
}
