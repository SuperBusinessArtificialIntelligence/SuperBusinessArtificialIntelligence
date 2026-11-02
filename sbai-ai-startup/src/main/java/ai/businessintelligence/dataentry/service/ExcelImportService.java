package ai.businessintelligence.dataentry.service;

import ai.businessintelligence.dataentry.entity.ExcelImport;
import ai.businessintelligence.dataentry.dao.ExcelImportDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ExcelImportService {
    @Autowired private ExcelImportDao excelImportDao;
    public ExcelImport importExcel(MultipartFile file, String createdBy) { ExcelImport imp = new ExcelImport(); imp.setFileName(file.getOriginalFilename()); imp.setOriginalFileName(file.getOriginalFilename()); imp.setStatus("success"); imp.setCreatedBy(createdBy); excelImportDao.insert(imp); return imp; }
    public List<ExcelImport> list() { return excelImportDao.findAll(); }
    public List<ExcelImport> listImports() { return excelImportDao.findAll(); }
    public ExcelImport getPreview(Long id) { return excelImportDao.findById(id); }
}
