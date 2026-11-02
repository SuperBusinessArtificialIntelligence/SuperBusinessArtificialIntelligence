package ai.businessintelligence.dataentry.controller;

import ai.businessintelligence.dataentry.entity.DataEntryForm;
import ai.businessintelligence.dataentry.entity.DataEntryRecord;
import ai.businessintelligence.dataentry.service.DataEntryService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/data-entry")
public class DataEntryController {
    @Autowired private DataEntryService dataEntryService;

    @GetMapping("/forms")
    public ApiResponse<?> listForms() { return ApiResponse.ok(dataEntryService.listForms()); }

    @PostMapping("/forms")
    public ApiResponse<?> createForm(@RequestBody DataEntryForm form) { return ApiResponse.ok(dataEntryService.createForm(form)); }

    @GetMapping("/forms/{id}")
    public ApiResponse<?> getForm(@PathVariable Long id) { return ApiResponse.ok(dataEntryService.getForm(id)); }

    @DeleteMapping("/forms/{id}")
    public ApiResponse<?> deleteForm(@PathVariable Long id) { dataEntryService.deleteForm(id); return ApiResponse.ok(); }

    @PostMapping("/records")
    public ApiResponse<?> submitRecord(@RequestBody DataEntryRecord record) { return ApiResponse.ok(dataEntryService.submitRecord(record)); }

    @GetMapping("/records/{formId}")
    public ApiResponse<?> getRecords(@PathVariable Long formId) { return ApiResponse.ok(dataEntryService.getRecords(formId)); }
}
