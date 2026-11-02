package ai.businessintelligence.etl.support;

import ai.businessintelligence.etl.entity.EtlEdge;
import ai.businessintelligence.etl.entity.EtlNode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EtlDagSupport {

    private EtlDagSupport() {
    }

    public static List<EtlNode> topologicalOrder(List<EtlNode> nodes, List<EtlEdge> edges) {
        Map<String, EtlNode> byId = new LinkedHashMap<>();
        for (EtlNode node : nodes) {
            if (node.getNodeId() == null || node.getNodeId().isBlank()) {
                throw new IllegalArgumentException("存在缺少 nodeId 的节点");
            }
            if (byId.put(node.getNodeId(), node) != null) {
                throw new IllegalArgumentException("节点 ID 重复：" + node.getNodeId());
            }
        }

        Map<String, Integer> inDegree = new LinkedHashMap<>();
        Map<String, List<String>> outgoing = new LinkedHashMap<>();
        for (String id : byId.keySet()) {
            inDegree.put(id, 0);
            outgoing.put(id, new ArrayList<>());
        }

        if (edges != null) {
            for (EtlEdge edge : edges) {
                String source = edge.getSourceNodeId();
                String target = edge.getTargetNodeId();
                if (source == null || source.isBlank() || target == null || target.isBlank()) {
                    continue;
                }
                if (!byId.containsKey(source)) {
                    throw new IllegalArgumentException("连线引用了不存在的源节点：" + source);
                }
                if (!byId.containsKey(target)) {
                    throw new IllegalArgumentException("连线引用了不存在的目标节点：" + target);
                }
                outgoing.get(source).add(target);
                inDegree.merge(target, 1, Integer::sum);
            }
        }

        Deque<String> ready = new ArrayDeque<>();
        inDegree.forEach((id, degree) -> {
            if (degree == 0) {
                ready.add(id);
            }
        });

        List<EtlNode> ordered = new ArrayList<>(byId.size());
        while (!ready.isEmpty()) {
            String id = ready.poll();
            ordered.add(byId.get(id));
            for (String next : outgoing.get(id)) {
                if (inDegree.merge(next, -1, Integer::sum) == 0) {
                    ready.add(next);
                }
            }
        }

        if (ordered.size() != byId.size()) {
            throw new IllegalArgumentException("DAG 存在环，无法确定执行顺序");
        }
        return ordered;
    }
}
