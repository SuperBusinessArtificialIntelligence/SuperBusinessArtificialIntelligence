package ai.businessintelligence.system.service;

import ai.businessintelligence.system.entity.BackupRecord;
import ai.businessintelligence.system.dao.BackupDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class BackupService {
    @Autowired private BackupDao backupDao;
    public List<BackupRecord> list() { return backupDao.findAll(); }
    public BackupRecord backup(BackupRecord b) { backupDao.insert(b); return b; }
}
