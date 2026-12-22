#include <main.h>

#include <Arduino.h>
#include <FastLED.h>

#include <BLEManager.h>
#include <WifiManager.h>
#include <TcpManager.h>
#include <FileManager.h>

constexpr int LED_PIN = 4;
static constexpr size_t MATRIX_WIDTH = 16;
constexpr size_t LED_COUNT = MATRIX_WIDTH * MATRIX_WIDTH;
static CRGB leds[LED_COUNT];

static BLEManager bleManager;
static TcpManager tcpManager(5000);
static WifiManager wifiManager(bleManager, tcpManager);

static uint8_t brightnessSaved = 50;
static uint8_t newBrightness = brightnessSaved;
static uint32_t brightnessLastUpdated;

static void showFrame(const uint8_t* data) {
    if (data == nullptr) return;

    for (size_t i = 0; i < LED_COUNT; ++i) {
        const uint8_t y = i / MATRIX_WIDTH;
        const uint8_t x = i % MATRIX_WIDTH;

        const uint16_t physicalIndex = y % 2 == 1 ? i : (y + 1) * MATRIX_WIDTH - 1 - x;

        leds[physicalIndex] = CRGB(data[i * 3], data[i * 3 + 1], data[i * 3 + 2]);
    }

    FastLED.show();
}

void setup() {
    Serial.begin(115200);

    Serial.printf(
        "Reset reason: %d\n",
        esp_reset_reason()
    );

    FastLED.addLeds<WS2812B, LED_PIN, GRB>(leds, LED_COUNT);
    FastLED.setBrightness(brightnessSaved);
    FastLED.setDither(1);
    FastLED.clear();

    if (!FileManager::setup()) {
        Serial.println("LittleFS mount failed");
        return;
    }

    bleManager.setup();
    bleManager.setOnDataReceived([](const String& data) {
        wifiManager.onDataReceived(data);
    });

    wifiManager.setOnWifiConnected([](const String& ssid, const String& password) {
        const FileManager::ConfigMap values = {
            {"ssid", ssid},
            {"password", password}
        };
        FileManager::saveConfig(values);
    });

    Serial.println("Checking config");
    JsonDocument doc;
    if (FileManager::loadConfig(doc)) {
        Serial.print("SSID: ");
        Serial.println(doc["ssid"] | "");

        Serial.print("Password: ");
        Serial.println(doc["password"] | "");

        Serial.print("Brightness: ");
        Serial.println(doc["brightness"] | -1);

        Serial.print("Type: ");
        Serial.println(doc["type"] | "");

        Serial.print("File Path: ");
        Serial.println(doc["path"] | "");

        wifiManager.setup(doc["ssid"] | "", doc["password"] | "");

        brightnessSaved = doc["brightness"] | 50;
        FastLED.setBrightness(brightnessSaved);

        String type = doc["type"] | "";
        const String path = doc["path"] | "";
        if (!path.isEmpty()) {
            if (type == "image") {
                const uint8_t* image = FileManager::imageLoad(path);
                showFrame(image);
            } else if (type == "anim") {
                FileManager::openAnimation(path);
            }
        }
    }
    FastLED.show();
}

static void handleClient() {
    if (!tcpManager.checkClientAndReconnect()) return;

     WiFiClient client = tcpManager.getClient();
    if (client.available() < 1) return;

    // Protocol: type (1 byte) + data

    uint8_t type;

    if (client.readBytes(&type, 1) != 1) {
        client.stop();
        return;
    }

    switch (type) {
        case 0: {
            // One frame without saving: type + frame (256 * 3 bytes)
            const uint8_t* frame = FileManager::imageUpload(client, false);
            showFrame(frame);
            break;
        }
        case 1: {
            // One frame with saving: type + name length (2 bytes) + name (name lengths bytes) + frame (256 * 3 bytes)
            const uint8_t* frame = FileManager::imageUpload(client, true);
            showFrame(frame);
            break;
        }
        case 2: {
            // Animation (multiple frames): type + name length (2 bytes) + name (name lengths bytes)
            // + frames count (1 byte) + delay between frames in ms (2 bytes)
            // + frames (frame count * 256 * 3 bytes)
            FileManager::animationUpload(client);
            break;
        }
        case 3: {
            // Brightness: type + value (1 byte)
            if (client.readBytes(&newBrightness, 1) != 1) {
                client.stop();
                return;
            }

            FastLED.setBrightness(newBrightness);
            FastLED.show();

            brightnessLastUpdated = millis();
            break;
        }
        case 4: {
            // Get files name and size: type
            FileManager::sendFilesNameAndSize(client);
            break;
        }
        case 5: {
            break;
        }
        case 6: {
            // Operate saved file: type + operation type (1 byte) + fileType (1 byte) + name length (2 bytes) + name (name lengths bytes)
            uint8_t operationType;
            if (client.readBytes(&operationType, 1) != 1) {
                client.stop();
                return;
            }

            uint8_t fileType;
            if (client.readBytes(&fileType, 1) != 1) {
                client.stop();
                return;
            }

            String path;
            if (!FileManager::readPath(client, path, false)) {
                client.stop();
                return;
            }

            switch (operationType) {
                case 0: {
                    if (fileType == 0) {
                        // Image
                        const uint8_t* image = FileManager::imageLoad(path);
                        showFrame(image);
                    } else if (fileType == 1) {
                        // Animation
                        FileManager::openAnimation(path);
                    }
                    break;
                }
                case 1: {
                    if (FileManager::deleteFile(path, fileType)) {
                        FastLED.clear();
                    }
                    break;
                }
                case 2: {
                    if (!FileManager::sendFileData(client, path, fileType)) {
                        client.stop();
                    }
                    break;
                }
                default: {
                    Serial.println("Unknown operation type");
                    break;
                }
            }
            break;
        }
        default:
            Serial.println("Unknown packet type");
            client.stop();
            break;
    }
}

void loop() {
    wifiManager.update();

    const uint32_t now = millis();
    if (now - brightnessLastUpdated >= 2000 && newBrightness != brightnessSaved) {
        FileManager::saveConfig({{"brightness", newBrightness}});
        brightnessSaved = newBrightness;
        brightnessLastUpdated = now;
    }

    if (wifiManager.isConnected()) {
        handleClient();
    }

    const uint8_t* curFrame = FileManager::playAnim();
    showFrame(curFrame);
}
