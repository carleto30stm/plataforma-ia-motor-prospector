package group.ayi.prospector.infrastructure.provider;

import group.ayi.prospector.engines.knowledge.IcpExtraction;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The schema Gemini needs is derived by reflection over the Engines' real extraction DTOs.
 * {@code IcpExtraction} exercises every shape those DTOs use: string lists, a nested record
 * list, and nullable Integer fields.
 */
class GeminiSchemaTest {

    @Test
    @SuppressWarnings("unchecked")
    void reflectsListsAndRequiredStringFields() {
        Map<String, Object> schema = GeminiSchema.of(IcpExtraction.class);

        assertEquals("OBJECT", schema.get("type"));
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");
        assertEquals(Map.of("type", "ARRAY", "items", Map.of("type", "STRING")), properties.get("industries"));

        List<String> required = (List<String>) schema.get("required");
        assertTrue(required.contains("industries"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void reflectsNestedRecordLists() {
        Map<String, Object> schema = GeminiSchema.of(IcpExtraction.class);
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        Map<String, Object> personas = (Map<String, Object>) properties.get("buyerPersonas");
        assertEquals("ARRAY", personas.get("type"));
        Map<String, Object> persona = (Map<String, Object>) personas.get("items");
        assertEquals("OBJECT", persona.get("type"));
        Map<String, Object> personaProperties = (Map<String, Object>) persona.get("properties");
        assertEquals(Map.of("type", "STRING"), personaProperties.get("role"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void boxedIntegerFieldsAreNullableAndNotRequired() {
        Map<String, Object> schema = GeminiSchema.of(IcpExtraction.class);
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        Map<String, Object> minEmployees = (Map<String, Object>) properties.get("minEmployees");
        assertEquals("INTEGER", minEmployees.get("type"));
        assertEquals(true, minEmployees.get("nullable"));

        List<String> required = (List<String>) schema.get("required");
        assertFalse(required.contains("minEmployees"));
        assertFalse(required.contains("maxEmployees"));
    }
}
