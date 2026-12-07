#!/usr/bin/env python3
"""Mock de pasarela de pagos de prueba para HydroVolt-SSD (puerto 8081).

Endpoint: POST /api/v1/pagos/autorizar
Regla: rechaza cualquier tarjeta terminada en '0000' y aprueba las demas.
"""

from __future__ import annotations

import argparse
import json
import random
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


class PaymentMockHandler(BaseHTTPRequestHandler):
    def do_POST(self) -> None:
        if self.path != "/api/v1/pagos/autorizar":
            self._send_json(404, {"error": "Endpoint no encontrado"})
            return

        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length)
        try:
            data = json.loads(raw.decode("utf-8"))
        except json.JSONDecodeError:
            self._send_json(400, {"aprobado": False, "estado": "RECHAZADO", "mensaje": "JSON invalido"})
            return

        tarjeta = str(data.get("numeroTarjeta", "")).strip()
        monto = data.get("montoUsd", 0)
        if not tarjeta or tarjeta.endswith("0000"):
            self._send_json(200, {
                "aprobado": False,
                "estado": "RECHAZADO",
                "codigoAutorizacion": None,
                "mensaje": "Tarjeta rechazada por el emisor de prueba",
            })
            return

        codigo = f"AUTH-{datetime.now().strftime('%Y%m%d')}-{random.randint(100000, 999999)}"
        self._send_json(200, {
            "aprobado": True,
            "estado": "APROBADO",
            "codigoAutorizacion": codigo,
            "mensaje": f"Transaccion de prueba aprobada por USD {monto}",
        })

    def _send_json(self, status: int, payload: dict) -> None:
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format: str, *args: object) -> None:
        print(f"[PaymentMock] {self.address_string()} - {format % args}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Mock de pasarela de pagos HydroVolt-SSD")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8081)
    args = parser.parse_args()

    server = ThreadingHTTPServer((args.host, args.port), PaymentMockHandler)
    print(f"[PaymentMock] Escuchando en http://{args.host}:{args.port}/api/v1/pagos/autorizar")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\n[PaymentMock] Detenido")
        server.server_close()


if __name__ == "__main__":
    main()
