package com.example.beans.job;

import com.example.beans.model.EntityDefinition;
import com.example.beans.repository.GenericEntityRepository;
import com.example.beans.service.DynamicBeanService;
import com.example.beans.service.XMLBeanLoaderService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Startup job to initialize entity beans from XML configuration.
 * Can optionally insert sample data on startup by uncommenting insertAllEntities().
 */
@Slf4j
@Component
public class BeanJob {

    @Autowired
    private XMLBeanLoaderService xmlLoader;

    @Autowired
    private DynamicBeanService beanService;

    @Autowired
    private GenericEntityRepository genericRepo;

    /**
     * Initialize entities from XML on application startup.
     * Uncomment insertAllEntities() to auto-insert sample data from XML.
     */
    @PostConstruct
    public void run() {
        try {
            log.info("Starting entity bean initialization");
            xmlLoader.loadBeansFromXML();
            log.info("Entity bean initialization completed successfully");

            // Uncomment to insert sample data from XML on startup:
            insertAllEntities();

        } catch (Exception e) {
            log.error("Failed to initialize entity beans: {}", e.getMessage(), e);
            throw new RuntimeException("Entity initialization failed", e);
        }
    }

    /**
     * Insert all entities loaded from XML into the database.
     * Useful for testing or initial data seeding.
     *
     */
//    private void insertAllEntities() {
//        log.info("========================================");
//        log.info("INSERTING ALL ENTITIES INTO DATABASE");
//        log.info("========================================");
//
//        String[] allBeanNames = beanService.getAllBeans();
//        log.info("Found {} entities to insert", allBeanNames.length);
//        for (String beanName : allBeanNames) {
//
//            EntityDefinition entity = beanService.getDynamicBean(beanName);
//
//            if (!entity.isInsertOnStartup()) {
//                log.info("Skipping insert for entity: {}", beanName);
//                continue;
//            }
//
//        }
//        InsertionSummary summary = insertAllEntitiesInternal(allBeanNames);
//        logInsertionSummary(summary);
//    }

    private void insertAllEntities() {

        log.info("========================================");
        log.info("INSERTING ALL ENTITIES INTO DATABASE");
        log.info("========================================");

        String[] allBeanNames = beanService.getAllBeans();
        log.info("Found {} entities to evaluate", allBeanNames.length);

        List<String> beansToInsert = new ArrayList<>();

        for (String beanName : allBeanNames) {

            EntityDefinition entity = beanService.getDynamicBean(beanName);

            if (!entity.isInsertOnStartup()) {
                log.info("Skipping insert for entity: {}", beanName);
                continue;
            }

            beansToInsert.add(beanName);
        }

        log.info("Entities eligible for insertion: {}", beansToInsert.size());

        InsertionSummary summary =
                insertAllEntitiesInternal(beansToInsert.toArray(new String[0]));

        logInsertionSummary(summary);
    }

    /**
     * Internal method to perform actual insertions.
     *
     * @param beanNames Array of bean names to insert
     * @return Summary of insertion results
     */
    private InsertionSummary insertAllEntitiesInternal(String[] beanNames) {
        int successCount = 0;
        int failCount = 0;

        for (String beanName : beanNames) {
            try {
                EntityDefinition entity = beanService.getDynamicBean(beanName);
                genericRepo.insert(entity);
                log.debug("Successfully inserted {}", beanName);
                //key holder
               // Long generatedId = genericRepo.insert(entity);
                //log.debug("Successfully inserted {} with ID: {}", beanName, generatedId);

                successCount++;

            } catch (Exception e) {
                log.error("Failed to insert {}: {}", beanName, e.getMessage(), e);
                failCount++;
            }
        }

        return new InsertionSummary(beanNames.length, successCount, failCount);
    }

    /**
     * Log insertion summary statistics.
     *
     * @param summary Insertion results
     */
    private void logInsertionSummary(InsertionSummary summary) {
        log.info("========================================");
        log.info("INSERTION SUMMARY");
        log.info("========================================");
        log.info("Total entities: {}", summary.total);
        log.info("Successful: {}", summary.successCount);
        log.info("Failed: {}", summary.failCount);
        log.info("========================================");
    }

    /**
     * Internal class to hold insertion statistics.
     */
    private static class InsertionSummary {
        final int total;
        final int successCount;
        final int failCount;

        InsertionSummary(int total, int successCount, int failCount) {
            this.total = total;
            this.successCount = successCount;
            this.failCount = failCount;
        }
    }
}