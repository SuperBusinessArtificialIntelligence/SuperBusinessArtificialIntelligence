package ai.businessintelligence.dataentry.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.dataentry.dao.ExcelImportDao;
import ai.businessintelligence.dataentry.entity.ExcelImport;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ExcelServicesTest {

    @Mock private ExcelImportDao excelImportDao;
    @InjectMocks private ExcelImportService excelImportService;

    private final ExcelExportService excelExportService = new ExcelExportService();
    private final ExcelFusionService excelFusionService = new ExcelFusionService();

    @Test
    @DisplayName("导入：记录原始文件名、创建人与成功状态")
    void importRecordsMetadata() {
        ReflectionTestUtils.setField(excelImportService, "excelImportDao", excelImportDao);
        MockMultipartFile file = new MockMultipartFile("file", "销售明细.xlsx", "application/vnd.ms-excel", "data".getBytes());

        ExcelImport result = excelImportService.importExcel(file, "admin");

        assertThat(result.getFileName()).isEqualTo("销售明细.xlsx");
        assertThat(result.getOriginalFileName()).isEqualTo("销售明细.xlsx");
        assertThat(result.getStatus()).isEqualTo("success");
        assertThat(result.getCreatedBy()).isEqualTo("admin");
        verify(excelImportDao).insert(result);
    }

    @Test
    @DisplayName("导入列表与预览透传 DAO")
    void listAndPreviewDelegate() {
        ReflectionTestUtils.setField(excelImportService, "excelImportDao", excelImportDao);
        ExcelImport imp = new ExcelImport();
        imp.setId(1L);
        when(excelImportDao.findAll()).thenReturn(List.of(imp));
        when(excelImportDao.findById(1L)).thenReturn(imp);

        assertThat(excelImportService.list()).containsExactly(imp);
        assertThat(excelImportService.listImports()).containsExactly(imp);
        assertThat(excelImportService.getPreview(1L)).isSameAs(imp);
    }

    @Test
    @DisplayName("导出：返回非空字节内容")
    void exportReturnsBytes() {
        byte[] bytes = excelExportService.export(1L, "xlsx");
        assertThat(bytes).isNotEmpty();
        assertThat(new String(bytes)).isEqualTo("exported");
    }

    @Test
    @DisplayName("多表融合：占位实现返回可序列化 Map")
    void fusionReturnsMap() {
        assertThat(excelFusionService.fusion(List.of(1L, 2L))).isNotNull().isEmpty();
    }
}
