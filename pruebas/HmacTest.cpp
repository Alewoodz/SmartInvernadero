#include "../Arduino/Invernadero_R4_WiFi/Hmac256.h"
#include <cassert>
#include <cstdio>
int main(){char out[65];const char *msg="The quick brown fox jumps over the lazy dog";hmac256("key",msg,strlen(msg),out);assert(strcmp(out,"f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8")==0);puts("OK: HMAC-SHA256 vector conocido");}
