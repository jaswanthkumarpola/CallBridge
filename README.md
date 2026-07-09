# CallBridge

CallBridge is a simple system that forwards Android phone call events to macOS.

When your phone receives a call, the Android app detects the call state and sends the event to a Python server running on your Mac. The server then displays a macOS notification.

## Features

- Detect incoming calls on Android
- Send call events over socket connection
- Show macOS notifications for call events
- Works over local Wi-Fi network

## Project Structure
Call_Notification
├── CallBridge2 (Android App)
├── CallBridgeServer (Python server)
├── server.py
├── README.md
└── .gitignore


## Tech Stack

- Android (Kotlin)
- Python
- Socket networking
- macOS notifications (osascript)

## How it works

1. Android app listens for phone call state changes.
2. When a call event occurs, it sends the event to the Mac server via socket.
3. The Python server receives the event.
4. The server triggers a macOS notification.

## Setup

### Android
1. Open the project in Android Studio
2. Run the app on your Android device
3. Grant phone state permission

### Draws--
1. It does not work with only wifi or the bluetooth.
2. Need to connect the phone with the cable.
3. Main aim is to get notifications with out any cable connections, only for the mac users who use andriods.

## Architecture
Android Phone
│
│ Detect call state
▼
 Android App (Kotlin)
│
│ Socket communication
▼
 Python Server (Mac)
│
│ Trigger notification
▼
 macOS Notification

## Author
Jaswanth kumar Pola
