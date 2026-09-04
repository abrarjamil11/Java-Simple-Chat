@echo off
if not exist build\classes mkdir build\classes

echo Compiling...
javac -d build/classes -sourcepath src -cp "lib/*" src/Server/*.java
if %errorlevel% neq 0 (
    echo Compilation failed!
    exit /b %errorlevel%
)

echo Compilation successful.
echo Running Server...
java -cp "build/classes;lib/*" Server.MultiClientServer
