@echo off
cd /d "%~dp0"
if exist "gradle\wrapper\gradle-wrapper.jar" goto done
echo Descargando Gradle Wrapper oficial 8.9...
powershell -NoProfile -Command "$ErrorActionPreference='Stop'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -UseBasicParsing 'https://raw.githubusercontent.com/gradle/gradle/v8.9.0/gradle/wrapper/gradle-wrapper.jar' -OutFile 'gradle/wrapper/gradle-wrapper.jar.tmp'; Move-Item -Force 'gradle/wrapper/gradle-wrapper.jar.tmp' 'gradle/wrapper/gradle-wrapper.jar'"
if errorlevel 1 (echo No se pudo descargar. Comprueba internet y vuelve a ejecutar. & pause & exit /b 1)
:done
echo Listo. Abre esta carpeta en Android Studio con File - Open.
pause
