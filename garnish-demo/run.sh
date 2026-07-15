#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

# GraalVM toolchain for native builds; override with GRAALVM_TOOLCHAIN or GRAALVM_HOME.
GRAALVM_TOOLCHAIN="${GRAALVM_TOOLCHAIN:-oracle-graalvm-25}"
GRAALVM_HOME="${GRAALVM_HOME:-$(mise where "java@${GRAALVM_TOOLCHAIN}" 2>/dev/null || true)}"

run_maven_demo() {
	mvn -f "$ROOT_DIR/pom.xml" -pl garnish-demo -am "$@"
}

resolve_property() {
	# Evaluate against the demo module only (no -am) so project.* resolves to the demo.
	mvn -f "$ROOT_DIR/pom.xml" -pl garnish-demo -q help:evaluate \
		-Dexpression="$1" -DforceStdout 2>/dev/null
}

if [[ "${1:-}" == "--native" ]]; then
	if [[ -z "$GRAALVM_HOME" ]]; then
		echo "error: set GRAALVM_HOME or install oracle-graalvm via mise" >&2
		exit 1
	fi
	shift
	if [[ ! -f "$SCRIPT_DIR/target/garnish-demo" ]]; then
		echo "Building native image (this takes ~60s)..."
		JAVA_HOME="$GRAALVM_HOME" PATH="$GRAALVM_HOME/bin:$PATH" \
			run_maven_demo -Pnative package -q
	fi
	exec "$SCRIPT_DIR/target/garnish-demo" "$@"
else
	JAR=$(ls "$SCRIPT_DIR/target/garnish-demo-"*.jar 2>/dev/null |
		grep -v sources | grep -v javadoc | head -1)
	MAIN_CLASS="$(resolve_property demo.mainClass)"
	if [[ -z "$JAR" ]]; then
		run_maven_demo package -q
		JAR=$(ls "$SCRIPT_DIR/target/garnish-demo-"*.jar 2>/dev/null |
			grep -v sources | grep -v javadoc | head -1)
	fi
	exec java \
		--enable-native-access=ALL-UNNAMED \
		-cp "$JAR:$SCRIPT_DIR/target/dependency/*" \
		"$MAIN_CLASS" "$@"
fi
