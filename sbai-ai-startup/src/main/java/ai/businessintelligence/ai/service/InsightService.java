package ai.businessintelligence.ai.service;

import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

@Service
public class InsightService {
    public Map<String,Object> explain(Object data) { Map<String,Object> r = new HashMap<>(); r.put("explanation", "Data insight analysis"); return r; }
    public Map<String,Object> attribute(Object data) { Map<String,Object> r = new HashMap<>(); r.put("attributes", java.util.Collections.emptyList()); return r; }
}
