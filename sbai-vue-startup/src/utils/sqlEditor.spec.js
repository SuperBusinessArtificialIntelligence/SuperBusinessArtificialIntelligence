import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { enhanceTextarea, monacoAvailable, mountSqlEditor } from './sqlEditor';

function textAreaWith(value) {
    const ta = document.createElement('textarea');
    ta.value = value;
    ta.setSelectionRange(0, 0);
    document.body.appendChild(ta);
    return ta;
}

function key(ta, init) {
    const event = new KeyboardEvent('keydown', { bubbles: true, cancelable: true, ...init });
    ta.dispatchEvent(event);
    return event.defaultPrevented;
}

describe('sqlEditor 适配层', () => {
    beforeEach(() => {
        delete window.__SBAI_SQL_EDITOR__;
    });
    afterEach(() => {
        document.body.innerHTML = '';
    });

    it('monacoAvailable：未注册 loader 时为 false', () => {
        expect(monacoAvailable()).toBe(false);
        window.__SBAI_SQL_EDITOR__ = { mount: vi.fn() };
        expect(monacoAvailable()).toBe(true);
    });

    it('Tab 缩进 / Shift+Tab 反缩进（单行）', () => {
        const ta = textAreaWith('SELECT 1');
        ta.setSelectionRange(0, 0);
        const detach = enhanceTextarea(ta);
        expect(key(ta, { key: 'Tab' })).toBe(true);
        expect(ta.value).toBe('    SELECT 1');
        expect(key(ta, { key: 'Tab', shiftKey: true })).toBe(true);
        expect(ta.value).toBe('SELECT 1');
        detach();
    });

    it('多行选区：Tab 整块缩进，Shift+Tab 整块反缩进', () => {
        const ta = textAreaWith('aa\nbb\ncc');
        const detach = enhanceTextarea(ta);
        ta.setSelectionRange(0, ta.value.length);
        key(ta, { key: 'Tab' });
        expect(ta.value).toBe('    aa\n    bb\n    cc');
        // 缩进后重新全选，再整块反缩进
        ta.setSelectionRange(0, ta.value.length);
        key(ta, { key: 'Tab', shiftKey: true });
        expect(ta.value).toBe('aa\nbb\ncc');
        detach();
    });

    it('Ctrl+/ 行注释开关', () => {
        const ta = textAreaWith('SELECT 1');
        ta.setSelectionRange(0, ta.value.length);
        const detach = enhanceTextarea(ta);
        key(ta, { key: '/', ctrlKey: true });
        expect(ta.value).toBe('-- SELECT 1');
        key(ta, { key: '/', ctrlKey: true });
        expect(ta.value).toBe('SELECT 1');
        detach();
    });

    it('Ctrl+Enter / F5 触发运行回调，并阻止默认行为', () => {
        const ta = textAreaWith('SELECT 1');
        const onRun = vi.fn();
        const detach = enhanceTextarea(ta, { onRun });
        expect(key(ta, { key: 'F5' })).toBe(true);
        expect(key(ta, { key: 'Enter', ctrlKey: true })).toBe(true);
        expect(onRun).toHaveBeenCalledTimes(2);
        detach();
    });

    it('mountSqlEditor：Monaco 注册时优先走 Monaco；否则增强 Textarea 并同步 onChange', () => {
        const mount = vi.fn(() => ({ getValue: () => 'monaco' }));
        window.__SBAI_SQL_EDITOR__ = { mount };
        mountSqlEditor(document.body, { value: 'SELECT 1' });
        expect(mount).toHaveBeenCalledTimes(1);

        delete window.__SBAI_SQL_EDITOR__;
        const ta = textAreaWith('');
        const onChange = vi.fn();
        const detach = mountSqlEditor(ta, { onChange });
        ta.value = 'SELECT 2';
        ta.dispatchEvent(new Event('input', { bubbles: true }));
        expect(onChange).toHaveBeenCalledWith('SELECT 2');
        detach();
    });
});
