package ai.businessintelligence.etl.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.etl.entity.EtlEdge;
import ai.businessintelligence.etl.entity.EtlNode;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EtlDagSupportTest {

    private EtlNode node(String id) {
        EtlNode node = new EtlNode();
        node.setNodeId(id);
        node.setType("transform");
        return node;
    }

    private EtlEdge edge(String source, String target) {
        EtlEdge edge = new EtlEdge();
        edge.setSourceNodeId(source);
        edge.setTargetNodeId(target);
        return edge;
    }

    @Test
    @DisplayName("按依赖拓扑排序：上游先于下游")
    void ordersUpstreamBeforeDownstream() {
        List<EtlNode> nodes = List.of(node("load"), node("source"), node("transform"));
        List<EtlEdge> edges = List.of(edge("source", "transform"), edge("transform", "load"));

        List<EtlNode> ordered = EtlDagSupport.topologicalOrder(nodes, edges);

        assertThat(ordered).extracting(EtlNode::getNodeId)
            .containsExactly("source", "transform", "load");
    }

    @Test
    @DisplayName("孤立节点也会被纳入执行顺序")
    void includesIsolatedNodes() {
        List<EtlNode> nodes = List.of(node("a"), node("b"));

        List<EtlNode> ordered = EtlDagSupport.topologicalOrder(nodes, List.of());

        assertThat(ordered).extracting(EtlNode::getNodeId).containsExactlyInAnyOrder("a", "b");
    }

    @Test
    @DisplayName("存在环时拒绝执行")
    void rejectsCycle() {
        List<EtlNode> nodes = List.of(node("a"), node("b"));
        List<EtlEdge> edges = List.of(edge("a", "b"), edge("b", "a"));

        assertThatThrownBy(() -> EtlDagSupport.topologicalOrder(nodes, edges))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("环");
    }

    @Test
    @DisplayName("连线引用不存在的节点时报错")
    void rejectsDanglingEdge() {
        List<EtlNode> nodes = List.of(node("a"));

        assertThatThrownBy(() -> EtlDagSupport.topologicalOrder(nodes, List.of(edge("a", "ghost"))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("ghost");
    }

    @Test
    @DisplayName("节点 ID 重复时报错")
    void rejectsDuplicateNodeId() {
        List<EtlNode> nodes = List.of(node("a"), node("a"));

        assertThatThrownBy(() -> EtlDagSupport.topologicalOrder(nodes, List.of()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("重复");
    }
}
