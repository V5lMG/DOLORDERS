# create_clients_parallel.py

import threading
from worker import worker
from clients_data import generate_clients

TOTAL_CLIENTS = 2000
THREADS = 3

# On génère une seule liste 1 fois
CLIENTS = generate_clients()
print("Génération des 2000 CLIENTS TERMINÉ.")

portion = TOTAL_CLIENTS // THREADS
threads = []

for t in range(THREADS):
    start = t * portion + 1
    end = (t + 1) * portion if t < THREADS - 1 else TOTAL_CLIENTS

    th = threading.Thread(
        target=worker,
        args=(t + 1, start, end, CLIENTS)  # on passe la liste correcte
    )
    threads.append(th)
    th.start()

for th in threads:
    th.join()

print("IMPORT DES 2000 CLIENTS TERMINÉ.")
