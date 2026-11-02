import { FormService } from './FormService';

function f(type, overrides) {
    const field = FormService.createField(type);
    delete field.id;
    return { ...field, ...overrides };
}

export const formTemplates = [
    {
        id: 'tpl1',
        name: '采购订单',
        category: 'core',
        popular: true,
        description: '标准采购订单表单，含物料、数量、价格等字段',
        fields: [
            f('heading', { name: 'poHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '采购订单信息' } }),
            f('text', { name: 'poCode', label: '订单编号', sort: 2, colSpan: 1, defaultValue: 'PO-自动生成', disabled: true, placeholder: '系统自动生成', helpText: '保存后自动编号' }),
            f('date', { name: 'poDate', label: '下单日期', sort: 3, colSpan: 1, required: true, defaultValue: new Date().toISOString().split('T')[0] }),
            f('select', {
                name: 'supplier',
                label: '供应商',
                sort: 4,
                colSpan: 1,
                required: true,
                placeholder: '请选择供应商',
                options: [
                    { label: '深圳华强科技', value: 'SZHQ' },
                    { label: '上海鼎盛贸易', value: 'SHDS' },
                    { label: '北京创新互联', value: 'BJCX' },
                    { label: '广州鸿达实业', value: 'GZHD' }
                ]
            }),
            f('phone', { name: 'contactPhone', label: '联系电话', sort: 5, colSpan: 1 }),
            f('select', {
                name: 'category',
                label: '采购类别',
                sort: 6,
                colSpan: 1,
                options: [
                    { label: '原材料', value: 'raw' },
                    { label: '办公用品', value: 'office' },
                    { label: '设备', value: 'equip' },
                    { label: '服务', value: 'service' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('text', { name: 'itemName', label: '物料/服务名称', sort: 7, colSpan: 2, required: true, placeholder: '请输入物料或服务名称' }),
            f('number', { name: 'quantity', label: '数量', sort: 8, colSpan: 1, required: true, placeholder: '请输入数量', props: { min: 1, step: 1, decimalPlaces: 0 } }),
            f('number', { name: 'unitPrice', label: '单价', sort: 9, colSpan: 1, required: true, placeholder: '0.00', props: { min: 0, decimalPlaces: 2, prefix: '¥' } }),
            f('number', { name: 'totalAmount', label: '总金额', sort: 10, colSpan: 1, disabled: true, props: { min: 0, decimalPlaces: 2, prefix: '¥' }, helpText: '自动计算' }),
            f('textarea', { name: 'remarks', label: '备注', sort: 11, colSpan: 3, props: { rows: 3 } }),
            f('file', { name: 'attachment', label: '附件', sort: 12, colSpan: 3, helpText: '支持PDF、图片格式，最大10MB', props: { multiple: true, maxSize: 10, accept: '.pdf,.jpg,.png,.doc,.docx' } })
        ]
    },
    {
        id: 'tpl2',
        name: '费用报销单',
        category: 'core',
        popular: true,
        description: '员工费用报销申请，支持明细添加',
        fields: [
            f('heading', { name: 'expenseHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '费用报销信息' } }),
            f('text', { name: 'expenseCode', label: '报销单号', sort: 2, colSpan: 1, defaultValue: 'EXP-自动生成', disabled: true, placeholder: '系统自动生成' }),
            f('select', {
                name: 'expenseType',
                label: '费用类型',
                sort: 3,
                colSpan: 1,
                required: true,
                options: [
                    { label: '差旅费', value: 'travel' },
                    { label: '办公费', value: 'office' },
                    { label: '交通费', value: 'transport' },
                    { label: '餐饮费', value: 'catering' },
                    { label: '通讯费', value: 'comm' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('number', { name: 'amount', label: '报销金额', sort: 4, colSpan: 1, required: true, placeholder: '0.00', props: { min: 0, decimalPlaces: 2, prefix: '¥' } }),
            f('date', { name: 'occurDate', label: '发生日期', sort: 5, colSpan: 1, required: true }),
            f('textarea', { name: 'expenseDesc', label: '费用说明', sort: 6, colSpan: 3, required: true, props: { rows: 3 }, placeholder: '请详细描述费用产生原因及明细' }),
            f('file', { name: 'receiptFile', label: '票据附件', sort: 7, colSpan: 3, required: true, helpText: '请上传发票或收据照片/扫描件', props: { multiple: true, maxSize: 10, accept: '.jpg,.png,.pdf' } }),
            f('text', { name: 'payee', label: '收款人', sort: 8, colSpan: 1, required: true, placeholder: '请输入收款人姓名' }),
            f('text', { name: 'bankName', label: '开户行', sort: 9, colSpan: 1, placeholder: '请输入开户行名称' }),
            f('text', { name: 'bankAccount', label: '银行账号', sort: 10, colSpan: 1, required: true, placeholder: '请输入银行账号' })
        ]
    },
    {
        id: 'tpl3',
        name: '合同审批表',
        category: 'core',
        popular: true,
        description: '合同审批流程配套表单',
        fields: [
            f('heading', { name: 'contractHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '合同基本信息' } }),
            f('text', { name: 'contractCode', label: '合同编号', sort: 2, colSpan: 1, disabled: true, placeholder: '系统自动生成' }),
            f('text', { name: 'contractName', label: '合同名称', sort: 3, colSpan: 2, required: true, placeholder: '请输入合同全称' }),
            f('select', {
                name: 'contractType',
                label: '合同类型',
                sort: 4,
                colSpan: 1,
                required: true,
                options: [
                    { label: '销售合同', value: 'sale' },
                    { label: '采购合同', value: 'purchase' },
                    { label: '服务合同', value: 'service' },
                    { label: '租赁合同', value: 'lease' },
                    { label: '保密协议', value: 'nda' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('text', { name: 'partyA', label: '甲方名称', sort: 5, colSpan: 1, required: true, placeholder: '请输入甲方（本公司）全称' }),
            f('text', { name: 'partyB', label: '乙方名称', sort: 6, colSpan: 2, required: true, placeholder: '请输入合作方全称' }),
            f('date', { name: 'startDate', label: '合同开始日期', sort: 7, colSpan: 1, required: true }),
            f('date', { name: 'endDate', label: '合同结束日期', sort: 8, colSpan: 1 }),
            f('number', { name: 'contractAmount', label: '合同金额', sort: 9, colSpan: 1, required: true, props: { min: 0, decimalPlaces: 2, prefix: '¥' } }),
            f('select', {
                name: 'currency',
                label: '币种',
                sort: 10,
                colSpan: 1,
                options: [
                    { label: '人民币', value: 'CNY' },
                    { label: '美元', value: 'USD' },
                    { label: '欧元', value: 'EUR' },
                    { label: '港币', value: 'HKD' }
                ]
            }),
            f('textarea', { name: 'mainTerms', label: '合同主要条款', sort: 11, colSpan: 3, required: true, props: { rows: 4 }, placeholder: '请简要描述合同核心条款' }),
            f('file', { name: 'contractFile', label: '合同文件', sort: 12, colSpan: 3, required: true, helpText: '请上传合同草案/扫描件（PDF格式）', props: { accept: '.pdf,.doc,.docx', maxSize: 20 } }),
            f('select', {
                name: 'approvalLevel',
                label: '审批级别',
                sort: 13,
                colSpan: 1,
                required: true,
                options: [
                    { label: '部门级', value: 'dept' },
                    { label: '公司级', value: 'company' },
                    { label: '董事会', value: 'board' }
                ]
            }),
            f('text', { name: 'legalReview', label: '法务审核人', sort: 14, colSpan: 1, placeholder: '请输入法务审核人姓名' }),
            f('textarea', { name: 'contractRemark', label: '备注', sort: 15, colSpan: 3, props: { rows: 2 } })
        ]
    },
    {
        id: 'tpl4',
        name: '员工入职登记',
        category: 'hr',
        popular: true,
        description: '新员工信息采集表，含个人信息、紧急联系人等',
        fields: [
            f('heading', { name: 'personalHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '个人信息' } }),
            f('text', { name: 'empName', label: '姓名', sort: 2, colSpan: 1, required: true, placeholder: '请输入姓名' }),
            f('select', {
                name: 'gender',
                label: '性别',
                sort: 3,
                colSpan: 1,
                options: [
                    { label: '男', value: 'M' },
                    { label: '女', value: 'F' }
                ]
            }),
            f('date', { name: 'birthDate', label: '出生日期', sort: 4, colSpan: 1 }),
            f('phone', { name: 'mobile', label: '手机号', sort: 5, colSpan: 1, required: true, placeholder: '请输入11位手机号' }),
            f('email', { name: 'email', label: '邮箱', sort: 6, colSpan: 1, required: true, placeholder: '请输入公司邮箱' }),
            f('textarea', { name: 'address', label: '家庭住址', sort: 7, colSpan: 3, props: { rows: 2 } }),
            f('heading', { name: 'eduHeader', label: '', sort: 8, colSpan: 3, props: { level: 4, content: '教育背景' } }),
            f('text', { name: 'school', label: '毕业院校', sort: 9, colSpan: 1, placeholder: '请输入毕业院校全称' }),
            f('text', { name: 'major', label: '专业', sort: 10, colSpan: 1, placeholder: '请输入专业名称' }),
            f('select', {
                name: 'degree',
                label: '最高学历',
                sort: 11,
                colSpan: 1,
                options: [
                    { label: '高中', value: 'high' },
                    { label: '大专', value: 'college' },
                    { label: '本科', value: 'bachelor' },
                    { label: '硕士', value: 'master' },
                    { label: '博士', value: 'phd' }
                ]
            }),
            f('date', { name: 'gradDate', label: '毕业日期', sort: 12, colSpan: 1 }),
            f('heading', { name: 'workHeader', label: '', sort: 13, colSpan: 3, props: { level: 4, content: '工作信息' } }),
            f('text', { name: 'position', label: '职位', sort: 14, colSpan: 1, required: true, placeholder: '请输入入职职位' }),
            f('select', {
                name: 'department',
                label: '部门',
                sort: 15,
                colSpan: 1,
                required: true,
                options: [
                    { label: '技术部', value: 'tech' },
                    { label: '市场部', value: 'mkt' },
                    { label: '财务部', value: 'finance' },
                    { label: '人事部', value: 'hr' },
                    { label: '行政部', value: 'admin' },
                    { label: '销售部', value: 'sales' }
                ]
            }),
            f('date', { name: 'hireDate', label: '入职日期', sort: 16, colSpan: 1, required: true }),
            f('text', { name: 'supervisor', label: '直属上级', sort: 17, colSpan: 1, placeholder: '请输入直属上级姓名' }),
            f('heading', { name: 'emergencyHeader', label: '', sort: 18, colSpan: 3, props: { level: 4, content: '紧急联系人' } }),
            f('text', { name: 'emergencyContact', label: '紧急联系人姓名', sort: 19, colSpan: 1, placeholder: '请输入紧急联系人姓名' }),
            f('phone', { name: 'emergencyPhone', label: '紧急联系人电话', sort: 20, colSpan: 2, placeholder: '请输入紧急联系人电话' })
        ]
    },
    {
        id: 'tpl5',
        name: '考勤申请',
        category: 'hr',
        popular: true,
        description: '请假、加班、调休申请',
        fields: [
            f('heading', { name: 'attendanceHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '考勤申请信息' } }),
            f('select', {
                name: 'requestType',
                label: '申请类型',
                sort: 2,
                colSpan: 1,
                required: true,
                options: [
                    { label: '事假', value: 'personal' },
                    { label: '病假', value: 'sick' },
                    { label: '年假', value: 'annual' },
                    { label: '婚假', value: 'marriage' },
                    { label: '产假', value: 'maternity' },
                    { label: '调休', value: 'comp' },
                    { label: '加班', value: 'overtime' }
                ]
            }),
            f('date', { name: 'startDate', label: '开始日期', sort: 3, colSpan: 1, required: true }),
            f('date', { name: 'endDate', label: '结束日期', sort: 4, colSpan: 1, required: true }),
            f('select', {
                name: 'timeSlot',
                label: '时段',
                sort: 5,
                colSpan: 1,
                options: [
                    { label: '全天', value: 'full' },
                    { label: '上午', value: 'am' },
                    { label: '下午', value: 'pm' }
                ]
            }),
            f('number', { name: 'days', label: '天数', sort: 6, colSpan: 1, required: true, props: { min: 0.5, step: 0.5, decimalPlaces: 1 } }),
            f('textarea', { name: 'reason', label: '申请原因', sort: 7, colSpan: 3, required: true, props: { rows: 3 }, placeholder: '请详细说明申请原因' }),
            f('text', { name: 'handover', label: '工作交接人', sort: 8, colSpan: 1, placeholder: '请假期间工作交接人姓名' }),
            f('file', { name: 'proofFile', label: '证明材料', sort: 9, colSpan: 3, helpText: '病假请上传医院证明，婚假请上传结婚证', props: { accept: '.jpg,.png,.pdf', maxSize: 5 } })
        ]
    },
    {
        id: 'tpl6',
        name: '绩效考核表',
        category: 'hr',
        popular: false,
        description: '员工绩效评估表单，支持多维度评分',
        fields: [
            f('heading', { name: 'reviewHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '考核基本信息' } }),
            f('text', { name: 'reviewerName', label: '被考核人', sort: 2, colSpan: 1, required: true, placeholder: '请输入被考核人姓名' }),
            f('select', {
                name: 'reviewCycle',
                label: '考核周期',
                sort: 3,
                colSpan: 1,
                required: true,
                options: [
                    { label: '月度', value: 'monthly' },
                    { label: '季度', value: 'quarterly' },
                    { label: '半年度', value: 'semi' },
                    { label: '年度', value: 'annual' }
                ]
            }),
            f('date', { name: 'reviewStart', label: '考核开始日期', sort: 4, colSpan: 1 }),
            f('date', { name: 'reviewEnd', label: '考核结束日期', sort: 5, colSpan: 1 }),
            f('heading', { name: 'performanceHeader', label: '', sort: 6, colSpan: 3, props: { level: 4, content: '工作业绩' } }),
            f('rating', { name: 'qualityScore', label: '工作质量', sort: 7, colSpan: 1, props: { stars: 5, cancel: false } }),
            f('rating', { name: 'efficiencyScore', label: '工作效率', sort: 8, colSpan: 1, props: { stars: 5, cancel: false } }),
            f('rating', { name: 'completionScore', label: '任务完成度', sort: 9, colSpan: 1, props: { stars: 5, cancel: false } }),
            f('heading', { name: 'abilityHeader', label: '', sort: 10, colSpan: 3, props: { level: 4, content: '工作能力' } }),
            f('rating', { name: 'skillScore', label: '专业技能', sort: 11, colSpan: 1, props: { stars: 5, cancel: false } }),
            f('rating', { name: 'commScore', label: '沟通协作', sort: 12, colSpan: 1, props: { stars: 5, cancel: false } }),
            f('rating', { name: 'problemScore', label: '问题解决', sort: 13, colSpan: 1, props: { stars: 5, cancel: false } }),
            f('heading', { name: 'overallHeader', label: '', sort: 14, colSpan: 3, props: { level: 4, content: '综合评估' } }),
            f('slider', { name: 'overallScore', label: '综合评分', sort: 15, colSpan: 1, props: { min: 0, max: 100, step: 1, range: false } }),
            f('select', {
                name: 'grade',
                label: '评级',
                sort: 16,
                colSpan: 1,
                options: [
                    { label: 'S - 卓越', value: 'S' },
                    { label: 'A - 优秀', value: 'A' },
                    { label: 'B - 良好', value: 'B' },
                    { label: 'C - 待改进', value: 'C' },
                    { label: 'D - 不合格', value: 'D' }
                ]
            }),
            f('textarea', { name: 'selfReview', label: '自我评价', sort: 17, colSpan: 3, props: { rows: 3 }, placeholder: '请简述本周期工作成果与不足' }),
            f('textarea', { name: 'managerReview', label: '上级评语', sort: 18, colSpan: 3, required: true, props: { rows: 3 }, placeholder: '请填写评语及改进建议' })
        ]
    },
    {
        id: 'tpl7',
        name: 'IT工单',
        category: 'itsm',
        popular: true,
        description: 'IT服务请求工单，分类、优先级、描述',
        fields: [
            f('heading', { name: 'ticketHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '工单信息' } }),
            f('text', { name: 'ticketCode', label: '工单编号', sort: 2, colSpan: 1, disabled: true, defaultValue: 'IT-自动生成' }),
            f('select', {
                name: 'ticketType',
                label: '工单类型',
                sort: 3,
                colSpan: 1,
                required: true,
                options: [
                    { label: '故障报修', value: 'fault' },
                    { label: '软件安装', value: 'software' },
                    { label: '账号权限', value: 'account' },
                    { label: '网络问题', value: 'network' },
                    { label: '硬件故障', value: 'hardware' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('select', {
                name: 'priority',
                label: '紧急程度',
                sort: 4,
                colSpan: 1,
                required: true,
                options: [
                    { label: 'P0 - 紧急', value: 'P0' },
                    { label: 'P1 - 高', value: 'P1' },
                    { label: 'P2 - 中', value: 'P2' },
                    { label: 'P3 - 低', value: 'P3' }
                ]
            }),
            f('text', { name: 'title', label: '标题', sort: 5, colSpan: 2, required: true, placeholder: '请用一句话概括问题' }),
            f('textarea', { name: 'description', label: '问题描述', sort: 6, colSpan: 3, required: true, props: { rows: 4 }, placeholder: '请详细描述问题现象、发生时间、影响范围' }),
            f('select', {
                name: 'dept',
                label: '所属部门',
                sort: 7,
                colSpan: 1,
                options: [
                    { label: '技术部', value: 'tech' },
                    { label: '市场部', value: 'mkt' },
                    { label: '财务部', value: 'finance' },
                    { label: '人事部', value: 'hr' },
                    { label: '行政部', value: 'admin' }
                ]
            }),
            f('text', { name: 'location', label: '位置', sort: 8, colSpan: 1, placeholder: '如：3楼A区-工位301' }),
            f('file', { name: 'screenshot', label: '截图/附件', sort: 9, colSpan: 3, helpText: '支持截图、日志文件等', props: { multiple: true, maxSize: 10, accept: '.jpg,.png,.log,.txt' } }),
            f('textarea', { name: 'ticketRemark', label: '备注', sort: 10, colSpan: 3, props: { rows: 2 } })
        ]
    },
    {
        id: 'tpl8',
        name: '设备领用申请',
        category: 'itsm',
        popular: false,
        description: 'IT资产领用登记表',
        fields: [
            f('heading', { name: 'equipHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '领用信息' } }),
            f('select', {
                name: 'equipType',
                label: '设备类型',
                sort: 2,
                colSpan: 2,
                required: true,
                options: [
                    { label: '笔记本电脑', value: 'laptop' },
                    { label: '台式机', value: 'desktop' },
                    { label: '显示器', value: 'monitor' },
                    { label: '打印机', value: 'printer' },
                    { label: '电话', value: 'phone' },
                    { label: '办公桌椅', value: 'furniture' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('text', { name: 'model', label: '设备型号', sort: 3, colSpan: 1, placeholder: '如：ThinkPad X1 Carbon' }),
            f('text', { name: 'assetCode', label: '资产编号', sort: 4, colSpan: 1, placeholder: '由资产管理员填写' }),
            f('number', { name: 'quantity', label: '数量', sort: 5, colSpan: 1, required: true, props: { min: 1, step: 1, decimalPlaces: 0 } }),
            f('textarea', { name: 'reason', label: '领用原因', sort: 6, colSpan: 3, required: true, props: { rows: 3 }, placeholder: '请详细说明领用原因及用途' }),
            f('date', { name: 'returnDate', label: '预计归还日期', sort: 7, colSpan: 1, helpText: '固定资产可不填' }),
            f('textarea', { name: 'equipRemark', label: '备注', sort: 8, colSpan: 3, props: { rows: 2 } })
        ]
    },
    {
        id: 'tpl9',
        name: '用印申请',
        category: 'admin',
        popular: true,
        description: '公章使用申请审批表',
        fields: [
            f('heading', { name: 'sealHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '用印申请' } }),
            f('select', {
                name: 'sealType',
                label: '印章类型',
                sort: 2,
                colSpan: 1,
                required: true,
                options: [
                    { label: '公章', value: 'company' },
                    { label: '合同章', value: 'contract' },
                    { label: '财务章', value: 'finance' },
                    { label: '法人章', value: 'legal' },
                    { label: '发票章', value: 'invoice' }
                ]
            }),
            f('text', { name: 'sealReason', label: '用印事由', sort: 3, colSpan: 2, required: true, placeholder: '请简要说明用印事由' }),
            f('number', { name: 'copyCount', label: '用印份数', sort: 4, colSpan: 1, required: true, props: { min: 1, step: 1, decimalPlaces: 0 } }),
            f('select', {
                name: 'docType',
                label: '文件类型',
                sort: 5,
                colSpan: 1,
                options: [
                    { label: '合同', value: 'contract' },
                    { label: '协议', value: 'agreement' },
                    { label: '证明', value: 'cert' },
                    { label: '报告', value: 'report' },
                    { label: '函件', value: 'letter' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('file', { name: 'sealFile', label: '文件扫描件', sort: 6, colSpan: 3, required: true, helpText: '请上传需用印文件的扫描件（PDF格式）', props: { accept: '.pdf,.jpg,.png', maxSize: 10 } }),
            f('textarea', { name: 'sealRemark', label: '备注', sort: 7, colSpan: 3, props: { rows: 2 } })
        ]
    },
    {
        id: 'tpl10',
        name: '会议室预订',
        category: 'admin',
        popular: true,
        description: '会议室预约申请表单',
        fields: [
            f('heading', { name: 'roomHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '预订信息' } }),
            f('select', {
                name: 'room',
                label: '会议室',
                sort: 2,
                colSpan: 2,
                required: true,
                options: [
                    { label: '会议室A（容纳10人）', value: 'A' },
                    { label: '会议室B（容纳20人）', value: 'B' },
                    { label: '会议室C（容纳50人）', value: 'C' },
                    { label: '培训室（容纳100人）', value: 'training' },
                    { label: '贵宾室（容纳6人）', value: 'vip' }
                ]
            }),
            f('date', { name: 'bookingDate', label: '预订日期', sort: 3, colSpan: 1, required: true }),
            f('time', { name: 'startTime', label: '开始时间', sort: 4, colSpan: 1, required: true, props: { format: 'HH:mm', minuteStep: 15 } }),
            f('time', { name: 'endTime', label: '结束时间', sort: 5, colSpan: 1, required: true, props: { format: 'HH:mm', minuteStep: 15 } }),
            f('number', { name: 'attendees', label: '参会人数', sort: 6, colSpan: 1, props: { min: 1, step: 1, decimalPlaces: 0 } }),
            f('textarea', { name: 'meetingTopic', label: '会议主题及备注', sort: 7, colSpan: 3, required: true, props: { rows: 3 }, placeholder: '请输入会议主题、议程及需要准备的设备' })
        ]
    },
    {
        id: 'tpl11',
        name: '供应商准入',
        category: 'ext',
        popular: false,
        description: '供应商信息登记及资质审核',
        fields: [
            f('heading', { name: 'supplierHeader1', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '企业基本信息' } }),
            f('text', { name: 'companyName', label: '企业名称', sort: 2, colSpan: 2, required: true, placeholder: '请输入企业营业执照上的全称' }),
            f('text', { name: 'creditCode', label: '统一社会信用代码', sort: 3, colSpan: 1, required: true, placeholder: '请输入18位信用代码' }),
            f('text', { name: 'legalPerson', label: '法人代表', sort: 4, colSpan: 1, placeholder: '请输入法人代表姓名' }),
            f('number', { name: 'regCapital', label: '注册资本', sort: 5, colSpan: 1, props: { min: 0, decimalPlaces: 2, suffix: ' 万元' } }),
            f('date', { name: 'establishDate', label: '成立日期', sort: 6, colSpan: 1 }),
            f('select', {
                name: 'companyType',
                label: '企业类型',
                sort: 7,
                colSpan: 1,
                options: [
                    { label: '有限责任公司', value: 'ltd' },
                    { label: '股份有限公司', value: 'corp' },
                    { label: '合伙企业', value: 'partnership' },
                    { label: '个体工商户', value: 'individual' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('textarea', { name: 'businessScope', label: '经营范围', sort: 8, colSpan: 3, props: { rows: 3 } }),
            f('heading', { name: 'supplierHeader2', label: '', sort: 9, colSpan: 3, props: { level: 4, content: '联系方式' } }),
            f('text', { name: 'supplierContact', label: '联系人', sort: 10, colSpan: 1, required: true, placeholder: '请输入对接人姓名' }),
            f('phone', { name: 'supplierPhone', label: '联系电话', sort: 11, colSpan: 1, required: true }),
            f('email', { name: 'supplierEmail', label: '邮箱', sort: 12, colSpan: 1, required: true }),
            f('textarea', { name: 'supplierAddress', label: '企业地址', sort: 13, colSpan: 3, props: { rows: 2 } }),
            f('heading', { name: 'supplierHeader3', label: '', sort: 14, colSpan: 3, props: { level: 4, content: '资质信息' } }),
            f('file', { name: 'bizLicense', label: '营业执照', sort: 15, colSpan: 2, required: true, helpText: '请上传营业执照扫描件', props: { accept: '.jpg,.png,.pdf', maxSize: 10 } }),
            f('file', { name: 'qualification', label: '资质证书', sort: 16, colSpan: 2, helpText: '行业资质、体系认证等', props: { multiple: true, accept: '.jpg,.png,.pdf', maxSize: 10 } }),
            f('file', { name: 'financialReport', label: '财务报表', sort: 17, colSpan: 2, helpText: '近一年审计报告或财务报表', props: { multiple: true, accept: '.pdf,.xls,.xlsx', maxSize: 20 } }),
            f('select', {
                name: 'coopCategory',
                label: '合作类别',
                sort: 18,
                colSpan: 1,
                options: [
                    { label: '原材料', value: 'raw' },
                    { label: '设备', value: 'equip' },
                    { label: '服务', value: 'service' },
                    { label: '物流', value: 'logistics' },
                    { label: '咨询', value: 'consult' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('rating', { name: 'serviceRating', label: '服务评分', sort: 19, colSpan: 1, props: { stars: 5, cancel: true } }),
            f('heading', { name: 'supplierHeader4', label: '', sort: 20, colSpan: 3, props: { level: 4, content: '银行信息' } }),
            f('text', { name: 'bankName', label: '开户行', sort: 21, colSpan: 2, placeholder: '如：中国工商银行深圳科技园支行' }),
            f('text', { name: 'bankAccount', label: '银行账号', sort: 22, colSpan: 1, placeholder: '请输入对公银行账号' })
        ]
    },
    {
        id: 'tpl12',
        name: '客户反馈表',
        category: 'ext',
        popular: false,
        description: '客户满意度调查及意见收集',
        fields: [
            f('heading', { name: 'feedbackHeader', label: '', sort: 1, colSpan: 3, props: { level: 4, content: '反馈信息' } }),
            f('select', {
                name: 'feedbackType',
                label: '反馈类型',
                sort: 2,
                colSpan: 2,
                required: true,
                options: [
                    { label: '产品建议', value: 'suggestion' },
                    { label: '服务投诉', value: 'complaint' },
                    { label: '技术咨询', value: 'tech' },
                    { label: '合作意向', value: 'coop' },
                    { label: '其他', value: 'other' }
                ]
            }),
            f('text', { name: 'customerName', label: '客户姓名', sort: 3, colSpan: 1, required: true, placeholder: '请输入您的姓名' }),
            f('phone', { name: 'customerPhone', label: '联系电话', sort: 4, colSpan: 1 }),
            f('email', { name: 'customerEmail', label: '邮箱', sort: 5, colSpan: 1 }),
            f('select', {
                name: 'satisfaction',
                label: '满意度',
                sort: 6,
                colSpan: 1,
                options: [
                    { label: '非常满意', value: '5' },
                    { label: '满意', value: '4' },
                    { label: '一般', value: '3' },
                    { label: '不满意', value: '2' },
                    { label: '非常不满意', value: '1' }
                ]
            }),
            f('rating', { name: 'overallRating', label: '综合评分', sort: 7, colSpan: 1, props: { stars: 5, cancel: true } }),
            f('textarea', { name: 'feedbackContent', label: '反馈内容', sort: 8, colSpan: 3, required: true, props: { rows: 5 }, placeholder: '请详细描述您的建议、意见或遇到的问题' }),
            f('file', { name: 'feedbackFile', label: '附件', sort: 9, colSpan: 3, helpText: '截图、相关文件等', props: { multiple: true, maxSize: 10, accept: '.jpg,.png,.pdf,.doc,.docx' } }),
            f('textarea', { name: 'expectedReply', label: '期望回复', sort: 10, colSpan: 3, props: { rows: 2 }, placeholder: '您希望我们如何回复？' })
        ]
    }
];
