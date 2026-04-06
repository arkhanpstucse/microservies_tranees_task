package com.nbr.lpco.exception;

// NEW FILE (Task 2): Custom exception replacing bare RuntimeException for 404 scenarios.
// Allows GlobalExceptionHandler to return a clean 404 JSON instead of 500.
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
