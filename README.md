# BatteryTwin – Predictive Battery Intelligence

**An Android-based personalized battery digital twin that learns smartphone battery usage patterns and predicts future battery life.**

## Overview

BatteryTwin is an intelligent Android application designed to help users understand, monitor, and predict their smartphone battery behaviour.

Traditional battery indicators display only the current battery percentage. BatteryTwin goes further by collecting battery telemetry, learning individual usage patterns, modelling power consumption, and forecasting whether the phone can last until the user's next planned charging opportunity.

## Problem Statement

Smartphone users frequently experience unexpected battery drain without knowing how long their battery will last under their daily usage conditions.

Existing battery indicators provide limited information about future battery performance and do not adequately account for changing activities such as gaming, navigation, streaming, browsing, screen usage, and network activity.

## Proposed Solution

BatteryTwin introduces a personalized battery digital twin that analyses battery behaviour and provides predictive insights.

The application:

- Collects battery and device telemetry.
- Records historical battery consumption.
- Analyses usage patterns and power consumption.
- Estimates future battery drain.
- Predicts whether the battery can last until the next planned charging time.
- Provides battery-saving recommendations and simulated what-if scenarios.

## Key Features

- **Live Battery Monitoring:** Displays battery percentage, voltage, temperature, charging status, and available current information.
- **Battery Journey Forecast:** Visualizes predicted battery levels over time.
- **Personalized Battery Twin:** Models battery behaviour using collected device telemetry.
- **Journey Planner:** Allows users to plan activities such as navigation, gaming, streaming, browsing, and video calls.
- **Battery Survival Prediction:** Estimates whether the battery will last until the next charging opportunity.
- **What-if Simulation:** Explores how brightness, Wi-Fi, Battery Saver, and other usage changes may affect battery life.
- **Battery Insights:** Provides information about activity-based energy consumption and model performance.
- **Local Data Storage:** Stores telemetry and usage history locally on the device.

## Technology Stack

| Component | Technology |
|---|---|
| Platform | Android |
| Programming Language | Kotlin |
| UI Framework | Jetpack Compose |
| Architecture | MVVM |
| Database | Room / SQLite |
| Battery Monitoring | Android BatteryManager APIs |
| Background Processing | Foreground Service, WorkManager |
| Asynchronous Operations | Kotlin Coroutines and Flow |
| Development Environment | Android Studio |
| Version Control | Git and GitHub |

## Application Architecture

BatteryTwin follows an MVVM-based architecture.

```text
Android Device Sensors
        |
        v
Battery & Context Collectors
        |
        v
Battery Telemetry
        |
        v
Room Database
        |
        v
Personalized Battery Model
        |
        v
Prediction & Simulation Engine
        |
        v
Jetpack Compose UI
        |
        v
Battery Insights & Forecasts
```

## Privacy

- Battery telemetry is stored locally on the device.
- No user account or remote backend is required.
- The application is designed to operate without sending personal battery history to an external server.

## Current Limitations

- Battery sensor availability varies across Android devices.
- Some manufacturers restrict access to current and voltage measurements.
- Prediction quality improves as more usage history is collected.
- Some activity scenarios use estimated power-consumption values.

## Future Scope

- Improve prediction accuracy through longer-term usage learning.
- Support more device-specific battery characteristics.
- Enhance personalized power-consumption modelling.
- Introduce additional predictive battery optimization features.

## Project Information

**Project:** BatteryTwin – Predictive Battery Intelligence  
**Platform:** Android  
**Category:** Mobile Application Development  
**Challenge:** SNH-AD-03

## Repository

GitHub: https://github.com/Ashee-07/BatteryTwin

---

**BatteryTwin – Understand your battery. Predict your journey.**
