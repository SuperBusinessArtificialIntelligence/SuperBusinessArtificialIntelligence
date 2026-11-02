package ai.businessintelligence.viz.service;

import org.springframework.stereotype.Service;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SpatialQueryService {
    public List<Map<String,Object>> query(double lng, double lat, double radiusKm) { return Collections.emptyList(); }
    public Map<String,Object> getBounds(List<Map<String,Object>> points) { Map<String,Object> b = new HashMap<>(); b.put("minLng", 0.0); b.put("maxLng", 180.0); return b; }
}
