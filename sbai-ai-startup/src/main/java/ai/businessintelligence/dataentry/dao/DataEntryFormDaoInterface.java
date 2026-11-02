/*
 * Decompiled with CFR 0.152.
 */
package ai.businessintelligence.dataentry.dao;

import ai.businessintelligence.dataentry.entity.DataEntryForm;
import java.util.List;
import java.util.Optional;

public interface DataEntryFormDaoInterface {
    public Long insert(DataEntryForm var1);

    public Optional<DataEntryForm> findById(Long var1);

    public List<DataEntryForm> findAll();

    public void delete(Long var1);
}
