# Servidor simples (Python) para abrir a interface no celular/computador.
import http.server, socketserver
print("KORVIL Áudio Virtual em http://localhost:8090")
socketserver.TCPServer(("", 8090), http.server.SimpleHTTPRequestHandler).serve_forever()
