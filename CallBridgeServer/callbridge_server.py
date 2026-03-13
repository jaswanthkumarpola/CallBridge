import socket
import subprocess

HOST = "0.0.0.0"
PORT = 5050

server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
server.bind((HOST, PORT))
server.listen()

print("CallBridge server running...")

while True:
    client, addr = server.accept()
    data = client.recv(1024).decode().strip()
    client.close()

    print("Received:", data)

    parts = data.split("|", 1)

    if len(parts) == 2:
        event_type, message = parts
    else:
        event_type, message = "INFO", data

    title = "CallBridge"

    if event_type == "RINGING":
        title = "Incoming Call"
        subprocess.run(["afplay", "/System/Library/Sounds/Glass.aiff"])
    elif event_type == "ANSWERED":
        title = "Call Answered"
    elif event_type == "ENDED":
        title = "Call Ended"

    subprocess.run([
        "osascript",
        "-e",
        f'display notification "{message}" with title "{title}"'
    ])