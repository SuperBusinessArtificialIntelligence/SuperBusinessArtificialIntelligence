package ai.businessintelligence.realtime.controller;

import ai.businessintelligence.realtime.entity.RealtimeSubscription;
import ai.businessintelligence.realtime.service.RealtimeService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/realtime")
public class RealtimeController {
    @Autowired private RealtimeService realtimeService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(realtimeService.listAllSubscriptions()); }

    @PostMapping
    public ApiResponse<?> subscribe(@RequestBody RealtimeSubscription sub) { return ApiResponse.ok(realtimeService.subscribe(sub)); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> unsubscribe(@PathVariable Long id) { realtimeService.unsubscribe(id); return ApiResponse.ok(); }

    @PostMapping("/{id}/pause")
    public ApiResponse<?> pause(@PathVariable Long id) { realtimeService.pause(id); return ApiResponse.ok(); }

    @PostMapping("/{id}/resume")
    public ApiResponse<?> resume(@PathVariable Long id) { realtimeService.resume(id); return ApiResponse.ok(); }
}
