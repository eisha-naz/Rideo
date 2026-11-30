package com.rideo.persistence.file;

/**
 * Marker interface for entities that can be stored in {@link FileStore}.
 * Provides a standard getId/setId contract.
 */
public interface Identifiable extends java.io.Serializable {
    Long getId();
    void setId(Long id);
}