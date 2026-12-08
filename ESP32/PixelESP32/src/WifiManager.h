//
// Created by Ivan on 11.11.2026.
//

#ifndef PIXELESP32_WIFIMANAGER_H
#define PIXELESP32_WIFIMANAGER_H

#include "BLEManager.h"
#include "TcpManager.h"


class WifiManager {
public:
    WifiManager(BLEManager& bleManager, TcpManager& tcpManager)
        : bleManager(bleManager), tcpManager(tcpManager) {}

    using OnWifiConnected = std::function<void(const String&, const String&)>;
    void setOnWifiConnected(const OnWifiConnected&);

    void setup(const String& ssid, const String& password);
    void update();
    void onDataReceived(const String& data);

    [[nodiscard]] bool isConnected() const;
private:
    BLEManager& bleManager;
    TcpManager& tcpManager;

    String ssid;
    String password;

    bool wifiRequesting = false;
    bool wifiConnecting = false;
    uint32_t wifiConnectStarted = 0;
    bool wifiConnected = false;
    bool wifiWasConnected = false;

    OnWifiConnected onWifiConnected;

    void startConnection();
    void connecting();
};


#endif //PIXELESP32_WIFIMANAGER_H
