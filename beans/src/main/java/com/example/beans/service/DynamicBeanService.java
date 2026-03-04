package com.example.beans.service;

import com.example.beans.model.EntityDefinition;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

/**
 * Service for managing dynamically created entity beans.
 * Creates and retrieves Spring beans based on XML configuration.
 */
@Slf4j
@Service
public class DynamicBeanService {

    @Autowired
    private ApplicationContext context;

    /**
     * Create and register a dynamic Spring bean for an entity.
     *
     * @param beanName  Unique bean identifier
     * @param entityDef Entity configuration and metadata
     */
    public void createDynamicBean(String beanName, EntityDefinition entityDef) {
        log.debug("Creating dynamic bean: {} (entity: {}, table: {})",
                beanName,
                entityDef.getEntityName(),
                entityDef.getFullTableName());

        DefaultListableBeanFactory beanFactory = getBeanFactory();

        if (beanFactory.containsBean(beanName)) {
            log.warn("Bean already exists: {} - skipping creation", beanName);
            return;
        }

        BeanDefinitionBuilder builder = buildBeanDefinition(entityDef);
        beanFactory.registerBeanDefinition(beanName, builder.getBeanDefinition());

        log.info("Successfully created bean: {}", beanName);
    }

    /**
     * Retrieve entity bean by endpoint path.
     *
     * @param endpoint Endpoint path (e.g., "/person")
     * @return Entity definition
     * @throws RuntimeException if no entity found for endpoint
     */
    public EntityDefinition getBeanByEndpoint(String endpoint) {
        log.debug("Looking up entity by endpoint: {}", endpoint);

        String[] allBeans = getAllBeans();

        for (String beanName : allBeans) {
            EntityDefinition entity = context.getBean(beanName, EntityDefinition.class);
            if (endpoint.equals(entity.getEndpoint())) {
                log.debug("Found entity {} for endpoint {}", entity.getEntityName(), endpoint);
                return entity;
            }
        }

        throw new RuntimeException("No entity found for endpoint: " + endpoint);
    }

    /**
     * Retrieve entity bean by bean ID.
     *
     * @param beanId Bean identifier from XML
     * @return Entity definition
     * @throws RuntimeException if no entity found for bean ID
     */
    public EntityDefinition getDynamicBean(String beanId) {
        log.debug("Looking up entity by beanId: {}", beanId);

        String[] allBeans = getAllBeans();

        for (String beanName : allBeans) {
            EntityDefinition entity = context.getBean(beanName, EntityDefinition.class);
            if (beanId.equals(entity.getBeanId())) {
                log.debug("Found entity: {}", entity.getEntityName());
                return entity;
            }
        }

        throw new RuntimeException("No entity found for bean ID: " + beanId);
    }

    /**
     * Get all registered entity bean names.
     *
     * @return Array of bean names
     */
    public String[] getAllBeans() {
        return context.getBeanNamesForType(EntityDefinition.class);
    }

    /**
     * Print details of a specific bean (for debugging).
     *
     * @param beanName Bean identifier
     */
    public void printBean(String beanName) {
        EntityDefinition entity = getDynamicBean(beanName);
        entity.printAllFields();
    }

    /**
     * Print details of all beans (for debugging).
     */
    public void printAllBeans() {
        String[] beanNames = getAllBeans();
        log.info("Total beans: {}", beanNames.length);

        for (String beanName : beanNames) {
            log.info("Bean: {}", beanName);
            printBean(beanName);
        }
    }

    /**
     * Get bean factory from application context.
     */
    private DefaultListableBeanFactory getBeanFactory() {
        return (DefaultListableBeanFactory) context.getAutowireCapableBeanFactory();
    }

    /**
     * Build bean definition from entity configuration.
     */
    private BeanDefinitionBuilder buildBeanDefinition(EntityDefinition entityDef) {
        BeanDefinitionBuilder builder = BeanDefinitionBuilder
                .genericBeanDefinition(EntityDefinition.class);

        builder.addPropertyValue("entityName", entityDef.getEntityName());
        builder.addPropertyValue("beanId", entityDef.getBeanId());
        builder.addPropertyValue("endpoint", entityDef.getEndpoint());
        builder.addPropertyValue("tableName", entityDef.getTableName());
        builder.addPropertyValue("schema", entityDef.getSchema());
        builder.addPropertyValue("fields", entityDef.getFields());
        builder.addPropertyValue("fieldMetadata", entityDef.getFieldMetadata());
        builder.addPropertyValue("data", entityDef.getData());
        builder.addPropertyValue("insertOnStartup" ,entityDef.isInsertOnStartup());

        return builder;
    }
}