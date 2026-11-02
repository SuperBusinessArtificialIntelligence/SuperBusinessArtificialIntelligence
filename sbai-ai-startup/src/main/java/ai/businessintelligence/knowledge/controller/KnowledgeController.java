package ai.businessintelligence.knowledge.controller;

import ai.businessintelligence.knowledge.entity.KnowledgeDocument;
import ai.businessintelligence.knowledge.service.KnowledgeService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeController {
    @Autowired private KnowledgeService knowledgeService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(knowledgeService.list()); }

    @PostMapping
    public ApiResponse<?> create(@RequestBody KnowledgeDocument doc) { return ApiResponse.ok(knowledgeService.upload(doc)); }

    @PostMapping("/upload")
    public ApiResponse<?> upload(@RequestParam("file") MultipartFile file) {
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setName(file.getOriginalFilename());
        doc.setType(file.getOriginalFilename() == null ? "bin"
            : file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf('.') + 1));
        doc.setSize(file.getSize());
        doc.setStatus("uploaded");
        doc.setChunkCount(0);
        doc.setCreatedBy("api");
        return ApiResponse.ok(knowledgeService.upload(doc));
    }

    @GetMapping("/documents")
    public ApiResponse<?> documents() { return ApiResponse.ok(knowledgeService.listDocuments()); }

    @DeleteMapping("/documents/{id}")
    public ApiResponse<?> deleteDocument(@PathVariable Long id) { knowledgeService.delete(id); return ApiResponse.ok(); }

    @PostMapping("/documents/{id}/reindex")
    public ApiResponse<?> reindex(@PathVariable Long id) { knowledgeService.reindex(id); return ApiResponse.ok(); }

    @GetMapping("/search")
    public ApiResponse<?> search(@RequestParam String q) { return ApiResponse.ok(knowledgeService.search(q)); }

    @GetMapping("/settings")
    public ApiResponse<?> getSettings() { return ApiResponse.ok(knowledgeService.getSettings()); }

    @PutMapping("/settings")
    public ApiResponse<?> saveSettings(@RequestBody Object settings) { knowledgeService.updateSettings(settings); return ApiResponse.ok(); }
}
