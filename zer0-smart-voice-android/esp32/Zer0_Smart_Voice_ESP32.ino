#include "BluetoothSerial.h"

#if !defined(CONFIG_BT_ENABLED) || !defined(CONFIG_BLUEDROID_ENABLED)
#error Bluetooth is not enabled! Please run `make menuconfig` to enable it.
#endif

BluetoothSerial SerialBT;

// ============================================================
// 1. PEMETAAN PIN GPIO (LED, RELAY & BUZZER PWM)
// ============================================================
#define BT_DEVICE_NAME    "Zer0-Voice"
#define LED1_PIN          23
#define LED2_PIN          22
#define LED3_PIN          21
#define RELAY1_PIN        19
#define RELAY2_PIN        18
#define BUZZER_PIN        25
#define BUZZER_PWM_CH     0
#define BUZZER_PWM_RES    8

struct DeviceGpioMap {
  const char* key;
  uint8_t pin;
  bool isRelay;
};

const DeviceGpioMap DEVICE_MAP[] = {
  { "LED1",   LED1_PIN,   false },
  { "LED2",   LED2_PIN,   false },
  { "LED3",   LED3_PIN,   false },
  { "RELAY1", RELAY1_PIN, true  },
  { "RELAY2", RELAY2_PIN, true  }
};
const size_t DEVICE_COUNT = sizeof(DEVICE_MAP) / sizeof(DEVICE_MAP[0]);

// ============================================================
// 2. PEMAIN MELODI BUZZER PWM (ESP32 LEDC) + BEAT LED
// ============================================================
#define NOTE_REST 0
#define NOTE_C5   523
#define NOTE_D5   587
#define NOTE_E5   659
#define NOTE_F5   698
#define NOTE_G5   784

bool christmasPlaying = false;
int christmasNoteIndex = 0;
unsigned long christmasStepStartMs = 0;
bool christmasNoteActive = false;

const int CHRISTMAS_MELODY[] = {
  NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_G5, NOTE_C5, NOTE_D5, NOTE_E5,
  NOTE_F5, NOTE_F5, NOTE_F5, NOTE_F5,
  NOTE_F5, NOTE_E5, NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_D5, NOTE_D5, NOTE_E5, NOTE_D5, NOTE_G5,
  NOTE_REST
};

const int CHRISTMAS_DURATIONS_MS[] = {
  240, 240, 480,
  240, 240, 480,
  240, 240, 320, 160, 640,
  240, 240, 320, 160,
  240, 240, 240, 120, 120,
  240, 240, 240, 240, 480, 560,
  450
};

// Bitmask beat LED: bit 0 = LED1, bit 1 = LED2, bit 2 = LED3
const uint8_t CHRISTMAS_LED_BEAT[] = {
  0b001, 0b010, 0b111,
  0b100, 0b010, 0b111,
  0b001, 0b011, 0b110, 0b101, 0b111,
  0b010, 0b100, 0b001, 0b011,
  0b110, 0b101, 0b010, 0b001, 0b100,
  0b011, 0b110, 0b101, 0b010, 0b100, 0b111,
  0b000
};

const int CHRISTMAS_TOTAL_NOTES = sizeof(CHRISTMAS_MELODY) / sizeof(CHRISTMAS_MELODY[0]);

void initBuzzerPwm() {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcAttach(BUZZER_PIN, 2000, BUZZER_PWM_RES);
  ledcWriteTone(BUZZER_PIN, 0);
#else
  ledcSetup(BUZZER_PWM_CH, 2000, BUZZER_PWM_RES);
  ledcAttachPin(BUZZER_PIN, BUZZER_PWM_CH);
  ledcWriteTone(BUZZER_PWM_CH, 0);
#endif
}

void playBuzzerPwmTone(int freqHz) {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWriteTone(BUZZER_PIN, (uint32_t)freqHz);
#else
  ledcWriteTone(BUZZER_PWM_CH, (double)freqHz);
#endif
}

void stopBuzzerPwm() {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWriteTone(BUZZER_PIN, 0);
  ledcWrite(BUZZER_PIN, 0);
#else
  ledcWriteTone(BUZZER_PWM_CH, 0);
  ledcWrite(BUZZER_PWM_CH, 0);
#endif
}

void applyChristmasLedBeat(uint8_t mask) {
  digitalWrite(LED1_PIN, (mask & 0b001) ? HIGH : LOW);
  digitalWrite(LED2_PIN, (mask & 0b010) ? HIGH : LOW);
  digitalWrite(LED3_PIN, (mask & 0b100) ? HIGH : LOW);
}

void startChristmasTheme() {
  christmasPlaying = true;
  christmasNoteIndex = 0;
  christmasNoteActive = false;
  christmasStepStartMs = millis();
  SerialBT.println("CHRISTMAS:ON");
}

void stopChristmasTheme() {
  christmasPlaying = false;
  christmasNoteActive = false;
  stopBuzzerPwm();
  applyChristmasLedBeat(0);
  SerialBT.println("CHRISTMAS:OFF");
}

void updateChristmasPwmPlayer() {
  if (!christmasPlaying) return;

  unsigned long now = millis();
  int noteHz = CHRISTMAS_MELODY[christmasNoteIndex];
  int durationMs = CHRISTMAS_DURATIONS_MS[christmasNoteIndex];
  const int gapMs = 55;

  if (!christmasNoteActive) {
    christmasNoteActive = true;
    christmasStepStartMs = now;
    if (noteHz > 0) {
      playBuzzerPwmTone(noteHz);
    } else {
      stopBuzzerPwm();
    }
    applyChristmasLedBeat(CHRISTMAS_LED_BEAT[christmasNoteIndex]);
  } else if (now - christmasStepStartMs >= (unsigned long)durationMs) {
    stopBuzzerPwm();
    applyChristmasLedBeat(0);
    if (now - christmasStepStartMs >= (unsigned long)(durationMs + gapMs)) {
      christmasNoteActive = false;
      christmasNoteIndex = (christmasNoteIndex + 1) % CHRISTMAS_TOTAL_NOTES;
    }
  }
}

// ============================================================
// 3. PENGENDALI SERIAL BLUETOOTH & KAWALAN GPIO
// ============================================================
String btRxBuffer = "";

void setDeviceState(const String& device, bool state) {
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    if (device == DEVICE_MAP[i].key) {
      digitalWrite(DEVICE_MAP[i].pin, state ? HIGH : LOW);
      SerialBT.println(device + String(state ? ":ON" : ":OFF"));
      return;
    }
  }
  SerialBT.println("ERROR:UNKNOWN_DEVICE");
}

void setAllDevices(bool state) {
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    digitalWrite(DEVICE_MAP[i].pin, state ? HIGH : LOW);
    SerialBT.println(String(DEVICE_MAP[i].key) + String(state ? ":ON" : ":OFF"));
  }
}

void processBluetoothCommand(String cmd) {
  cmd.trim();
  cmd.toUpperCase();
  if (cmd.isEmpty()) return;

  if (cmd == "PING") {
    SerialBT.println("PONG");
    return;
  }
  if (cmd == "STATUS") {
    SerialBT.println("Zer0-Voice:READY");
    return;
  }
  if (cmd == "CHRISTMAS:ON") {
    startChristmasTheme();
    return;
  }
  if (cmd == "CHRISTMAS:OFF") {
    stopChristmasTheme();
    return;
  }

  int separator = cmd.indexOf(':');
  if (separator < 0) {
    SerialBT.println("ERROR:INVALID_COMMAND");
    return;
  }

  String device = cmd.substring(0, separator);
  String action = cmd.substring(separator + 1);
  if (action != "ON" && action != "OFF") {
    SerialBT.println("ERROR:INVALID_ACTION");
    return;
  }

  bool turnOn = (action == "ON");
  if (device == "ALL") {
    setAllDevices(turnOn);
  } else {
    setDeviceState(device, turnOn);
  }
}

void handleBluetoothSerial() {
  while (SerialBT.available()) {
    char c = (char)SerialBT.read();
    if (c == '\n') {
      processBluetoothCommand(btRxBuffer);
      btRxBuffer = "";
    } else if (c != '\r') {
      if (btRxBuffer.length() < 80) {
        btRxBuffer += c;
      } else {
        btRxBuffer = "";
        SerialBT.println("ERROR:COMMAND_TOO_LONG");
      }
    }
  }
}

void setup() {
  Serial.begin(115200);

  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    pinMode(DEVICE_MAP[i].pin, OUTPUT);
    digitalWrite(DEVICE_MAP[i].pin, LOW);
  }

  initBuzzerPwm();

  SerialBT.begin(BT_DEVICE_NAME);
  Serial.println("Zer0 Smart Voice Ready");
  Serial.print("Bluetooth Classic SPP: ");
  Serial.println(BT_DEVICE_NAME);
}

void loop() {
  handleBluetoothSerial();
  updateChristmasPwmPlayer();
}
