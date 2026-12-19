call .\mvnw.cmd clean package -Pjmh -DskipTests
if errorlevel 1 (
    echo Compilation Error.
    pause
    exit /b 1
)
echo Compilation Done
echo A running Amber model is needed at port 5001
java -jar target/resolveit-0.0.1-SNAPSHOT-benchmarks.jar

if errorlevel 1 (
    echo Benchmark Error.
    pause
    exit /b 1
)
pause
