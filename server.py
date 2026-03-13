import socket
import os

HOST = "0.0.0.0"
PORT = 5050

server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
server.bind((HOST, PORT))
server.listen()

print("🚀 CallBridge Server Running...")

while True:
    conn, addr = server.accept()
    data = conn.recv(1024).decode()

    print("Incoming:", data)

    os.system(f'''osascript -e 'display notification "{data}" with title "📞 Incoming Call"' ''')

    conn.close()