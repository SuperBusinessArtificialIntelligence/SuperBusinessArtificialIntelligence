/**
 * 图表类型注册表（viz 插件化地基，零依赖）：
 *
 * - 内置 25 类图表仍由 chartOptions 的构建器承载；
 * - 第三方/二次开发可通过 registerChartType 注册自定义图表（前端会话级）：
 *     registerChartType({
 *         type: 'myChart',          // 唯一标识（编辑器/看板控件 type 字段）
 *         name: '我的图表',          // UI 显示名
 *         group: 'custom',          // 可选分组
 *         icon: 'pi pi-sparkles',   // 可选图标
 *         renderer: (w, data) => optionOrNull   // ECharts option 构建器
 *     });
 * - buildChartOption 优先调用注册的 renderer（应用注释层与既有内置一致）；
 * - 限制口径（诚实声明）：注册类型是前端会话级能力，后端 CHART_TYPES 清单暂不感知，
 *   已保存图表在刷新后需插件重新注册才能渲染（后续批次结合 MCP/后端插件协议再做持久化）。
 */

const registry = new Map();

function validDefinition(def) {
    return (
        def &&
        typeof def.type === 'string' &&
        def.type.trim() !== '' &&
        typeof def.name === 'string' &&
        typeof def.renderer === 'function'
    );
}

/**
 * 注册自定义图表类型。重复注册同一 type 覆盖旧定义。
 * @returns {() => void} 取消注册函数
 */
export function registerChartType(def) {
    if (!validDefinition(def)) {
        throw new Error('registerChartType 需要 { type, name, renderer }');
    }
    const clean = {
        type: def.type,
        name: def.name,
        group: def.group || 'custom',
        icon: def.icon || 'pi pi-sparkles',
        renderer: def.renderer
    };
    registry.set(def.type, clean);
    return () => unregisterChartType(def.type);
}

export function unregisterChartType(type) {
    return registry.delete(type);
}

export function getRenderer(type) {
    return registry.get(type)?.renderer || null;
}

export function getChartDefinition(type) {
    return registry.get(type) || null;
}

export function registeredChartTypes() {
    return [...registry.values()];
}

export function clearRegistry() {
    registry.clear();
}
