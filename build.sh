#!/bin/bash
# Compile 6TM et produit 6TM.jar (Java 17 ou plus).
#   ./build.sh            -> 6TM.jar
#   java -jar 6TM.jar     -> lance 6TM
set -e
cd "$(dirname "$0")"
rm -rf build && mkdir -p build/classes build/fat
javac --release 17 -nowarn -encoding UTF-8 -cp lib/flatlaf.jar -d build/classes src/sixtm/*.java
cp res/sixtm/* build/classes/sixtm/
(cd build/fat && jar xf ../../lib/flatlaf.jar && rm -rf META-INF/MANIFEST.MF)
cp -r build/classes/sixtm build/fat/
mkdir -p build/fat/META-INF/licenses
cp LICENSE build/fat/META-INF/licenses/6TM-LICENSE.txt
cp LICENSES/Apache-2.0.txt build/fat/META-INF/licenses/FlatLaf-Apache-2.0.txt
printf "Manifest-Version: 1.0\nMain-Class: sixtm.App\nImplementation-Title: 6TM\nImplementation-Version: 1.2.0\n" > build/manifest.txt
jar cfm 6TM.jar build/manifest.txt -C build/fat .
echo "OK : 6TM.jar"
