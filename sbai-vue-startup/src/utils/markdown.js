/**
 * 极简、零依赖、默认转义的 Markdown 渲染器。
 *
 * 仅支持仪表盘文本组件常用的语法：标题、段落、列表、引用、分割线、
 * 行内代码、粗体、斜体与 http(s) 链接。所有输入先做 HTML 转义，
 * 避免用户文本注入脚本或事件属性。
 */

function escapeHtml(text) {
    return String(text)
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

function inline(text) {
    return text
        .replace(/`([^`]+)`/g, '<code>$1</code>')
        .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
        .replace(/(^|[^*])\*([^*]+)\*/g, '$1<em>$2</em>')
        .replace(
            /\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g,
            '<a href="$2" target="_blank" rel="noopener noreferrer">$1</a>'
        );
}

export function renderMarkdown(source) {
    const text = source === null || source === undefined ? '' : String(source);
    if (!text.trim()) return '';

    const lines = text.replace(/\r\n?/g, '\n').split('\n');
    const out = [];
    let inCode = false;
    let code = [];
    let list = [];

    const flushList = () => {
        if (!list.length) return;
        out.push(`<ul>${list.map((item) => `<li>${inline(item)}</li>`).join('')}</ul>`);
        list = [];
    };

    for (const rawLine of lines) {
        const line = rawLine;
        if (/^```/.test(line.trim())) {
            flushList();
            if (inCode) {
                out.push(`<pre><code>${escapeHtml(code.join('\n'))}</code></pre>`);
                code = [];
                inCode = false;
            } else {
                inCode = true;
            }
            continue;
        }
        if (inCode) {
            code.push(line);
            continue;
        }
        if (!line.trim()) {
            flushList();
            continue;
        }
        const heading = line.match(/^(#{1,6})\s+(.*)$/);
        if (heading) {
            flushList();
            const level = heading[1].length;
            out.push(`<h${level}>${inline(escapeHtml(heading[2]))}</h${level}>`);
            continue;
        }
        if (/^(-{3,}|\*{3,})$/.test(line.trim())) {
            flushList();
            out.push('<hr/>');
            continue;
        }
        if (/^>\s?/.test(line)) {
            flushList();
            out.push(`<blockquote>${inline(escapeHtml(line.replace(/^>\s?/, '')))}</blockquote>`);
            continue;
        }
        const item = line.match(/^\s*[-*+]\s+(.*)$/);
        if (item) {
            list.push(escapeHtml(item[1]));
            continue;
        }
        flushList();
        out.push(`<p>${inline(escapeHtml(line))}</p>`);
    }

    if (inCode) out.push(`<pre><code>${escapeHtml(code.join('\n'))}</code></pre>`);
    flushList();
    return out.join('');
}
