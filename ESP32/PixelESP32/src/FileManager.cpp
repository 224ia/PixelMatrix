//
// Created by Ivan on 01.12.2026.
//

#include "FileManager.h"

#include "WiFiClient.h"

#include <span>

uint8_t FileManager::frame[FRAME_SIZE];
uint8_t FileManager::buffer[BUFFER_SIZE][ANIM_FRAME_SIZE];

size_t FileManager::curFrameInBuffer = 0;
size_t FileManager::framesInBuffer = 0;

String FileManager::curType = "";
String FileManager::curPath = "";

JsonDocument FileManager::doc;

File FileManager::animFile;

bool FileManager::animPlaying = false;
uint16_t FileManager::delayMillis = 0;
uint32_t FileManager::lastFrameTime = 0;

bool FileManager::setup() {
    if (!LittleFS.begin()) return false;

    if (!LittleFS.exists(IMAGE_FOLDER_PATH)) {
        if (!LittleFS.mkdir(IMAGE_FOLDER_PATH)) return false;
    }
    if (!LittleFS.exists(ANIM_FOLDER_PATH)) {
        if (!LittleFS.mkdir(ANIM_FOLDER_PATH)) return false;
    }

    return true;
}

void FileManager::saveConfig(const ConfigMap& newValues) {
    for (const auto& [key, value] : newValues) {
        std::visit([&](const auto& v) {
            doc[key] = v;
        }, value);
    }

    File configFile = LittleFS.open(CONFIG_FILE_PATH, "w");

    if (!configFile) {
        Serial.println("Cannot open config file");
        return;
    }

    serializeJsonPretty(doc, configFile);
    Serial.println("Config has been saved");
    configFile.close();
}

bool FileManager::loadConfig(JsonDocument& loadedDoc) {
    File configFile = LittleFS.open(CONFIG_FILE_PATH, "r");
    if (!configFile) return false;

    const DeserializationError error = deserializeJson(doc, configFile);
    configFile.close();

    if (error) {
        Serial.println("Config deserialization failed");
        return false;
    }

    Serial.println("Config has been loaded");

    loadedDoc = doc;

    curType = doc["type"] | "";
    curPath = doc["path"] | "";

    return true;
}

bool FileManager::fillBuffer() {
    if (!animFile) return false;

    size_t bytesRead = animFile.read(&buffer[0][0], BUFFER_FULL_SIZE);

    if (bytesRead == 0) {
        animFile.seek(0, SeekSet);
        bytesRead = animFile.read(&buffer[0][0], BUFFER_FULL_SIZE);
    }

    if (bytesRead == 0 || bytesRead % ANIM_FRAME_SIZE != 0) {
        Serial.println("Invalid animation data");
        framesInBuffer = 0;
        return false;
    }

    framesInBuffer = bytesRead / ANIM_FRAME_SIZE;
    curFrameInBuffer = 0;

    return true;
}

bool FileManager::openAnimation(const String& path) {
    if (animFile) {
        animFile.close();
    }

    animFile = LittleFS.open(ANIM_FOLDER_PATH + path, "r");

    if (!animFile) {
        Serial.print("Cannot open animation: ");
        Serial.println(path);
        return false;
    }

    if (animFile.size() == 0 || animFile.size() % ANIM_FRAME_SIZE != 0) {
        Serial.print("Invalid animation file: ");
        Serial.println(animFile.size());
        animFile.close();
        return false;
    }

    if (!fillBuffer()) {
        animFile.close();
        return false;
    }

    animPlaying = true;
    lastFrameTime = millis();

    const ConfigMap values = {
        {"type", "anim"},
        {"path", path}
    };
    curType = "anim";
    curPath = path;
    saveConfig(values);

    return true;
}

uint8_t *FileManager::playAnim() {
    if (!animPlaying) return nullptr;
    if (delayMillis == 0) delayMillis = MIN_DELAY_TIME;

    const uint32_t now = millis();
    if (now - lastFrameTime < delayMillis) {
        return nullptr;
    }

    delayMillis = 0;
    lastFrameTime = now;

    if (curFrameInBuffer >= framesInBuffer) {
        if (!fillBuffer()) {
            animPlaying = false;
            animFile.close();
            return nullptr;
        }
    }

    uint8_t* curFrame = buffer[curFrameInBuffer++];

    delayMillis = (curFrame[0] << 8) | curFrame[1];

    uint8_t* framePixels = curFrame + 2;
    return framePixels;
}

bool FileManager::readPath(WiFiClient &client, String &path, const bool addExtension) {
    uint8_t nameLenBytes[2];
    if (client.readBytes(nameLenBytes, 2) != 2) {
        Serial.println("Incorrect name length data");
        client.stop();
        return false;
    }
    const uint16_t nameLen = (nameLenBytes[0] << 8) | nameLenBytes[1];
    if (nameLen == 0) {
        Serial.println("Name length must be positive");
        client.stop();
        return false;
    }

    std::vector<uint8_t> nameBytes(nameLen);
    if (client.readBytes(nameBytes.data(), nameLen) != nameLen) {
        Serial.println("Incorrect name data");
        client.stop();
        return false;
    }
    String name;
    name.reserve(nameLen);
    for (size_t i = 0; i < nameLen; i++) {
        name += static_cast<char>(nameBytes[i]);
    }

    if (!addExtension) {
        path = "/" + name;
    } else {
        path = "/" + name + ".bin";
    }

    return true;
}

uint8_t *FileManager::imageUpload(WiFiClient &client, const bool save) {
    String pathFromName;
    if (save) {
        if (!readPath(client, pathFromName, true)) return nullptr;
    }

    if (client.readBytes(frame, FRAME_SIZE) != FRAME_SIZE) {
        Serial.println("Incomplete frame");
        client.stop();
        return nullptr;
    }

    if (save) {
        const String pathStr = String(IMAGE_FOLDER_PATH) + pathFromName;
        const char* path = pathStr.c_str();
        if (LittleFS.exists(path)) {
            if (!LittleFS.remove(path)) {
                Serial.println("Failed to delete file");
                client.stop();
                return nullptr;
            }
        }
        Serial.print("Image path: ");
        Serial.println(path);

        File uploadFile = LittleFS.open(path, "w");
        if (!uploadFile) {
            Serial.println("Cannot create image file");
            client.stop();
            return nullptr;
        }

        bool success = true;
        if (uploadFile.write(frame, FRAME_SIZE) != FRAME_SIZE) {
            Serial.println("File write error");
            success = false;
        }

        uploadFile.close();

        if (!success) {
            LittleFS.remove(path);
            client.stop();
            return nullptr;
        }
    }

    animPlaying = false;
    if (animFile) {
        animFile.close();
    }

    return frame;
}

uint8_t* FileManager::imageLoad(const String& path) {
    const String fullPath = IMAGE_FOLDER_PATH + path;
    if (!LittleFS.exists(fullPath)) {
        Serial.println("No such file");
        return nullptr;
    }

    File file = LittleFS.open(fullPath, "r");
    if (!file) {
        Serial.println("Failed to open image file");
        return nullptr;
    }

    if (file.size() != FRAME_SIZE) {
        Serial.println("Incorrect file size");
        file.close();
        return nullptr;
    }

    const size_t bytesRead = file.read(frame, FRAME_SIZE);
    file.close();

    if (bytesRead != FRAME_SIZE) {
        Serial.println("Failed to read image data");
        return nullptr;
    }

    const ConfigMap values = {
        {"type", "image"},
        {"path", path}
    };
    curType = "image";
    curPath = path;
    saveConfig(values);

    animPlaying = false;
    if (animFile) {
        animFile.close();
    }

    return frame;
}

void FileManager::animationUpload(WiFiClient& client) {
    String pathFromName;
    if (!readPath(client, pathFromName, true)) return;

    uint8_t framesCount;
    if (client.readBytes(&framesCount, 1) != 1) {
        client.stop();
        return;
    }

    if (framesCount == 0) {
        client.stop();
        return;
    }

    animPlaying = false;

    if (animFile) animFile.close();

    const String pathStr = String(ANIM_FOLDER_PATH) + pathFromName;
    if (LittleFS.exists(pathStr)) {
        if (!LittleFS.remove(pathStr)) {
            Serial.println("Failed to delete file");
            client.stop();
            return;
        }
    }

    File uploadFile = LittleFS.open(pathStr, "w");
    if (!uploadFile) {
        Serial.println("Cannot create animation file");
        client.stop();
        return;
    }

    bool success = true;
    if (success) {
        for (int i = 0; i < framesCount; ++i) {
            uint8_t delayMillisBytes[2];
            if (client.readBytes(delayMillisBytes, 2) != 2) {
                Serial.println("Invalid delay time data");
                success = false;
                break;
            }
            const uint16_t delayMillisInFrame = (delayMillisBytes[0] << 8) | delayMillisBytes[1];
            if (delayMillisInFrame < MIN_DELAY_TIME) {
                Serial.print(F("Delay time is lower than minimum ("));
                Serial.print(MIN_DELAY_TIME);
                Serial.println(F(" ms)"));

                delayMillisBytes[0] = (MIN_DELAY_TIME >> 8) & 0xFF;
                delayMillisBytes[1] = MIN_DELAY_TIME & 0xFF;
            }
            if (uploadFile.write(delayMillisBytes, 2) != 2) {
                Serial.println("File write error");
                success = false;
                break;
            }

            if (client.readBytes(frame, FRAME_SIZE) != FRAME_SIZE) {
                Serial.println("Incomplete frame");
                success = false;
                break;
            }
            if (uploadFile.write(frame, FRAME_SIZE) != FRAME_SIZE) {
                Serial.println("File write error");
                success = false;
                break;
            }
        }
    }

    uploadFile.close();

    if (!success) {
        LittleFS.remove(pathStr);
        client.stop();
        return;
    }

    if (openAnimation(pathFromName)) {
        Serial.println("Animation loaded");
    }
}

bool FileManager::deleteFile(const String &path, const uint8_t fileType) {
    const String fullPath = (fileType == 0 ? IMAGE_FOLDER_PATH : ANIM_FOLDER_PATH) + path;
    if (!LittleFS.exists(fullPath)) return false;
    LittleFS.remove(fullPath);

    if (curPath.equals(path) &&
        ((curType.equals("image") && fileType == 0) || (curType.equals("anim") && fileType == 1))) {
        const ConfigMap values = {
            {"type", ""},
            {"path", ""}
        };
        curType = "";
        curPath = "";
        saveConfig(values);

        animPlaying = false;
        if (animFile) animFile.close();
        return true;
    }
    return false;
}

void FileManager::sendNameAndSize(const JsonArray& files, const String& type) {
    File root = LittleFS.open(
        type == "image" ? IMAGE_FOLDER_PATH : ANIM_FOLDER_PATH
    );

    if (!root || !root.isDirectory()) return;

    File file = root.openNextFile();

    while (file) {
        auto item = files.add<JsonObject>();
        Serial.println(file.name());

        item["type"] = type;
        item["name"] = file.name();
        item["size"] = file.size();

        file = root.openNextFile();
    }
}

void FileManager::sendFilesNameAndSize(WiFiClient& client) {
    JsonDocument fileDoc;
    const auto files = fileDoc["files"].to<JsonArray>();

    sendNameAndSize(files, "image");
    sendNameAndSize(files, "anim");

    String json;
    serializeJson(fileDoc, json);

    const uint32_t length = json.length();

    const uint8_t header[4] = {
        static_cast<uint8_t>(length >> 24),
        static_cast<uint8_t>(length >> 16),
        static_cast<uint8_t>(length >> 8),
        static_cast<uint8_t>(length)
    };

    constexpr uint8_t type = 0;
    if (client.write(&type, 1) != 1) return;

    if (client.write(header, sizeof(header)) != sizeof(header)) return;

    client.write(
        reinterpret_cast<const uint8_t*>(json.c_str()),
        length
    );
}

bool FileManager::sendFileData(WiFiClient &client, const String &path, const uint8_t fileType) {
    const String fullPath = (fileType == 0 ? IMAGE_FOLDER_PATH : ANIM_FOLDER_PATH) + path;
    if (!LittleFS.exists(fullPath)) {
        Serial.print("No such file: ");
        Serial.println(fullPath);
        return false;
    }

    File file = LittleFS.open(fullPath, "r");
    if (!file) {
        Serial.print("Failed to open file: ");
        Serial.println(fullPath);
        return false;
    }

    const uint32_t size = file.size();

    constexpr uint8_t type = 1;
    if (client.write(&type, 1) != 1) {
        Serial.println("Failed to send type data");
        file.close();
        return false;
    }

    const uint8_t sizeBytes[4] = {
        static_cast<uint8_t>(size >> 24),
        static_cast<uint8_t>(size >> 16),
        static_cast<uint8_t>(size >> 8),
        static_cast<uint8_t>(size)
    };
    if (client.write(sizeBytes, sizeof(sizeBytes)) != sizeof(sizeBytes)) {
        Serial.println("Failed to send size data");
        file.close();
        return false;
    }

    uint8_t buf[512];
    while (file.position() < size) {
        const size_t bytesRead = file.read(buf, sizeof(buf));
        if (bytesRead == 0) {
            Serial.println("Failed to read file");
            file.close();
            return false;
        }
        if (client.write(buf, bytesRead) != bytesRead) {
            Serial.println("Failed to send data");
            file.close();
            return false;
        }
    }

    file.close();
    return true;
}
