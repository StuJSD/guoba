package guoba.common.response;

import guoba.common.jackson.PlainNumberSerializer;
import tools.jackson.databind.annotation.JsonSerialize;

import java.util.List;

/** 分页响应（03-03 §2.3）：list / total / pageNum / pageSize / pages 五字段必返。 */
public record PageResult<T>(
        List<T> list,
        @JsonSerialize(using = PlainNumberSerializer.class) long total,
        int pageNum,
        int pageSize,
        @JsonSerialize(using = PlainNumberSerializer.class) long pages) {

    public static <T> PageResult<T> of(List<T> list, long total, int pageNum, int pageSize) {
        long pages = pageSize <= 0 ? 0 : (total + pageSize - 1) / pageSize;
        return new PageResult<>(list, total, pageNum, pageSize, pages);
    }
}
