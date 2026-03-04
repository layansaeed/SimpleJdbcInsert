package com.example.beans.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Container for entity metadata and data.
 * Represents a database table with its configuration and values.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EntityDefinition {

    private String entityName;
    private String tableName;
    private String schema;
    private String beanId;
    private String endpoint;
    private Map<String, String> fields;
    private Map<String, Object> data;
    private Map<String, FieldMetadata> fieldMetadata;
    private boolean insertOnStartup;

    /**
     * Get field value by name.
     *
     * @param fieldName Field name
     * @return Field value or null if not present
     */
    public Object get(String fieldName) {
        return data != null ? data.get(fieldName) : null;
    }

    /**
     * Get primary key field metadata.
     *
     * @return Primary key field metadata or null if none defined
     */
    public FieldMetadata getPrimaryKeyField() {
        if (fieldMetadata == null) {
            return null;
        }

        return fieldMetadata.values().stream()
                .filter(FieldMetadata::isPrimaryKey)
                .findFirst()
                .orElse(null);
    }

    /**
     * Get primary key value from data.
     *
     * @return Primary key value or null
     */
    public Object getPrimaryKeyValue() {
        FieldMetadata pkField = getPrimaryKeyField();
        if (pkField == null) {
            return null;
        }

        return data != null ? data.get(pkField.getJavaFieldName()) : null;
    }

    /**
     * Get full table name including schema.
     *
     * @return Qualified table name (e.g., "dbo.PERSON")
     */
    public String getFullTableName() {
        if (schema != null && !schema.isEmpty()) {
            return schema + "." + tableName;
        }
        return tableName;
    }

    /**
     * Print all fields with metadata (for debugging).
     */
    public void printAllFields() {
        System.out.println("Entity: " + entityName);
        System.out.println("Table: " + getFullTableName());
        System.out.println("Fields:");

        for (Map.Entry<String, FieldMetadata> entry : fieldMetadata.entrySet()) {
            String fieldName = entry.getKey();
            FieldMetadata meta = entry.getValue();
            Object value = data != null ? data.get(fieldName) : null;

            String pkLabel = meta.isPrimaryKey() ? " [PK]" : "";
            String genLabel = meta.isGeneratedValue() ? " [AUTO]" : "";
            String valueStr = value != null ? value.toString() : "(not set)";

            System.out.println("  • " + fieldName + pkLabel + genLabel +
                    " (" + meta.getDbColumnName() + "): " + valueStr);
        }
    }
}