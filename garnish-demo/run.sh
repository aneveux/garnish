#!/usr/bin/env bash
set -e
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
GRAALVM_HOME="${GRAALVM_HOME:-$(mise where java@oracle-graalvm-21.0.7 2>/dev/null || true)}"

build() {
	mvn -f "$ROOT_DIR/pom.xml" -pl garnish-demo -am "$@"
}

if [[ "${1:-}" == "--native" ]]; then
	shift
	if [[ ! -f "$SCRIPT_DIR/target/garnish-demo" ]]; then
		echo "Building native image (this takes ~60s)..."
		JAVA_HOME="$GRAALVM_HOME" PATH="$GRAALVM_HOME/bin:$PATH" \
			build -Pnative package -q
	fi
	exec "$SCRIPT_DIR/target/garnish-demo" "$@"
else
	if [[ ! -f "$SCRIPT_DIR/target/garnish-demo-0.1.0-SNAPSHOT.jar" ]]; then
		build package -q
	fi
	exec java \
		--enable-native-access=ALL-UNNAMED \
		-cp "$SCRIPT_DIR/target/garnish-demo-0.1.0-SNAPSHOT.jar:$SCRIPT_DIR/target/dependency/*" \
		dev.uilab.garnish.demo.InlineDemo "$@"
fi
