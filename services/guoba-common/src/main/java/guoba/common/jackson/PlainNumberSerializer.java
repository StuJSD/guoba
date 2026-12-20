package guoba.common.jackson;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/** 覆盖全局 Long→String 规则，用于分页 total / pages 等必须保持 JSON number 的字段。 */
public final class PlainNumberSerializer extends ValueSerializer<Number> {

    @Override
    public void serialize(Number value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
        gen.writeNumber(value.longValue());
    }
}
