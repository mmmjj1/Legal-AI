@echo off
set JAVA_HOME=C:\Program Files\Java\jdk-11
set PATH=%JAVA_HOME%\bin;%PATH%
echo Using Java: %JAVA_HOME%
mvn spring-boot:run
