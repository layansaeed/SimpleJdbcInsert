package com.example.beans.controller;

import com.example.beans.model.EntityDefinition;
import com.example.beans.repository.GenericEntityRepository;
import com.example.beans.service.DynamicBeanService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for dynamic entity operations.
 * Handles insertion and retrieval of entities configured in XML.
 */

@RestController
@RequestMapping("/api/entity")
public class EntityController {
    private final Logger logger = LoggerFactory.getLogger(EntityController.class);
    @Autowired
    private DynamicBeanService beanService;

    @Autowired
    private GenericEntityRepository genericRepo;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Insert a new entity into the database.
     * Entity structure is loaded from XML configuration, data comes from request body.
     *
     * @param beanId Bean identifier from XML configuration
     * @param data   Field values to insert
     * @return Response containing success status and generated ID
     */
    @PostMapping("/{beanId}")
    public ResponseEntity<Map<String, Object>> insertEntity(
            @PathVariable String beanId,
            @RequestBody Map<String, Object> data
    ) {
        logger.info("Received insert request for beanId: {}", beanId);
        logger.debug("Request data: {}", data);

        try {
            EntityDefinition entityStructure = beanService.getDynamicBean(beanId);
            logger.debug("Found entity: {} (table: {})",
                    entityStructure.getEntityName(),
                    entityStructure.getFullTableName());

            EntityDefinition freshEntity = createFreshEntity(entityStructure, data);
            //Long generatedId = genericRepo.insert(freshEntity);
            genericRepo.insert(freshEntity);

            Map<String, Object> response = buildSuccessResponse(
                    entityStructure,
                    beanId, //generatedId,
                    data);

            logger.info("Successfully inserted entity {}", beanId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Failed to insert entity {}: {}", beanId, e.getMessage(), e);

            return ResponseEntity.badRequest().body(buildErrorResponse(e));
        }
    }

    /**
     * Delete an entity from the database by ID.
     *
     * @param beanId Bean identifier from XML configuration
     * @param id Primary key value to delete
     * @return Response containing success status
     */
//    @DeleteMapping("/{beanId}/{id}")
//    public ResponseEntity<Map<String, Object>> deleteEntity(
//            @PathVariable String beanId,
//            @PathVariable String id
//    ) {
//        log.info("Received delete request for beanId: {} with ID: {}", beanId, id);
//
//        try {
//            EntityDefinition entityStructure = beanService.getDynamicBean(beanId);
//            log.debug("Found entity: {} (table: {})",
//                    entityStructure.getEntityName(),
//                    entityStructure.getFullTableName());
//
//            Object typedId = convertIdToCorrectType(id, entityStructure);
//            int rowsDeleted = genericRepo.delete(entityStructure, typedId);
//
//            Map<String, Object> response = buildDeleteSuccessResponse(
//                    entityStructure,
//                    beanId,
//                    id,
//                    rowsDeleted
//            );
//
//            if (rowsDeleted > 0) {
//                log.info("Successfully deleted entity {} with ID: {}", beanId, id);
//                return ResponseEntity.ok(response);
//            } else {
//                log.warn("Entity {} with ID {} not found", beanId, id);
//                response.put("success", false);
//                response.put("message", "Entity not found");
//                return ResponseEntity.status(404).body(response);
//            }
//
//        } catch (Exception e) {
//            log.error("Failed to delete entity {} with ID {}: {}", beanId, id, e.getMessage(), e);
//            return ResponseEntity.badRequest().body(buildErrorResponse(e));
//        }
//    }
    /**
     * Convert ID from String to the correct type based on primary key metadata.
     */
    private Object convertIdToCorrectType(String id, EntityDefinition entity) {
        String pkType = entity.getPrimaryKeyField().getJavaType();

        return switch (pkType) {
            case "Long" -> Long.parseLong(id);
            case "Integer" -> Integer.parseInt(id);
            case "String" -> id;
            default -> id;
        };
    }

    /**
     * Retrieve all available entities from XML configuration.
     *
     * @return List of all configured entities with metadata
     */
    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getAllEntities() {
        logger.info("Retrieving all configured entities");

        String[] allBeans = beanService.getAllBeans();
        List<Map<String, String>> entities = new ArrayList<>();

        for (String beanName : allBeans) {
            EntityDefinition entity = beanService.getDynamicBean(beanName);
            entities.add(buildEntityInfo(entity));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("entities", entities);
        response.put("count", allBeans.length);

        logger.info("Found {} configured entities", allBeans.length);
        return ResponseEntity.ok(response);
    }

    /**
     * Create a fresh entity instance with data from API request.
     */
    private EntityDefinition createFreshEntity(
            EntityDefinition structure,
            Map<String, Object> data
    ) {
        EntityDefinition freshEntity = new EntityDefinition();
        freshEntity.setEntityName(structure.getEntityName());
        freshEntity.setTableName(structure.getTableName());
        freshEntity.setSchema(structure.getSchema());
        freshEntity.setFields(structure.getFields());
        freshEntity.setFieldMetadata(structure.getFieldMetadata());
        freshEntity.setData(data);
        return freshEntity;
    }

    /**
     * Build success response for insert operation.
     */
    private Map<String, Object> buildSuccessResponse(
            EntityDefinition structure,
            String beanId,
            Map<String, Object> data
    ) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("entity", structure.getEntityName());
        response.put("beanId", beanId);
      //  response.put("generatedId", generatedId);
        response.put("insertedData", data);
        return response;
    }

    /**
     * Build success response for delete operation.
     */
    private Map<String, Object> buildDeleteSuccessResponse(
            EntityDefinition structure,
            String beanId,
            String id,
            int rowsDeleted
    ) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("entity", structure.getEntityName());
        response.put("beanId", beanId);
        response.put("deletedId", id);
        response.put("rowsDeleted", rowsDeleted);
        return response;
    }


    /**
     * Build error response for failed operations.
     */
    private Map<String, Object> buildErrorResponse(Exception e) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", "Failed: " + e.getMessage());
        return response;
    }

    /**
     * Build entity information map for listing.
     */
    private Map<String, String> buildEntityInfo(EntityDefinition entity) {
        Map<String, String> info = new HashMap<>();
        info.put("beanId", entity.getBeanId());
        info.put("entityName", entity.getEntityName());
        info.put("endpoint", entity.getEndpoint());
        info.put("table", entity.getFullTableName());
        return info;
    }
}