#!/usr/bin/env bash
set -eu

if [ -z "${MYSQL_CONNECTOR_JAR:-}" ]; then
    echo "Set MYSQL_CONNECTOR_JAR to the MySQL Connector/J .jar file."
    exit 1
fi

mkdir -p out
javac -d out $(find src -name '*.java' | sort)
java -cp "out:$MYSQL_CONNECTOR_JAR" Main
