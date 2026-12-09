//
// Created by Ivan on 01.12.2026.
//

#ifndef PIXELESP32_FILEMANAGER_H
#define PIXELESP32_FILEMANAGER_H

#include <LittleFS.h>

#include <ArduinoJson.h>
#include <map>

#include "WiFiClient.h"

#include <variant>

class FileManager {
    static constexpr size_t LED_COUNT = 256;
    static constexpr size_t FRAME_SIZE = LED_COUNT * 3;
    static constexpr size_t ANIM_FRAME_SIZE = FRAME_SIZE + 2;
    static constexpr size_t BUFFER_SIZE = 30;
    static constexpr size_t BUFFER_FULL_SIZE = ANIM_FRAME_SIZE * BUFFER_SIZE;

    static constexpr size_t MIN_DELAY_TIME = 50;

    static uint8_t frame[FRAME_SIZE];
    static uint8_t buffer[BUFFER_SIZE][ANIM_FRAME_SIZE];

    static size_t curFrameInBuffer;
    static size_t framesInBuffer;

    static constexpr char* CONFIG_FILE_PATH = "/config.json";

    static constexpr char* IMAGE_FOLDER_PATH = "/images";
    static constexpr char* ANIM_FOLDER_PATH = "/animations";

    static String curType;
    static String curPath;

    static JsonDocument doc;

    static File animFile;

    static bool animPlaying;
    static uint16_t delayMillis;
    static uint32_t lastFrameTime;

    static void sendNameAndSize(const JsonArray &files, const String &type);
public:
    using ConfigValue = std::variant<String, int, float, bool>;
    using ConfigMap = std::map<String, ConfigValue>;

    static bool setup();
    static void saveConfig(const ConfigMap& newValues);
    static bool loadConfig(JsonDocument& loadedDoc);
    static bool fillBuffer();
    static bool openAnimation(const String &path);
    static uint8_t *playAnim();
    static bool readPath(WiFiClient &client, String &path, bool addExtension);
    static uint8_t *imageUpload(WiFiClient &client, bool save);
    static uint8_t *imageLoad(const String &path);
    static void animationUpload(WiFiClient &client);
    static bool deleteFile(const String &path, uint8_t fileType);
    static void sendFilesNameAndSize(WiFiClient &client);
    static bool sendFileData(WiFiClient &client, const String &path, uint8_t fileType);
};

#endif //PIXELESP32_FILEMANAGER_H
