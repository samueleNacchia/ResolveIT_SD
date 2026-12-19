if not exist "libs" mkdir "libs"

curl.exe -L "https://github.com/AntonioTrovato/AMBER/raw/refs/heads/main/jmh-core-1.37-all.jar" -o "jmh/libs/jmh-core-1.37-all.jar"

echo Download Done
.\mvnw.cmd install:install-file "-Dfile=jmh/libs/jmh-core-1.37-all.jar" "-DgroupId=org.openjdk.jmh" "-DartifactId=jmh-core" "-Dversion=1.37-extended" "-Dpackaging=jar"

if errorlevel 1 (
    echo Installation Error.
    pause
    exit /b 1
)

pause
