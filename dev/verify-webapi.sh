#!/bin/sh
# Checks the Kotlin packages under net.swordie.orm (plus whatever Java they still call) on their own.
#
# Same idea as dev/verify-constants.sh: no javac here, so the Kotlin is type-checked against the Java sources listed
# in JAVA_DEPS together with the Kotlin sources. Unlike the constants check this one only pulls in the packages it is
# asked about (ORM_PACKAGES), so a broken unrelated package cannot mask a regression in these.
#
# Usage: JAVA_HOME=/path/to/jdk KOTLINC=/path/to/kotlinc JARS=/path/to/jars dev/verify-webapi.sh
#        JAVA_HOME=... KOTLINC=... JARS=... ORM_PACKAGES="net/swordie/orm/exception net/swordie/orm/strategies" dev/verify-webapi.sh
set -eu

cd "$(dirname "$0")/.."

# Packages ported so far; extend as the orm tree moves over.
ORM_PACKAGES="${ORM_PACKAGES:-net/swordie/orm/exception net/swordie/orm/strategies}"

# The Java side of the tree still holds the ORM helpers these packages are read by. Nothing here is imported by the
# Kotlin above (the dependencies point the other way), so the list stays empty until a ported package needs one.
JAVA_DEPS="${JAVA_DEPS:-}"

export JAVA_DEPS
# No helper leniency here: these packages must compile clean.
KNOWN_NOISE="${KNOWN_NOISE:-}"
export KNOWN_NOISE

# shellcheck disable=SC2086
exec sh dev/verify-compile.sh $ORM_PACKAGES
