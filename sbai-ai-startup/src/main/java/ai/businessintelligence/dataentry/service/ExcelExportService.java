package ai.businessintelligence.dataentry.service;

import org.springframework.stereotype.Service;

@Service
public class ExcelExportService {
    public byte[] export(Long formId, String format) { return "exported".getBytes(); }
}
