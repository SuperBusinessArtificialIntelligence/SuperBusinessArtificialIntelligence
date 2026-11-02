package ai.businessintelligence.system.controller;

import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/system/version")
public class VersionController {
    @GetMapping
    public ApiResponse<?> version() {
        java.util.Map<String,String> v = new java.util.HashMap<>();
        v.put("version", "1.0.0");
        return ApiResponse.ok(v);
    }
}
