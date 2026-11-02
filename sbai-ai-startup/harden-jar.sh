#!/bin/bash
# Backend jar hardening script
# Removes sensitive files and applies signing

set -e

JAR="$1"
if [ -z "$JAR" ] || [ ! -f "$JAR" ]; then
    echo "Usage: $0 <jar-file>"
    exit 1
fi

TMPDIR=$(mktemp -d)
trap "rm -rf $TMPDIR" EXIT

echo "Hardening: $JAR"

# Extract jar
cd "$TMPDIR"
jar xf "$JAR"

# Remove sensitive files
echo "  Removing sensitive files..."
rm -rf META-INF/maven 2>/dev/null
rm -rf META-INF/NOTICE 2>/dev/null
rm -rf META-INF/LICENSE 2>/dev/null
rm -rf static/index.html 2>/dev/null
rm -rf static/landing 2>/dev/null
rm -rf BOOT-INF/classes/static/index.html 2>/dev/null

# Remove any .java source files
find . -name "*.java" -delete 2>/dev/null

# Remove .class files that reveal structure (keep only what's needed)
find . -name "*.class" -path "*/test/*" -delete 2>/dev/null

# Repack jar
echo "  Repacking jar..."
jar cf "$JAR" .

echo "  Hardened: $JAR"
echo "  Size: $(du -h "$JAR" | cut -f1)"
