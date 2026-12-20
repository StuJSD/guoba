package guoba.common.jackson;

import guoba.common.response.PageResult;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuobaFormatModuleTest {

    private final ObjectMapper mapper = JsonMapper.builder().addModule(new GuobaFormatModule()).build();

    @Test
    void dateTimeIsFormattedInShanghaiZone() throws Exception {
        LocalDateTime local = LocalDateTime.of(2026, 12, 5, 10, 0, 0);
        assertEquals("\"2026/12/05 10:00:00\"", mapper.writeValueAsString(local));
        Instant instant = local.atZone(GuobaFormatModule.ZONE).toInstant();
        assertEquals("\"2026/12/05 10:00:00\"", mapper.writeValueAsString(instant));
        assertEquals(local, mapper.readValue("\"2026/12/05 10:00:00\"", LocalDateTime.class));
    }

    @Test
    void amountIsTwoDecimalStringOnWriteAndParsedOnRead() throws Exception {
        assertEquals("\"20.00\"", mapper.writeValueAsString(new BigDecimal("20")));
        assertEquals("\"0.10\"", mapper.writeValueAsString(new BigDecimal("0.1")));
        assertEquals("20.00", mapper.readValue("\"20\"", BigDecimal.class).toPlainString());
        assertEquals("20.01", mapper.readValue("\"20.005\"", BigDecimal.class).toPlainString());
    }

    @Test
    void longIsSerializedAsString() throws Exception {
        Long boxed = 10001L;
        long primitive = 10001L;
        assertEquals("\"10001\"", mapper.writeValueAsString(boxed));
        assertEquals("\"10001\"", mapper.writeValueAsString(primitive));
    }

    @Test
    void pageResultKeepsTotalAndPagesAsNumbers() throws Exception {
        String json = mapper.writeValueAsString(PageResult.of(List.of("x"), 100L, 1, 20));
        JsonNode node = mapper.readTree(json);
        assertTrue(node.get("total").isNumber());
        assertEquals(100L, node.get("total").asLong());
        assertTrue(node.get("pages").isNumber());
        assertEquals(5L, node.get("pages").asLong());
    }
}
