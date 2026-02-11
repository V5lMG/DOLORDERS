import requests
import os
import json
from threading import Lock
import sys

# ---------------------------------------------------------------------------
# CONFIGURATION
# ---------------------------------------------------------------------------
API_URL = "https://dolorders.fr/htdocs/api/index.php"
API_KEY = "97311fa0d9e2bb80f54379b67bdd8369cd435709"
THIRDPARTY_ENDPOINT = f"{API_URL}/thirdparties"
CHECKPOINT_FILE = "checkpoint_clients.txt"
DATA_FILE = "clients_data.json"

HEADERS = {
    "DOLAPIKEY": API_KEY,
    "Content-Type": "application/json",
    "Accept": "application/json",
}

print_lock = Lock()

# ---------------------------------------------------------------------------
# GESTION DU FICHIER ET CHECKPOINT
# ---------------------------------------------------------------------------
def load_clients_from_json():
    """Charge les clients depuis le fichier JSON local."""
    if not os.path.exists(DATA_FILE):
        with print_lock:
            print(f"❌ ERREUR : Le fichier {DATA_FILE} est introuvable.")
        return []
    with open(DATA_FILE, "r", encoding="utf-8") as f:
        return json.load(f)

def load_start_index():
    if not os.path.exists(CHECKPOINT_FILE):
        return 0 # On commence à 0 pour les index de liste
    try:
        with open(CHECKPOINT_FILE, "r", encoding="utf-8") as f:
            content = f.read().strip()
            return int(content) if content else 0
    except:
        return 0

def save_last_index(index):
    with print_lock:
        with open(CHECKPOINT_FILE, "w", encoding="utf-8") as f:
            f.write(str(index))

# ---------------------------------------------------------------------------
# APPEL API DOLIBARR
# ---------------------------------------------------------------------------
def create_client(client):
    payload = {
        "name": client["name"],
        "name_alias": client.get("name_alias", ""),
        "code_client": "auto",
        "client": 1,
        "prospect": 0,
        "fournisseur": 0,
        "address": client.get("address", ""),
        "zip": client.get("zip", ""),
        "town": client.get("town", ""),
        "country_id": 1,
        "phone": client.get("phone", ""),
        "email": client.get("email", ""),
        "commercial_id": client.get("id_commercial", [3])
    }

    try:
        res = requests.post(THIRDPARTY_ENDPOINT, headers=HEADERS, json=payload, timeout=10)
        if res.status_code in (200, 201):
            return True
        else:
            with print_lock:
                print(f"\nERREUR API sur {client['name']}: {res.status_code}")
            return False
    except Exception as e:
        with print_lock:
            print(f"\nERREUR CONNEXION: {e}")
        return False

# ---------------------------------------------------------------------------
# LOGIQUE DU WORKER
# ---------------------------------------------------------------------------
def worker(thread_id, start_idx, end_idx, clients_list):
    """
    Traite une portion de la liste chargée en mémoire.
    """
    total_segment = end_idx - start_idx
    processed = 0
    
    with print_lock:
        print(f"🧵 [THREAD {thread_id}] START : {start_idx} ⮕ {end_idx}")

    for i in range(start_idx, end_idx):
        client = clients_list[i]
        
        success = create_client(client)
        
        if success:
            processed += 1

            save_last_index(i)
            
            percent = (processed / total_segment) * 100
            with print_lock:
                sys.stdout.write(f"\r\033[K[THREAD {thread_id}] Progression: {processed}/{total_segment} ({percent:.1f}%)")
                sys.stdout.flush()
        else:
            with print_lock:
                print(f"\n[THREAD {thread_id}] ⏩ Échec à l'index {i}")

    with print_lock:
        print(f"\n✅ [THREAD {thread_id}] TERMINÉ")

# ---------------------------------------------------------------------------
# EXEMPLE DE MAIN POUR LANCER LES WORKERS
# ---------------------------------------------------------------------------
if __name__ == "__main__":
    from threading import Thread

    all_clients = load_clients_from_json()
    if not all_clients:
        sys.exit(1)

    total = len(all_clients)
    start = load_start_index()
    
    num_threads = 4
    chunk_size = (total - start) // num_threads
    threads = []

    print(f"Début de l'importation de {total - start} clients avec {num_threads} threads...")

    for i in range(num_threads):
        t_start = start + (i * chunk_size)
        t_end = (start + (i + 1) * chunk_size) if i < num_threads - 1 else total
        
        t = Thread(target=worker, args=(i+1, t_start, t_end, all_clients))
        threads.append(t)
        t.start()

    for t in threads:
        t.join()

    print("\nImportation globale terminée.")