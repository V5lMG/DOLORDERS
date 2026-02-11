# worker.py

import requests
import os
from threading import Lock
import sys

API_URL = "https://dolorders.fr/htdocs/api/index.php"
API_KEY = "97311fa0d9e2bb80f54379b67bdd8369cd435709"
THIRDPARTY_ENDPOINT = f"{API_URL}/thirdparties"

HEADERS = {
    "DOLAPIKEY": API_KEY,
    "Content-Type": "application/json",
    "Accept": "application/json",
}

print_lock = Lock()


def load_start_index(filename):
    return 0  # >>> ON REPART TOUJOURS DE 0 (réinitialisé)


def save_last_index(filename, i):
    pass  # >>> en mode reset, on ne sauvegarde rien


def create_client(client):
    payload = {
        "name": client["name"],
        "name_alias": client["name_alias"],
        "code_client": "auto",
        "client": 1,
        "prospect": 0,
        "fournisseur": 0,
        "address": client["address"],
        "zip": client["zip"],
        "town": client["town"],
        "country_id": 1,
        "state_id": client["state_id"],
        "phone": client["phone"],
        "email": client["email"],
        "sales_representatives": client["sales_representatives"],
    }

    res = requests.post(THIRDPARTY_ENDPOINT, headers=HEADERS, json=payload)

    try:
        data = res.json()
    except:
        data = res.text

    if res.status_code in (200, 201):
        return data.get("id") if isinstance(data, dict) else data
    else:
        with print_lock:
            print(f"\nERREUR : {res.status_code} → {data}")
        return None


def worker(thread_id, start_index, end_index, clients):

    total = end_index - start_index + 1
    progress = 0

    with print_lock:
        print(f"[THREAD {thread_id}] Démarrage ({total} clients)")

    for i in range(start_index, end_index + 1):
        client = clients[i - 1]
        result = create_client(client)

        if result is not None:
            progress += 1

            percent = (progress / total) * 100
            global_percent = (i / 2000) * 100

            with print_lock:
                sys.stdout.write(
                    f"\r[THREAD {thread_id}] "
                    f"{progress}/{total} ({percent:.2f}%) - "
                    f"TOTAL: {i}/2000 ({global_percent:.2f}%)"
                )
                sys.stdout.flush()
        else:
            with print_lock:
                print(f"\n[THREAD {thread_id}] ERREUR à l’index {i}")

    with print_lock:
        print(f"\n[THREAD {thread_id}] Terminé ({progress}/{total})")
