package group.ayi.prospector.infrastructure.provider;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds a Gemini {@code responseSchema} (OpenAPI-style, uppercase type names) by reflecting
 * over a record type. Supports the shapes the Engines' extraction DTOs actually use: String,
 * boxed Integer, List, and nested records.
 *
 * <p>A boxed {@code Integer} field is treated as optional/nullable — the Engines already
 * handle a missing size range as "unspecified" (see {@code KnowledgeEngine}). Every other
 * field is required, so the model always returns a value (an empty string/array if it has
 * nothing to report).
 */
final class GeminiSchema {

    private GeminiSchema() {
    }

    static Map<String, Object> of(Class<?> type) {
        return schemaFor(type);
    }

    private static Map<String, Object> schemaFor(Type type) {
        if (type == String.class) {
            return Map.of("type", "STRING");
        }
        if (type == Integer.class) {
            Map<String, Object> schema = new LinkedHashMap<>();
            schema.put("type", "INTEGER");
            schema.put("nullable", true);
            return schema;
        }
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() == List.class) {
            return Map.of("type", "ARRAY", "items", schemaFor(parameterized.getActualTypeArguments()[0]));
        }
        if (type instanceof Class<?> cls && cls.isRecord()) {
            return objectSchemaFor(cls);
        }
        throw new IllegalArgumentException("GeminiSchema does not support type: " + type);
    }

    private static Map<String, Object> objectSchemaFor(Class<?> record) {
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();
        for (RecordComponent component : record.getRecordComponents()) {
            properties.put(component.getName(), schemaFor(component.getGenericType()));
            if (component.getType() != Integer.class) {
                required.add(component.getName());
            }
        }
        return Map.of("type", "OBJECT", "properties", properties, "required", required);
    }
}
