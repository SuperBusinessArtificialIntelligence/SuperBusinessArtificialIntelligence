package ai.businessintelligence.viz.service;

import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

@Service
public class GeocodingService {
    public Map<String,Double> geocode(String address) { Map<String,Double> r = new HashMap<>(); r.put("lng", 116.4074); r.put("lat", 39.9042); return r; }
    public String reverseGeocode(double lng, double lat) { return "Unknown location"; }
    public java.util.List<?> list() { return java.util.Collections.emptyList(); }
}
