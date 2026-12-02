@echo off
setlocal
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java"
if not defined JAVA_HOME if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
  set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
  set "JAVA=C:\Program Files\Android\Android Studio\jbr\bin\java.exe"
)
if not exist "lwjgl3\build\libs\MulletOver.jar" (
  echo Building Mullet Over the first time, this takes a minute...
  call gradlew.bat lwjgl3:dist
  if errorlevel 1 goto fail
)
"%JAVA%" -jar "lwjgl3\build\libs\MulletOver.jar" %*
if errorlevel 1 goto fail
exit /b 0
:fail
echo.
echo Something went wrong. Make sure Java 17 or newer is installed.
pause
