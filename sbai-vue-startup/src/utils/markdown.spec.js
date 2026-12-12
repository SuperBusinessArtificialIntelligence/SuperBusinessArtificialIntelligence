import { describe, expect, it } from 'vitest';
import { renderMarkdown } from './markdown';

describe('Markdown 渲染', () => {
    it('支持标题、粗体、行内代码、列表与链接', () => {
        const html = renderMarkdown('# 标题\n\n这是 **重点** 和 `code`\n\n- 一\n- 二\n\n[官网](https://example.com)');

        expect(html).toContain('<h1>标题</h1>');
        expect(html).toContain('<strong>重点</strong>');
        expect(html).toContain('<code>code</code>');
        expect(html).toContain('<ul><li>一</li><li>二</li></ul>');
        expect(html).toContain('<a href="https://example.com" target="_blank" rel="noopener noreferrer">官网</a>');
    });

    it('支持代码块与分割线', () => {
        const html = renderMarkdown('```\nSELECT 1\n```\n\n---');

        expect(html).toContain('<pre><code>SELECT 1</code></pre>');
        expect(html).toContain('<hr/>');
    });

    it('默认转义 HTML，阻止脚本与事件属性注入', () => {
        const html = renderMarkdown('<script>alert(1)</script>\n\n<img src=x onerror=alert(1)>');

        expect(html).not.toContain('<script>');
        expect(html).not.toContain('<img');
        expect(html).toContain('&lt;script&gt;');
        expect(html).toContain('&lt;img src=x onerror=alert(1)&gt;');
    });

    it('只自动链接 http(s)，javascript: 不会成为链接', () => {
        const html = renderMarkdown('[x](javascript:alert(1)) [y](https://safe.example/a)');

        expect(html).not.toContain('href="javascript:');
        expect(html).toContain('href="https://safe.example/a"');
    });

    it('空内容返回空字符串', () => {
        expect(renderMarkdown(null)).toBe('');
        expect(renderMarkdown('   ')).toBe('');
    });
});
