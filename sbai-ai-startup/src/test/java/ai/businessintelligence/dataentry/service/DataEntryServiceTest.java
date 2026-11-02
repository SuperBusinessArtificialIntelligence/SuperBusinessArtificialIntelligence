package ai.businessintelligence.dataentry.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.dataentry.dao.DataEntryFormDao;
import ai.businessintelligence.dataentry.dao.DataEntryRecordDao;
import ai.businessintelligence.dataentry.entity.DataEntryForm;
import ai.businessintelligence.dataentry.entity.DataEntryRecord;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DataEntryServiceTest {

    @Mock private DataEntryFormDao formDao;
    @Mock private DataEntryRecordDao recordDao;
    @InjectMocks private DataEntryService dataEntryService;

    private void bind() {
        ReflectionTestUtils.setField(dataEntryService, "formDao", formDao);
        ReflectionTestUtils.setField(dataEntryService, "recordDao", recordDao);
    }

    @Test
    @DisplayName("创建表单：落库并回传")
    void createFormPersists() {
        bind();
        DataEntryForm form = new DataEntryForm();
        form.setName("销售录入表");
        form.setTargetTable("t_sales_input");

        assertThat(dataEntryService.createForm(form)).isSameAs(form);
        verify(formDao).insert(form);
    }

    @Test
    @DisplayName("表单列表：list 与 listDocuments 等价透传")
    void listFormsDelegates() {
        bind();
        DataEntryForm form = new DataEntryForm();
        form.setId(1L);
        when(formDao.findAll()).thenReturn(List.of(form));

        assertThat(dataEntryService.list()).containsExactly(form);
        assertThat(dataEntryService.listForms()).containsExactly(form);
    }

    @Test
    @DisplayName("查询表单：存在返回实体，不存在返回 null")
    void getFormHandlesMissing() {
        bind();
        DataEntryForm form = new DataEntryForm();
        when(formDao.findById(1L)).thenReturn(Optional.of(form));
        when(formDao.findById(99L)).thenReturn(Optional.empty());

        assertThat(dataEntryService.getForm(1L)).isSameAs(form);
        assertThat(dataEntryService.getForm(99L)).isNull();
    }

    @Test
    @DisplayName("删除表单委托 DAO")
    void deleteFormDelegates() {
        bind();
        dataEntryService.deleteForm(3L);
        verify(formDao).delete(3L);
    }

    @Test
    @DisplayName("提交记录落库并按表单查询记录")
    void submitAndListRecords() {
        bind();
        DataEntryRecord record = new DataEntryRecord();
        record.setFormId(1L);
        record.setDataJson("{\"amount\":100}");
        record.setCreatedBy("user1");

        dataEntryService.submitRecord(record);

        verify(recordDao).insert(record);
        when(recordDao.findByFormId(1L)).thenReturn(List.of(record));
        assertThat(dataEntryService.getRecords(1L)).containsExactly(record);
    }
}
