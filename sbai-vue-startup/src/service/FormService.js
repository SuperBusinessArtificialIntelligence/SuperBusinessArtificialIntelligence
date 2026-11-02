import { get, post, put, del } from '@/api/formRequest';

const formCodeCache = new Map();
let formTypesCache = null;

const defaultFormTemplate = {
    code: '',
    name: '',
    category: null,
    status: 'draft',
    version: 1,
    description: '',
    layout: { columns: 1, labelPosition: 'top', labelWidth: 120 },
    fields: [],
    conditions: [],
    permissions: { view: [], create: [], edit: [], delete: [], export: [] },
    integration: { type: 'rest', endpoint: '', method: 'POST', headers: {}, mapping: {} },
    workflow: { enabled: false, nodes: [] }
};

const fieldTypes = [
    { type: 'text', label: '单行文本', icon: 'pi pi-pencil', category: 'basic' },
    { type: 'textarea', label: '多行文本', icon: 'pi pi-align-left', category: 'basic' },
    { type: 'number', label: '数字', icon: 'pi pi-hashtag', category: 'basic' },
    { type: 'email', label: '邮箱', icon: 'pi pi-envelope', category: 'basic' },
    { type: 'phone', label: '手机号', icon: 'pi pi-phone', category: 'basic' },
    { type: 'select', label: '下拉选择', icon: 'pi pi-chevron-down', category: 'basic' },
    { type: 'radio', label: '单选框', icon: 'pi pi-circle-off', category: 'basic' },
    { type: 'checkbox', label: '复选框', icon: 'pi pi-check-square', category: 'basic' },
    { type: 'switch', label: '开关', icon: 'pi pi-toggle-on', category: 'basic' },
    { type: 'date', label: '日期', icon: 'pi pi-calendar', category: 'basic' },
    { type: 'datetime', label: '日期时间', icon: 'pi pi-clock', category: 'basic' },
    { type: 'time', label: '时间', icon: 'pi pi-clock', category: 'basic' },
    { type: 'file', label: '文件上传', icon: 'pi pi-upload', category: 'advanced' },
    { type: 'image', label: '图片上传', icon: 'pi pi-image', category: 'advanced' },
    { type: 'signature', label: '签名', icon: 'pi pi-pen', category: 'advanced' },
    { type: 'richText', label: '富文本', icon: 'pi pi-file-edit', category: 'advanced' },
    { type: 'rating', label: '评分', icon: 'pi pi-star', category: 'advanced' },
    { type: 'slider', label: '滑块', icon: 'pi pi-sliders-h', category: 'advanced' },
    { type: 'table', label: '表格', icon: 'pi pi-table', category: 'layout' },
    { type: 'grid', label: '栅格布局', icon: 'pi pi-th-large', category: 'layout' },
    { type: 'subform', label: '子表单', icon: 'pi pi-table', category: 'layout' },
    { type: 'subformDesigner', label: '设计子表', icon: 'pi pi-list', category: 'layout' },
    { type: 'divider', label: '分割线', icon: 'pi pi-minus', category: 'layout' },
    { type: 'heading', label: '标题', icon: 'pi pi-header', category: 'layout' },
    { type: 'html', label: 'HTML块', icon: 'pi pi-code', category: 'layout' }
];

const defaultFieldProps = {
    text: { minLength: null, maxLength: null, prefix: null, suffix: null },
    textarea: { rows: 3, maxLength: null, showCount: false },
    number: { min: null, max: null, step: 1, prefix: null, suffix: null, decimalPlaces: 0 },
    email: { allowedDomains: [] },
    phone: { format: 'zh' },
    select: { multiple: false, options: [{ label: '选项1', value: 'option1' }], filterable: false },
    radio: { options: [{ label: '选项1', value: 'option1' }], inline: false },
    checkbox: { options: [{ label: '选项1', value: 'option1' }], inline: false, min: null, max: null },
    switch: { trueLabel: '开启', falseLabel: '关闭' },
    date: { format: 'yy-mm-dd', minDate: null, maxDate: null },
    datetime: { format: 'yy-mm-dd HH:mm', minDate: null, maxDate: null },
    time: { format: 'HH:mm', minuteStep: 1 },
    file: { multiple: true, maxSize: 10, accept: '*', maxFiles: 10 },
    image: { multiple: true, maxSize: 5, accept: 'image/*', maxFiles: 10, crop: false },
    signature: { width: 400, height: 200, penColor: '#000000' },
    richText: { height: 300, toolbar: 'full' },
    rating: { stars: 5, cancel: true },
    slider: { min: 0, max: 100, step: 1, range: false },
    table: { rows: 3, cols: 3, bordered: true, striped: false, compact: false, headerRow: false, cells: [] },
    grid: { columns: 2, gutter: 10, children: [] },
    subform: { columns: [], maxRows: 200 },
    subformDesigner: { children: [] },
    divider: { title: '', dashed: false, color: '' },
    heading: { level: 3, content: '标题文本' },
    html: { content: '<p>HTML内容</p>' }
};

function generateId() {
    return 'form_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
}

function createField(type) {
    const id = 'fld_' + Date.now() + '_' + Math.random().toString(36).substr(2, 6);
    const props = JSON.parse(JSON.stringify(defaultFieldProps[type] || {}));

    if (type === 'table') {
        props.cells = [];
        for (let r = 0; r < props.rows; r++) {
            const row = [];
            for (let c = 0; c < props.cols; c++) {
                row.push({ label: '', field: null });
            }
            props.cells.push(row);
        }
    }

    if (type === 'grid') {
        props.children = [];
    }

    if (type === 'subformDesigner') {
        props.children = [
            { id: generateId(), type: 'text', label: '列1', field: 'col1', required: false, width: 'auto' },
            { id: generateId(), type: 'text', label: '列2', field: 'col2', required: false, width: 'auto' },
            { id: generateId(), type: 'text', label: '列3', field: 'col3', required: false, width: 'auto' }
        ];
    }

    return {
        id,
        type,
        name: '',
        label: '',
        placeholder: '',
        defaultValue: '',
        required: false,
        disabled: false,
        readonly: false,
        hidden: false,
        sort: 0,
        colSpan: 1,
        helpText: '',
        validation: {
            required: false,
            minLength: null,
            maxLength: null,
            pattern: null,
            customMessage: ''
        },
        options: [],
        conditions: [],
        props
    };
}

function createForm(data = {}) {
    const id = generateId();
    const now = new Date().toISOString();
    return {
        id,
        ...JSON.parse(JSON.stringify(defaultFormTemplate)),
        ...data,
        createdAt: now,
        updatedAt: now,
        createdBy: 'admin',
        updatedBy: 'admin'
    };
}

const oldFieldTypeMap = {
    varchar: 'text',
    int: 'number',
    decimal: 'number',
    datetime: 'datetime',
    text: 'textarea',
    date: 'date',
    time: 'time',
    bigint: 'number',
    tinyint: 'switch',
    input: 'text'
};

function normalizeField(field, index) {
    if (!field) return field;
    const nf = { ...field };
    const isOldFormat = nf.fieldName || nf.fieldType || nf.paramName || nf.field;

    if (!nf.id) nf.id = 'fld_' + Date.now() + '_' + (index || Math.random().toString(36).substr(2, 6));

    if (isOldFormat) {
        if (!nf.type || oldFieldTypeMap[nf.type]) {
            nf.type = oldFieldTypeMap[nf.type || nf.fieldType] || oldFieldTypeMap[nf.fieldType] || nf.type || 'text';
        }
        if (!nf.name) nf.name = nf.fieldName || nf.field || '';
        if (!nf.label) nf.label = nf.paramName || nf.fieldLabel || '';
        delete nf.fieldType;
        delete nf.fieldName;
        delete nf.paramName;
        delete nf.fieldLabel;
    }

    nf.name = nf.name || nf.field || 'field_' + (index || 0);
    delete nf.field;
    nf.label = nf.label || '';
    nf.placeholder = nf.placeholder ?? '';
    nf.defaultValue = nf.defaultValue ?? nf.value ?? '';
    delete nf.value;
    nf.required = nf.required ?? false;
    nf.disabled = nf.disabled ?? false;
    nf.readonly = nf.readonly ?? false;
    nf.hidden = nf.hidden ?? false;
    nf.sort = nf.sort ?? 0;
    nf.colSpan = nf.colSpan ?? 1;
    nf.helpText = nf.helpText ?? '';
    nf.options = nf.options ?? [];
    nf.conditions = nf.conditions ?? [];
    nf.props = nf.props || JSON.parse(JSON.stringify(defaultFieldProps[nf.type] || {}));
    nf.validation = nf.validation || { required: false, minLength: null, maxLength: null, pattern: null, customMessage: '' };
    return nf;
}

function toFrontendForm(entity) {
    if (!entity) return null;
    let fields = [];
    let layout = { columns: 1, labelPosition: 'top', labelWidth: 120 };
    let conditions = [];
    try {
        if (entity.formConfig) {
            const config = typeof entity.formConfig === 'string' ? JSON.parse(entity.formConfig) : entity.formConfig;
            if (config.layout) layout = { ...layout, ...config.layout };
            if (config.conditions) conditions = config.conditions;
        }
        if (entity.formSchema) {
            const parsed = typeof entity.formSchema === 'string' ? JSON.parse(entity.formSchema) : entity.formSchema;
            if (Array.isArray(parsed)) {
                fields = parsed;
            } else if (parsed && Array.isArray(parsed.fields)) {
                fields = parsed.fields;
            }
        }
        fields = fields.map((f, i) => normalizeField(f, i));
    } catch (e) {
        console.warn('Failed to parse formSchema', e);
    }
    return {
        id: entity.id,
        code: entity.formCode || '',
        name: entity.formName || '',
        description: entity.formDesc || '',
        formTypeId: entity.formTypeId,
        category: entity.formTypeId ? Number(entity.formTypeId) : null,
        status: entity.status === 1 ? 'published' : 'draft',
        version: 1,
        fields,
        layout,
        conditions,
        permissions: { view: [], create: [], edit: [], delete: [], export: [] },
        integration: { type: 'rest', endpoint: '', method: 'POST', headers: {}, mapping: {} },
        workflow: { enabled: false, nodes: [] },
        createdAt: entity.createTime,
        updatedAt: entity.updateTime,
        createdBy: entity.createBy,
        updatedBy: entity.updateBy,
        menuCode: entity.menuCode,
        menuName: entity.menuName
    };
}

function toBackendForm(formData) {
    const backend = {
        formCode: formData.code,
        formName: formData.name,
        formDesc: formData.description || '',
        formTypeId: formData.formTypeId || (formData.category ? Number(formData.category) : null),
        formSchema: JSON.stringify(formData.fields || []),
        formConfig: JSON.stringify({ layout: formData.layout, conditions: formData.conditions || [] }),
        menuCode: formData.menuCode || formData.code,
        menuName: formData.menuName || formData.name,
        status: formData.status === 'published' ? 1 : 0
    };
    if (formData.id && !formData.id.toString().startsWith('form_')) {
        backend.id = Number(formData.id);
    }
    return backend;
}

function getFormCodeForId(formId) {
    const key = String(formId);
    if (formCodeCache.has(key)) return formCodeCache.get(key);
    return null;
}

function setFormCodeCache(formId, formCode) {
    const key = String(formId);
    formCodeCache.set(key, formCode);
    formCodeCache.set(formCode, key);
}

export const FormService = {
    fieldTypes,

    async getForms() {
        try {
            const res = await get('/form/list');
            if (res.code === 200) {
                const entities = res.data || [];
                const forms = entities.map(toFrontendForm);
                forms.forEach((f) => {
                    if (f.id && f.code) setFormCodeCache(f.id, f.code);
                });
                return forms;
            }
        } catch (e) {
            console.warn('Failed to fetch forms from API', e);
        }
        return [];
    },

    async getFormById(id) {
        const key = String(id);
        if (!key || key === 'undefined') return null;
        console.log('[FormService] getFormById:', key);
        try {
            const res = await get(`/form/${key}`);
            console.log('[FormService] getFormById response:', res);
            if (res.code === 200) {
                const form = toFrontendForm(res.data);
                console.log('[FormService] getFormById toFrontendForm:', form);
                if (form && form.code) setFormCodeCache(form.id, form.code);
                return form;
            }
        } catch (e) {
            console.warn('[FormService] getFormById failed:', key, e);
        }
        return null;
    },

    async saveForm(formData) {
        const backendData = toBackendForm(formData);
        try {
            const res = await post('/form', backendData);
            if (res.code === 200) {
                const newId = res.data;
                if (newId && (!formData.id || formData.id.toString().startsWith('form_'))) {
                    formData.id = newId;
                }
                formData.updatedAt = new Date().toISOString();
                if (formData.id && formData.code) setFormCodeCache(formData.id, formData.code);
            }
        } catch (e) {
            console.warn('Failed to save form', e);
            throw e;
        }
        return formData;
    },

    async deleteForm(id) {
        try {
            const res = await del(`/form/${id}`);
            if (res.code === 200) {
                const code = formCodeCache.get(String(id));
                formCodeCache.delete(String(id));
                if (code) formCodeCache.delete(code);
                return true;
            }
        } catch (e) {
            console.warn('Failed to delete form', e);
        }
        return false;
    },

    async duplicateForm(id) {
        const form = await this.getFormById(id);
        if (!form) throw new Error('表单不存在');

        const newForm = createForm({
            ...form,
            fields: JSON.parse(JSON.stringify(form.fields || [])),
            code: form.code + '_copy',
            name: form.name + ' (副本)',
            status: 'draft',
            version: 1
        });

        return this.saveForm(newForm);
    },

    getFieldTypes() {
        return Promise.resolve(fieldTypes);
    },

    createField,
    createForm,
    generateId,

    async getFormTypes() {
        if (formTypesCache) return formTypesCache;
        try {
            const res = await get('/lab/form-type/all');
            if (res.code === 200) {
                formTypesCache = res.data || [];
                return formTypesCache;
            }
        } catch (e) {
            console.warn('Failed to fetch form types', e);
        }
        return [];
    },

    async saveFormType(type) {
        try {
            let res;
            if (type.id) {
                res = await put(`/lab/form-type/${type.id}`, type);
            } else {
                res = await post('/lab/form-type', type);
                if (res.code === 200) type.id = res.data;
            }
            if (res.code === 200) {
                formTypesCache = null;
                return type;
            }
        } catch (e) {
            console.warn('Failed to save form type', e);
        }
        return type;
    },

    async deleteFormType(id) {
        try {
            const res = await del(`/lab/form-type/${id}`);
            if (res.code === 200) {
                formTypesCache = null;
                return true;
            }
        } catch (e) {
            console.warn('Failed to delete form type', e);
        }
        return false;
    },

    async getFormDataList(formId, pageNum = 1, pageSize = 20) {
        console.log('[FormService] getFormDataList: formId =', formId, 'pageNum =', pageNum, 'pageSize =', pageSize);
        const formCode =
            getFormCodeForId(formId) ||
            (() => {
                const code = formCodeCache.get(String(formId));
                return code || null;
            })();

        console.log('[FormService] getFormDataList: formCode from cache =', formCode);

        if (!formCode) {
            try {
                console.log('[FormService] getFormDataList: fallback to getFormById');
                const form = await this.getFormById(formId);
                console.log('[FormService] getFormDataList: fallback form result:', form);
                if (form && form.code) {
                    return this._fetchDataForCode(form.code, pageNum, pageSize);
                }
            } catch (e) {
                console.warn('[FormService] getFormDataList lookup failed', e);
            }
            console.warn('[FormService] getFormDataList: no formCode found for formId', formId);
            return { list: [], total: 0 };
        }
        return this._fetchDataForCode(formCode, pageNum, pageSize);
    },

    async _fetchDataForCode(formCode, pageNum = 1, pageSize = 20) {
        console.log('[FormService] _fetchDataForCode: formCode =', formCode, 'pageNum =', pageNum, 'pageSize =', pageSize);
        try {
            const res = await get(`/${formCode}/list`, { pageNum, pageSize });
            console.log('[FormService] _fetchDataForCode response:', res);
            if (res.code === 200) {
                const list = (res.data && res.data.list) || [];
                const total = (res.data && res.data.total) || 0;
                console.log('[FormService] _fetchDataForCode list length =', list.length, 'total =', total);
                return { list, total };
            }
        } catch (e) {
            console.warn('[FormService] _fetchDataForCode failed', formCode, e);
        }
        return { list: [], total: 0 };
    },

    async saveFormDataRecord(formId, record) {
        let formCode = getFormCodeForId(formId);
        if (!formCode) {
            try {
                const form = await this.getFormById(formId);
                if (form && form.code) formCode = form.code;
            } catch (e) {
                console.warn('Failed to lookup form code for save', e);
            }
        }
        if (!formCode) return record;

        try {
            if (record.id) {
                const res = await put(`/${formCode}/${record.id}`, record);
                if (res.code !== 200) throw new Error('更新失败');
            } else {
                const res = await post(`/${formCode}`, record);
                if (res.code === 200) {
                    record.id = res.data;
                }
            }
        } catch (e) {
            console.warn('Failed to save form data record', e);
        }
        return record;
    },

    async generateTables(id) {
        try {
            const res = await post(`/form/${id}/generate-tables`, {});
            return res;
        } catch (e) {
            console.warn('Failed to generate tables', e);
            throw e;
        }
    },

    async generateConfigFromTable(code, formTypeId) {
        try {
            const params = {};
            if (formTypeId != null) params.formTypeId = formTypeId;
            const res = await get(`/form/generate-config/${code}`, params);
            return res;
        } catch (e) {
            console.warn('Failed to generate config from table', e);
            throw e;
        }
    },

    async deleteFormDataRecord(formId, recordId) {
        let formCode = getFormCodeForId(formId);
        if (!formCode) {
            try {
                const form = await this.getFormById(formId);
                if (form && form.code) formCode = form.code;
            } catch (e) {
                console.warn('Failed to lookup form code for delete', e);
            }
        }
        if (!formCode) return false;

        try {
            const res = await del(`/${formCode}/${recordId}`);
            return res.code === 200;
        } catch (e) {
            console.warn('Failed to delete form data record', e);
        }
        return false;
    }
};
