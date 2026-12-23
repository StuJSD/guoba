package com.guoba.member.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 审计日志表，平台管理员全量查询操作也必须落此表，只追加不修改（audit_log）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("audit_log")
public class AuditLog extends SellerScopedEntity {

    /** 操作人ID；商户操作员与会员分体系 */
    @TableField("operator_id")
    private Long operatorId;

    /** 操作人显示名快照 */
    @TableField("operator_name")
    private String operatorName;

    /** 操作角色：ADMIN、WAREHOUSE、MEMBER、SYSTEM、PLATFORM_OPERATOR */
    @TableField("operator_role")
    private String operatorRole;

    /** 业务类型：PRODUCT_ON_SALE、PRICE_CHANGE、REFUND、STOCK_ADJUST、FULL_VIEW_QUERY等 */
    @TableField("biz_type")
    private String bizType;

    /** 业务单号 */
    @TableField("biz_no")
    private String bizNo;

    /** 动作：CREATE、UPDATE、DELETE、QUERY、APPROVE、REJECT */
    @TableField("action")
    private String action;

    /** 变更前摘要，JSON字符串，脱敏后写入 */
    @TableField("before_value")
    private String beforeValue;

    /** 变更后摘要，JSON字符串，脱敏后写入 */
    @TableField("after_value")
    private String afterValue;

    /** 操作原因或全量查询用途 */
    @TableField("reason")
    private String reason;

    /** 影响或返回记录条数，全量查询默认限量1000 */
    @TableField("result_count")
    private Integer resultCount;

    /** 链路追踪ID，MQ与Feign透传 */
    @TableField("trace_id")
    private String traceId;
}
