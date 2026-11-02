package ai.businessintelligence.monitor.service;

import ai.businessintelligence.monitor.entity.SystemHealth;
import ai.businessintelligence.monitor.entity.ClusterNode;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MonitorService {
    public SystemHealth getHealth() { SystemHealth h = new SystemHealth(); h.setStatus("UP"); h.setTimestamp(LocalDateTime.now()); return h; }
    public Map<String,Object> getStats() { return new HashMap<>(); }
    public List<ClusterNode> getCluster() { return Collections.emptyList(); }
}
