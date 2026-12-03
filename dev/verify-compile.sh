#!/bin/sh
#
# Compiles one or more packages with a plain kotlinc, without the Kotlin Toolchain or Maven.
#
# The Toolchain provisions its own JDK and dependencies from the internet. This script is for the case where a
# kotlinc and a dependency set already exist locally (a CI image, or a sandbox without Maven): give it KOTLINC (the
# kotlinc launcher), JAVA_HOME and JARS (a directory holding the pom's dependencies as jars) and the package paths to
# check.
#
# Usage: dev/verify-compile.sh net/swordie/ms/enums moe/maple/miho
#        dev/verify-compile.sh net/swordie/ms/jwzlib:net/swordie/ms/ServerConstants.kt
#
# A package may be followed by single files with `:` (jwzlib needs ServerConstants, ServerSettings and EnvOverrides).
#
# A Kotlin package that calls into the Java-only side of the tree can still be checked, because kotlinc reads `.java`
# files on its command line: list them in JAVA_DEPS (space separated, relative to the repository root) and they are
# compiled together with the Kotlin sources. No `.class` files are produced for them (that needs javac); the point is
# that the Kotlin side is type-checked against the Java declarations instead of against missing symbols.
#
#   JAVA_DEPS="src/main/java/net/swordie/ms/client/character/Char.java" dev/verify-compile.sh net/swordie/ms/enums

set -eu

KOTLINC="${KOTLINC:-kotlinc}"
JAVA_HOME="${JAVA_HOME:-}"
JARS="${JARS:-}"
OUT="${OUT:-build/verify-compile}"

if [ -n "$JAVA_HOME" ]; then
    PATH="$JAVA_HOME/bin:$PATH"
    export PATH
fi

if [ -z "$JARS" ]; then
    echo "set JARS to a directory of jars (the dependencies in module.yaml), or to a Maven repository" >&2
    exit 2
fi

cd "$(dirname "$0")/.."

CP=$(find "$JARS" -name '*.jar' | tr '\n' ':')

SOURCES=""
for dep in ${JAVA_DEPS:-}; do
    SOURCES="$SOURCES $dep"
done
for package in "$@"; do
    # `dir` or `dir:one.kt:another.kt`
    first=1
    for part in $(echo "$package" | tr ':' ' '); do
        if [ "$first" = 1 ]; then
            first=0
            for file in $(find "src/main/kotlin/$part" -name '*.kt'); do
                SOURCES="$SOURCES $file"
            done
        else
            SOURCES="$SOURCES src/main/kotlin/$part"
        fi
    done
done

if [ -z "$SOURCES" ]; then
    echo "usage: $0 <package under src/main/kotlin>..." >&2
    exit 2
fi

# A zero-byte or truncated source compiles to nothing and reports nothing, so check for the shape a source file must
# have before the compiler gets a chance to be silent about it.
for file in $SOURCES; do
    case "$file" in
        *.kt)
            if [ "$(wc -c < "$file")" -lt 40 ] || ! tail -c 200 "$file" | grep -q '}'; then
                echo "error: $file looks truncated (no closing brace)" >&2
                exit 1
            fi
            ;;
    esac
done

rm -rf "$OUT"
echo "compiling into $OUT:"
echo "$SOURCES" | tr ' ' '\n' | sed '/^$/d' | sed 's|src/main/kotlin/||' | sed 's|/[^/]*$||' | sort | uniq -c
# shellcheck disable=SC2086
"$KOTLINC" -nowarn -jvm-target 21 -cp "$CP" $SOURCES -d "$OUT"
echo "ok"
