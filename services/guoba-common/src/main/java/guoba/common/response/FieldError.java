package guoba.common.response;

/** 参数校验错误明细（03-03 §2.4）：{@code {field, message}}。 */
public record FieldError(String field, String message) {

    public static FieldError of(String field, String message) {
        return new FieldError(field, message);
    }
}
