#include "BluetoothSerial.h"

BluetoothSerial SerialBT;

// Pin output
#define LED1 23
#define LED2 22
#define LED3 21
#define RELAY1 19
#define RELAY2 18

String input = "";

void setDevice(String device, bool state) {
  int value = state ? HIGH : LOW;
  if (device == "LED1") digitalWrite(LED1, value);
  else if (device == "LED2") digitalWrite(LED2, value);
  else if (device == "LED3") digitalWrite(LED3, value);
  else if (device == "RELAY1") digitalWrite(RELAY1, value);
  else if (device == "RELAY2") digitalWrite(RELAY2, value);
  else {
    SerialBT.println("ERROR:UNKNOWN_DEVICE");
    return;
  }
  SerialBT.println(
    device + String(state ? ":ON" : ":OFF")
  );
}

void processCommand(String cmd) {
  cmd.trim();
  cmd.toUpperCase();

  if (cmd == "PING") {
    SerialBT.println("PONG");
    return;
  }
  if (cmd == "STATUS") {
    SerialBT.println("Zer0-Voice:READY");
    return;
  }

  // Format: LED1:ON
  int separator = cmd.indexOf(':');
  if (separator < 0) {
    SerialBT.println("ERROR:INVALID_COMMAND");
    return;
  }

  String device = cmd.substring(0, separator);
  String action = cmd.substring(separator + 1);

  if (action == "ON") {
    setDevice(device, true);
  }
  else if (action == "OFF") {
    setDevice(device, false);
  }
  else {
    SerialBT.println("ERROR:INVALID_ACTION");
  }
}

void setup() {
  Serial.begin(115200);
  pinMode(LED1, OUTPUT);
  pinMode(LED2, OUTPUT);
  pinMode(LED3, OUTPUT);
  pinMode(RELAY1, OUTPUT);
  pinMode(RELAY2, OUTPUT);

  digitalWrite(LED1, LOW);
  digitalWrite(LED2, LOW);
  digitalWrite(LED3, LOW);
  digitalWrite(RELAY1, LOW);
  digitalWrite(RELAY2, LOW);

  SerialBT.begin("Zer0-Voice");
  Serial.println("Zer0 Smart Voice Ready");
  Serial.println("Bluetooth: Zer0-Voice");
}

void loop() {
  while (SerialBT.available()) {
    char c = SerialBT.read();
    if (c == '\n') {
      processCommand(input);
      input = "";
    }
    else if (c != '\r') {
      if (input.length() < 80) {
        input += c;
      } else {
        input = "";
        SerialBT.println("ERROR:COMMAND_TOO_LONG");
      }
    }
  }
}
