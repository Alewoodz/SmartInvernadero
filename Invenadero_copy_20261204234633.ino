
#include <WiFiS3.h>
#include <DHT.h>
#include <stdint.h>
#include <stddef.h>
#include <string.h>
#define WIFI_SSID "Nigga"
#define WIFI_PASSWORD "Nigga1234"
#define LINK_KEY "45aeed478af9cb9943ab25dc2880d76a63e4cbf4435634fb"
#define DHTPIN 4
#define DHTTYPE DHT11
class Sha256 {
  uint32_t h[8];
  uint8_t block[64];
  size_t used;
  uint64_t bytes;

  static uint32_t rotr(uint32_t a, unsigned n) {
    return (a >> n) | (a << (32-n));
  }
  void compress() {
    static const uint32_t k[64] = {
      0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,
      0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,
      0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,
      0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,
      0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,
      0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,
      0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,
      0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,
      0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,
      0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,
      0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,
      0xd192e819,0xd6990624,0xf40e3585,0x106aa070,
      0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,
      0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,
      0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,
      0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2
    };
    uint32_t w[64];
    for (int i = 0; i < 16; i++) {
      w[i] = ((uint32_t)block[i*4] << 24)
           | ((uint32_t)block[i*4+1] << 16)
           | ((uint32_t)block[i*4+2] << 8)
           | block[i*4+3];
    }
    for (int i = 16; i < 64; i++) {
      uint32_t a = w[i-15];
      uint32_t b = w[i-2];
      w[i] = w[i-16]
           + (rotr(a,7)^rotr(a,18)^(a>>3))
           + w[i-7]
           + (rotr(b,17)^rotr(b,19)^(b>>10));
    }
    uint32_t a=h[0], b=h[1], c=h[2], d=h[3];
    uint32_t e=h[4], f=h[5], g=h[6], j=h[7];

    for (int i = 0; i < 64; i++) {
      uint32_t t1 = j
        + (rotr(e,6)^rotr(e,11)^rotr(e,25))
        + ((e&f)^(~e&g)) + k[i] + w[i];

      uint32_t t2 =
        (rotr(a,2)^rotr(a,13)^rotr(a,22))
        + ((a&b)^(a&c)^(b&c));

      j=g;
      g=f;
      f=e;
      e=d+t1;
      d=c;
      c=b;
      b=a;
      a=t1+t2;
    }

    h[0]+=a;
    h[1]+=b;
    h[2]+=c;
    h[3]+=d;
    h[4]+=e;
    h[5]+=f;
    h[6]+=g;
    h[7]+=j;
  }

public:

  Sha256():h{
    0x6a09e667,0xbb67ae85,0x3c6ef372,0xa54ff53a,
    0x510e527f,0x9b05688c,0x1f83d9ab,0x5be0cd19
  },used(0),bytes(0){}

  void update(const void* src, size_t n) {
    const uint8_t* p = (const uint8_t*)src;
    bytes += n;

    while (n--) {
      block[used++] = *p++;

      if (used == 64) {
        compress();
        used = 0;
      }
    }
  }

  void final(uint8_t out[32]) {
    uint64_t bits = bytes * 8;
    uint8_t v = 0x80;

    update(&v,1);
    v = 0;

    while (used != 56) {
      update(&v,1);
    }

    uint8_t len[8];

    for (int i=0; i<8; i++) {
      len[7-i] = (uint8_t)(bits>>(8*i));
    }

    update(len,8);

    for (int i=0; i<8; i++) {
      for (int z=0; z<4; z++) {
        out[i*4+z] = (uint8_t)(h[i]>>(24-8*z));
      }
    }
  }
};

void hmac256(const char* key, const char* msg,
             size_t n, char out[65]) {

  uint8_t k[64]={0}, pad[64], digest[32];
  size_t l = strlen(key);

  if (l > 64) {
    Sha256 h;
    h.update(key,l);
    h.final(k);
  } else {
    memcpy(k,key,l);
  }

  for (int i=0; i<64; i++) {
    pad[i]=k[i]^0x36;
  }

  Sha256 in;
  in.update(pad,64);
  in.update(msg,n);
  in.final(digest);

  for (int i=0; i<64; i++) {
    pad[i]=k[i]^0x5c;
  }

  Sha256 outer;
  outer.update(pad,64);
  outer.update(digest,32);
  outer.final(digest);

  const char* hex="0123456789abcdef";

  for (int i=0; i<32; i++) {
    out[2*i]=hex[digest[i]>>4];
    out[2*i+1]=hex[digest[i]&15];
  }

  out[64]=0;
}
DHT dht(DHTPIN, DHTTYPE);

char ssid[] = WIFI_SSID;
char pass[] = WIFI_PASSWORD;

WiFiServer server(8080);
const uint16_t CAP = 120;

struct Reading {
  uint32_t id;
  uint32_t at;
  int16_t h;
  int16_t t;
};

Reading ring[CAP];

uint16_t count = 0;
uint16_t head = 0;

uint32_t seq = 0;
uint32_t lastRead = 0;
uint32_t lastConnect = 0;

bool sensorOK = false;
bool listening = false;
bool attempted = false;

char bootId[17];
String serialLine;
bool hexNonce(const String &s) {
  if (s.length() != 32) return false;

  for (unsigned i=0; i<s.length(); i++) {
    if (!((s[i]>='0' && s[i]<='9') ||
          (s[i]>='a' && s[i]<='f'))) {
      return false;
    }
  }

  return true;
}

String signature(const String &message) {
  char result[65];

  hmac256(
    LINK_KEY,
    message.c_str(),
    message.length(),
    result
  );

  return String(result);
}

bool authenticated(const String &n, const String &s) {
  if (!hexNonce(n) || s.length()!=64) {
    return false;
  }

  String expected = signature(String("GET|")+n);
  unsigned diff = 0;

  for (unsigned i=0; i<64; i++) {
    diff |= (unsigned)(s[i]^expected[i]);
  }

  return diff==0;
}
void measure() {
  float h = dht.readHumidity();
  float t = dht.readTemperature();

  sensorOK = isfinite(h) && isfinite(t)
             && h>=0 && h<=100
             && t>=-40 && t<=100;

  if (sensorOK) {

    ring[head] = {
      ++seq,
      millis(),
      (int16_t)round(h*10),
      (int16_t)round(t*10)
    };

    head = (head+1)%CAP;

    if (count<CAP) {
      count++;
    }

    Serial.print("Humedad: ");
    Serial.print(h);
    Serial.print(" % | Temperatura: ");
    Serial.println(t);

  } else {
    Serial.println("Error al leer el sensor");
  }

  if (WiFi.status()==WL_CONNECTED) {
    Serial.print("IP: ");
    Serial.println(WiFi.localIP());
  }
}

String response(const String &nonce) {

  String payload = String(bootId)+"|"
                   +(sensorOK?"OK":"ERROR")+"|";

  payload.reserve(5500);

  uint32_t now = millis();

  for (uint16_t i=0; i<count; i++) {

    const Reading &r =
      ring[(head+CAP-count+i)%CAP];

    if (i) payload+=';';

    payload+=String(r.id);
    payload+=',';
    payload+=String(r.h);
    payload+=',';
    payload+=String(r.t);
    payload+=',';
    payload+=String(now-r.at);
  }

  String mac =
    signature(String("DATA|")+nonce+"|"+payload);

  return String("DATA ")+payload+" "+mac;
}
void serialCommand(const String &line) {

  if (!line.startsWith("GET ")) return;

  int split = line.indexOf(' ',4);

  if (split<0) {
    Serial.println("DENIED");
    return;
  }

  String n = line.substring(4,split);
  String s = line.substring(split+1);

  if (!authenticated(n,s)) {
    Serial.println("DENIED");
    return;
  }

  Serial.println(response(n));
}

void handleSerial() {

  while (Serial.available()) {

    char c = (char)Serial.read();

    if (c=='\n') {
      serialLine.trim();
      serialCommand(serialLine);
      serialLine="";
    }

    else if (c!='\r') {

      if (serialLine.length()<120) {
        serialLine+=c;
      } else {
        serialLine="";
      }
    }
  }
}
void httpReply(WiFiClient &c, int code,
               const String &body) {

  c.print("HTTP/1.1 ");

  c.println(
    code==200?"200 OK":
    code==403?"403 Forbidden":"404 Not Found"
  );

  c.println("Content-Type: text/plain; charset=us-ascii");
  c.println("Cache-Control: no-store");
  c.println("Connection: close");
  c.print("Content-Length: ");
  c.println(body.length());
  c.println();
  c.print(body);
  c.stop();
}

void handleHttp() {

  WiFiClient c = server.available();

  if (!c) return;

  String req;
  req.reserve(512);

  uint32_t start = millis();

  while (c.connected() &&
         millis()-start<1200 &&
         req.length()<2048) {

    if (c.available()) {
      req+=(char)c.read();

      if (req.endsWith("\r\n\r\n")) {
        break;
      }
    } else {
      delay(1);
    }
  }

  if (!req.endsWith("\r\n\r\n")) {
    c.stop();
    return;
  }

  int end = req.indexOf(' ',4);

  String path = end>0?
                req.substring(4,end):"";

  if (req.startsWith("GET ") && path=="/") {

    httpReply(c,200,
      "Smart Invernadero R4 - servidor activo. Usa la app y su clave.");

    return;
  }

  if (!req.startsWith("GET ") ||
      !path.startsWith("/datos?n=")) {

    httpReply(c,404,
      "Usa la aplicacion Smart Invernadero v3");

    return;
  }

  int split = path.indexOf("&s=");

  if (split<0) {
    httpReply(c,403,"DENIED");
    return;
  }

  String n = path.substring(9,split);
  String s = path.substring(split+3);

  if (!authenticated(n,s)) {
    httpReply(c,403,"DENIED");
    return;
  }

  httpReply(c,200,response(n));
}
void maintainWifi() {

  if (WiFi.status()==WL_CONNECTED) {

    if (!listening) {

      server.begin();
      listening=true;

      Serial.print("Servidor listo: http://");
      Serial.print(WiFi.localIP());
      Serial.println(":8080/");
    }

    return;
  }

  listening=false;

  if (!attempted ||
      millis()-lastConnect>=15000) {

    attempted=true;

    Serial.println("Intentando WiFi...");

    WiFi.begin(ssid,pass);

    lastConnect=millis();
  }
}
void setup() {

  Serial.begin(9600);
  delay(2500);

  dht.begin();

  randomSeed(
    (unsigned long)analogRead(A0)^micros()
  );

  snprintf(
    bootId,
    sizeof(bootId),
    "%08lx%08lx",
    (unsigned long)random(2147483647L),
    (unsigned long)random(2147483647L)
  );

  Serial.println("Smart Invernadero v3");

  lastRead=millis();

  measure();
}
void loop() {

  if (millis()-lastRead>=2000) {
    lastRead=millis();
    measure();
  }

  handleSerial();

  maintainWifi();

  if (listening) {
    handleHttp();
  }
}
