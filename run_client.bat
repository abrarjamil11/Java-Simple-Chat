@echo off
if not exist build\classes mkdir build\classes

echo Compiling Client...
javac -d build/classes -sourcepath src src/Client/*.java
if %errorlevel% neq 0 (
    echo Compilation failed!
    exit /b %errorlevel%
)

echo Compilation successful.
echo Running Client...
java -cp build/classes Client.ChatClient
