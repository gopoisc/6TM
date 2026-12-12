@echo off
rem Compile 6TM et produit 6TM.jar (Java 17 ou plus, JDK dans le PATH).
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\classes build\fat
javac --release 17 -nowarn -encoding UTF-8 -cp lib\flatlaf.jar -d build\classes src\sixtm\*.java || exit /b 1
copy /y res\sixtm\* build\classes\sixtm\ >nul
pushd build\fat
jar xf ..\..\lib\flatlaf.jar
if exist META-INF\MANIFEST.MF del META-INF\MANIFEST.MF
popd
xcopy /e /i /q build\classes\sixtm build\fat\sixtm >nul
mkdir build\fat\META-INF\licenses
copy /y LICENSE build\fat\META-INF\licenses\6TM-LICENSE.txt >nul
copy /y LICENSES\Apache-2.0.txt build\fat\META-INF\licenses\FlatLaf-Apache-2.0.txt >nul
(echo Manifest-Version: 1.0& echo Main-Class: sixtm.App& echo Implementation-Title: 6TM& echo Implementation-Version: 1.2.0)> build\manifest.txt
jar cfm 6TM.jar build\manifest.txt -C build\fat .
echo OK : 6TM.jar
