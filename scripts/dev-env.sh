#!/usr/bin/env bash
# Helper to switch the current shell to Java 21 on macOS Homebrew
if [ -d "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ]; then
  export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
  export PATH="$JAVA_HOME/bin:$PATH"
  echo "Using JAVA_HOME=$JAVA_HOME"
  java -version
else
  echo "OpenJDK 21 not found at default Homebrew path. Please set JAVA_HOME manually."
fi
