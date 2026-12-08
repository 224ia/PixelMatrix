#ifndef PIXELESP32_BLEMANAGER_H
#define PIXELESP32_BLEMANAGER_H

#include <functional>

#include "WString.h"

class BLEManager {
public:
    using OnDataReceived = std::function<void(const String&)>;

    void setup();

    static void sendStatus(const String& message);

    void setOnDataReceived(const OnDataReceived &callback);
    void handleReceivedData(const String& data) const;
private:
    OnDataReceived onDataReceived;
};

#endif