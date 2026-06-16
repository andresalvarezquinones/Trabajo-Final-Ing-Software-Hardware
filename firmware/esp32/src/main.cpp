// Firmware for the loading dock door — PIN access control
//
// After the State pattern refactor main.cpp is just a bootstrap:
// everything lives inside SystemController.

#include <Arduino.h>

#include "SystemController.hpp"

static SystemController controller;

void setup()
{
    controller.init();
}

void loop()
{
    controller.loop();
}
