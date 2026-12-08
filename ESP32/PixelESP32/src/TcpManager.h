//
// Created by Ivan on 11.11.2026.
//

#ifndef PIXELESP32_TCPMANAGER_H
#define PIXELESP32_TCPMANAGER_H

#include <WiFi.h>

class TcpManager {
private:
    WiFiServer server;
    WiFiClient client;
public:
    explicit TcpManager(int port) : server(port) {}

    bool checkClientAndReconnect();
    WiFiClient& getClient();
    void beginServer();
};


#endif //PIXELESP32_TCPMANAGER_H
