#!/usr/bin/env python3
"""Simulador externo de telemetria IoT para HydroVolt-SSD.

Genera lecturas realistas de las 9 areas de la Planta Agroindustrial Lacteos
del Pichincha S.A. en modo continuo (HTTP POST JSON con X-API-KEY) o CSV
masivo (por defecto 10500 registros para pruebas de rendimiento RNF-01).
Usa unicamente la libreria estandar de Python 3.
"""

from __future__ import annotations

import argparse
import csv
import json
import random
import time
import urllib.error
import urllib.request
from datetime import datetime, timedelta
from pathlib import Path

AREAS_BASE = [
    (1, "Tanques de enfriamiento de leche cruda", 25.0),
    (2, "Cuartos frios de leche y yogur", 30.0),
    (3, "Camaras de frio y maduracion de quesos y mantequilla", 15.0),
    (4, "Linea de pasteurizacion y homogeneizacion", 35.0),
    (5, "Envasado en marcha y laboratorio de control de calidad", 15.0),
    (6, "Sistema CIP de lavado de equipos", 20.0),
    (7, "Bombas auxiliares, compresores de aire y bodega de empaques", 20.0),
    (8, "Oficinas administrativas y comedor", 12.0),
    (9, "Iluminacion exterior, parqueaderos y climatizacion administrativa", 8.0),
]


def generar_payload(planta_id: int, fecha_hora: datetime, galones: float, anomalias: bool) -> dict:
    areas = []
    for area_id, _nombre, base_kw in AREAS_BASE:
        consumo = round(max(0.0, base_kw * random.uniform(0.90, 1.10)), 2)
        fp = round(random.uniform(0.88, 0.98), 2)
        areas.append({"areaId": area_id, "consumoKw": consumo, "factorPotencia": fp})

    if anomalias and random.random() < 0.01:
        # Inyecta una anomalia controlada (~1%) para validar RF-06
        areas[0]["consumoKw"] = -15.0

    return {
        "plantaId": planta_id,
        "fechaHora": fecha_hora.strftime("%Y-%m-%dT%H:%M:%S"),
        "galonesTanque": round(galones, 2),
        "origen": "JSON",
        "areas": areas,
    }


def enviar_http(url: str, api_key: str, payload: dict) -> tuple[int, str]:
    body = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=body,
        headers={
            "Content-Type": "application/json",
            "X-API-KEY": api_key,
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=5) as resp:
            return resp.status, resp.read().decode("utf-8", errors="replace")
    except urllib.error.HTTPError as err:
        return err.code, err.read().decode("utf-8", errors="replace")


def ejecutar_modo_continuo(args: argparse.Namespace) -> None:
    print(f"[IoT] Iniciando envio continuo hacia {args.url} (Ctrl+C para detener)")
    galones = 120.0
    enviados = 0
    while True:
        payload = generar_payload(args.planta_id, datetime.now(), galones, anomalias=True)
        status, msg = enviar_http(args.url, args.api_key, payload)
        enviados += 1
        print(f"[{enviados}] HTTP {status} -> {msg}")
        galones = max(20.0, galones - random.uniform(0.15, 0.35))
        if args.max_envios > 0 and enviados >= args.max_envios:
            break
        time.sleep(args.intervalo)


def ejecutar_modo_csv(args: argparse.Namespace) -> None:
    salida = Path(args.salida)
    salida.parent.mkdir(parents=True, exist_ok=True)
    inicio = datetime(2026, 12, 1, 0, 0, 0)
    galones = 280.0

    with salida.open("w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["planta_id", "fecha_hora", "galones_tanque", "area_id", "consumo_kw", "factor_potencia"])

        total_bloques = max(1, (args.registros + len(AREAS_BASE) - 1) // len(AREAS_BASE))
        filas = 0
        for idx in range(total_bloques):
            ts = inicio + timedelta(minutes=15 * idx)
            payload = generar_payload(args.planta_id, ts, galones, anomalias=True)
            for area in payload["areas"]:
                writer.writerow([
                    payload["plantaId"],
                    payload["fechaHora"],
                    payload["galonesTanque"],
                    area["areaId"],
                    area["consumoKw"],
                    area["factorPotencia"],
                ])
                filas += 1
                if filas >= args.registros:
                    break
            galones = 280.0 if galones < 30.0 else galones - 0.12
            if filas >= args.registros:
                break

    print(f"[IoT] CSV generado: {salida} ({filas} registros)")


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Simulador de telemetria IoT HydroVolt-SSD")
    parser.add_argument("--url", default="http://localhost:8080/api/v1/telemetria")
    parser.add_argument("--api-key", default="hydrovolt-iot-dev-key")
    parser.add_argument("--planta-id", type=int, default=1)
    parser.add_argument("--modo", choices=["continuo", "csv"], default="csv")
    parser.add_argument("--registros", type=int, default=10500)
    parser.add_argument("--salida", default="simulators/telemetria_10500.csv")
    parser.add_argument("--intervalo", type=float, default=5.0)
    parser.add_argument("--max-envios", type=int, default=0)
    return parser.parse_args()


def main() -> None:
    args = parse_args()
    if args.modo == "continuo":
        ejecutar_modo_continuo(args)
    else:
        ejecutar_modo_csv(args)


if __name__ == "__main__":
    main()
