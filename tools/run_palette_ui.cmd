@echo off
set "JAVA_HOME=C:\Program Files\Java\jdk-21"
cd /d F:\WORKSPACE\Sandeviston\sandevistan-fabric-1.21.1
call gradlew.bat runClient --args="--quickPlaySingleplayer \"New World\"" --console=plain > build\runtime_palette_ui.log 2>&1
