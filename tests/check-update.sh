#!/bin/bash
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
u=common/src/main/java/com/liskovsoft/smartyoutubetv2/common/utils
javac -d "$out" "$u/AmosRelease.java" tests/AmosReleaseTest.java
java -ea -cp "$out" com.liskovsoft.smartyoutubetv2.common.utils.AmosReleaseTest
