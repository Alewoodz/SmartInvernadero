#include <WiFiS3.h>
#include <DHT.h>
#include "arduino_secrets.h"
#include "Hmac256.h"

#define DHTPIN 4  // Si tu sensor funciona en D2, cambia a 2.
#define DHTTYPE DHT11
DHT dht(DHTPIN, DHTTYPE);
char ssid[] = WIFI_SSID, pass[] = WIFI_PASSWORD;
WiFiServer server(8080);
const uint16_t CAP = 120;
struct Reading { uint32_t id, at; int16_t h, t; };
Reading ring[CAP]; uint16_t count=0, head=0;
uint32_t seq=0, lastRead=0, lastConnect=0;
bool sensorOK=false, listening=false, attempted=false;
char bootId[17];
String serialLine;

bool hexNonce(const String &s) {
  if(s.length()!=32) return false;
  for(unsigned i=0;i<s.length();i++) if(!((s[i]>='0'&&s[i]<='9')||(s[i]>='a'&&s[i]<='f'))) return false;
  return true;
}
String signature(const String &message) {
  char result[65]; hmac256(LINK_KEY, message.c_str(), message.length(), result); return String(result);
}
bool authenticated(const String &n,const String &s) {
  if(!hexNonce(n)||s.length()!=64)return false;
  String expected=signature(String("GET|")+n); unsigned diff=0;
  for(unsigned i=0;i<64;i++)diff|=(unsigned)(s[i]^expected[i]); return diff==0;
}
void measure() {
  float h=dht.readHumidity(), t=dht.readTemperature();
  sensorOK=isfinite(h)&&isfinite(t)&&h>=0&&h<=100&&t>=-40&&t<=100;
  if(sensorOK) {
    ring[head]={++seq,millis(),(int16_t)round(h*10),(int16_t)round(t*10)};
    head=(head+1)%CAP; if(count<CAP)count++;
    Serial.print("Humedad: ");Serial.print(h);Serial.print(" % | Temperatura: ");Serial.println(t);
  } else Serial.println("Error al leer el sensor");
  if(WiFi.status()==WL_CONNECTED){Serial.print("IP: ");Serial.println(WiFi.localIP());}
}
String response(const String &nonce) {
  String payload=String(bootId)+"|"+(sensorOK?"OK":"ERROR")+"|";
  payload.reserve(5500);
  uint32_t now=millis();
  for(uint16_t i=0;i<count;i++) {
    const Reading &r=ring[(head+CAP-count+i)%CAP];
    if(i)payload+=';';
    payload+=String(r.id);payload+=',';payload+=String(r.h);payload+=',';payload+=String(r.t);payload+=',';payload+=String(now-r.at);
  }
  String mac=signature(String("DATA|")+nonce+"|"+payload);
  return String("DATA ")+payload+" "+mac;
}
void serialCommand(const String &line) {
  if(!line.startsWith("GET ")) return;
  int split=line.indexOf(' ',4); if(split<0){Serial.println("DENIED");return;}
  String n=line.substring(4,split), s=line.substring(split+1);
  if(!authenticated(n,s)){Serial.println("DENIED");return;}
  Serial.println(response(n));
}
void handleSerial() {
  while(Serial.available()) {
    char c=(char)Serial.read();
    if(c=='\n'){serialLine.trim();serialCommand(serialLine);serialLine="";}
    else if(c!='\r'){if(serialLine.length()<120)serialLine+=c;else serialLine="";}
  }
}
void httpReply(WiFiClient &c,int code,const String &body) {
  c.print("HTTP/1.1 ");c.println(code==200?"200 OK":code==403?"403 Forbidden":"404 Not Found");
  c.println("Content-Type: text/plain; charset=us-ascii");c.println("Cache-Control: no-store");c.println("Connection: close");
  c.print("Content-Length: ");c.println(body.length());c.println();c.print(body);c.stop();
}
void handleHttp() {
  WiFiClient c=server.available();if(!c)return;
  String req;req.reserve(512);uint32_t start=millis();
  while(c.connected()&&millis()-start<1200&&req.length()<2048) {
    if(c.available()){req+=(char)c.read();if(req.endsWith("\r\n\r\n"))break;}
    else delay(1);
  }
  if(!req.endsWith("\r\n\r\n")){c.stop();return;}
  int end=req.indexOf(' ',4);String path=end>0?req.substring(4,end):"";
  if(req.startsWith("GET ")&&path=="/"){httpReply(c,200,"Smart Invernadero R4 - servidor activo. Usa la app y su clave.");return;}
  if(!req.startsWith("GET ")||!path.startsWith("/datos?n=")){httpReply(c,404,"Usa la aplicacion Smart Invernadero v3");return;}
  int split=path.indexOf("&s=");if(split<0){httpReply(c,403,"DENIED");return;}
  String n=path.substring(9,split), s=path.substring(split+3);
  if(!authenticated(n,s)){httpReply(c,403,"DENIED");return;}
  httpReply(c,200,response(n));
}
void maintainWifi() {
  if(WiFi.status()==WL_CONNECTED) {
    if(!listening){server.begin();listening=true;Serial.print("Servidor listo: http://");Serial.print(WiFi.localIP());Serial.println(":8080/");}
    return;
  }
  listening=false;
  if(!attempted||millis()-lastConnect>=15000){attempted=true;Serial.println("Intentando WiFi...");WiFi.begin(ssid,pass);lastConnect=millis();}
}
void setup() {
  Serial.begin(9600);delay(2500);dht.begin();
  // ID de arranque para deduplicación, no es una clave criptográfica.
  randomSeed((unsigned long)analogRead(A0)^micros());
  snprintf(bootId,sizeof(bootId),"%08lx%08lx",(unsigned long)random(2147483647L),(unsigned long)random(2147483647L));
  Serial.println("Smart Invernadero v3");
  lastRead=millis();measure();
}
void loop() {
  if(millis()-lastRead>=2000){lastRead=millis();measure();}
  handleSerial();
  maintainWifi();
  if(listening)handleHttp();
}
