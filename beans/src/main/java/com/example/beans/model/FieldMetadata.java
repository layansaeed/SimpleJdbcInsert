package com.example.beans.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Metadata for a single database field.
 * Contains mapping between Java field and database column.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FieldMetadata {
    private String javaFieldName;
    private String dbColumnName;
    private String javaType;
    private boolean primaryKey;
    private boolean generatedValue;
    private String generationStrategy;
    private boolean nullable;
    private String defaultValue;
}