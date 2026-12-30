#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
java_src=app/src/main/java/dev/voicetutor
mkdir -p build/scripts
javac -encoding UTF-8 -d build/scripts "$java_src/Course.java" "$java_src/CourseAudio.java" tools/ExportCourse.java
java -Dfile.encoding=UTF-8 -cp build/scripts dev.voicetutor.ExportCourse > build/guiones.tsv
