//
// Created by Ivan on 11.11.2026.
//

#include "TcpManager.h"

bool TcpManager::checkClientAndReconnect() {
    if (!client || !client.connected()) {
        client.stop();

        client = server.accept();

        if (client) {
            client.setTimeout(2000);
            Serial.println("Client connected");
        }

        return false;
    }
    return true;
}

WiFiClient &TcpManager::getClient() {
    return client;
}

void TcpManager::beginServer() {
    server.begin();
    server.setNoDelay(true);
}
