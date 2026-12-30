"""Synthesize the fixed Spanish lessons before packaging. No participant data is used."""
import argparse
import base64
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
import os
from pathlib import Path
import shutil
import sys
import threading
import time
import urllib.error
import urllib.request

MODEL = "aura-2-gloria-es"
ENDPOINT = f"https://api.deepgram.com/v1/speak?model={MODEL}&encoding=mp3&bit_rate=48000"
ROOT = Path(__file__).resolve().parents[1]
BUILD = ROOT / "build"
SCRIPTS = BUILD / "guiones.tsv"
CACHE = BUILD / MODEL
LEDGER = CACHE / "reservados.txt"
OUT = ROOT / "app/src/main/assets/narraciones"
# USD 0.030 / 1,000 input characters. Reserve UTF-8 bytes, including failed attempts.
LIMIT = 5_000_000 // 30
LOCK = threading.Lock()
STOP = threading.Event()


def scripts():
    result = []
    for line in SCRIPTS.read_text(encoding="utf-8").splitlines():
        name, filename, text = line.split("\t")
        checksum = hashlib.sha256(text.encode()).digest()
        if filename != base64.urlsafe_b64encode(checksum).decode().rstrip("=") + ".mp3":
            raise ValueError("El archivo no coincide con el texto de " + name)
        result.append((name, filename, text))
    if len(result) != 736 or len(set(r[1] for r in result)) != 736:
        raise ValueError("Se esperaban 736 audios distintos.")
    return result


def valid(data):
    # MP3 frame sync at the start of the stream, optionally after an ID3 tag.
    if len(data) < 2400 or len(data) > 2_000_000:
        return False
    i = 0
    if data[:3] == b"ID3":
        i = 10 + sum((data[6 + k] & 127) << (21 - 7 * k) for k in range(4))
    return i + 4 <= len(data) and data[i] == 255 and data[i + 1] & 0xe6 == 0xe2


def available(name):
    f = CACHE / name
    return f.is_file() and valid(f.read_bytes())


def used():
    return int(LEDGER.read_text().strip()) if LEDGER.is_file() else 0


def reserve(text):
    with LOCK:
        if STOP.is_set():
            return False
        total = used() + len(text.encode())
        if total > LIMIT:
            STOP.set()
            raise RuntimeError("Reserva de USD 5 agotada. Se conserva lo grabado.")
        tmp = LEDGER.with_suffix(".tmp")
        tmp.write_text(str(total))
        tmp.replace(LEDGER)
        return True


class NoRedirects(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def record(item):
    name, filename, text = item
    opener = urllib.request.build_opener(NoRedirects())
    req = urllib.request.Request(ENDPOINT, data=json.dumps({"text": text}, ensure_ascii=False).encode(),
        headers={"Content-Type": "application/json", "Authorization": "Token " + os.environ["DEEPGRAM_API_KEY"].strip()})
    reason = "sin respuesta"
    for attempt in range(3):
        if not reserve(text):
            return
        try:
            with opener.open(req, timeout=70) as response:
                audio = response.read(2_000_001)
            if valid(audio):
                path = CACHE / filename
                tmp = path.with_suffix(".tmp")
                tmp.write_bytes(audio)
                tmp.replace(path)
                return
            reason = "archivo de audio inválido"
        except urllib.error.HTTPError as error:
            reason = "HTTP " + str(error.code)
            if error.code not in (408, 429, 500, 502, 503, 504):
                break
        except (OSError, TimeoutError):
            reason = "error de conexión"
        if attempt < 2:
            time.sleep(3 * (attempt + 1))
    STOP.set()
    raise RuntimeError(f"Deepgram no pudo grabar {name} ({reason}).")


def complete(items):
    return all(available(row[1]) for row in items)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=["plan", "record", "package", "verify"])
    args = parser.parse_args()
    items = scripts()
    missing = [row for row in items if not available(row[1])]
    chars = sum(len(row[2]) for row in items)
    upper = sum(len(row[2].encode()) for row in missing)
    print(f"{len(items)} guiones, {chars} caracteres, USD {chars * 0.00003:.4f} sin reintentos.")
    print(f"Faltan {len(missing)} audios. Reservados {used()} de {LIMIT} bytes de entrada.", flush=True)
    if args.mode == "plan":
        return
    if args.mode == "record" and missing:
        if not os.environ.get("DEEPGRAM_API_KEY", "").strip():
            raise RuntimeError("Falta el secreto DEEPGRAM_API_KEY en Actions. No se generaron cargos.")
        if used() + upper > LIMIT:
            raise RuntimeError("La grabación pendiente supera el tope local de USD 5. No se inició.")
        CACHE.mkdir(exist_ok=True, parents=True)
        # First request alone to catch credentials, permissions and format before sending the rest.
        record(missing[0])
        with ThreadPoolExecutor(max_workers=3) as pool:
            for n, _ in enumerate(pool.map(record, missing[1:]), 2):
                if n % 40 == 0:
                    print(f"Grabados {n} de {len(missing)} pendientes.", flush=True)
        if not complete(items):
            raise RuntimeError("La grabación está incompleta.")
        print("Grabación terminada. Reserva acumulada en bytes:", used())
    if args.mode == "package":
        if not complete(items):
            raise RuntimeError("Se requiere la colección completa para empaquetar el curso narrado.")
        OUT.mkdir(exist_ok=True, parents=True)
        for _, filename, _ in items:
            shutil.copyfile(CACHE / filename, OUT / filename)
        (OUT / "voz.txt").write_text(MODEL + "\n", encoding="utf-8")
    if args.mode == "verify":
        from zipfile import ZipFile
        with ZipFile(ROOT / "app/build/outputs/apk/debug/app-debug.apk") as apk:
            for _, filename, _ in items:
                if not valid(apk.read("assets/narraciones/" + filename)):
                    raise RuntimeError("Falta un audio válido en la APK.")
            print("Se verificaron los 736 MP3 dentro de la APK.")


if __name__ == "__main__":
    try:
        main()
    except (ValueError, RuntimeError) as exc:
        sys.exit(str(exc))
