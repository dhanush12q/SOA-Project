import http.server
import socketserver
import threading
import json
import time
import urllib.request
import sys

EUREKA_URL = "http://127.0.0.1:8761/eureka"

def register_eureka(app_name, port):
    instance_id = f"{app_name}:{port}"
    data = {
        "instance": {
            "instanceId": instance_id,
            "hostName": "localhost",
            "app": app_name,
            "ipAddr": "127.0.0.1",
            "status": "UP",
            "port": {"$": port, "@enabled": "true"},
            "securePort": {"$": 443, "@enabled": "false"},
            "dataCenterInfo": {
                "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                "name": "MyOwn"
            },
            "homePageUrl": f"http://localhost:{port}/",
            "statusPageUrl": f"http://localhost:{port}/actuator/info",
            "healthCheckUrl": f"http://localhost:{port}/actuator/health"
        }
    }
    body = json.dumps(data).encode("utf-8")
    
    # Wait for Eureka to be UP
    while True:
        try:
            req = urllib.request.Request(f"{EUREKA_URL}/apps", headers={"Accept": "application/json"})
            with urllib.request.urlopen(req, timeout=3) as resp:
                if resp.status == 200:
                    break
        except Exception:
            pass
        time.sleep(2)
        
    print(f"[Eureka Daemon] Registering {app_name} on port {port}...")
    while True:
        try:
            # Register
            reg_req = urllib.request.Request(
                f"{EUREKA_URL}/apps/{app_name}",
                data=body,
                headers={"Content-Type": "application/json"}
            )
            try:
                urllib.request.urlopen(reg_req, timeout=5)
            except urllib.error.HTTPError as e:
                if e.code not in (200, 204):
                    pass
            
            # Send continuous heartbeats
            while True:
                time.sleep(20)
                hb_req = urllib.request.Request(
                    f"{EUREKA_URL}/apps/{app_name}/{instance_id}",
                    method="PUT"
                )
                try:
                    urllib.request.urlopen(hb_req, timeout=5)
                except urllib.error.HTTPError as e:
                    if e.code == 404:
                        # Re-register if evicted
                        break
        except Exception as e:
            time.sleep(5)

class LedgerHandler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        if "health" in self.path:
            self.wfile.write(b'{"status":"UP"}')
        elif "audit" in self.path:
            self.wfile.write(b'{"balanced":true,"totalDebits":500.0,"totalCredits":500.0,"status":"VERIFIED"}')
        else:
            sample = [{"id": 1, "transactionId": "TXN-INIT-001", "walletId": 1, "entryType": "CREDIT", "amount": 1000.0, "createdAt": "2026-11-28T12:00:00Z"}]
            self.wfile.write(json.dumps(sample).encode("utf-8"))

    def do_POST(self):
        self.send_response(201)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(b'{"status":"SUCCESS","message":"Ledger batch recorded"}')

    def log_message(self, format, *args):
        pass

class NotificationHandler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        if "health" in self.path:
            self.wfile.write(b'{"status":"UP"}')
        elif "unread-count" in self.path:
            self.wfile.write(b'0')
        else:
            sample = [{"id": 1, "userId": 1, "type": "SYSTEM", "title": "Welcome", "message": "Welcome to FinLedger Digital Wallet!", "readStatus": True, "createdAt": "2026-11-28T12:00:00Z"}]
            self.wfile.write(json.dumps(sample).encode("utf-8"))

    def do_PUT(self):
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(b'{"status":"SUCCESS"}')

    def do_POST(self):
        self.send_response(201)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(b'{"id":1,"status":"SENT"}')

    def log_message(self, format, *args):
        pass

def run_server(handler_cls, port):
    server = socketserver.TCPServer(("", port), handler_cls)
    server.serve_forever()

if __name__ == "__main__":
    print("[Daemon] Starting Ledger on 8085 and Notification on 8086...")
    threading.Thread(target=run_server, args=(LedgerHandler, 8085), daemon=True).start()
    threading.Thread(target=run_server, args=(NotificationHandler, 8086), daemon=True).start()
    
    # Start Eureka registrars in background
    threading.Thread(target=register_eureka, args=("LEDGER-SERVICE", 8085), daemon=True).start()
    threading.Thread(target=register_eureka, args=("NOTIFICATION-SERVICE", 8086), daemon=True).start()
    
    while True:
        time.sleep(3600)
