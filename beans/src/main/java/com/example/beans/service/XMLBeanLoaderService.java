package com.example.beans.service;

import com.example.beans.model.EntityDefinition;
import com.example.beans.model.FieldMetadata;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.w3c.dom.*;

import javax.xml.parsers.*;
import java.util.*;

/**
 * Service for loading entity configurations from XML file.
 * Parses XML and creates dynamic Spring beans for each entity.
 */
@Slf4j
@Service
public class XMLBeanLoaderService {

    @Autowired
    private DynamicBeanService dynamicBeanService;

    @Autowired
    private ApplicationContext context;

    /**
     * Load all entity configurations from entities-config.xml.
     *
     * @throws Exception if XML file not found or parsing fails
     */
    public void loadBeansFromXML() throws Exception {
        log.info("Loading entity beans from XML configuration");
        reloadBeansInternal();
        log.info("XML loading complete - application ready");
    }

    /**
     * Internal method to parse XML and create beans.
     */
    private void reloadBeansInternal() throws Exception {
        Resource resource = context.getResource("classpath:entities-config.xml");

        if (!resource.exists()) {
            throw new RuntimeException("entities-config.xml not found in classpath!");
        }

        Document doc = parseXMLDocument(resource);
        NodeList entityNodes = doc.getElementsByTagName("entity");

        int count = processEntityNodes(entityNodes);

        log.info("Successfully created {} entity beans: {}",
                count,
                String.join(", ", dynamicBeanService.getAllBeans()));
    }

    /**
     * Parse XML document from resource.
     */
    private Document parseXMLDocument(Resource resource) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(resource.getInputStream());
        doc.getDocumentElement().normalize();
        return doc;
    }

    /**
     * Process all entity nodes from XML.
     */
    private int processEntityNodes(NodeList entityNodes) {
        int count = 0;

        for (int i = 0; i < entityNodes.getLength(); i++) {
            Element entityElement = (Element) entityNodes.item(i);
            EntityDefinition entityDef = parseEntityElement(entityElement);

            dynamicBeanService.createDynamicBean(
                    entityDef.getBeanId(),
                    entityDef
            );

            count++;
        }

        return count;
    }

    /**
     * Parse single entity element from XML.
     */
    private EntityDefinition parseEntityElement(Element entityElement) {
        String entityName = entityElement.getAttribute("name");
        String beanId = entityElement.getAttribute("id");
        String tableName = entityElement.getAttribute("table");
        String schema = entityElement.getAttribute("schema");
        String endpoint = entityElement.getAttribute("endpoint");

        boolean insertOnStartup =
                "true".equalsIgnoreCase(entityElement.getAttribute("insertOnStartup"));

        log.debug("Parsing entity: {} (bean ID: {})", entityName, beanId);

        Map<String, FieldMetadata> fieldMetadata = parseFieldMetadata(entityElement);
        Map<String, String> fields = extractFieldTypes(fieldMetadata);
        Map<String, Object> data = parseData(entityElement, fields);

        EntityDefinition entityDef = new EntityDefinition();
        entityDef.setEntityName(entityName);
        entityDef.setTableName(tableName);
        entityDef.setSchema(schema);
        entityDef.setBeanId(beanId);
        entityDef.setEndpoint(endpoint);
        entityDef.setFields(fields);
        entityDef.setFieldMetadata(fieldMetadata);
        entityDef.setData(data);
        entityDef.setInsertOnStartup(insertOnStartup);

        return entityDef;
    }

    /**
     * Parse field metadata from entity XML element.
     */
    private Map<String, FieldMetadata> parseFieldMetadata(Element entityElement) {
        Map<String, FieldMetadata> fieldMetadata = new LinkedHashMap<>();

        NodeList fieldsNodes = entityElement.getElementsByTagName("fields");
        if (fieldsNodes.getLength() == 0) {
            return fieldMetadata;
        }

        Element fieldsElement = (Element) fieldsNodes.item(0);
        NodeList fieldNodes = fieldsElement.getElementsByTagName("field");

        for (int j = 0; j < fieldNodes.getLength(); j++) {
            Element fieldElement = (Element) fieldNodes.item(j);
            FieldMetadata metadata = parseFieldElement(fieldElement);
            fieldMetadata.put(metadata.getJavaFieldName(), metadata);
        }

        return fieldMetadata;
    }


    /**
     * Parse single field element.
     */
    private FieldMetadata parseFieldElement(Element fieldElement) {
        FieldMetadata metadata = new FieldMetadata();
        //pk & GENERATED  value by default false so check true condition
        //nullable by default true so check false condition but with ! to handle if element is missing
        //when I use "true".equalsIgnoreCase() to check XML attribute = true (case-insensitive)
        metadata.setJavaFieldName(fieldElement.getAttribute("name"));
        metadata.setDbColumnName(fieldElement.getAttribute("column"));
        metadata.setJavaType(fieldElement.getAttribute("type"));
      //fieldElement.getAttribute("primaryKey").equalsIgnoreCase("true");-> if fieldElement=null will throw null pointer exception
        //so use it like:
        metadata.setPrimaryKey("true".equalsIgnoreCase(
                fieldElement.getAttribute("primaryKey")));
        metadata.setGeneratedValue("true".equalsIgnoreCase(
                fieldElement.getAttribute("generatedValue")));
        metadata.setGenerationStrategy(fieldElement.getAttribute("generationStrategy"));
        metadata.setNullable(!"false".equalsIgnoreCase(
                fieldElement.getAttribute("nullable")));
        metadata.setDefaultValue(fieldElement.getAttribute("defaultValue"));

        return metadata;
    }

    /**
     * Extract simple field type map from metadata.
     */
    private Map<String, String> extractFieldTypes(
            Map<String, FieldMetadata> fieldMetadata) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldMetadata metadata : fieldMetadata.values()) {
            fields.put(metadata.getJavaFieldName(), metadata.getJavaType());
        }
        return fields;
    }

    /**
     * Parse data values from XML (if present).
     */
    private Map<String, Object> parseData(
            Element entityElement,
            Map<String, String> fields) {
        Map<String, Object> data = new HashMap<>();

        NodeList dataNodes = entityElement.getElementsByTagName("data");
        if (dataNodes.getLength() == 0) {
            return data;
        }

        Element dataElement = (Element) dataNodes.item(0);
        NodeList valueNodes = dataElement.getElementsByTagName("value");

        for (int j = 0; j < valueNodes.getLength(); j++) {
            Element valueElement = (Element) valueNodes.item(j);
            String fieldName = valueElement.getAttribute("field");
            String valueStr = valueElement.getTextContent();
            String fieldType = fields.get(fieldName);

            Object value = convertValue(valueStr, fieldType);
            data.put(fieldName, value);
        }

        return data;
    }

    /**
     * Convert string value to appropriate Java type.
     */
    private Object convertValue(String valueStr, String fieldType) {
        if (valueStr == null || valueStr.isEmpty()) {
            return null;
        }
        if (fieldType == null) {
            return valueStr;
        }

        return switch (fieldType) {
            case "Integer" -> Integer.parseInt(valueStr);
            case "Double" -> Double.parseDouble(valueStr);
            case "Boolean", "boolean" -> Boolean.parseBoolean(valueStr);
            case "Long", "long" -> Long.parseLong(valueStr);
            case "Float", "float" -> Float.parseFloat(valueStr);
            case "Byte", "byte" -> Byte.parseByte(valueStr);
            case "Short", "short" -> Short.parseShort(valueStr);
            case "Character", "char" -> valueStr.isEmpty() ? null : valueStr.charAt(0);
            default -> valueStr;
        };
    }
}