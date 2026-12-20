package guoba.common.jackson;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 全局数据格式模块（03-03 §2.7）：
 * <ul>
 *   <li>日期时间统一 {@code yyyy/MM/dd HH:mm:ss}，时区固定北京时间；</li>
 *   <li>金额统一两位小数十进制字符串，Java 侧保持 {@link BigDecimal}；</li>
 *   <li>Long 统一序列化为字符串，规避 JS Number 的 2^53 精度上限（雪花 ID 为 19 位）。</li>
 * </ul>
 * <p>分页 {@code total} / {@code pages} 等语义上必须保持数字的 long 字段，
 * 用 {@link PlainNumberSerializer} 通过 {@code @JsonSerialize} 局部覆盖。</p>
 */
public final class GuobaFormatModule extends SimpleModule {

    public static final String DATE_TIME_PATTERN = "yyyy/MM/dd HH:mm:ss";
    public static final String DATE_PATTERN = "yyyy/MM/dd";
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN);
    static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DATE_PATTERN);

    public GuobaFormatModule() {
        super("guoba-format");

        addSerializer(Long.class, new LongAsStringSerializer());
        addSerializer(Long.TYPE, new LongAsStringSerializer());

        addSerializer(BigDecimal.class, new BigDecimalAsStringSerializer());
        addDeserializer(BigDecimal.class, new StringToBigDecimalDeserializer());

        addSerializer(LocalDateTime.class, new LocalDateTimeSerializer());
        addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer());
        addSerializer(LocalDate.class, new LocalDateSerializer());
        addDeserializer(LocalDate.class, new LocalDateDeserializer());
        addSerializer(Instant.class, new InstantSerializer());
        addDeserializer(Instant.class, new InstantDeserializer());
        addSerializer(OffsetDateTime.class, new OffsetDateTimeSerializer());
        addDeserializer(OffsetDateTime.class, new OffsetDateTimeDeserializer());
    }

    public static final class LongAsStringSerializer extends ValueSerializer<Long> {
        @Override
        public void serialize(Long value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
            gen.writeString(value.toString());
        }
    }

    public static final class BigDecimalAsStringSerializer extends ValueSerializer<BigDecimal> {
        @Override
        public void serialize(BigDecimal value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
            gen.writeString(value.setScale(2, RoundingMode.HALF_UP).toPlainString());
        }
    }

    public static final class StringToBigDecimalDeserializer extends ValueDeserializer<BigDecimal> {
        @Override
        public BigDecimal deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
            String text = p.getString();
            if (text == null || text.isBlank()) {
                return ctxt.reportInputMismatch(BigDecimal.class, "金额不能为空");
            }
            try {
                return new BigDecimal(text).setScale(2, RoundingMode.HALF_UP);
            } catch (NumberFormatException e) {
                return ctxt.reportInputMismatch(BigDecimal.class, "非法金额格式：%s", text);
            }
        }
    }

    public static final class LocalDateTimeSerializer extends ValueSerializer<LocalDateTime> {
        @Override
        public void serialize(LocalDateTime value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
            gen.writeString(DATE_TIME_FORMATTER.format(value));
        }
    }

    public static final class LocalDateTimeDeserializer extends ValueDeserializer<LocalDateTime> {
        @Override
        public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
            try {
                return LocalDateTime.parse(p.getString(), DATE_TIME_FORMATTER);
            } catch (DateTimeParseException e) {
                return ctxt.reportInputMismatch(LocalDateTime.class, "日期时间须为 %s 格式", DATE_TIME_PATTERN);
            }
        }
    }

    public static final class LocalDateSerializer extends ValueSerializer<LocalDate> {
        @Override
        public void serialize(LocalDate value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
            gen.writeString(DATE_FORMATTER.format(value));
        }
    }

    public static final class LocalDateDeserializer extends ValueDeserializer<LocalDate> {
        @Override
        public LocalDate deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
            try {
                return LocalDate.parse(p.getString(), DATE_FORMATTER);
            } catch (DateTimeParseException e) {
                return ctxt.reportInputMismatch(LocalDate.class, "日期须为 %s 格式", DATE_PATTERN);
            }
        }
    }

    public static final class InstantSerializer extends ValueSerializer<Instant> {
        @Override
        public void serialize(Instant value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
            gen.writeString(DATE_TIME_FORMATTER.format(value.atZone(ZONE).toLocalDateTime()));
        }
    }

    public static final class InstantDeserializer extends ValueDeserializer<Instant> {
        @Override
        public Instant deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
            try {
                return LocalDateTime.parse(p.getString(), DATE_TIME_FORMATTER).atZone(ZONE).toInstant();
            } catch (DateTimeParseException e) {
                return ctxt.reportInputMismatch(Instant.class, "日期时间须为 %s 格式", DATE_TIME_PATTERN);
            }
        }
    }

    public static final class OffsetDateTimeSerializer extends ValueSerializer<OffsetDateTime> {
        @Override
        public void serialize(OffsetDateTime value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {
            gen.writeString(DATE_TIME_FORMATTER.format(value.atZoneSameInstant(ZONE).toLocalDateTime()));
        }
    }

    public static final class OffsetDateTimeDeserializer extends ValueDeserializer<OffsetDateTime> {
        @Override
        public OffsetDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
            try {
                return LocalDateTime.parse(p.getString(), DATE_TIME_FORMATTER).atZone(ZONE).toOffsetDateTime();
            } catch (DateTimeParseException e) {
                return ctxt.reportInputMismatch(OffsetDateTime.class, "日期时间须为 %s 格式", DATE_TIME_PATTERN);
            }
        }
    }
}
