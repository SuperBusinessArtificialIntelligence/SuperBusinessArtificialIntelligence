package ai.businessintelligence.viz.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GeocodingServiceTest {

    private final GeocodingService geocodingService = new GeocodingService();
    private final SpatialQueryService spatialQueryService = new SpatialQueryService();

    @Test
    @DisplayName("地理编码返回经纬度坐标（占位：北京）")
    void geocodeReturnsCoordinates() {
        Map<String, Double> coords = geocodingService.geocode("北京市东城区东长安街");

        assertThat(coords).containsKeys("lng", "lat");
        assertThat(coords.get("lng")).isEqualTo(116.4074);
        assertThat(coords.get("lat")).isEqualTo(39.9042);
    }

    @Test
    @DisplayName("逆地理编码占位返回 Unknown location")
    void reverseGeocodePlaceholder() {
        assertThat(geocodingService.reverseGeocode(116.4074, 39.9042)).isEqualTo("Unknown location");
    }

    @Test
    @DisplayName("地理编码历史列表默认为空")
    void geocodeHistoryEmpty() {
        assertThat(geocodingService.list()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("空间查询：无索引数据时返回空结果集")
    void spatialQueryEmptyResult() {
        List<Map<String, Object>> result = spatialQueryService.query(116.4074, 39.9042, 10.0);
        assertThat(result).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("包围盒计算返回 min/max 经度键")
    void boundsContainsLngKeys() {
        Map<String, Object> bounds = spatialQueryService.getBounds(List.of());
        assertThat(bounds).containsKeys("minLng", "maxLng");
        assertThat(bounds.get("minLng")).isEqualTo(0.0);
        assertThat(bounds.get("maxLng")).isEqualTo(180.0);
    }
}
