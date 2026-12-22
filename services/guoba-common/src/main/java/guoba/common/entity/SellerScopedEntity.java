package guoba.common.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 带销方归属的实体公共父类：在公共审计字段基础上追加 seller_id。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public abstract class SellerScopedEntity extends BaseEntity {

    /** 销方ID，1=平台自营销方SELLER_SELF */
    @TableField("seller_id")
    private Long sellerId;
}
