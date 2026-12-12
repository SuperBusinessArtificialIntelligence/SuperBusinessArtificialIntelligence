-- ============================================================
-- SBAI Full Schema 闂?闂備浇妗ㄩ懗鍓佹崲濠靛鐓傛繝濠傛噹鐎垫煡鏌ゆ慨鎰偓妤呭春閻樼粯鐓欑痪鐗埫禍楣冩⒒閸屾碍绀岄柛瀣崌閺屾稖绠涚€ｎ亜顫囬梺绋块椤曨參骞冩导鏉懳╃憸搴ㄦ偩闁秵鐓涘ù锝堫潐缂嶆垿鏌熼濂稿弰闁硅櫕锚椤繈顢橀悢绋款伆
-- 闂備礁鎲￠懝楣冩偋閸℃稒鍤愰柣鏂垮悑閸?schema.sql + migration_003~011闂備焦瀵х粙鎴︽嚐椤栫偞鍤愰柣鏂挎憸閳瑰秵銇勯弮鍌楁嫛婵?闂佽崵鍋炵粙蹇涘磿闁秴鍌ㄩ柡宥庡亞绾句粙鏌涘┑鍡楊仴濞存粌銈搁幃璺衡槈閺嵮兾╅梺?-- 闂備礁鎲￠悷顖炲垂閸愯娲锤濡も偓缁犳娊鏌曟径鍫濆姕闂婎剦鍓熼弻娑滅疀鐎ｎ亜顬夐梺?MySQL 濠电偞鍨堕幐鎼佹晝閿濆洨鍗氶柡澶嬪灍閺嬪酣鏌嶉埡浣告殜闁稿鎹侀ˇ鏌ユ煕閵娿儳浠涢柟渚垮妿閳ь剨缍嗘禍婊堫敋瑜旈弻鈩冩媴閾忓湱鐦堥梻浣稿级缁酣宕犻弽顓熷殥闁靛牆娲ら悡姘舵⒑閹稿海鈽夋繝銏犲劗ai_master闂備焦瀵х粙鎴λ囬銏犵劦?--
-- 闂備胶鍎甸弲婵嬧€﹂崼銉晪妞ゆ洍鍋撶€规洏鍨介幃銏＄附婢跺绋勯梻浣哄帶閻°劎鍠婂鍜冭€垮ù鐓庣摠閸庡秹鏌涢弴銊ょ凹闁告瑥绻戦幈銊モ攽閹惧墎肖缂?--   1. t_embed_app          闂備胶鍋ㄩ崕鏌ュ蓟閿熺姴鐒?闂?EmbedAppDao 濠电偠鎻紞鈧繛澶嬫礋瀵偊濡舵径瀣珫闁诲繒鍋犲Λ鍕棘瑜嶉—鍐Χ閸涱喛纭€濠电偛寮舵竟鍡欐閹捐浼犻柛鏇楁櫃閺夘參鎮楅悙鐟扳偓婵堢磽濮樿泛违闁告劦鍠楅弲顒勬倶閻愪絻妾搁柛鏂垮暙椤法鎹勯崫鍕典紓闁芥鍠庨～?--   2. t_demo_seed_status   闂備胶鍋ㄩ崕鏌ュ蓟閿熺姴鐒?DemoDataSeeder 闂佸搫顦弲婊堝礉濮椻偓閵嗕線骞嬮敃鈧猾宥夋偣閸濆嫭鎯堥柣蹇ョ磿閳ь剛鍋ｉ崐娑樷枍閿濆應鏋旈柟瀵稿Х閻挾鈧箍鍎遍幊鎰板箺瀹ュ鐓熸俊顖氱仢閻撴劙鏌嶈閸忔稑霉閸ヮ剙违闁告劦鍠楅弲顒勬倶閻愪絻妾搁柛鏂垮暙椤法鎹勯崫鍕典紓闁芥鍠庨～?--   3. t_ai_model           闂備胶鍋ㄩ崕鏌ュ蓟閿熺姴鐒?缂傚倷绀侀ˇ顖滅矓閹绢喗鍋?INSERT 闂備礁婀遍…鍫ニ囬鐐村仾闁告洦鍓氭刊?DAO 闂佽楠稿﹢閬嶅磻閵堝拋鐎舵い鏍仜缁€鍡樹繆閻愰潧浜鹃柛娆忕箲閹?--   4. t_report_template    闂備胶鍋ㄩ崕鏌ュ蓟閿熺姴鐒?闂佽崵鍋炵粙蹇涘礉鎼达絽鍨濋柕濞炬櫅閸戠娀鏌涢弴銊ュ闁哄棭浜為幉鎼佹偋閸喓鈹涚紓浣戒含濞叉叄ML 缂傚倷绀侀ˇ顖滅矓閹绢喗鍋ゆ繛鍡樻尭閺嬩線鏌ｅΔ鈧悧鍡欑矈閿曞倹鍋?migration_003_report_templates.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS sbai_master DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE sbai_master;


-- ============================================================
-- 缂傚倷绀侀ˇ閬嶅窗閹版澘鏄ユ繛鎴炴皑娑撳秹鏌ㄥ☉妯侯仾闁?-- ============================================================
CREATE TABLE IF NOT EXISTS t_tenant (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL UNIQUE COMMENT '缂傚倷绀侀ˇ閬嶅窗閹版澘鏄ユ繛鎴炴皑绾句粙鏌″搴′簽闁?,
    tenant_name VARCHAR(128) NOT NULL COMMENT '缂傚倷绀侀ˇ閬嶅窗閹版澘鏄ユ繛鎴欏灩鐟欙妇鈧箍鍎卞▔?,
    package_id VARCHAR(64) COMMENT '濠电娀娼ч崐褰掋€冩繝鍥佸洨绮堝?,
    status TINYINT DEFAULT 1 COMMENT '1-婵犳鍠楃换鎰緤娴犲鍋?2-闂佽崵濮村ú锕€煤濠婂牆鏋?3-闂備礁鎲￠崝妯虹暦閻㈤潧鍨?4-婵犵數鍋涢ˇ顓㈠礉閹达箑缁?,
    max_users INT DEFAULT 100,
    max_datasources INT DEFAULT 50,
    max_storage_gb INT DEFAULT 100,
    expire_date DATETIME,
    theme_config_json JSON,
    contact_name VARCHAR(128),
    contact_phone VARCHAR(32),
    contact_email VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant_code (tenant_code),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂佽崵濮抽梽宥夊磹濞戙垺鍎婂璺好￠悢鐓庣伋闁惧浚鍋勬禒鎾⒑閹稿海鈯曟慨妯稿姂瀵偊濡舵径濠勵吅?闂佽崵鍠愰悷锔炬暜閻斿摜鐝?闂備礁鎼ˇ顖炲疮閺夋埈鐎?-- ============================================================
CREATE TABLE IF NOT EXISTS t_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(256) NOT NULL,
    display_name VARCHAR(128),
    email VARCHAR(256),
    phone VARCHAR(32),
    avatar VARCHAR(512),
    tenant_id BIGINT COMMENT '闁圭鍋撻悘鐐靛仧椤倝骞嬮崙銈囩NULL 閻熸瑥妫旂拹鐔割渶濡鍚囩紒澶屽枑閸?1闁?,
    status TINYINT DEFAULT 1 COMMENT '1-婵犳鍠楃换鎰緤娴犲鍋?0-缂傚倷绀侀崐鐑芥嚄閸洖鏋?,
    mfa_enabled TINYINT DEFAULT 0,
    pwd_expire_at DATETIME,
    login_fail_count INT DEFAULT 0,
    locked_until DATETIME COMMENT '闂傚倷绀侀妵妯肩矆娓氣偓閹偓銈ｉ崘銊ь吅濡炪倕绻愰幏瀣礈妤ｅ啯鐓涢柛鎰╁妿閸╋絾淇婇銏″仴闁轰礁绉瑰畷濂稿Ψ锜洪埡鍛厽闁哄诞鍕垫￥闂佺粯顨忛崜鐔煎极?,
    last_login_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_username (username),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(256),
    type TINYINT DEFAULT 1 COMMENT '1-缂傚倷绶￠崹闈涚暦閻㈤潧鍨濇繛宸簻缁€鍐煕濞戝崬鐏ｉ柡?2-闂備胶鍘ч〃搴㈢濠婂牊鍋╅柣鎰靛墰閳?,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(128) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    resource_type VARCHAR(64) COMMENT '闂佽崵濮嶉崘顭戜痪缂備緡鐓堥崰姘舵偖閸撗勫珰闁肩⒈鍏橀崑? dashboard/datasource/report/etc',
    resource_action VARCHAR(64) COMMENT '闂備胶鎳撻悘婵堢矓瀹曞洨绀? read/write/delete/admin',
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_user_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_role_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_role_perm (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備浇妗ㄩ懗鑸垫櫠濡も偓閻ｅ灚鎷呯化鏇熸暊闂佸綊鍋婇崝閿嬬瑹閳ь剙鐣?-- ============================================================
CREATE TABLE IF NOT EXISTS t_connector_type (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    category VARCHAR(64) COMMENT 'RDBMS/NOSQL/OLAP/FILE/API',
    version VARCHAR(32),
    driver_class VARCHAR(256),
    default_port INT,
    url_template VARCHAR(512) COMMENT 'JDBC URL婵犵妲呴崹顏堝礈濠靛棭鐔?,
    description VARCHAR(512),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_connector_datasource (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    type_code VARCHAR(64) NOT NULL,
    conn_config_json TEXT COMMENT '闂佸搫顦弲婵嬪磻閻愬灚鏆滈柟缁㈠枟閻撯偓閻庡箍鍎卞ú銊╁几娓氱ON(闂備礁鎲″缁樻叏閹绢喗鍎婇柟瀵稿Л閸嬫挸鈽夊▍顓т邯瀹?',
    description VARCHAR(512),
    health_status TINYINT DEFAULT 1 COMMENT '1-婵犳鍠楃换鎰緤娴犲鍋?0-闁诲孩顔栭崰鏍磹閹间焦鍋?,
    last_heartbeat_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '闁圭鍋撻悘鐐靛仧椤倝骞嬮崙銈囩NULL 閻熸瑥妫旂拹鐔割渶濡鍚囩紒澶屽枑閸?1闁?,
    INDEX idx_type (type_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- OLAP 婵犵妲呴崹顏堝焵椤掑啯鐝柛?-- ============================================================
CREATE TABLE IF NOT EXISTS t_olap_cube (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    source_table VARCHAR(256),
    data_source_id BIGINT COMMENT '缂傚倸鍊烽悞锕傚垂閻㈠憡鍋╁Δ锝呭暙閺嬩線鏌ｅΔ鈧悧鍡欑矈閿旂晫绡€鐟滃酣宕濊濡叉劕鈹戠€ｎ亞鐓戝銈嗙墬婢规洟寮?,
    dimensions_json JSON,
    measures_json JSON,
    status TINYINT DEFAULT 0 COMMENT '0-闂備浇澹堝Λ鍕囬柆宥佲偓?1-闁诲海鎳撻幉陇銇愰崘顓滀汗闁稿本绮嶉弳?,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- 婵犵數濮靛ú妯侯潖婵犳艾桅婵娉涢弸渚€鏌ｅΔ鈧悧鍡欑矈閿曞倹鈷?CREATE TABLE IF NOT EXISTS sales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    Region VARCHAR(64),
    Product VARCHAR(64),
    Time VARCHAR(32),
    Revenue DECIMAL(14,2),
    Quantity INT,
    Profit DECIMAL(14,2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS marketing (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    Channel VARCHAR(64),
    Campaign VARCHAR(64),
    Time VARCHAR(32),
    Impressions BIGINT,
    Clicks BIGINT,
    Conversions BIGINT,
    Spend DECIMAL(12,2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- ETL 婵犵妲呴崹顏堝焵椤掑啯鐝柛?-- ============================================================
CREATE TABLE IF NOT EXISTS t_etl_pipeline (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    dag_definition_json JSON,
    schedule_cron VARCHAR(64),
    run_mode VARCHAR(16) DEFAULT 'batch' COMMENT 'batch/stream',
    status TINYINT DEFAULT 0 COMMENT '0-闂備浇澹堝Λ鍕囬柆宥佲偓?1-闂佸搫顦弲婊堝礉濮椻偓閵嗕線骞嬮悙纰樻灃?2-闂佽娴烽幊鎾诲嫉椤掑嫬鍨?3-濠电姰鍨洪崕鑲╁垝閸撗勫枂?,
    last_run_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_etl_task_run (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_id BIGINT NOT NULL,
    status TINYINT DEFAULT 0 COMMENT '0-闂佸搫顦弲婊堝礉濮椻偓閵嗕線骞嬮悙纰樻灃?1-闂備胶鎳撻悺銊╁礉閺囩喐鍙?2-濠电姰鍨洪崕鑲╁垝閸撗勫枂?,
    started_at DATETIME,
    finished_at DATETIME,
    log TEXT,
    error_message TEXT,
    INDEX idx_pipeline (pipeline_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_etl_node (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_id BIGINT NOT NULL,
    node_id VARCHAR(64) NOT NULL,
    type VARCHAR(64) COMMENT 'source/transform/load/filter/join',
    config_json JSON,
    position_json JSON,
    INDEX idx_pipeline (pipeline_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_etl_edge (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_id BIGINT NOT NULL,
    edge_id VARCHAR(64) NOT NULL,
    source_node_id VARCHAR(64),
    target_node_id VARCHAR(64),
    INDEX idx_pipeline (pipeline_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備礁鎲￠悷顖炲垂閻㈤潻缍栭悗锝庡枛缁€宀勬煛瀹ュ海鍘掑〒姘ｅ亾鐎规洜顭堣灃閻庯綆鍓涢ˇ鈺傜箾鐎电顎屽ù婊愮秮婵℃挳宕橀钘夊壆?& 闂備焦鎮堕崕鎻掔暦濮椻偓婵℃挳宕橀鑺ユ珫?-- ============================================================
CREATE TABLE IF NOT EXISTS t_visual_dashboard (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    layout_json JSON COMMENT '闂備礁缍婇弨閬嶆偋濡ゅ啠鍋撳铏《闁轰緡鍣ｅ畷姗€濡歌閹烽亶姊绘担瑙勭凡缂佸鐖奸幃?,
    auto_refresh_seconds INT DEFAULT 0,
    share_status TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '閹碘偓鐏炵偟顫ら幋鍑ょ礄NULL 鐟欏棔璐熸妯款吇缁夌喐鍩?1閿?,
    tags VARCHAR(512),
    thumbnail_url VARCHAR(512),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_visual_chart (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    chart_type VARCHAR(64) NOT NULL COMMENT 'bar/line/pie/scatter/etc',
    data_source_id BIGINT,
    dataset_config_json JSON COMMENT '闂備浇妗ㄩ懗鑸垫櫠濡も偓閻ｅ灚绗熼埀顒€顫忛崸妤€浼犻柣鏇犲闂傚倷鐒﹀妯肩矓閸洘鍋?,
    chart_config_json JSON COMMENT '闂備焦鎮堕崕鎻掔暦濮椻偓婵℃挳宕橀鐓庡敤閻庣懓瀚竟鍡欐兜閳ь剟姊绘担瑙勭凡缂佸鐖奸幃?,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '闁圭鍋撻悘鐐靛仧椤倝骞嬮崙銈囩NULL 閻熸瑥妫旂拹鐔割渶濡鍚囩紒澶屽枑閸?1闁?,
    INDEX idx_datasource (data_source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_sql_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    username VARCHAR(64),
    datasource_id BIGINT,
    sql_text TEXT NOT NULL,
    status VARCHAR(16) COMMENT 'SUCCESS/ERROR',
    duration_ms INT DEFAULT 0,
    row_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_sql_history_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_saved_query (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    datasource_id BIGINT,
    sql_text TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_saved_query (user_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_visual_dataset (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    datasource_id BIGINT NOT NULL,
    sql_text TEXT NOT NULL,
    columns_json JSON,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '鎵€灞炵鎴凤紙NULL 瑙嗕负榛樿绉熸埛 1锛?,
    INDEX idx_dataset_datasource (datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_visual_dashboard_chart (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    chart_id BIGINT NOT NULL,
    position_json JSON COMMENT '闂備焦鎮堕崕鎻掔暦濮椻偓婵℃挳宕橀鍏煎祶闂侀潧顭堥崐鏇炵暦閺囥垺鍋犳繛鎴炵墪婵℃寧绻涢幓鎺旂缂佸顦甸、姗€鎮╁畷鍥ㄦ濠电偠鎻徊鐣岀矓閸洘鍋?,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_dashboard_chart (dashboard_id, chart_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 闂備焦妞挎禍婊堫敄閸℃鐔嗘俊顖氬悑鐏忓酣鏌涢弴銊ュ闁绘牞浜槐?ACL闂備焦瀵х粙鎴︽偋閸℃侗鏁嬫い鏃傜摂閻?Superset dashboard RBAC闂?-- ============================================================
CREATE TABLE IF NOT EXISTS t_visual_dashboard_acl (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    role_code VARCHAR(64) COMMENT '闂佽崵鍠愰悷锔炬暜閻斿摜鐝跺┑鐘插绾句粙鏌″搴′簽闁搞劍濞婇弻銊モ槈濞嗘垟妫╃紓?user_id 闂備胶鍘ч崲鏌ュ疮閸ф鍎嶆い鏍ㄧ〒閳绘棃鏌嶈閸撴岸濡?,
    user_id BIGINT,
    effect VARCHAR(16) NOT NULL DEFAULT 'VIEW' COMMENT 'VIEW/EDIT',
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_acl_dashboard (dashboard_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備胶顢婄紙浼村磿閹绢喖违闁告劑鍓悢鐓庣伋闁惧浚鍋勬禒?-- ============================================================
CREATE TABLE IF NOT EXISTS t_report_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    report_type VARCHAR(64) COMMENT 'tabular/summary/chart',
    data_source_id BIGINT,
    template_config_json JSON,
    schedule_cron VARCHAR(64),
    export_format VARCHAR(32) DEFAULT 'pdf',
    tenant_id BIGINT COMMENT '闁圭鍋撻悘鐐靛仧椤倝骞嬮崙銈囩NULL 閻熸瑥妫旂拹鐔割渶濡鍚囩紒澶屽枑閸?1闁?,
    status TINYINT DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_report_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category VARCHAR(64) NOT NULL COMMENT 'finance/sales/marketing/hr/ops/general',
    name_key VARCHAR(128) COMMENT '缂傚倷绶￠崹闈涚暦閻㈤潧鍨濋柛婵嗗珋閻旂厧鐒洪柛鎰ㄦ櫇閸?locale 闂傚倷鐒﹂娆撳闯椤栨粍顫曢弶鍫涘妿閳绘梹銇勮箛鎾虫殲闁活亣濮ゆ穱濠囶敍濡も偓婢у弶绻濋姀鈭╂垹绮?NULL',
    name VARCHAR(128) NOT NULL COMMENT '闂佽绻掗崑鐐裁哄鍫澪︽慨妯挎硾鐟欙妇鈧箍鍎辩换鎺旂矆閸曨偀妲堥柟鍨暕缁ㄩ攱鎱ㄩ悷閭︽Ц閾伙綁鏌嶉埡浣告殲缂佽埖鐓￠幃妤€鈽夊▎妯煎姺闂佽桨闄嶉崐婵嬬嵁鐎ｎ喗鍋い鏍ㄧ矌閻愭洟姊虹粙璺ㄧ疄闁稿氦宕靛Σ?,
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
    INDEX idx_category (category),
    UNIQUE KEY uk_name_key (name_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 婵犵數鍋涢ˇ浠嬫偂婢跺本顫曢柣銊ョ暕report_template 闂?HTML 缂傚倷绀侀ˇ顖滅矓閹绢喗鍋ゆ繛鍡樻尭閺嬩線鏌ｅΔ鈧悧鍡欑矈閿曞倹鍋?migration_003_report_templates.sql

-- ============================================================
-- 闂備礁婀遍…鍫澝洪敃鍌涘亯闁挎繂鎲橀悢鐓庣伋闁惧浚鍋勬禒?-- ============================================================
CREATE TABLE IF NOT EXISTS t_metric_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    expression TEXT COMMENT '闂備礁婀遍…鍫澝洪敃鍌涘亯闁挎繂娲︽刊濂告煥濞戞ê顏柡鍡╁墴閹泛鈽夐弽褍顫呴梺瑙勬た娴滄粓顢?,
    aggregation_type VARCHAR(32) COMMENT 'SUM/AVG/COUNT/DISTINCT/MIN/MAX',
    data_source_id BIGINT,
    source_table VARCHAR(256),
    dimension_fields TEXT COMMENT '缂傚倸鍊烽悞锕€顭囧▎鎴斿亾閻熸壆锛嶉柍褜鍓氱粙鎺椼€冮崱娑辨晩鐎光偓閸曨偆顦┑掳鍊曠€氥劑鍩€?,
    filter_condition TEXT,
    unit VARCHAR(32),
    refresh_interval INT DEFAULT 3600,
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_metric_value (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    metric_id BIGINT NOT NULL,
    value DECIMAL(20,4),
    dimension_values_json JSON,
    period_type VARCHAR(32) COMMENT 'hourly/daily/weekly/monthly/quarterly/yearly',
    period_start DATETIME,
    period_end DATETIME,
    calculated_at DATETIME,
    INDEX idx_metric (metric_id, period_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 闂備礁婀遍…鍫澝洪敃鍌涘亯闁挎繂顦伴埛鎾绘煕椤愶絿濡囬柛瀣崌閹剝鎯旈姀鐘虫畼闂佽崵濮崑鎾绘煥閺冨洤浜圭紒鈧崟顖涘€甸梻鍫熺〒缁夎櫣绱?Superset metric alerts闂?-- ============================================================
CREATE TABLE IF NOT EXISTS t_metric_alert_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    data_source_id BIGINT NOT NULL,
    metric_sql CLOB NOT NULL COMMENT '闂備礁鎲￠悷顖涚閿濆鏁嬪ù鍏兼綑缁犱即鏌涢妷锝呭闁?SQL闂備焦瀵х粙鎴︽儗娴ｇ儤宕查柟杈剧畱閻愬﹪鏌ｉ幇顓炵祷缂佲偓鐎ｎ喗鍋犳繛鎴烆焾鐎氭壆鈧娲滈崰鏍х暦濮橆儵鏃€鎷呯憴鍕靛晙闂?,
    operator VARCHAR(8) NOT NULL DEFAULT '>' COMMENT '婵犳鍣徊鎯涙担鐑橆偨婵犻潧娲︽禍銈夋煙闁箑鏋ら柡鍡╁墰缁?= != > < >= <=',
    threshold DOUBLE COMMENT '闂傚倸鍊搁崯顐︽偋閸℃稑鐒?,
    schedule_cron VARCHAR(64),
    enabled TINYINT DEFAULT 1,
    quiet_minutes INT DEFAULT 60 COMMENT '闂佽崵鍠愰悷杈╃不閹达絻浜归柛宀€鍋涚憴锕傚箹鏉堝墽绋婚柣锝変憾濮婂宕奸悢鐑樺櫚缂備緡鍣崹璺虹暦濮樿泛骞㈡繛鎴炵懃椤曘垽姊?,
    recipients VARCHAR(256) COMMENT '闂佽崵濮抽梽宥夊垂閽樺）锝夊礋椤掑偆娲搁梺缁樿壘椤曨厾绮ｅΔ鍛拺妞ゆ劧缍嗗▓鏃傛喐閺夋寧鍋ョ€规洘宀稿畷鍗炩槈濞嗘ê鎮╅梻浣规た濞煎潡宕濆澶婃槬?ID',
    channel VARCHAR(16) DEFAULT 'IN_APP' COMMENT 'IN_APP/EMAIL/IM',
    last_run_at DATETIME,
    last_triggered_at DATETIME,
    last_value DOUBLE,
    last_status VARCHAR(16) COMMENT 'OK/ALERT/ERROR',
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT NOW(),
    updated_at DATETIME DEFAULT NOW(),
    deleted TINYINT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS 
    metric_value DOUBLE,
    threshold DOUBLE,
    operator VARCHAR(8),
    status VARCHAR(16) COMMENT 'ALERT/ERROR',
    message VARCHAR(1024),
    notified INT DEFAULT 0,
    created_at DATETIME DEFAULT NOW(),
    INDEX idx_alert_log_rule (rule_id)
);


-- ============================================================
-- AI Agent 婵犵妲呴崹顏堝焵椤掑啯鐝柛?-- ============================================================
CREATE TABLE IF NOT EXISTS t_ai_agent_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(256),
    agent_type VARCHAR(64) COMMENT 'DATA_ANALYSIS/NL2SQL/CHART_RECOMMEND/INSIGHT/PREDICT',
    context_json JSON COMMENT '濠电偞娼欓崥瀣┍濞差亝鍎婇柤鎭掑劤閳绘柨鈹戦悩杈厡闁荤喐鎹囬弻?,
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_ai_agent_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    role VARCHAR(32) COMMENT 'user/assistant/system',
    message_type VARCHAR(32) COMMENT 'text/sql/chart/json',
    content TEXT,
    metadata_json JSON,
    tokens_used INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- AI 婵犵妲呴崹顏堝焵椤掆偓绾绢參鍩€椤掑倸鍘撮柡灞斤工椤撳ジ宕堕埡鍌溾偓顓㈡⒑閹稿海鈽夐柣妤€妫濆畷褰掝敂閸涱垼娴?AiModel 闂佽楠稿﹢閬嶅磻濡偐绀?/ JdbcAiModelDao 濠电偞鍨堕幐鎼佸箹椤愶箑闂い鏍仦閺?CREATE TABLE IF NOT EXISTS t_ai_model (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    provider VARCHAR(50) NOT NULL,
    model_type VARCHAR(50) NOT NULL,
    endpoint VARCHAR(500),
    api_key VARCHAR(500),
    max_tokens INT,
    temperature DOUBLE,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- NL2SQL / 闂備礁鎲＄喊宥夊垂閸ф闂柛婵嗗珋濞戙垹鐒垫い鎺戝€归～鏇㈡煏韫囥儳鎮肩紒鎰剁節閺屾盯寮悜妯荤彈闂?CREATE TABLE IF NOT EXISTS t_ai_sql_example (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    question VARCHAR(500) NOT NULL,
    sql_text TEXT NOT NULL,
    embedding JSON,
    source VARCHAR(100),
    usage_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_ai_embedding (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_type VARCHAR(50) NOT NULL,
    source_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    embedding JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    KEY idx_source (source_type, source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備焦妞块崢褰掑磿閹绢喗鍎婇柟瀵稿仦閸庣喖鏌熼幑鎰毉濞撴埃鍋撶€?-- ============================================================
CREATE TABLE IF NOT EXISTS t_knowledge_document (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(256) NOT NULL,
    type VARCHAR(32) COMMENT 'PDF/Excel/Word/PPT/HTML/TXT/MD',
    size BIGINT DEFAULT 0 COMMENT 'file size in bytes',
    status VARCHAR(16) DEFAULT 'processing' COMMENT 'processing/indexed/failed',
    chunk_count INT DEFAULT 0,
    file_path VARCHAR(1024),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_knowledge_chunk (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT NOT NULL,
    chunk_index INT DEFAULT 0,
    content TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_doc (document_id),
    FULLTEXT INDEX ft_content (content)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_knowledge_setting (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chunk_size INT DEFAULT 512,
    chunk_overlap INT DEFAULT 64,
    embedding_model VARCHAR(64) DEFAULT 'text-embedding-3-small',
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備浇妗ㄩ懗鑸垫櫠濡も偓閻ｅ灚鎷呯化鏇熺參闂佺厧顫曢崐鏍磹閻愮繝绻嗘い鏍ㄣ仜閸嬫捇鎼归顫樊
-- ============================================================
CREATE TABLE IF NOT EXISTS t_governance_metadata_table (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    datasource_id BIGINT,
    schema_name VARCHAR(128),
    table_name VARCHAR(256) NOT NULL,
    table_comment VARCHAR(512),
    table_type VARCHAR(32) DEFAULT 'TABLE',
    row_count BIGINT DEFAULT 0,
    size_bytes BIGINT DEFAULT 0,
    sync_status TINYINT DEFAULT 0,
    last_sync_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_datasource (datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_governance_metadata_column (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_id BIGINT NOT NULL,
    column_name VARCHAR(256) NOT NULL,
    column_type VARCHAR(128),
    column_comment VARCHAR(512),
    nullable TINYINT DEFAULT 1,
    primary_key TINYINT DEFAULT 0,
    default_value VARCHAR(256),
    ordinal_position INT,
    deleted TINYINT DEFAULT 0,
    INDEX idx_table (table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_governance_lineage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_table_id BIGINT,
    source_column VARCHAR(256),
    target_table_id BIGINT,
    target_column VARCHAR(256),
    transformation_type VARCHAR(64) COMMENT 'direct/transform/aggregate/filter/join',
    etl_task_id BIGINT,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_source (source_table_id),
    INDEX idx_target (target_table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_governance_quality_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    rule_type VARCHAR(64) COMMENT 'not_null/uniqueness/custom_sql/regex/range',
    target_table_id BIGINT,
    target_column VARCHAR(256),
    target_table VARCHAR(256),
    min_value VARCHAR(256),
    max_value VARCHAR(256),
    custom_sql TEXT,
    rule_config_json JSON,
    severity VARCHAR(16) DEFAULT 'medium' COMMENT 'high/medium/low',
    schedule_cron VARCHAR(64),
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_governance_quality_result (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_id BIGINT NOT NULL,
    run_id VARCHAR(64),
    status VARCHAR(16) COMMENT 'pass/fail/error',
    actual_value VARCHAR(256),
    expected_value VARCHAR(256),
    error_count INT DEFAULT 0,
    total_count INT DEFAULT 0,
    pass_rate DOUBLE DEFAULT 0,
    error_sample_json JSON,
    checked_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rule (rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_governance_quality_score (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_type VARCHAR(32) COMMENT 'table/column/datasource',
    source_id BIGINT NOT NULL DEFAULT 0,
    score DOUBLE DEFAULT 0,
    rule_count INT DEFAULT 0,
    pass_count INT DEFAULT 0,
    checked_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_source (source_type, source_id),
    INDEX idx_checked_at (checked_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_masking_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    data_type VARCHAR(64) NOT NULL DEFAULT 'custom',
    replacement VARCHAR(255),
    target_fields VARCHAR(512),
    enabled TINYINT NOT NULL DEFAULT 1,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT NOW(),
    updated_at DATETIME DEFAULT NOW()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Row-level security (RLS)
-- ============================================================
CREATE TABLE IF NOT EXISTS t_row_level_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128),
    data_source_id BIGINT NOT NULL,
    table_name VARCHAR(128) NOT NULL,
    role_code VARCHAR(64),
    user_id BIGINT,
    filter_expression CLOB NOT NULL,
    enabled TINYINT DEFAULT 1,
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT NOW(),
    updated_at DATETIME DEFAULT NOW(),
    deleted TINYINT DEFAULT 0
);


-- ============================================================
-- 闂傚倷绶￠崑鍛潩閵娾晜鍋傞柍銉︾窞閻旂厧鐏抽柧蹇ｅ亜娴?-- ============================================================
CREATE TABLE IF NOT EXISTS t_notification_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128),
    channel VARCHAR(32) COMMENT 'email/sms/webhook/in-app',
    subject_template VARCHAR(512),
    content_template TEXT,
    params_schema_json JSON,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_notification_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    type VARCHAR(64) COMMENT 'system/alert/daily/weekly',
    title VARCHAR(256),
    content TEXT,
    channel VARCHAR(32),
    status TINYINT DEFAULT 0 COMMENT '0-闁诲骸鐏氬姗€骞婃惔銈冧汗闁稿瞼鍋為悞?1-闁诲海鎳撻幉陇銇愰崘顓滀汗闁稿瞼鍋為悞?2-闂備礁鎲￠悷锕傚垂閸ф鐒垫い鎴ｆ硶椤︼箓鏌曢崶銊ョ仼闁?,
    read_flag TINYINT DEFAULT 0,
    sent_at DATETIME,
    read_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id, read_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備胶鍎甸弲婊堝垂閸撲焦鏆滈悹杞扮秿閻旂厧鐏抽柧蹇ｅ亜娴?-- ============================================================
CREATE TABLE IF NOT EXISTS t_monitor_audit_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    username VARCHAR(64),
    action VARCHAR(128) COMMENT 'LOGIN/LOGOUT/CREATE/UPDATE/DELETE/QUERY/EXPORT',
    resource_type VARCHAR(64),
    resource_id VARCHAR(128),
    detail_json JSON,
    client_ip VARCHAR(64),
    user_agent VARCHAR(512),
    duration INT DEFAULT 0 COMMENT '闂備礁婀遍悷鎶藉幢閳哄倹鏉搁梻浣藉亹婢ф銆冮崱妤婃富?ms)',
    status TINYINT DEFAULT 1 COMMENT '1-闂備胶鎳撻悺銊╁礉閺囩喐鍙?0-濠电姰鍨洪崕鑲╁垝閸撗勫枂?,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_action (action),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 缂傚倷绶￠崹闈涚暦閻㈤潧鍨濋柛婵嗗珋閻旂厧鐏抽柧蹇ｅ亜娴?-- ============================================================
CREATE TABLE IF NOT EXISTS t_system_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key VARCHAR(128) NOT NULL UNIQUE,
    config_value TEXT NOT NULL,
    config_group VARCHAR(64) COMMENT 'system/auth/email/storage/etc',
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_system_backup (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(32) COMMENT 'full/incremental',
    status TINYINT DEFAULT 0 COMMENT '0-闂佸搫顦弲婊呯矙閺嶎厹鈧線骞嬮悙纰樻灃?1-闂佽娴烽幊鎾诲嫉椤掑嫬鍨?2-濠电姰鍨洪崕鑲╁垝閸撗勫枂?,
    file_path VARCHAR(512),
    file_size BIGINT DEFAULT 0,
    started_at DATETIME,
    finished_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- 缂傚倷绀侀ˇ閬嶅窗閹版澘鏄ユ繛鎴欏灪閸嬨劑鏌曟繛鐐珔婵炲懌鍊濋弻銊モ槈濡粯銆僫gration_004闂?CREATE TABLE IF NOT EXISTS t_tenant_usage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resource_type VARCHAR(64) NOT NULL COMMENT 'charts/dashboards/reports/ai_queries',
    used BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME,
    UNIQUE KEY uk_resource (resource_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備浇妗ㄩ懗鑸垫櫠濡も偓閻ｅ灚鎷呴崷顓犵暯濡炪倖鍔х徊鍊燁暱婵犵妲呴崹顏堝焵椤掑啯鐝柛?-- ============================================================
CREATE TABLE IF NOT EXISTS t_data_entry_form (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    datasource_id BIGINT,
    target_table VARCHAR(256),
    schema_json JSON COMMENT 'JSON schema defining form fields',
    status INT DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_data_entry_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    form_id BIGINT NOT NULL,
    data_json JSON NOT NULL,
    status INT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_form (form_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- Excel 闂佽娴烽弫鎼佸储瑜斿畷?CREATE TABLE IF NOT EXISTS t_excel_import (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,
    original_file_name VARCHAR(255),
    row_count INT DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'success',
    error_message VARCHAR(1024),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT NOW()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_excel_import_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    import_id BIGINT NOT NULL,
    row_num INT NOT NULL,
    cell_data JSON,
    created_at DATETIME DEFAULT NOW(),
    KEY idx_import (import_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- IM 闂傚倸鍊稿Λ妤€螞濞嗘挸鍨傛慨姗嗗劦閻旂厧鐏抽柧蹇ｅ亜娴犳挳姊洪幐搴ｂ槈闁绘鎹囬獮蹇涘Χ婢跺鍙?濠碉紕鍋涢鍥磻濮椻偓瀹?濠电偞鎸冲Λ璺ㄧ矆娴ｅ湱顩查柡鍥ュ灪閺?-- ============================================================
CREATE TABLE IF NOT EXISTS t_im_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    platform VARCHAR(32) NOT NULL COMMENT 'dingtalk/feishu/wecom/slack',
    webhook_url VARCHAR(1024) NOT NULL,
    secret VARCHAR(256),
    enabled TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_platform (platform)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備胶鎳撻幖顐︽偋婵犲偆鐒介柛顐犲劜閺咁剟鏌涢敂鎯х€禼ense闂?-- ============================================================
CREATE TABLE IF NOT EXISTS t_license (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    edition VARCHAR(64) NOT NULL,
    issued_to VARCHAR(255),
    issued_at DATE,
    expiry DATE,
    active TINYINT(1) NOT NULL DEFAULT 1,
    license_key VARCHAR(512) COMMENT '缂備焦绋掗崕鎶藉箖閺囥垹绠抽柛顐ゅ枑缂嶁偓闁诲酣娼уΛ婵嬪箰?v1.<payload>.<HMAC-SHA256>'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂佽楠稿﹢閬嶅磻閻愬樊娓婚柛灞剧矋婵ジ鏌曡箛瀣偓鏍綖婢舵劖鐓ユ繛鎴炆戞笟娌瀉ltime / WebSocket闂?-- ============================================================
CREATE TABLE IF NOT EXISTS t_realtime_subscription (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    datasource_id BIGINT NOT NULL,
    topic VARCHAR(200) NOT NULL,
    status VARCHAR(20) DEFAULT 'active',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user (user_id),
    KEY idx_topic (topic, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闁诲氦顫夐幐鎼佹嚐椤栫偛鐭?BI闂備焦瀵х粙鎴濓耿閺勭edAppDao 濠电偠鎻紞鈧繛澶嬫礋瀵偊濡舵径瀣珫闁诲繒鍋犲Λ鍕棘瑜嶉—鍐Χ閸涱喛纭€濠电偛寮舵竟鍡欐閹捐浼犻柛鏇楁櫃閺夘參鎮楅悙鐟扳偓婵堢磽濮樿泛违?闂備胶鍋ㄩ崕鏌ュ蓟閿熺姴鐒?闂佽崵鍋炵粙蹇涘磿閻㈢數绀婇柛顐犲劜閺?-- ============================================================
CREATE TABLE IF NOT EXISTS t_embed_app (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    dashboard_id BIGINT,
    app_key VARCHAR(128),
    app_secret VARCHAR(256),
    allowed_domains VARCHAR(1024),
    enabled TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_app_key (app_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 婵犵數濮靛ú妯侯潖婵犳艾桅婵娉涢弸渚€鏌ｅΔ鈧悧鍡欑矈閿斿墽纾煎璺猴功瀛濋梺鐑╁墲閻熲晠骞冮埡鍛殝缁剧増锚娴滄儳銆掑顒婂姛缂佲偓閸戠€峬oDataSeeder 闂佸搫顦弲婊堝礉濮椻偓閵嗕線骞嬮敃鈧猾宥夋煛閸儲娑ч柍璇茬箻閺?闂備胶鍋ㄩ崕鏌ュ蓟閿熺姴鐒?闂佽崵鍋炵粙蹇涘磿閻㈢數绀婇柛顐犲劜閺?-- ============================================================
CREATE TABLE IF NOT EXISTS t_demo_seed_status (
    table_name VARCHAR(100) PRIMARY KEY,
    rows_seeded BIGINT NOT NULL,
    seeded_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 闂備胶纭堕弲鐐测枍閿濆鈧線宕ㄩ婊呯厠閻庡箍鍎遍幊鎰板箺瀹ュ鐓涘ù锝呮惈椤ｈ偐鈧?-- ============================================================
INSERT IGNORE INTO t_connector_type (id, code, name, category, version, driver_class, default_port, url_template, description) VALUES
(1, 'MYSQL', 'MySQL', 'RDBMS', '8.0', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true', 'MySQL relational database'),
(2, 'POSTGRESQL', 'PostgreSQL', 'RDBMS', '16', 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', 'PostgreSQL relational database'),
(3, 'CLICKHOUSE', 'ClickHouse', 'OLAP', '24', 'com.clickhouse.jdbc.ClickHouseDriver', 8123, 'jdbc:clickhouse://{host}:{port}/{database}', 'ClickHouse OLAP database'),
(4, 'ORACLE', 'Oracle', 'RDBMS', '19c', 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@//{host}:{port}/{database}', 'Oracle database'),
(5, 'SQLSERVER', 'SQL Server', 'RDBMS', '2022', 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database}', 'SQL Server'),
(6, 'MARIADB', 'MariaDB', 'RDBMS', '11', 'org.mariadb.jdbc.Driver', 3306, 'jdbc:mariadb://{host}:{port}/{database}', 'MariaDB'),
(7, 'DMDB', '闂佸搫顦悧蹇涘磻閹捐鐒?DM', 'RDBMS', '8', 'dm.jdbc.driver.DmDriver', 5236, 'jdbc:dm://{host}:{port}', 'DM 闂佸搫顦悧蹇涘磻閹捐鐒婚柣銏㈩焾閺嬩線鏌ｅΔ鈧悧鍡欑矈閿曞倸绠?),
(8, 'KINGBASE', '濠电偛鐡ㄧ划宀勫箹椤愶箑桅闁搞儺鍓氶悡鍌炴煙鐎涙鐭屾繛?KingbaseES', 'RDBMS', 'V8', 'com.kingbase8.Driver', 54321, 'jdbc:kingbase8://{host}:{port}/{database}', 'KingbaseES 濠电偛鐡ㄧ划宀勫箹椤愶箑桅闁搞儺鍓氶悡鍌炴煙鐎涙鐭屾繛?),
(9, 'TIDB', 'TiDB', 'RDBMS', '7', 'com.mysql.cj.jdbc.Driver', 4000, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'TiDB'),
(10, 'OCEANBASE', 'OceanBase', 'RDBMS', '4', 'com.mysql.cj.jdbc.Driver', 2883, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'OceanBase'),
(11, 'POLARDB', 'PolarDB', 'RDBMS', '2', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'PolarDB'),
(12, 'DORIS', 'Apache Doris', 'OLAP', '2', 'com.mysql.cj.jdbc.Driver', 9030, 'jdbc:mysql://{host}:{port}/{database}', 'Apache Doris'),
(13, 'STARROCKS', 'StarRocks', 'OLAP', '3', 'com.mysql.cj.jdbc.Driver', 9030, 'jdbc:mysql://{host}:{port}/{database}', 'StarRocks'),
(14, 'HIVE', 'Apache Hive', 'OLAP', '3', 'org.apache.hive.jdbc.HiveDriver', 10000, 'jdbc:hive2://{host}:{port}/{database}', 'Apache Hive'),
(15, 'SPARKSQL', 'Spark SQL', 'OLAP', '3', 'org.apache.hive.jdbc.HiveDriver', 10001, 'jdbc:hive2://{host}:{port}/{database}', 'Spark SQL Thrift'),
(16, 'PRESTO', 'Presto', 'OLAP', '0.286', 'io.trino.jdbc.TrinoDriver', 8080, 'jdbc:trino://{host}:{port}/{catalog}', 'Presto'),
(17, 'TRINO', 'Trino', 'OLAP', '450', 'io.trino.jdbc.TrinoDriver', 8080, 'jdbc:trino://{host}:{port}/{catalog}', 'Trino'),
(18, 'IMPALA', 'Apache Impala', 'OLAP', '4', 'com.cloudera.impala.jdbc.Driver', 21050, 'jdbc:impala://{host}:{port}/{database}', 'Apache Impala'),
(19, 'KYLIN', 'Apache Kylin', 'OLAP', '5', 'org.apache.kylin.jdbc.Driver', 7070, 'jdbc:kylin://{host}:{port}/{project}', 'Apache Kylin'),
(20, 'MONGODB', 'MongoDB', 'NoSQL', '7', NULL, 27017, NULL, 'MongoDB'),
(21, 'HBASE', 'HBase (Phoenix)', 'NoSQL', '2', 'org.apache.phoenix.jdbc.PhoenixDriver', 8765, 'jdbc:phoenix:{host}:{port}:{database}', 'HBase via Phoenix JDBC'),
(22, 'CASSANDRA', 'Cassandra', 'NoSQL', '4', NULL, 9042, NULL, 'Cassandra'),
(23, 'NEO4J', 'Neo4j', 'NoSQL', '5', 'org.neo4j.jdbc.bolt.BoltDriver', 7687, 'jdbc:neo4j:bolt://{host}:{port}', 'Neo4j'),
(24, 'REDIS', 'Redis', 'Cache', '7', NULL, 6379, NULL, 'Redis cache'),
(25, 'ELASTICSEARCH', 'Elasticsearch', 'Search', '8', NULL, 9200, NULL, 'Elasticsearch'),
(26, 'SOLR', 'Apache Solr', 'Search', '9', NULL, 8983, NULL, 'Apache Solr'),
(27, 'EXCEL', 'Excel 闂備礁鎼崐绋棵洪敐鍛瀻?, 'File', '-', NULL, NULL, NULL, 'Excel file'),
(28, 'CSV', 'CSV 闂備礁鎼崐绋棵洪敐鍛瀻?, 'File', '-', NULL, NULL, NULL, 'CSV file'),
(29, 'JSON', 'JSON 闂備礁鎼崐绋棵洪敐鍛瀻?, 'File', '-', NULL, NULL, NULL, 'JSON file'),
(30, 'PARQUET', 'Parquet 闂備礁鎼崐绋棵洪敐鍛瀻?, 'File', '-', NULL, NULL, NULL, 'Parquet file'),
(31, 'RESTAPI', 'RESTful API', 'API', '-', NULL, NULL, NULL, 'RESTful API'),
(32, 'GRAPHQL', 'GraphQL API', 'API', '-', NULL, NULL, NULL, 'GraphQL API'),
(33, 'KAFKA', 'Kafka', 'MQ', '3', NULL, 9092, NULL, 'Kafka message queue'),
(34, 'RABBITMQ', 'RabbitMQ', 'MQ', '3', NULL, 5672, NULL, 'RabbitMQ'),
(35, 'ROCKETMQ', 'RocketMQ', 'MQ', '5', NULL, 9876, NULL, 'RocketMQ'),
(36, 'REDSHIFT', 'AWS Redshift', 'Cloud', '2', 'com.amazon.redshift.jdbc.Driver', 5439, 'jdbc:redshift://{host}:{port}/{database}', 'AWS Redshift'),
(37, 'SNOWFLAKE', 'Snowflake', 'Cloud', '-', 'net.snowflake.client.jdbc.SnowflakeDriver', 443, 'jdbc:snowflake://{account}.snowflakecomputing.com/?db={database}&warehouse={warehouse}&role={role}', 'Snowflake'),
(38, 'BIGQUERY', 'Google BigQuery', 'Cloud', '-', NULL, NULL, NULL, 'Google BigQuery'),
(39, 'ATHENA', 'AWS Athena', 'Cloud', '-', 'com.amazon.athena.jdbc.AthenaDriver', NULL, 'jdbc:awsathena://AwsRegion={region};S3OutputLocation={s3StagingDir}', 'AWS Athena'),
(40, 'HOLOGRES', 'Hologres', 'Cloud', '-', 'org.postgresql.Driver', 80, 'jdbc:postgresql://{host}:{port}/{database}', 'Hologres'),
(41, 'HANADB', 'SAP HANA', 'Cloud', '-', 'com.sap.db.jdbc.Driver', 30015, 'jdbc:sap://{host}:{port}?databaseName={database}', 'SAP HANA'),
(42, 'DB2', 'IBM Db2', 'Cloud', '-', 'com.ibm.db2.jcc.DB2Driver', 50000, 'jdbc:db2://{host}:{port}/{database}', 'IBM Db2'),
(43, 'VERTICA', 'Vertica', 'Cloud', '-', 'com.vertica.jdbc.Driver', 5433, 'jdbc:vertica://{host}:{port}/{database}', 'Vertica'),
(44, 'COCKROACHDB', 'CockroachDB', 'Cloud', '-', 'org.postgresql.Driver', 26257, 'jdbc:postgresql://{host}:{port}/{database}?sslmode=disable', 'CockroachDB');


INSERT IGNORE INTO t_connector_datasource (id, name, type_code, conn_config_json, description, health_status) VALUES (1,  'MySQL Master',  'MYSQL',  '{"host":"localhost","port":"3306","database":"sbai_master","username":"root","password":"password"}',  'Main MySQL datasource',  1);


-- ============================================================
-- DataSource Access Control闂備焦瀵х粙鎴︽偋婵犲洤姹查柣鏃傚帶缁犲弶銇勯弮鍌涙珪闁绘牞浜槐鎺楁偑濞嗗繑锛嶉柛鐔风箻濮婂宕掗妶鍛亶闁汇埄鍨伴悥鐓庣暦濮樿鲸濯奸柛锔诲幘椤︻噣鏌ｆ惔銊︽锭缂傚秴锕︾槐?Superset database-level access闂?-- 闂備浇妗ㄩ懗鑸垫櫠濡も偓閻ｅ灚鎷呯化鏇熸暊闂佸綊鍋婇崜娑㈠箺閻樼粯鐓曢柨鏂挎惈婵偓濡炪値鍋勯ˇ闈涚暦濮橆兘鏋庨柟閭﹀弾濡差垶姊洪幐搴ｂ槈濠靛倹姊婚崚鎺撴償閿濆棗鏋傞梺鍛婃处閸嬪嫰鎮橀悢鍏肩厱婵炴垶鐟ラ悘濠囨煠閸偄鐏╅柟鍙夋尦楠炴帡寮撮悜鍡橆棏/闂備焦妞垮鍧楀礉瀹ュ鏄ユ繛鎴欏灪閺咁剟鏌涢锝囩畵闁规悶鍊楃槐鎺楁偑閸涱垳锛熼梺璇″枛閿曨亜鐣烽妸銉庣喓鍖栭弴鐐板婵炶揪绲块…鍫ユ倶閿涘嫧鍋撻悙鐟扳偓婵堢磽濮樿泛鐒垫い鎺嗗亾闁归攱鍨瑰Σ鎰潩鐠鸿櫣鐓戝銈嗙墬缁嬫捇宕ｉ埀顒勬煟閻樺弶绁╂繝顫兌濡叉劙鏌嗗鍛潉闂佺粯眉鐠€锕€顭囬幇鐗堢厱闁圭儤鎸鹃幊鍥╃磼椤曞懎鐏ｉ柟宄邦儔婵″爼宕ㄩ婊愮幢闂備浇銆€閸?-- ============================================================
CREATE TABLE IF NOT EXISTS t_datasource_acl (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    datasource_id BIGINT NOT NULL,
    role_code VARCHAR(64) COMMENT '闂佽崵鍠愰悷锔炬暜閻斿摜鐝跺┑鐘插绾句粙鏌″搴′簽闁搞劍濞婇弻銊モ槈濞嗘垟妫╃紓?user_id 闂備胶鍘ч崲鏌ュ疮閸ф鍎嶆い鏍ㄧ〒閳绘棃鏌嶈閸撴岸濡?,
    user_id BIGINT,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_acl_datasource (datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT IGNORE INTO t_olap_cube (id, name, description, source_table, data_source_id, dimensions_json, measures_json, status, created_by) VALUES
(1, 'Sales Analysis', 'Sales performance across regions, products, and time periods', 'sales', 1, '["Region","Product","Time"]', '["Revenue","Quantity","Profit"]', 1, '1'),
(2, 'Marketing Analysis', 'Campaign performance and channel effectiveness', 'marketing', 1, '["Channel","Campaign","Time"]', '["Impressions","Clicks","Conversions","Spend"]', 1, '1');


INSERT IGNORE INTO sales (id, Region, Product, Time, Revenue, Quantity, Profit) VALUES
(1, 'North', 'Widget A', '2024-Q1', 120000.00, 1200, 36000.00),
(2, 'North', 'Widget B', '2024-Q1', 85000.00, 800, 21250.00),
(3, 'South', 'Widget A', '2024-Q1', 95000.00, 950, 28500.00),
(4, 'South', 'Widget B', '2024-Q1', 72000.00, 700, 18000.00),
(5, 'East', 'Widget A', '2024-Q1', 145000.00, 1400, 43500.00),
(6, 'East', 'Widget B', '2024-Q1', 110000.00, 1050, 27500.00),
(7, 'West', 'Widget A', '2024-Q1', 78000.00, 780, 23400.00),
(8, 'West', 'Widget B', '2024-Q1', 62000.00, 600, 15500.00),
(9, 'North', 'Widget A', '2024-Q2', 132000.00, 1300, 39600.00),
(10, 'North', 'Widget B', '2024-Q2', 92000.00, 880, 23000.00),
(11, 'South', 'Widget A', '2024-Q2', 102000.00, 1000, 30600.00),
(12, 'South', 'Widget B', '2024-Q2', 78000.00, 750, 19500.00),
(13, 'East', 'Widget A', '2024-Q2', 158000.00, 1520, 47400.00),
(14, 'East', 'Widget B', '2024-Q2', 118000.00, 1120, 29500.00),
(15, 'West', 'Widget A', '2024-Q2', 85000.00, 820, 25500.00),
(16, 'West', 'Widget B', '2024-Q2', 68000.00, 650, 17000.00);


INSERT IGNORE INTO marketing (id, Channel, Campaign, Time, Impressions, Clicks, Conversions, Spend) VALUES
(1, 'Email', 'Spring Sale', '2024-Q1', 150000, 8500, 420, 12500.00),
(2, 'Social', 'Spring Sale', '2024-Q1', 280000, 12500, 580, 18500.00),
(3, 'Search', 'Spring Sale', '2024-Q1', 320000, 18000, 920, 22000.00),
(4, 'Display', 'Spring Sale', '2024-Q1', 450000, 9500, 310, 15000.00),
(5, 'Email', 'Summer Campaign', '2024-Q2', 165000, 9200, 480, 13200.00),
(6, 'Social', 'Summer Campaign', '2024-Q2', 310000, 13800, 620, 19800.00),
(7, 'Search', 'Summer Campaign', '2024-Q2', 350000, 19500, 1010, 23800.00),
(8, 'Display', 'Summer Campaign', '2024-Q2', 480000, 10200, 340, 15800.00);


INSERT IGNORE INTO t_knowledge_setting (id, chunk_size, chunk_overlap, embedding_model) VALUES (1,  512,  64,  'text-embedding-3-small');


INSERT INTO t_tenant (id, tenant_code, tenant_name) VALUES (1, 'default', '濠殿喗甯楃粙鎺椻€﹂崼銉晣闁煎鍊楅惌鎾绘煟閺冨偆鐒鹃柣?);


INSERT INTO t_role (id, code, name, type) VALUES (1,  'ROLE_ADMIN',  '缂傚倷绶￠崹闈涚暦閻㈤潧鍨濋柧蹇撴贡娑撳秹鏌ㄥ☉妯侯仾闁稿﹦鍋ら弻?,  1), (2,  'ROLE_ANALYST',  '闂備浇妗ㄩ懗鑸垫櫠濡も偓閻ｅ灚绗熼埀顒€鐣峰璺哄耿婵☆垰鐨烽崑鎾绘偩鐏炵偓娈?,  1), (3,  'ROLE_USER',  '闂備礁鎼幏瀣闯閿濆鐒垫い鎺嶇劍閻ㄦ垿鏌℃担闈涒偓婵嬬嵁?,  1);


INSERT INTO t_permission (id, code, name, resource_type, resource_action) VALUES
(1, 'dashboard:read', '闂備礁鎼悮顐﹀磿閸愯鑰块柛娑卞枤椤╅攱銇勮箛鎾村偍闁逞屽墮閸熸挳骞?, 'dashboard', 'read'),
(2, 'dashboard:write', '缂傚倸鍊搁崐褰掓偋閻愬灚顐芥い鎰剁悼椤╅攱銇勮箛鎾村偍闁逞屽墮閸熸挳骞?, 'dashboard', 'write'),
(3, 'dashboard:delete', '闂備礁鎲＄敮鐐寸箾閳ь剚绻涢崨顓烆劉缂佸倹甯￠、鏃堝炊閵夈垹浜鹃柛鎰靛枟閸?, 'dashboard', 'delete'),
(4, 'dashboard:admin', '缂傚倷鑳舵刊瀵告閺囥垹绠栧┑鐘插暟椤╅攱銇勮箛鎾村偍闁逞屽墮閸熸挳骞?, 'dashboard', 'admin'),
(5, 'datasource:read', '闂備礁鎼悮顐﹀磿閸愯鑰块柛娑欐綑閺嬩線鏌ｅΔ鈧悧鍡欑矈閿旂晫绡€?, 'datasource', 'read'),
(6, 'datasource:write', '缂傚倸鍊搁崐褰掓偋閻愬灚顐芥い鎰剁畱閺嬩線鏌ｅΔ鈧悧鍡欑矈閿旂晫绡€?, 'datasource', 'write'),
(7, 'datasource:delete', '闂備礁鎲＄敮鐐寸箾閳ь剚绻涢崨顓㈠弰鐎殿噮鍋婇幃褔宕煎┑鍫涘亰婵?, 'datasource', 'delete'),
(8, 'report:read', '闂備礁鎼悮顐﹀磿閸愯鑰块柛娑欐綑缁狀噣鏌曟径鍫濆Ω闁?, 'report', 'read'),
(9, 'report:write', '缂傚倸鍊搁崐褰掓偋閻愬灚顐芥い鎰剁畱缁狀噣鏌曟径鍫濆Ω闁?, 'report', 'write'),
(10, 'report:export', '闂佽娴烽弫鎼佸储瑜斿畷鐢割敇閵忕姷顔呴梺闈涱槶閸斿﹪鍩€?, 'report', 'export'),
(11, 'user:admin', '闂備焦妞垮鍧楀礉瀹ュ鏄ユ繛鎴炴皑娑撳秹鏌ㄥ☉妯侯仾闁?, 'user', 'admin'),
(12, 'system:admin', '缂傚倷绶￠崹闈涚暦閻㈤潧鍨濋柧蹇撴贡娑撳秹鏌ㄥ☉妯侯仾闁?, 'system', 'admin'),
(13, 'ai:query', 'AI闂備礁鎼悮顐﹀磿閹绢噮鏁?, 'ai', 'read'),
(14, 'etl:manage', 'ETL缂傚倷鑳舵刊瀵告閺囥垹绠?, 'etl', 'write'),
(15, 'metric:read', '闂備礁鎼悮顐﹀磿閸愯鑰块柛娑欐綑缁犱即鏌涢妷锝呭闁?, 'metric', 'read');


INSERT INTO t_role_permission (role_id, permission_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7),
(1, 8), (1, 9), (1, 10), (1, 11), (1, 12), (1, 13), (1, 14), (1, 15),
(2, 1), (2, 2), (2, 5), (2, 8), (2, 13), (2, 15),
(3, 1), (3, 8), (3, 13);


INSERT INTO t_system_config (config_key, config_value, config_group, description) VALUES
('site.name', 'Super Business Artificial Intelligence', 'system', '缂傚倷鐒﹀褰掓偡瑜斿畷鎴︽晲婢跺﹨袝閻庡箍鍎卞▔?),
('site.logo', '/logo.png', 'system', 'Logo闂佽崵濮崇拃锕傚垂閹殿喗顐?),
('auth.token_expire_hours', '24', 'auth', 'Token闂佸搫顦弲娑樏洪敃鈧敃銏ゆ晸閻樿尙鐫勯梺鍓插亝濞叉﹢鏁?闂佽绻愮换鎰崲閹存繍娓?'),
('auth.max_login_attempts', '5', 'auth', '闂備礁鎼悧鍐磻閹炬剚鐔嗛柛顐㈡閹冲繘顢旈姀銏″枑闁绘鐗婄粈鈧梺姹囧妼婢т粙骞忛悩璇插嵆闁绘洑绀佹禒褰掓⒑?),
('email.smtp_host', 'smtp.example.com', 'email', 'SMTP闂備礁鎼悧鍡欑矓鐎涙ɑ鍙忛柣鏃傚帶闂?),
('email.smtp_port', '587', 'email', 'SMTP缂傚倷鐒﹀Λ蹇涘垂閹峰被浜?),
('ai.default_model', 'gpt-4', 'ai', '濠殿喗甯楃粙鎺椻€﹂崼銉晣缂侇偄鍤樻繝纰樻閸亪鍩€椤掆偓绾绢參鍩€?),
('storage.type', 'local', 'storage', '闂佽瀛╃粙鎺楁晪闂佺顑呯粔鍫曟偖閸撗勫珰闁肩⒈鍏橀崑?),
('embed.secret', 'change-this-to-a-random-secret', 'embed', '闁诲氦顫夐幐鎼佹嚐椤栫偛鐭楅柛婊呮敘 Token闂佽閰ｅ褍螞濠靛绠?),
('embed.expire_hours', '24', 'embed', '闁诲氦顫夐幐鎼佹嚐椤栫偛鐭楅柛婵愭懓ken闂佸搫顦弲娑樏洪敃鈧敃銏ゆ晸閻樿尙鐫勯梺鍓插亝濞叉﹢鏁?);


-- AI 婵犵妲呴崹顏堝焵椤掆偓绾绢參鍩€椤掑嫷妫戠紒顔芥煥椤撳ジ宕ㄩ娑欏暍闂備焦瀵х粙鎴︽偋閸℃稑鍨傛い蹇撴噽閳绘棃骞栨潏鍓х？闁哄妫勯湁?DAO 濠电偞鍨堕幐鎾磻閹剧粯鐓犻柣銈庡灡瑜把呯磼鏉堚晜鐣琣me/provider/model_type/...闂?INSERT IGNORE INTO t_ai_model (name, provider, model_type, endpoint, api_key, max_tokens, temperature, enabled)
VALUES ('gpt-4', 'openai', 'chat', NULL, NULL, 4096, 0.7, TRUE);


INSERT IGNORE INTO t_masking_rule (id, name, data_type, replacement, target_fields, enabled) VALUES (1,  '闂備礁缍婂褔顢栭崱妞绘敠闁逞屽墴閺?,  'phone',  '138****1234',  'phone, mobile',  1);


INSERT IGNORE INTO t_license (edition, issued_to, issued_at, expiry, active)
VALUES ( 'enterprise',  'Super Business Artificial Intelligence',  CURDATE(),  '2099-12-31',  1);


-- 调度租约（多节点防重复执行）：节点抢占 expire_at 过期/为空的行即获得本轮调度权
CREATE TABLE IF NOT EXISTS t_schedule_lease (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lease_name VARCHAR(64) NOT NULL COMMENT '租约名：scheduler-tick / cache-warm',
    holder VARCHAR(128) COMMENT '持有节点标识 hostname-pid',
    expire_at DATETIME COMMENT '租约到期时间；为空=已释放，可被抢占',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_schedule_lease_name (lease_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- 注释层（对齐 Superset Annotations 基础能力）
-- chart_id 为空 = 看板级注释（作用于全部图表）；time_value 匹配 x 轴类目/时间值，end_value 有值时为区间注释
CREATE TABLE IF NOT EXISTS t_annotation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    chart_id BIGINT,
    time_value VARCHAR(128) NOT NULL COMMENT 'x 轴匹配值',
    end_value VARCHAR(128) COMMENT '区间注释右端点（可选）',
    label VARCHAR(255),
    color VARCHAR(16),
    created_by VARCHAR(64),
    tenant_id BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_annotation_dashboard (dashboard_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
