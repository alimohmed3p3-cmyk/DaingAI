#!/bin/sh
set -e
APP_HOME=$(cd "$(dirname "$0")" && pwd)
JAVA_EXE="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}/bin/java"
if [ ! -x "$JAVA_EXE" ]; then
  JAVA_EXE="java"
fi
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
exec "$JAVA_EXE" -Dorg.gradle.appname=gradlew -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
