package com.example.beans.repository;

import com.example.beans.model.EntityDefinition;
import com.example.beans.model.FieldMetadata;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generic repository for inserting any entity into the database.
 * Uses metadata from XML to build dynamic insert using SimpleJdbcInsert.
 *
 * No SQL strings
 * Works with dynamic tables/columns
 * Supports generated keys (IDENTITY) when PK is marked generatedValue="true"
 */
@Slf4j
@Repository
public class GenericEntityRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * Insert entity into database using SimpleJdbcInsert (no SQL).
     * Automatically handles auto-generated primary keys.
     *
     * @param entity Entity definition with data to insert
     */
    @Transactional
    public void insert(EntityDefinition entity) {
        log.info("Inserting entity: {} into table: {}", entity.getEntityName(), entity.getFullTableName());

        FieldMetadata pkField = entity.getPrimaryKeyField();

        // Build insert configuration
        //So instead of executing a SQL string, we execute an insert object.
        SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName(entity.getTableName());

        if (entity.getSchema() != null && !entity.getSchema().isBlank()) {
            insert = insert.withSchemaName(entity.getSchema());
        }

        // Build column->value map using your metadata
        Map<String, Object> values = buildInsertValues(entity);

        log.debug("Insert values (column -> value): {}", values);

        // IMPORTANT: tell SimpleJdbcInsert exactly which columns to use
        //row_id never appears in SQL,SQL Server automatically generates it because it’s an IDENTITY column.
        insert = insert.usingColumns(values.keySet().toArray(new String[0]));
        log.info("Columns used for insert: {}", values.keySet());
        if (values.containsKey("row_id")) {
            log.error("BUG: row_id is included in values map!");
        }

        int rows = insert.execute(values);
        log.info("Insert successful! Rows affected: {}", rows);

        // Execute insert (with or without generated key)
//        if (pkField != null && pkField.isGeneratedValue()) {
//            String pkColumn = pkField.getDbColumnName();
//
//            //So Spring does the KeyHolder work for us internally.
//            //executeAndReturnKey() is how you get back the generated PK after insert.
//            Number generatedKey = insert
//                    .usingGeneratedKeyColumns(pkColumn)
//                    .executeAndReturnKey(values);
//
//            log.info("Insert successful! Generated key ({}): {}", pkColumn, generatedKey);
//
//            // Optional: if you want to store it back into the entity data map:
//            // entity.getData().put(pkField.getJavaFieldName(), generatedKey.longValue());
//
//        } else {
//            int rows = insert.execute(values);
//            log.info("Insert successful! Rows affected: {}", rows);
//        }
    }

    /**
     * Build the insert values map from field metadata.
     * - Skips generated PK
     * - Skips nullable fields if value is null
     * - Applies defaultValue if field is NOT nullable and value is null (optional but useful)
     */
    private Map<String, Object> buildInsertValues(EntityDefinition entity) {
        Map<String, Object> values = new LinkedHashMap<>();

        //add a new <entity> in XML, or add new <field> columns, this repository still works without Java changes.
        for (FieldMetadata meta : entity.getFieldMetadata().values()) {
            String javaFieldName = meta.getJavaFieldName();

            // Skip auto-generated primary key field
            if (meta.isPrimaryKey() && meta.isGeneratedValue()) {
                log.trace("Skipping auto-generated field: {}", javaFieldName);
                continue;
            }

            Object value = entity.get(javaFieldName);

            // If null and not nullable, try XML defaultValue (if provided)
            if (value == null && !meta.isNullable()) {
                Object defaultVal = convertDefaultValue(meta.getDefaultValue(), meta.getJavaType());
                if (defaultVal != null) {
                    value = defaultVal;
                    log.trace("Applying defaultValue for {}: {}", javaFieldName, value);
                }
            }

            // Skip nullable fields with null value (same as your current logic)
            if (value == null && meta.isNullable()) {
                log.trace("Skipping nullable field with null value: {}", javaFieldName);
                continue;
            }

            // Put DB column name
            values.put(meta.getDbColumnName(), value);

            log.trace("Field: {} -> {} = {}", javaFieldName, meta.getDbColumnName(), value);
        }

        return values;
    }

    /**
     * Converts defaultValue (string from XML) into the correct Java type.
     * Uses the same type names you already store in XML: "Integer", "Long", "Boolean", etc.
     */
    private Object convertDefaultValue(String defaultValue, String javaType) {
        if (defaultValue == null || defaultValue.isBlank()) {
            return null;
        }
        if (javaType == null || javaType.isBlank()) {
            return defaultValue;
        }

        try {
            return switch (javaType) {
                case "Integer", "int" -> Integer.parseInt(defaultValue);
                case "Long", "long" -> Long.parseLong(defaultValue);
                case "Double", "double" -> Double.parseDouble(defaultValue);
                case "Float", "float" -> Float.parseFloat(defaultValue);
                case "Boolean", "boolean" -> Boolean.parseBoolean(defaultValue);
                case "Short", "short" -> Short.parseShort(defaultValue);
                case "Byte", "byte" -> Byte.parseByte(defaultValue);
                case "Character", "char" -> defaultValue.isEmpty() ? null : defaultValue.charAt(0);
                default -> defaultValue; // String or any unknown type -> keep as string
            };
        } catch (Exception ex) {
            // If conversion fails, fall back to raw string so we don't break your flow
            log.warn("Could not convert defaultValue '{}' to type '{}'. Using raw string.",
                    defaultValue, javaType);
            return defaultValue;
        }
    }
}