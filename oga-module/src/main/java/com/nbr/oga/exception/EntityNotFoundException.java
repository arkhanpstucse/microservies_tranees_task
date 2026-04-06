package com.nbr.oga.exception;

// NEW FILE (Task 2): Mirrors LPCO and Payment EntityNotFoundException.
public class EntityNotFoundException extends RuntimeException {

    private final String entityName;
    private final Object entityId;

    public EntityNotFoundException(String entityName, Object entityId) {
        super(entityName + " not found with id: " + entityId);
        this.entityName = entityName;
        this.entityId = entityId;
    }

    public EntityNotFoundException(String message) {
        super(message);
        this.entityName = null;
        this.entityId = null;
    }

    public String getEntityName() { return entityName; }
    public Object getEntityId()   { return entityId; }
}
