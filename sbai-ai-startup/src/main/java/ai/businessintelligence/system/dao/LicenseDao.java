package ai.businessintelligence.system.dao;

import ai.businessintelligence.system.entity.License;

public interface LicenseDao {
    License findFirst();
    void deleteAll();
    void insert(License license);
}
