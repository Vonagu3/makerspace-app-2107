#!/bin/sh
set -eu
cd "$(dirname "$0")"
if [ "$(uname -s)" = Darwin ] && [ -x /usr/libexec/java_home ]; then
  JAVA_HOME=$(/usr/libexec/java_home -v 17 2>/dev/null || true)
  export JAVA_HOME
fi
if [ -n "${JAVA_HOME:-}" ]; then JAVA="$JAVA_HOME/bin/java"; else JAVA=java; fi
if ! "$JAVA" -version 2>&1 | grep -Eq 'version "17[."]'; then
  echo "Установите JDK 17 и проверьте JAVA_HOME и java -version." >&2
  exit 1
fi
if [ "${1:-}" = --check ]; then export MS2107_CHECK=1; fi
exec ./gradlew :composeApp:run
