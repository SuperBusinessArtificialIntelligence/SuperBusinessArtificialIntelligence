package ai.businessintelligence.olap.service;

import ai.businessintelligence.common.sql.SqlTokens;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.governance.service.RowLevelSecurityService;
import ai.businessintelligence.olap.dao.OlapDao;
import ai.businessintelligence.olap.entity.CubeDefinition;
import ai.businessintelligence.olap.entity.CubeQueryRequest;
import ai.businessintelligence.olap.support.CubeSqlBuilder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OlapService {

    @Autowired private OlapDao olapDao;
    @Autowired private DataSourceService dataSourceService;
    // 单元测试手动构造时可为 null：跳过行级安全注入
    @Autowired(required = false)
    private RowLevelSecurityService rowLevelSecurityService;

    /** 按数据集源表取行级安全条件；规则缺失或服务未注入时返回空列表。 */
    private List<String> rowFiltersFor(CubeDefinition cube) {
        if (rowLevelSecurityService == null || cube == null || cube.getDataSourceId() == null) {
            return List.of();
        }
        String table = cube.getSourceTable();
        if (table == null || table.isBlank()) {
            return List.of();
        }
        try {
            return rowLevelSecurityService.conditionsFor(cube.getDataSourceId(), table.trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("行级安全规则评估失败：" + e.getMessage(), e);
        }
    }

    public List<CubeDefinition> list() {
        return olapDao.findAll();
    }

    public List<CubeDefinition> listCubes() {
        return olapDao.findAll();
    }

    public CubeDefinition getCube(Long id) {
        CubeDefinition cube = olapDao.findById(id);
        if (cube == null) {
            throw new IllegalArgumentException("数据集不存在：" + id);
        }
        return cube;
    }

    public CubeDefinition createCube(CubeDefinition cube) {
        if (cube == null || cube.getName() == null || cube.getName().isBlank()) {
            throw new IllegalArgumentException("数据集名称不能为空");
        }
        olapDao.insert(cube);
        return cube;
    }

    public CubeDefinition updateCube(Long id, CubeDefinition cube) {
        CubeDefinition existing = getCube(id);
        if (cube.getName() != null) existing.setName(cube.getName());
        if (cube.getDescription() != null) existing.setDescription(cube.getDescription());
        if (cube.getSourceTable() != null) existing.setSourceTable(cube.getSourceTable());
        if (cube.getDataSourceId() != null) existing.setDataSourceId(cube.getDataSourceId());
        if (cube.getDimensionsJson() != null) existing.setDimensionsJson(cube.getDimensionsJson());
        if (cube.getMeasuresJson() != null) existing.setMeasuresJson(cube.getMeasuresJson());
        if (cube.getStatus() != null) existing.setStatus(cube.getStatus());
        olapDao.update(existing);
        return existing;
    }

    public void deleteCube(Long id) {
        getCube(id);
        olapDao.delete(id);
    }

    public Map<String, Object> query(CubeQueryRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("查询请求不能为空");
        }
        CubeDefinition cube = request.getCubeId() == null ? null : olapDao.findById(request.getCubeId());
        String sql = CubeSqlBuilder.build(cube, request, rowFiltersFor(cube));

        Long dataSourceId = request.getDataSourceId() != null
            ? request.getDataSourceId() : cube.getDataSourceId();
        if (dataSourceId == null) {
            throw new IllegalArgumentException("数据集未绑定数据源，请在请求中指定 dataSourceId");
        }
        SqlExecuteRequest execute = new SqlExecuteRequest();
        execute.setDataSourceId(dataSourceId);
        execute.setSql(sql);
        execute.setMaxRows(SqlTokens.resolveLimit(request.getLimit()));
        QueryResult result = dataSourceService.query(execute);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("cubeId", request.getCubeId());
        payload.put("dataSourceId", dataSourceId);
        payload.put("sql", result.getSql());
        payload.put("columns", result.getColumns());
        payload.put("rows", result.getRows());
        payload.put("rowCount", result.getRowCount());
        payload.put("truncated", result.isTruncated());
        payload.put("elapsedMs", result.getElapsedMs());
        return payload;
    }
}
