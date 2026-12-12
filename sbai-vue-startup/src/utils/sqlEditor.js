/**
 * SQL 编辑器适配层（P4-C / SCA 过渡方案，零依赖）：
 *
 * 当前态：Textarea + 键盘增强（Tab 缩进、Shift+Tab 反缩进、Ctrl+/ 注释、Ctrl+Enter/F5 运行）。
 * 过审后：SCA 通过 monaco-editor 后，由 `src/utils/monacoLoader.js` 动态加载并注册
 *         `window.__SBAI_SQL_EDITOR__ = { mount(el, options) → { getValue, setValue, destroy } }`，
 *         本模块优先走 Monaco；未注册时回落增强版 Textarea，业务代码无感知。
 */

/**
 * Monaco 是否可用（由过审后的 loader 注册）。
 */
export function monacoAvailable() {
    return typeof window !== 'undefined' && typeof window.__SBAI_SQL_EDITOR__?.mount === 'function';
}

const LINE_COMMENT = '--';

/** 取/设 textarea 光标所在选区文本。 */
function selectionOf(textarea) {
    return {
        start: textarea.selectionStart,
        end: textarea.selectionEnd,
        value: textarea.value
    };
}

function replaceRange(textarea, start, end, text) {
    const { value } = textarea;
    textarea.value = value.slice(0, start) + text + value.slice(end);
    const caret = start + text.length;
    textarea.setSelectionRange(caret, caret);
    textarea.dispatchEvent(new Event('input', { bubbles: true }));
}

/** 多行选中时，行级处理（缩进/注释都按行操作）。 */
function lineBounds(value, start, end) {
    const from = value.lastIndexOf('\n', start - 1) + 1;
    let to = value.indexOf('\n', end);
    if (to === -1) to = value.length;
    return { from, to };
}

function shiftIndent(text, reverse) {
    if (reverse) {
        return text.replace(/^(\t| {1,4})/, '');
    }
    return '    ' + text;
}

function toggleComment(text) {
    if (text.trimStart().startsWith(LINE_COMMENT)) {
        return text.replace(/^(\s*)--\s?/, '$1');
    }
    return text.replace(/^(\s*)/, `$1${LINE_COMMENT} `);
}

/**
 * 增强 Textarea：返回 detach 函数。
 * @param {HTMLTextAreaElement} textarea
 * @param {{ onRun?: () => void }} handlers
 */
export function enhanceTextarea(textarea, handlers = {}) {
    function onKeyDown(e) {
        handleEditorKeydown(e, { ...handlers, target: textarea });
    }
    textarea.addEventListener('keydown', onKeyDown);
    return () => textarea.removeEventListener('keydown', onKeyDown);
}

/**
 * keydown 处理器（事件委托口径，适合动态 Tab 场景）：
 * @param {KeyboardEvent} e
 * @param {{ onRun?: () => void, target?: HTMLTextAreaElement }} handlers target 缺省用 e.target
 */
export function handleEditorKeydown(e, handlers = {}) {
    const textarea = handlers.target || e.target;
    if (!(textarea instanceof HTMLTextAreaElement)) return;
    const { start, end, value } = selectionOf(textarea);
    const multiline = value.slice(start, end).includes('\n');

    if (e.key === 'Tab') {
        e.preventDefault();
        if (multiline) {
            const { from, to } = lineBounds(value, start, end);
            const block = value.slice(from, to)
                .split('\n')
                .map((line) => shiftIndent(line, e.shiftKey))
                .join('\n');
            replaceRange(textarea, from, to, block);
        } else {
            const { from } = lineBounds(value, start, end);
            if (e.shiftKey) {
                replaceRange(textarea, from, start, shiftIndent(value.slice(from, start), true));
            } else {
                replaceRange(textarea, start, end, '    ');
            }
        }
        return;
    }
    if ((e.ctrlKey || e.metaKey) && e.key === '/') {
        e.preventDefault();
        const { from, to } = lineBounds(value, start, end);
        const block = value.slice(from, to).split('\n').map(toggleComment).join('\n');
        replaceRange(textarea, from, to, block);
        return;
    }
    if (e.key === 'F5' || ((e.ctrlKey || e.metaKey) && e.key === 'Enter')) {
        e.preventDefault();
        handlers.onRun?.();
    }
}

/**
 * 业务入口：优先 Monaco（过审后注册），否则增强 Textarea。
 * @param {HTMLElement} host 编辑器容器（Monaco 挂载点）或 Textarea 元素
 * @param {{ value?: string, onRun?: () => void, onChange?: (v: string) => void }} options
 */
export function mountSqlEditor(host, options = {}) {
    if (monacoAvailable()) {
        return window.__SBAI_SQL_EDITOR__.mount(host, options);
    }
    const textarea = host instanceof HTMLTextAreaElement ? host : host.querySelector('textarea');
    if (!textarea) return () => undefined;
    const detachKeys = enhanceTextarea(textarea, options);
    const onInput = () => options.onChange?.(textarea.value);
    textarea.addEventListener('input', onInput);
    return () => {
        detachKeys();
        textarea.removeEventListener('input', onInput);
    };
}
