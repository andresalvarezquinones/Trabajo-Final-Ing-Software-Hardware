#include <Arduino.h>

// ── Pin definitions ──
// PIR Infrared Sensor (HC-SR501)
#define IR_PIN 38

// ── State ──
bool lastState = LOW;
bool stableState = LOW;
bool lastReading = LOW;
unsigned long lastDebounceAt = 0;
unsigned long lastPrint = 0;
unsigned long triggerCount = 0;
unsigned long lastTriggerPrint = 0;

// Debounce time
const unsigned long DEBOUNCE_MS = 500;

void setup()
{
    Serial.begin(115200);
    while (!Serial && millis() < 3000);

    Serial.println("\n========================================");
    Serial.println("  HARDWARE TEST - PIR Infrared Sensor");
    Serial.println("========================================");
    Serial.println("GPIO: 38");
    Serial.println("Debounce: 500ms");
    Serial.println("\nIMPORTANT: Wait 60-120 seconds for PIR");
    Serial.println("warm-up before testing.");
    Serial.println("========================================\n");

    // Initialize sensor pin
    pinMode(IR_PIN, INPUT);

    // Read initial state
    lastReading = digitalRead(IR_PIN);
    stableState = lastReading;
    lastDebounceAt = millis();

    Serial.print("[INIT] Initial state: ");
    Serial.println(stableState == HIGH ? "HIGH (DETECTED)" : "LOW (CLEAR)");
    Serial.println("[INIT] Waiting 60s for warm-up...\n");

    // Wait for warm-up (60 seconds)
    unsigned long warmUpStart = millis();
    while (millis() - warmUpStart < 60000)
    {
        if (millis() - lastPrint >= 5000)
        {
            lastPrint = millis();
            unsigned long elapsed = (millis() - warmUpStart) / 1000;
            Serial.print("[WARMUP] ");
            Serial.print(elapsed);
            Serial.println("s / 60s");
        }
    }

    Serial.println("\n[INIT] Warm-up complete!");
    Serial.println("[INIT] Ready for testing.\n");
    Serial.println("Instructions:");
    Serial.println("- Move in front of sensor: should print DETECTED");
    Serial.println("- Stay still: should print CLEAR after ~5s");
    Serial.println("- Move again: should print second DETECTED");
    Serial.println("========================================\n");
}

void loop()
{
    bool reading = digitalRead(IR_PIN);

    // Debounce logic
    if (reading != lastReading)
    {
        lastReading = reading;
        lastDebounceAt = millis();
    }

    if (reading != stableState && (millis() - lastDebounceAt) >= DEBOUNCE_MS)
    {
        bool wasLow = stableState == LOW;
        stableState = reading;

        if (stableState == HIGH)
        {
            Serial.println("[PIR] === DETECTED ===");
            triggerCount++;
        }
        else
        {
            Serial.println("[PIR] --- CLEAR ---");
        }
    }

    // Print trigger count every 5 seconds
    if (millis() - lastTriggerPrint >= 5000)
    {
        lastTriggerPrint = millis();
        Serial.print("[STATS] Total triggers: ");
        Serial.print(triggerCount);
        Serial.print(" | Current: ");
        Serial.println(stableState == HIGH ? "DETECTED" : "CLEAR");
    }

    delay(100);
}
