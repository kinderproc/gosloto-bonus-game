@echo off

set JAVA_HOME=E:\Java\jdk-17
@REM set VERSION=1.1.60.8
set VERSION=STLT-28231-SNAPSHOT
set PATH=%JAVA_HOME%\bin;E:\Java\maven\bin;%PATH%
mvn versions:set -DnewVersion=%VERSION%
