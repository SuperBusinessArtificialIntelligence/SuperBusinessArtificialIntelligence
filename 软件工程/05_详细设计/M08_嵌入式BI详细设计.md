---
编号: SBAI-DD-008
版本: V1.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# M08 嵌入式BI详细设计

## 1. 模块概述

嵌入式BI模块允许第三方系统将SBAI的仪表板、图表等组件嵌入到自有系统中，支持iframe嵌入、JavaScript SDK、SSO集成、样式定制和水印功能。

---

## 2. 嵌入方式

### 2.1 iframe嵌入

```html
<!-- 基础嵌入 -->
<iframe 
  src="https://sbai.example.com/embed/dashboard/{token}?width=1200&height=800"
  width="100%" 
  height="600px"
  frameborder="0">
</iframe>

<!-- 带认证Token -->
<iframe 
  src="https://sbai.example.com/embed/dashboard/{token}?auth_token={jwt}&theme=dark"
  width="100%" 
  height="600px">
</iframe>
```

### 2.2 JavaScript SDK

```javascript
// 安装
import SbaiEmbed from '@sbai/embed-sdk';

// 初始化
const sbai = new SbaiEmbed({
  baseUrl: 'https://sbai.example.com',
  token: 'your-auth-token',
  theme: 'light'
});

// 嵌入仪表板
sbai.embedDashboard('container-id', {
  dashboardId: '123',
  width: '100%',
  height: '600px',
  filters: { dateRange: '2024-01-01,2024-12-31' },
  onFilterChange: (filters) => {
    console.log('Filters changed:', filters);
  }
});

// 嵌入单个图表
sbai.embedChart('chart-container', {
  chartId: '456',
  width: '100%',
  height: '400px'
});
```

---

## 3. SSO集成

### 3.1 Token认证

```java
@Service
public class EmbedAuthService {
    
    // 生成嵌入Token
    public String generateEmbedToken(EmbedConfig config) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", config.getUserId());
        claims.put("tenantId", config.getTenantId());
        claims.put("permissions", config.getPermissions());
        claims.put("expireAt", System.currentTimeMillis() + config.getTtlMs());
        
        return JwtUtils.generateToken(claims, config.getSecret());
    }
    
    // 验证嵌入Token
    public EmbedContext validateToken(String token) {
        Claims claims = JwtUtils.parseToken(token, config.getSecret());
        
        if (claims.get("expireAt", Long.class) < System.currentTimeMillis()) {
            throw new TokenExpiredException("嵌入Token已过期");
        }
        
        return new EmbedContext(
            claims.get("userId", Long.class),
            claims.get("tenantId", Long.class),
            claims.get("permissions", List.class)
        );
    }
}
```

### 3.2 OAuth2隐式授权

```java
@GetMapping("/embed/oauth2/authorize")
public RedirectView authorize(@RequestParam String redirectUri, @RequestParam String state) {
    String authUrl = buildOAuth2AuthorizeUrl(redirectUri, state);
    return new RedirectView(authUrl);
}

@GetMapping("/embed/oauth2/callback")
public String callback(@RequestParam String code, @RequestParam String state) {
    // 交换Token
    String accessToken = exchangeToken(code);
    
    // 获取用户信息
    UserInfo userInfo = getUserInfo(accessToken);
    
    // 生成嵌入Token
    String embedToken = generateEmbedToken(userInfo);
    
    return "redirect:/embed/dashboard?token=" + embedToken;
}
```

---

## 4. 样式定制

```java
@Data
public class EmbedStyleConfig {
    private boolean showHeader;        // 显示头部
    private boolean showSidebar;       // 显示侧边栏
    private boolean showFooter;        // 显示底部
    private String primaryColor;       // 主题色
    private String backgroundColor;    // 背景色
    private String fontFamily;         // 字体
    private String logoUrl;            // Logo
    private String title;              // 标题
    private Map<String, String> cssOverrides; // CSS覆盖
}
```

---

## 5. 权限隔离

```java
@Component
public class EmbedPermissionFilter {
    
    // 数据过滤
    public String applyDataFilter(String originalSql, EmbedContext context) {
        // 基于嵌入Token中的权限过滤数据
        StringBuilder filteredSql = new StringBuilder(originalSql);
        
        if (context.hasDataFilter()) {
            filteredSql.append(" AND ").append(context.getDataFilter());
        }
        
        return filteredSql.toString();
    }
    
    // 权限校验
    public boolean hasPermission(EmbedContext context, String resourceType, String resourceId) {
        return context.getPermissions().stream()
            .anyMatch(p -> p.getResourceType().equals(resourceType) && 
                          p.getResourceId().equals(resourceId));
    }
}
```

---

## 6. 水印功能

```java
@Component
public class WatermarkService {
    
    // 生成水印配置
    public WatermarkConfig generateWatermark(EmbedContext context, WatermarkRequest request) {
        WatermarkConfig config = new WatermarkConfig();
        config.setContent(request.getCustomContent() != null ? 
            request.getCustomContent() : 
            context.getUserName() + " " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        config.setOpacity(request.getOpacity() != null ? request.getOpacity() : 0.1f);
        config.setRotation(request.getRotation() != null ? request.getRotation() : -30);
        config.setDensity(request.getDensity() != null ? request.getDensity() : "medium");
        config.setFontSize(request.getFontSize() != null ? request.getFontSize() : 14);
        
        return config;
    }
}
```

---

## 7. 核心接口

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| Token | POST | /embed/tokens | 生成嵌入Token |
| 配置 | GET | /embed/configs | 嵌入配置列表 |
| 配置 | POST | /embed/configs | 创建配置 |
| 配置 | PUT | /embed/configs/{id} | 更新配置 |
| 预览 | GET | /embed/preview/{token} | 嵌入预览 |
| SDK | GET | /sdk/download | 下载SDK |
| 水印 | POST | /watermark/config | 水印配置 |
| OAuth2 | GET | /embed/oauth2/authorize | OAuth2授权 |
| OAuth2 | GET | /embed/oauth2/callback | OAuth2回调 |

---

## 行业对标分析（基于Top 20 BI工具）

> 参考文档：全球Top20+中国Top5_BI工具综合分析报告

### 嵌入式BI行业对比

| 对标维度 | 行业标杆（Top 20） | SBAI目标 | 差距分析 | 改进措施 |
|---------|-------------------|---------|---------|---------|
| 嵌入方式 | Power BI Embedded（iframe+SDK），Sisense（Fusion），Dundas（白标） | iframe+JS SDK+API | SBAI三种嵌入方式全覆盖 | 保持当前嵌入架构 |
| SSO集成 | Power BI Embedded SSO，Sisense SSO | 嵌入SSO | 与行业一致 | 保持当前嵌入SSO |
| 权限透传 | Power BI RLS透传，Sisense权限透传 | 权限透传 | 与行业一致 | 保持当前权限透传 |
| 样式定制 | Dundas（白标定制），Sisense（主题定制） | 白标+主题定制 | SBAI需达到Dundas水平 | 增强白标定制能力 |
| 嵌入分析 | Power BI Premium Analytics，Sisense Analytics | 嵌入分析统计 | SBAI需达到Sisense水平 | 增强嵌入分析功能 |
| 水印功能 | FineBI（水印），Power BI（有限） | 水印功能 | SBAI支持水印 | 保持当前水印实现 |

### 行业最佳实践借鉴

1. **Power BI Embedded Premium**：微软通过Power BI Premium提供企业级嵌入方案，SBAI应参考其嵌入架构设计
2. **Sisense Fusion嵌入**：Sisense通过Fusion平台提供深度嵌入能力，SBAI应优化嵌入SDK的交互体验
3. **Dundas白标定制**：Dundas提供完全白标嵌入方案，SBAI应增强白标定制能力（Logo/颜色/字体）

### SBAI差异化优势

- **三种嵌入方式**：SBAI支持iframe+JS SDK+API三种嵌入方式，灵活性优于仅支持iframe的竞品
- **水印功能**：SBAI内置水印功能，防止数据泄露，是多数竞品不具备的
- **信创环境嵌入**：SBAI在国产化环境下的嵌入能力，是Power BI/Tableau无法提供的
