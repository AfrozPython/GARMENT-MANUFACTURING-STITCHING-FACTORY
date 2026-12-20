package com.stitchnexus.erp.storage;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Storage abstraction so STITCH NEXUS can migrate from local Excel storage
 * to PostgreSQL or MySQL in the future without rewriting domain services.
 */
public interface DataRepository {
    List<Map<String, String>> findAll(String workbookKey);
    Optional<Map<String, String>> findById(String workbookKey, String idValue);
    Map<String, String> append(String workbookKey, Map<String, String> record);
    Map<String, String> upsert(String workbookKey, Map<String, String> record);
    boolean deleteById(String workbookKey, String idValue);
    void replaceAll(String workbookKey, List<Map<String, String>> records);
    String nextId(String workbookKey, String prefix);
}
