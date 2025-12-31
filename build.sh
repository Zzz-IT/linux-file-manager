#!/bin/bash

FX="/opt/javafx-sdk-11.0.2/lib"
JNA="jna-5.13.0.jar"

[ -d "$FX" ] || { echo "JavaFX SDK not found: $FX"; exit 1; }
[ -f "$JNA" ] || { echo "JNA JAR not found: $JNA"; exit 1; }

gcc -shared -fPIC -o libfilesystem.so filesystem_lib.c filesystem_log.c -std=c99 || { echo "C compile failed"; exit 1; }
javac  --module-path "$FX" --add-modules javafx.controls,javafx.fxml -cp ".:$JNA" FileSystemGUI.java || { echo "Java compile failed"; exit 1; }

cat > run.sh << EOF
#!/bin/bash
java  --module-path "/opt/javafx-sdk-11.0.2/lib" --add-modules javafx.controls,javafx.fxml -Djava.library.path=. -cp ".:jna-5.13.0.jar" FileSystemGUI 
EOF
chmod +x run.sh

cat > clean.sh << 'EOF'
#!/bin/bash
rm -f *.class libfilesystem.so run.sh
EOF
chmod +x clean.sh

echo "Build complete. Run ./run.sh or ./clean.sh"
