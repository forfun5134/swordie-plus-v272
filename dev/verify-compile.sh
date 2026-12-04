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
# A dependency that no longer exists is not a compile error: kotlinc only warns that the source root is missing and
# then compiles happily, so a stale JAVA_DEPS entry (a file that has since been ported to Kotlin, say) would make this
# check pass without ever type-checking against it. Refuse the entry instead.
for dep in ${JAVA_DEPS:-}; do
    if [ ! -e "$dep" ]; then
        echo "error: JAVA_DEPS names $dep, which does not exist (ported to Kotlin? point at the .kt)" >&2
        exit 1
    fi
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
            # `dir:one.kt` names either a package under src/main/kotlin or a repository path (moe/...). The package
            # side is a file or a directory and wins; only what it doesn't hold is taken as written.
            if [ -e "src/main/kotlin/$part" ]; then
                SOURCES="$SOURCES src/main/kotlin/$part"
            elif [ -e "$part" ]; then
                SOURCES="$SOURCES $part"
            else
                # kotlinc only warns about a missing source root and then compiles the rest, so a stale entry here
                # (a file since ported, a brace group the shell never expands) would be checked against nothing and
                # the run would still say ok. Refuse it instead.
                echo "error: $part is listed as a source but does not exist (ported to Kotlin? brace groups such as" \
                     "{A,B}.java are not expanded here; list each file)" >&2
                exit 1
            fi
        fi
    done
done

if [ -z "$SOURCES" ]; then
    echo "usage: $0 <package under src/main/kotlin>..." >&2
    exit 2
fi

# A zero-byte or truncated source compiles to nothing and reports nothing, so check for the shape a source file must
# have before the compiler gets a chance to be silent about it: a class/object/interface body leaves the braces
# unbalanced, and one-liner subclasses (class X(m: String?) : RuntimeException(m)) have no braces at all, so the
# test is "braces balance", not "the file ends with a brace".
for file in $SOURCES; do
    case "$file" in
        *.kt)
            opens=$(tr -cd '{' < "$file" | wc -c)
            closes=$(tr -cd '}' < "$file" | wc -c)
            # A brace inside a string literal or a comment (a regex such as "[^\s\"',;&}]+" is one) throws the raw
            # count off; pay for the exact pass only when the raw counts already disagree, so a real truncation is
            # still caught and an ordinary file costs nothing.
            if [ "$opens" -ne "$closes" ] && [ -x dev/brace-balance.py ]; then
                exact=$(dev/brace-balance.py "$file")
                opens=${exact% *}
                closes=${exact#* }
            fi
            if [ "$(wc -c < "$file")" -lt 40 ] || [ "$opens" -ne "$closes" ]; then
                echo "error: $file looks truncated ($opens '{' vs $closes '}')" >&2
                exit 1
            fi
            ;;
    esac
done

rm -rf "$OUT"
echo "compiling into $OUT:"
echo "$SOURCES" | tr ' ' '\n' | sed '/^$/d' | sed 's|src/main/kotlin/||' | sed 's|/[^/]*$||' | sort | uniq -c
# shellcheck disable=SC2086
LOG=$(mktemp)
set +e
"$KOTLINC" -J-Xmx2g -nowarn -jvm-target 21 -cp "$CP" $SOURCES -d "$OUT" > "$LOG" 2>&1
STATUS=$?
set -e
cat "$LOG"

# Diagnostics in files listed in KNOWN_NOISE are expected: they are helpers that need the Java-only side of the tree
# (OutPacket, Field), which is out of scope here. Everything else is a real failure.
UNEXPECTED=0
if [ "$STATUS" -ne 0 ]; then
    ERRORS=$(grep 'error:' "$LOG" || true)
    UNEXPECTED=0
    for line in $ERRORS; do
        :
    done
    UNEXPECTED=$(printf '%s\n' "$ERRORS" | while IFS= read -r line; do
        keep=1
        for noise in ${KNOWN_NOISE:-}; do
            case "$line" in
                *"$noise"*) keep=0 ;;
            esac
        done
        [ "$keep" = 1 ] && printf '%s\n' "$line"
    done | grep -c . || true)
    # A compiler that died (OutOfMemoryError, a crash) prints no `error:` lines at all, so counting errors alone
    # would report success for a run that never finished reading the sources. Anything fatal in the log is a failure
    # in its own right, whatever the error count says.
    FATAL=$(grep -cE '^(exception|error): (java\.lang\.(OutOfMemoryError|StackOverflowError))|^	at ' "$LOG" 2>/dev/null || true)
    if [ "${FATAL:-0}" -gt 0 ]; then
        echo "FAILED: the compiler died (see the exception in the output above); nothing after it was checked" >&2
        rm -f "$LOG"
        exit 1
    fi
    if [ "$UNEXPECTED" -eq 0 ] && [ -n "${KNOWN_NOISE:-}" ]; then
        echo "ok (only known helper diagnostics)"
    else
        echo "FAILED: $UNEXPECTED unexpected error(s)" >&2
        rm -f "$LOG"
        exit 1
    fi
fi
rm -f "$LOG"
echo "ok"
