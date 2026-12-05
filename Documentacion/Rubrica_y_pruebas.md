# Smart Invernadero — propuesta y matriz de evaluación

## Problema y propuesta
El invernadero necesita monitoreo de humedad relativa y temperatura sin permanecer frente al monitor serie. Se conecta un DHT11 al Arduino UNO R4 WiFi y a una aplicación Android que permite autenticación local, medición actual, historial, detección de pérdida de comunicación y recuperación. El sistema es de monitoreo, no de control de riego o ventilación. Arduino toma lecturas cada 2 s, mantiene un búfer circular y responde solicitudes firmadas. Android consulta, valida, almacena y muestra datos.

## Selección tecnológica
Kotlin y Android Studio permiten compilar una aplicación nativa; se separan UI (MainActivity), transporte (ArduinoHttp, UsbLink), protocolo (Protocol), persistencia (HistoryStore), cuentas (LocalAccounts) y criptografía (SecureStore, PasswordHasher). Se usan hilos de trabajo fuera de UI. Android 7+ (API 24), sin bibliotecas nativas propias; no se ha ejecutado una matriz de compatibilidad real.
WiFi/HTTP en red local aprovecha el módulo integrado del R4, evita cables al monitorear y ofrece cobertura del router; la distancia y estabilidad dependen de interferencia y obstáculos. BLE suele consumir menos energía, pero el alcance y soporte dependen del equipo. MQTT facilitaría mensajería asíncrona pero exigiría broker/configuración extra. MQTT es un protocolo de aplicación, no un medio radio. USB OTG es un canal serial adicional para diagnóstico y demostración, no sustituye el WiFi. Se usa HMAC para autenticidad e integridad, no para confidencialidad del tráfico. ISO/IEC 27400:2022 contiene directrices de seguridad y privacidad IoT; no se afirma cumplimiento íntegro ni certificación.

## Trazabilidad de los criterios
| Criterio | Implementación / evidencia propuesta | Estado |
|---|---|---|
| 2.1.1.1 | Problema, dispositivos y arquitectura descritos arriba | Documentado |
| 2.1.1.2 | Registro, login, datos, gráficos, reconexión, almacenamiento y serial | Implementado en código |
| 2.1.1.3 | Justificación Kotlin, Android Studio, SDK y herramientas | Documentado |
| 2.1.1.4 | Presentar problema, diagrama y demo al docente | Pendiente de clase |
| 2.1.2.5 | Comparación WiFi, BLE, MQTT y USB; considerar distancia, estabilidad y consumo | Documentado; mediciones pendientes |
| 2.1.2.6 | Mockup.html de registro, login y panel; navegación por desplazamiento y conexión | Incluido |
| 2.1.2.7 | Validar mockup y autenticación con docente | Pendiente de clase |
| 2.1.3.8 | Kotlin, módulos y clases de responsabilidad separada | Código incluido; compilación completa pendiente |
| 2.1.3.9 | INTERNET en Manifest; USB host opcional y autorización de usuario, sin permisos de localización innecesarios | Código incluido |
| 2.1.3.10 | PBKDF2+sal, AES-GCM/Keystore, sesión local y HMAC | Parcial frente a seguridad integral: HTTP sin TLS |
| 2.1.3.11 | Pruebas unitarias y plan de pruebas reales | Pruebas unitarias ejecutadas; hardware pendiente |
| 2.1.4.12 | Demostración de cuenta y mediciones reales | Pendiente de clase |
| 2.1.4.13 | Explicación técnica y justificación anterior | Documentado |
| 2.1.4.14 | Probar acceso incorrecto, registro cifrado, rechazo firma y datos alterados | Evidencia parcial en pruebas unitarias |
| 2.1.4.15 | Preguntas y ajustes según feedback | Pendiente de clase |
| 3.1.1.16 | Solicitud GET firmada y respuesta DATA firmada; nonce y clave compartida | Implementado; no cifrado de transporte |
| 3.1.1.17 | Verificación HMAC, rangos de humedad/temperatura, orden e ID | Prueba unitaria incluida |
| 3.1.1.18 | Reintento con espera progresiva y reconexión WiFi del R4 | Implementado; probar en hardware |
| 3.1.1.19 | RAM circular 120 muestras y almacenamiento local 500 | Implementado; evaluar pérdidas reales |
| 3.1.2.20 | Android envía GET por USB OTG | Código incluido; prueba física pendiente |
| 3.1.2.21 | Android recibe DATA por serial | Código incluido; prueba física pendiente |
| 3.1.2.22 | Historial persistente y actualización de CSV vía proveedor de documentos | Implementado; validar proveedor externo |
| 3.1.3.23 | Arduino envía DATA por serial y mensajes de diagnóstico | Código incluido; prueba física pendiente |
| 3.1.3.24 | Arduino procesa GET autenticado por serial | Código incluido; prueba física pendiente |
| 3.1.3.25 | Frecuencias 2/5/10 s, suspensión en fondo y backoff | Optimización implementada; consumo real pendiente |
| 3.1.4.26 | Análisis ISO/IEC 27400, autenticidad e integridad; HTTP no confidencial | Parcial; no certificación |
| 3.1.4.27 | Cuentas locales, datos personales no enviados, exportación solo ambiental | Código y análisis; validar dispositivo |
| 3.1.4.28 | Contingencia, reconexión, histórico y modo serial | Implementado y documentado |
| 3.1.4.29 | API 24–35 de compilación, target 34, Kotlin/JVM sin binarios propios por ABI | Compatibilidad prevista; pruebas multi-Android pendientes |

## Pruebas que debes realizar (registrar resultado y evidencia real)
| Prueba | Procedimiento y resultado esperado | Resultado observado |
|---|---|---|
| P01 Registro | Correo válido, contraseña y confirmación; rechazo de duplicado | Pendiente |
| P02 Login | Contraseña errónea rechazada; correcta abre panel; cerrar sesión vuelve a login | Pendiente |
| P03 WiFi | Introducir IP y clave; comparar humedad y temperatura con monitor serie | Pendiente |
| P04 Integridad | Clave incorrecta: rechazo; prueba unitaria de payload alterado | Pendiente física |
| P05 Reconexión | Cortar WiFi del teléfono 30 s manteniendo Arduino encendido; volver a conectar; recuperar lote sin duplicados | Pendiente |
| P06 Persistencia | Cerrar sesión y volver a entrar; historial conservado y conexión automática | Pendiente |
| P07 CSV | Elegir destino, comprobar filas, perder conexión y recuperarla; comprobar actualización | Pendiente |
| P08 Serial | Conectar USB OTG, aceptar permiso, pulsar modo serial; verificar datos firmados | Pendiente |
| P09 Sensor | Apagar placa, desconectar DATA, encender; verificar error sin mediciones inventadas; reconectar con placa apagada | Pendiente |
| P10 Compatibilidad | Ejecutar en teléfono físico y otro Android/emulador; anotar versión y arquitectura | Pendiente |
| P11 Capacidad | Mantener desconexión >4 min y contar recuperadas (máximo 120 del Arduino); al reiniciar verificar pérdida de RAM | Pendiente |
| P12 Energía | Medir durante 15 min por frecuencia 2/5/10 s con condiciones iguales; registrar corriente USB del Arduino y batería/energía del móvil | Pendiente |

## Energía y contingencia
El sensor sigue tomando muestras a 2 s; cambiar frecuencia de consulta reduce solicitudes del teléfono, no la frecuencia del sensor. Consultas nominales: 30, 12 y 6 por minuto a intervalos 2, 5 y 10 s (en realidad menos por latencia). La frecuencia 10 s supone 80% menos consultas nominales que 2 s; no equivale a 80% menos consumo. Para medir Arduino y sensor usa medidor USB o amperímetro adecuado, con igual alimentación, brillo y red. Energía Wh = voltaje V × corriente media A × tiempo h; en teléfono registra variación de batería y, si está disponible, Android Studio Power Profiler en equipo compatible. No se presentan mediciones inventadas. Si falla WiFi, conservar RAM y registro local, consultar cuando vuelva, probar IP, usar USB OTG; si falta alimentación se pierde RAM, pero el registro del teléfono permanece. No presentar datos antiguos como actuales. Si falla exportación, reintentar o elegir destino nuevo. Cambiar clave de enlace si se divulga. No abrir puerto 8080 a Internet.

## Defensa breve
Demostrar: registro → contraseña incorrecta → login → IP y clave → dos mediciones → desconectar red → recuperar conexión e historial → exportar → cerrar sesión. Mostrar modo USB OTG si se dispone de adaptador. Explicar diferencia entre autenticación, integridad y cifrado: hash de contraseña, AES-GCM local, HMAC del tráfico; HTTP no cifra. Preguntas posibles: ¿por qué WiFi? ¿qué pasa sin señal? ¿qué pasa si se corta energía? ¿dónde están las contraseñas? ¿qué se guarda en el CSV? Usar las explicaciones anteriores. Anotar comentarios reales del docente, fecha, ajuste realizado y prueba posterior. No se ha recibido retroalimentación docente.

## Fuentes técnicas
- ISO/IEC 27400:2022: https://www.iso.org/standard/44373.html (alcance público de la norma, no texto completo).
- Android Gradle Plugin 8.7: https://developer.android.com/build/releases/agp-8-7-0-release-notes
- JDK en Android: https://developer.android.com/build/jdks
- Arduino UNO R4 WiFi: https://docs.arduino.cc/hardware/uno-r4-wifi/
- USB serial: https://github.com/mik3y/usb-serial-for-android
