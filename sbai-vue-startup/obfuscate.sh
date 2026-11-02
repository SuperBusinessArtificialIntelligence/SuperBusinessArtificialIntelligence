#!/bin/bash
# Frontend JS obfuscation script
# Runs after vite build to obfuscate JS files in dist/
# Skips large vendor files (>500KB) to avoid timeout

set -e

DIST_DIR="dist"
OBFUSCATOR="node_modules/.bin/javascript-obfuscator"
MAX_SIZE=512000  # 500KB

if [ ! -d "$DIST_DIR" ]; then
    echo "Error: dist/ directory not found. Run 'npm run build' first."
    exit 1
fi

if [ ! -f "$OBFUSCATOR" ]; then
    echo "Error: javascript-obfuscator not found. Run 'npm install' first."
    exit 1
fi

echo "Obfuscating JS files in $DIST_DIR..."

count=0
skipped=0

for f in "$DIST_DIR"/assets/*.js; do
    if [ -f "$f" ]; then
        size=$(stat -f%z "$f" 2>/dev/null || stat -c%s "$f" 2>/dev/null)
        name=$(basename "$f")

        if [ "$size" -gt "$MAX_SIZE" ]; then
            echo "  Skip (large): $name ($(( size / 1024 ))KB)"
            skipped=$((skipped + 1))
            continue
        fi

        echo "  Obfuscate: $name ($(( size / 1024 ))KB)"
        "$OBFUSCATOR" "$f" \
            --output "$f" \
            --compact true \
            --control-flow-flattening true \
            --control-flow-flattening-threshold 0.3 \
            --dead-code-injection false \
            --self-defending true \
            --simplify true \
            --string-array true \
            --string-array-encoding '["base64"]' \
            --string-array-threshold 0.5 \
            --transform-object-keys true \
            2>/dev/null && count=$((count + 1)) || echo "    Warning: skipped (error)"
        fi
done

echo "Done: $count obfuscated, $skipped skipped (large vendor)"
