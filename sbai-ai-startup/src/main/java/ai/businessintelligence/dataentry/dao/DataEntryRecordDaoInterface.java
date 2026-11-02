/*
 * Decompiled with CFR 0.152.
 */
package ai.businessintelligence.dataentry.dao;

import ai.businessintelligence.dataentry.entity.DataEntryRecord;
import java.util.List;

public interface DataEntryRecordDaoInterface {
    public void insert(DataEntryRecord var1);

    public List<DataEntryRecord> findByFormId(Long var1);
}
