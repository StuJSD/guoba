package guoba.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 实体公共父类：雪花主键、审计时间、乐观锁与逻辑删除。
 * 不含 seller_id，供无销方归属的表直接继承。
 */
@Data
public abstract class BaseEntity {

    /** 主键，雪花ID，不由数据库自增 */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 乐观锁版本号 */
    @Version
    @TableField("version")
    private Integer version;

    /** 逻辑删除：0正常，1已删除 */
    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
}
