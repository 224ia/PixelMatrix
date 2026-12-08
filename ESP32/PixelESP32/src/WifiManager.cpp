#include <WiFi.h>

#include "WifiManager.h"

void WifiManager::setup(const String& ssid, const String& password) {
    WiFi.setAutoReconnect(false);
    if (!ssid.isEmpty() && !password.isEmpty()) {
        this->ssid = ssid;
        this->password = password;
        startConnection();
    }
}

void WifiManager::update() {
    if (wifiRequesting) startConnection();
    if (wifiConnecting) connecting();
}

void WifiManager::setOnWifiConnected(const OnWifiConnected& callback) {
    onWifiConnected = callback;
}

void WifiManager::onDataReceived(const String &data) {
    Serial.println("Received data: " + data);

    const int dividerIndex = data.indexOf('\n');
    ssid = data.substring(0, dividerIndex);
    password = data.substring(dividerIndex + 1);

    if (wifiConnecting) {
        WiFi.disconnect(false, false);
        wifiConnecting = false;
    }

    wifiRequesting = true;
}

bool WifiManager::isConnected() const {
    return wifiConnected;
}

void WifiManager::startConnection() {
    wifiRequesting = false;
    wifiConnected = false;

    Serial.println("Connecting to: \nSSID: " + ssid + "\nPassword: " + password);
    WiFi.mode(WIFI_STA);
    WiFi.begin(ssid, password);

    wifiConnecting = true;
    wifiConnectStarted = millis();
}

void WifiManager::connecting() {
    switch (WiFi.status()) {
        case WL_CONNECTED: {
            Serial.println(WiFi.localIP());

            tcpManager.beginServer();

            if (onWifiConnected) onWifiConnected(ssid, password);

            bleManager.sendStatus("CONNECTED: " + WiFi.localIP().toString());

            wifiConnecting = false;
            wifiConnected = true;
            wifiWasConnected = true;
            break;
        }
        case WL_CONNECT_FAILED: {
            Serial.println("Connection failed");
            bleManager.sendStatus("FAILED");
            WiFi.disconnect(false, false);
            wifiConnecting = false;
            break;
        }
        case WL_NO_SSID_AVAIL: {
            Serial.println("SSID wasn't found");
            bleManager.sendStatus("NOT_FOUND");
            WiFi.disconnect(false, false);
            wifiConnecting = false;
            break;
        }
        case WL_DISCONNECTED: {
            if (wifiWasConnected) {
                Serial.print("Wifi disconnected");
                bleManager.sendStatus("FAILED");
                WiFi.disconnect(false, false);
                wifiConnecting = false;
                wifiWasConnected = false;
            }
            break;
        }
        default: {
            if (millis() - wifiConnectStarted >= 15000) {
                Serial.println("Connection timeout");
                bleManager.sendStatus("FAILED");
                WiFi.disconnect(false, false);
                wifiConnecting = false;
            }
            break;
        }
    }
}
