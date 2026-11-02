package ai.businessintelligence.viz.controller;

import ai.businessintelligence.viz.service.GeocodingService;
import ai.businessintelligence.viz.service.SpatialQueryService;
import ai.businessintelligence.common.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/viz")
public class GeocodingController {
    @Autowired private GeocodingService geocodingService;
    @Autowired private SpatialQueryService spatialQueryService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(geocodingService.list()); }

    @PostMapping("/geocoding")
    public ApiResponse<?> geocode(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(geocodingService.geocode(body.getOrDefault("address", "")));
    }

    @GetMapping("/reverse")
    public ApiResponse<?> reverse(@RequestParam double lng, @RequestParam double lat) {
        return ApiResponse.ok(Map.of("address", geocodingService.reverseGeocode(lng, lat)));
    }

    @GetMapping("/spatial")
    public ApiResponse<?> spatial(@RequestParam double lng, @RequestParam double lat,
                                  @RequestParam double radiusKm) {
        return ApiResponse.ok(spatialQueryService.query(lng, lat, radiusKm));
    }
}
