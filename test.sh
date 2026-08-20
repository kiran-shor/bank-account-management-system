#!/usr/bin/env bash
set -eu

mkdir -p out
javac -d out $(find src test -name '*.java' | sort)
echo "Compilation test passed."

if [ "${RUN_INTEGRATION_TESTS:-0}" = "1" ]; then
    if [ -z "${MYSQL_CONNECTOR_JAR:-}" ]; then
        echo "Set MYSQL_CONNECTOR_JAR before running integration tests."
        exit 1
    fi
    java -cp "out:$MYSQL_CONNECTOR_JAR" BankServiceIntegrationTest
else
    echo "Database integration test skipped. Set RUN_INTEGRATION_TESTS=1 to run it."
fi
