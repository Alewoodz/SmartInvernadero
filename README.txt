SMART INVERNADERO 3.0 — ANDROID + ARDUINO UNO R4 WIFI
=====================================================
Proyecto Kotlin para Android Studio, basado en los 29 criterios de la rúbrica.
IMPORTANTE: esta versión usa un protocolo nuevo firmado. Debes cargar el sketch incluido, aunque tu Arduino ya funcione con la versión anterior. No usa Python ni servidor PC.

1. ARDUINO IDE (primero)
- Conserva una copia de tu sketch que funciona. Descomprime el ZIP completo.
- Abre Arduino/Invernadero_R4_WiFi/Invernadero_R4_WiFi.ino. Los archivos .h deben estar en esa misma carpeta (Arduino IDE los muestra como pestañas).
- Tools > Board > Arduino UNO R4 Boards > Arduino UNO R4 WiFi. Tools > Port: el COM actual. Instala el paquete de placas si falta; WiFiS3 viene incluido.
- Library Manager: DHT sensor library y Adafruit Unified Sensor, ambos de Adafruit.
- En la pestaña arduino_secrets.h cambia WIFI_SSID y WIFI_PASSWORD por tu red 2,4 GHz. Conserva o sustituye LINK_KEY por una clave aleatoria de 24–64 letras y números. Copia esa clave para escribirla en la app. No compartas este archivo con credenciales reales. No uses la contraseña de tu WiFi como clave de enlace.
- En el .ino verifica DHTPIN: 4 o 2, según el pin que ya te funciona. DHT11: VCC a 5V, GND a GND, DATA al pin digital elegido. No cambies el montaje que funciona.
- Verify y Upload. Si sale No device found, pulsa RESET dos veces rápidamente y selecciona el puerto que aparezca. Tras cargar, abre Tools > Serial Monitor a 9600 baud y selecciona el puerto normal. Debe mostrar mediciones y la IP real cada dos segundos (si el WiFi está conectado).
- En Chrome del teléfono (misma red local), abre http://IP_DEL_ARDUINO:8080/ (ejemplo http://192.168.1.108:8080/). Debe decir Smart Invernadero R4 - servidor activo. No pruebes /datos a mano: ahora exige una firma generada por la app. No se muestran lecturas en el navegador sin autorización.

2. ANDROID STUDIO (Windows)
- Ejecuta Preparar_Android.bat en la carpeta raíz. Descarga el Gradle Wrapper oficial; necesita Internet. No instala Java ni Python.
- File > Open: abre la carpeta SmartInvernadero_Rubrica que contiene settings.gradle.kts, no app. Trust Project si aparece.
- File > Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK: JDK 17. Si falta, Download JDK > Version 17 > Eclipse Temurin > Download. Apply > OK. NO uses Java 27.
- Tools > SDK Manager > SDK Platforms > Android 15 (API 35). En SDK Tools instala Android SDK Platform-Tools y Build-Tools si se solicitan. Apply.
- File > Sync Project with Gradle Files. Versiones fijadas: Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, targetSdk 34, minSdk 24. No actualices Gradle por ahora. Primera sincronización necesita Internet (incluye dependencia USB serial de JitPack).
- En tu teléfono Android, Ajustes > Acerca del teléfono > Número de compilación (7 pulsaciones) > Opciones de desarrollador > Depuración USB. Conecta un cable de datos al PC y acepta la autorización.
- Selecciona el teléfono y la configuración app en la barra superior. Run (Shift+F10). Si no aparece, Run > Edit Configurations > + > Android App > Name app > Module SmartInvernadero.app > Launch Default Activity > Apply > OK. Se incluye una configuración .run.
- Alternativa: Build > Generate App Bundles or APKs > Generate APKs (el nombre puede variar). El APK esperado está en app/build/outputs/apk/debug/app-debug.apk. Transfiérelo al teléfono e instálalo autorizando esa fuente. El ZIP no contiene APK precompilado.
- Si usas Terminal de Android Studio (PowerShell), comprueba java -version. Para evitar el error de Java 27: $env:JAVA_HOME = "RUTA_REAL_DEL_JDK_17"; $env:Path = "$env:JAVA_HOME\bin;$env:Path". Luego .\gradlew.bat --version y .\gradlew.bat :app:assembleDebug o .\gradlew.bat :app:installDebug. Cambia la ruta por la real, no la pegues literalmente.

3. USO DE LA APP
- Crear cuenta: nombre, correo y contraseña de 8–128 caracteres; confirma la contraseña. Iniciar sesión. No hay cuentas de ejemplo ni Firebase.
- Primera conexión: escribe la IPv4 real del Arduino (sin http, puerto ni ruta) y la clave LINK_KEY exacta que tiene arduino_secrets.h. Conectar. La IP y la clave protegida se guardan por cuenta; en el siguiente inicio de sesión se intenta conectar automáticamente.
- Panel principal: humedad y temperatura independientes, última lectura, estado de conexión, gráfico separado de cada variable y registros recientes. Desliza hacia abajo para ver las gráficas.
- Consulta cada 5 s de forma predeterminada; puedes elegir 2 s o 10 s. Sensor toma muestras cada 2 s. Si no hay conexión, las lecturas actuales muestran guiones; las históricas siguen visibles y se intenta reconectar con espera creciente hasta 30 s. Si cambia la IP, Desconectar, editar y Conectar.
- Almacenamiento: hasta 120 muestras en RAM del Arduino (aprox. 4 min; se pierden al apagarlo), hasta 500 por cuenta en el teléfono (persistentes). Deduplicación por dispositivo, arranque e ID. Al recuperar WiFi se recupera el lote retenido; si se superó la capacidad, se pierden las más antiguas.
- Elegir archivo CSV: selecciona un archivo nuevo en Descargas, almacenamiento externo o proveedor de documentos compatible. La app reescribe una instantánea de las últimas 500 muestras, inicialmente y durante consultas exitosas cada ~30 s. Si falla, conserva los datos y reintenta; no es una nube garantizada ni un archivo ilimitado. No incluye credenciales. Desactivar sincronización conserva los datos locales.
- Modo serial USB OTG: para demostrar criterios 20, 21, 23 y 24, usa un teléfono físico con soporte USB host/OTG y cable/adaptador de datos compatible. Desconecta el Arduino del PC y conéctalo al teléfono (alimentación suficiente; si hace falta, hub OTG alimentado compatible). Ingresa LINK_KEY, pulsa Modo serial USB OTG, acepta permiso y vuelve a pulsar. La app envía GET con nonce y firma y el Arduino devuelve DATA firmado por el mismo canal serial (9600 baud). No se necesita WiFi para esa transferencia, aunque los intentos de conexión del Arduino pueden retrasar la respuesta. Para volver a WiFi, Desconectar y Conectar. El emulador no sustituye esta prueba física.
- Cerrar sesión detiene las consultas. Al enviar la app al fondo se detienen; al volver se reanudan si estaba conectada. No hay servicio de monitoreo en segundo plano.

4. SEGURIDAD Y LÍMITES
Cuentas locales en almacenamiento privado; hash PBKDF2 con sal y registro cifrado AES-GCM mediante Android Keystore. Clave de enlace cifrada; HMAC-SHA256 autentica solicitudes y respuestas, y el nonce permite detectar respuestas antiguas. La solicitud autenticada puede repetirse dentro de la red: es de solo lectura. No se envían nombre, correo ni contraseña al Arduino. HTTP no cifra las mediciones ni es HTTPS; un observador de red puede ver los datos y metadatos. Úsalo en una LAN privada y no expongas el puerto a Internet. El secreto del firmware está en texto en el archivo de configuración; cambiarlo exige volver a cargar el sketch. Las mediciones guardadas son datos ambientales en almacenamiento privado, no datos personales cifrados. Las exportaciones CSV quedan bajo el control del usuario. Es un prototipo inspirado en ISO/IEC 27400, no certificado ni auditado. La cuenta no es remota ni verifica correo. Sin recuperación de contraseña. No hay migración de cuentas anteriores (regístrate de nuevo).

5. EVALUACIÓN
Consulta Documentacion/Rubrica_y_pruebas.md y Mockup.html. Incluye cobertura de 29 criterios, procedimiento para pruebas reales, explicación, consumo y contingencia. No se ha ejecutado una compilación Android completa ni una carga física del nuevo sketch en este entorno. Las pruebas unitarias de protocolo y hash no sustituyen la demostración. Completa evidencias reales y retroalimentación con el docente.
