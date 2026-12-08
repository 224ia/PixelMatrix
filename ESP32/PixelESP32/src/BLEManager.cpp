//
// Created by Ivan on 07.11.2026.
//

#include "BLEManager.h"

#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLE2902.h>

constexpr char* SERVICE_UUID = "12345678-1234-1234-1234-123456789000";
constexpr char* CONFIG_UUID = "12345678-1234-1234-1234-123456789001";
constexpr char* STATUS_UUID = "12345678-1234-1234-1234-123456789002";

static BLECharacteristic* statusCharacteristic;

void BLEManager::setOnDataReceived(const OnDataReceived &callback) {
    onDataReceived = callback;
}

class ServerCallbacks : public BLEServerCallbacks {
    void onDisconnect(BLEServer *pServer) override {
        BLEDevice::startAdvertising();
    }
};

class ConfigCallbacks : public BLECharacteristicCallbacks {
    BLEManager& manager;
public:
    explicit ConfigCallbacks(BLEManager& manager) : manager(manager) {}

    void onWrite(BLECharacteristic* characteristic) override {
        const String value = characteristic->getValue();
        manager.handleReceivedData(value);
    }
};

void BLEManager::setup() {
    BLEDevice::init("PixelMatrix");
    BLEDevice::setMTU(100);

    BLEServer* server = BLEDevice::createServer();
    server->setCallbacks(new ServerCallbacks());

    BLEService* service = server->createService(SERVICE_UUID);

    BLECharacteristic* configCharacteristic = service->createCharacteristic(
            CONFIG_UUID,
            BLECharacteristic::PROPERTY_WRITE
        );
    configCharacteristic->setCallbacks(new ConfigCallbacks(*this));

    statusCharacteristic =
        service->createCharacteristic(
            STATUS_UUID,
            BLECharacteristic::PROPERTY_READ |
            BLECharacteristic::PROPERTY_NOTIFY
        );

    statusCharacteristic->addDescriptor(new BLE2902());
    statusCharacteristic->setValue("READY");

    service->start();

    BLEAdvertising* advertising = BLEDevice::getAdvertising();

    advertising->addServiceUUID(SERVICE_UUID);
    advertising->start();

    Serial.println("Bluetooth started");
}

void BLEManager::sendStatus(const String& message) {
    statusCharacteristic->setValue(message);
    statusCharacteristic->notify();
}

void BLEManager::handleReceivedData(const String& data) const {
    if (onDataReceived) {
        onDataReceived(data);
    }
}
