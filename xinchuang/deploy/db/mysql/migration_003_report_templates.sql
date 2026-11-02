-- ============================================================
-- Migration 003: Report Templates
-- Idempotent: CREATE TABLE IF NOT EXISTS + INSERT IGNORE.
-- Content HTML is semantic markup WITHOUT inline styles or
-- semicolon characters (the schema splitter splits on semicolons).
-- ============================================================

CREATE TABLE IF NOT EXISTS t_report_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    category VARCHAR(64) NOT NULL COMMENT 'finance/sales/marketing/hr/ops/general',
    name_key VARCHAR(128) COMMENT '系统模板 locale 键；个人模板为 NULL',
    name VARCHAR(128) NOT NULL COMMENT '展示名（个人模板存用户输入）',
    content_html MEDIUMTEXT,
    style_template VARCHAR(32) DEFAULT 'Professional',
    page_size VARCHAR(16) DEFAULT 'A4',
    orientation VARCHAR(16) DEFAULT 'Portrait',
    margin_top INT DEFAULT 25,
    margin_bottom INT DEFAULT 25,
    margin_left INT DEFAULT 20,
    margin_right INT DEFAULT 20,
    header_text VARCHAR(256),
    footer_text VARCHAR(256),
    is_system TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant_cat (tenant_id, category),
    UNIQUE KEY uk_name_key (name_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- finance
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'finance', 'tplFinanceMonthly', 'Finance Monthly', '<h1>Finance Monthly Report</h1><h3>Period</h3><p>Month placeholder</p><h3>Key Metrics</h3><table border="1" cellpadding="6"><tr><th>Metric</th><th>This Month</th><th>Last Month</th><th>Change</th></tr><tr><td>Revenue</td><td>1,200,000</td><td>1,050,000</td><td>+14.3%</td></tr><tr><td>Gross Profit</td><td>680,000</td><td>590,000</td><td>+15.3%</td></tr><tr><td>Net Profit</td><td>420,000</td><td>360,000</td><td>+16.7%</td></tr></table><h3>Summary</h3><p>Placeholder text for financial highlights and variance analysis</p>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Finance Monthly', 'Confidential', 1),
(1, 'finance', 'tplFinanceProfit', 'Profit Statement', '<h1>Profit Statement</h1><h3>Period</h3><p>Quarter placeholder</p><table border="1" cellpadding="6"><tr><th>Item</th><th>Amount</th></tr><tr><td>Revenue</td><td>5,600,000</td></tr><tr><td>Cost of Sales</td><td>3,200,000</td></tr><tr><td>Gross Profit</td><td>2,400,000</td></tr><tr><td>Operating Expenses</td><td>1,100,000</td></tr><tr><td>Net Profit</td><td>1,300,000</td></tr></table><h3>Notes</h3><ul><li>Placeholder for margin analysis</li><li>Placeholder for cost drivers</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Profit Statement', 'Confidential', 1),
(1, 'finance', 'tplFinanceBudget', 'Budget Review', '<h1>Budget Review</h1><h3>Overview</h3><p>Placeholder for budget period and review scope</p><table border="1" cellpadding="6"><tr><th>Department</th><th>Budget</th><th>Actual</th><th>Variance</th></tr><tr><td>Sales</td><td>500,000</td><td>520,000</td><td>+4%</td></tr><tr><td>Marketing</td><td>300,000</td><td>290,000</td><td>-3.3%</td></tr><tr><td>R&D</td><td>400,000</td><td>410,000</td><td>+2.5%</td></tr></table><h3>Action Items</h3><ul><li>Placeholder for over-budget departments</li><li>Placeholder for reallocation proposal</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Budget Review', 'Confidential', 1);
-- sales
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'sales', 'tplSalesWeekly', 'Sales Weekly', '<h1>Sales Weekly Report</h1><h3>Week</h3><p>Week placeholder</p><h3>Highlights</h3><ul><li>Placeholder for top deals closed</li><li>Placeholder for pipeline changes</li></ul><table border="1" cellpadding="6"><tr><th>Rep</th><th>Quota</th><th>Achieved</th><th>Achievement</th></tr><tr><td>Rep A</td><td>100,000</td><td>118,000</td><td>118%</td></tr><tr><td>Rep B</td><td>100,000</td><td>92,000</td><td>92%</td></tr><tr><td>Rep C</td><td>100,000</td><td>105,000</td><td>105%</td></tr></table>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Sales Weekly', 'Internal', 1),
(1, 'sales', 'tplSalesFunnel', 'Sales Funnel', '<h1>Sales Funnel</h1><h3>Stage Breakdown</h3><table border="1" cellpadding="6"><tr><th>Stage</th><th>Count</th><th>Value</th><th>Conversion</th></tr><tr><td>Lead</td><td>1,200</td><td>2,400,000</td><td>-</td></tr><tr><td>Qualified</td><td>640</td><td>1,500,000</td><td>53%</td></tr><tr><td>Proposal</td><td>310</td><td>920,000</td><td>48%</td></tr><tr><td>Closed Won</td><td>140</td><td>460,000</td><td>45%</td></tr></table><h3>Insights</h3><ul><li>Placeholder for bottleneck stage</li><li>Placeholder for conversion improvement</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Sales Funnel', 'Internal', 1);
-- marketing
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'marketing', 'tplMarketingCampaign', 'Campaign Review', '<h1>Marketing Campaign Review</h1><h3>Campaign</h3><p>Campaign name placeholder</p><h3>Performance</h3><table border="1" cellpadding="6"><tr><th>Channel</th><th>Impressions</th><th>Clicks</th><th>CTR</th><th>Cost</th><th>ROI</th></tr><tr><td>Paid Search</td><td>800,000</td><td>32,000</td><td>4.0%</td><td>45,000</td><td>3.1</td></tr><tr><td>Social</td><td>620,000</td><td>18,600</td><td>3.0%</td><td>28,000</td><td>2.4</td></tr><tr><td>Email</td><td>210,000</td><td>12,600</td><td>6.0%</td><td>6,000</td><td>5.2</td></tr></table><h3>Learnings</h3><ul><li>Placeholder for winning creative</li><li>Placeholder for budget reallocation</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Campaign Review', 'Internal', 1),
(1, 'marketing', 'tplMarketingChannel', 'Channel Analysis', '<h1>Channel Analysis</h1><h3>Channel Mix</h3><table border="1" cellpadding="6"><tr><th>Channel</th><th>Sessions</th><th>Conversion</th><th>Revenue</th></tr><tr><td>Organic</td><td>45,000</td><td>2.1%</td><td>320,000</td></tr><tr><td>Direct</td><td>28,000</td><td>3.0%</td><td>285,000</td></tr><tr><td>Referral</td><td>12,000</td><td>1.8%</td><td>72,000</td></tr><tr><td>Paid</td><td>36,000</td><td>2.4%</td><td>290,000</td></tr></table><h3>Recommendations</h3><ul><li>Placeholder for channel optimization</li><li>Placeholder for budget shift</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Channel Analysis', 'Internal', 1);
-- hr
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'hr', 'tplHrMonthly', 'HR Monthly', '<h1>HR Monthly Overview</h1><h3>Month</h3><p>Month placeholder</p><h3>Headcount</h3><table border="1" cellpadding="6"><tr><th>Department</th><th>Headcount</th><th>New Hires</th><th>Leavers</th></tr><tr><td>Engineering</td><td>180</td><td>8</td><td>3</td></tr><tr><td>Sales</td><td>120</td><td>6</td><td>4</td></tr><tr><td>Marketing</td><td>60</td><td>2</td><td>1</td></tr></table><h3>Attrition</h3><p>Placeholder for turnover rate and reasons</p>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'HR Monthly', 'Internal', 1),
(1, 'hr', 'tplHrRecruiting', 'Recruitment Status', '<h1>Recruitment Status</h1><h3>Open Positions</h3><table border="1" cellpadding="6"><tr><th>Position</th><th>Openings</th><th>Applied</th><th>Interviewed</th><th>Offered</th></tr><tr><td>Engineer</td><td>12</td><td>340</td><td>82</td><td>9</td></tr><tr><td>Product</td><td>4</td><td>110</td><td>28</td><td>3</td></tr><tr><td>Design</td><td>3</td><td>95</td><td>22</td><td>2</td></tr></table><h3>Time to Fill</h3><p>Placeholder for average days and bottleneck stages</p>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Recruitment Status', 'Internal', 1);
-- ops
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'ops', 'tplOpsDaily', 'Ops Daily', '<h1>Operations Daily</h1><h3>Day</h3><p>Date placeholder</p><h3>Key Metrics</h3><table border="1" cellpadding="6"><tr><th>Metric</th><th>Today</th><th>Target</th><th>Status</th></tr><tr><td>Orders</td><td>1,240</td><td>1,200</td><td>On Track</td></tr><tr><td>Fulfillment Rate</td><td>96.2%</td><td>95%</td><td>On Track</td></tr><tr><td>Escalations</td><td>14</td><td>10</td><td>Watch</td></tr></table><h3>Notes</h3><ul><li>Placeholder for incidents</li><li>Placeholder for follow-ups</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Ops Daily', 'Internal', 1),
(1, 'ops', 'tplOpsInventory', 'Inventory Review', '<h1>Inventory Review</h1><h3>Warehouse</h3><p>Warehouse placeholder</p><table border="1" cellpadding="6"><tr><th>SKU</th><th>On Hand</th><th>Reserved</th><th>Available</th><th>Stock Level</th></tr><tr><td>SKU-1001</td><td>520</td><td>80</td><td>440</td><td>Healthy</td></tr><tr><td>SKU-1002</td><td>120</td><td>30</td><td>90</td><td>Low</td></tr><tr><td>SKU-1003</td><td>860</td><td>60</td><td>800</td><td>Healthy</td></tr></table><h3>Action Items</h3><ul><li>Placeholder for reorder list</li><li>Placeholder for slow movers</li></ul>', 'Professional', 'A4', 'Landscape', 20, 20, 15, 15, 'Inventory Review', 'Internal', 1);
-- general
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'general', 'tplBlank', 'Blank Report', '<h1>Report Title</h1><p>Start writing your report here</p>', 'Minimal', 'A4', 'Portrait', 25, 25, 20, 20, '', '', 1),
(1, 'general', 'tplExecutive', 'Executive Summary', '<h1>Executive Summary</h1><h3>Highlights</h3><ul><li>Placeholder for top achievement</li><li>Placeholder for key risk</li><li>Placeholder for strategic recommendation</li></ul><h3>KPIs</h3><table border="1" cellpadding="6"><tr><th>KPI</th><th>Value</th><th>Target</th><th>Status</th></tr><tr><td>Revenue</td><td>5.6M</td><td>5.0M</td><td>On Track</td></tr><tr><td>Profit Margin</td><td>23%</td><td>22%</td><td>On Track</td></tr></table>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Executive Summary', 'Confidential', 1),
(1, 'general', 'tplProjectWeekly', 'Project Weekly', '<h1>Project Weekly</h1><h3>Week</h3><p>Week placeholder</p><h3>Progress</h3><ul><li>Placeholder for completed milestones</li><li>Placeholder for in-flight work</li></ul><h3>Risks</h3><table border="1" cellpadding="6"><tr><th>Risk</th><th>Impact</th><th>Mitigation</th></tr><tr><td>Placeholder</td><td>High</td><td>Placeholder</td></tr></table><h3>Next Steps</h3><ul><li>Placeholder for next week focus</li><li>Placeholder for decisions needed</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Project Weekly', 'Internal', 1);
