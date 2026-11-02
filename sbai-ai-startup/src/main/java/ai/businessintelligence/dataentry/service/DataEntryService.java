package ai.businessintelligence.dataentry.service;

import ai.businessintelligence.dataentry.entity.DataEntryForm;
import ai.businessintelligence.dataentry.entity.DataEntryRecord;
import ai.businessintelligence.dataentry.dao.DataEntryFormDao;
import ai.businessintelligence.dataentry.dao.DataEntryRecordDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DataEntryService {
    @Autowired private DataEntryFormDao formDao;
    @Autowired private DataEntryRecordDao recordDao;
    public List<DataEntryForm> list() { return formDao.findAll(); }
    public List<DataEntryForm> listForms() { return formDao.findAll(); }
    public DataEntryForm createForm(DataEntryForm f) { formDao.insert(f); return f; }
    public DataEntryForm getForm(Long id) { return formDao.findById(id).orElse(null); }
    public void deleteForm(Long id) { formDao.delete(id); }
    public DataEntryRecord submitRecord(DataEntryRecord r) { recordDao.insert(r); return r; }
    public List<DataEntryRecord> getRecords(Long formId) { return recordDao.findByFormId(formId); }
}
