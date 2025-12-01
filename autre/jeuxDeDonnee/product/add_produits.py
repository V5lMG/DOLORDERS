# create_products.py

import requests
import os
from products_data import generate_products

# ---------------------------------------------------------------------------
# CONFIGURATION
# ---------------------------------------------------------------------------

API_URL = "https://dolorders.fr/htdocs/api/index.php"
API_KEY = "97311fa0d9e2bb80f54379b67bdd8369cd435709" 

PRODUCT_ENDPOINT = f"{API_URL}/products"

HEADERS = {
    "DOLAPIKEY": API_KEY,
    "Content-Type": "application/json",
    "Accept": "application/json",
}

CHECKPOINT_FILE = "checkpoint_products.txt"


# ---------------------------------------------------------------------------
# OUTILS PRIX
# ---------------------------------------------------------------------------

def compute_ht(price_ttc, tva_tx):
    """
    Convertit un prix TTC en HT.
    """
    return round(price_ttc / (1 + (tva_tx / 100.0)), 2)


# ---------------------------------------------------------------------------
# GESTION DU CHECKPOINT
# ---------------------------------------------------------------------------

def load_start_index():
    """
    Lit le checkpoint si présent.
    Retourne l'index de départ (1 par défaut).
    """
    if not os.path.exists(CHECKPOINT_FILE):
        return 1
    try:
        with open(CHECKPOINT_FILE, "r", encoding="utf-8") as f:
            last_index = int(f.read().strip())
            return last_index + 1
    except Exception:
        return 1


def save_last_index(index):
    """
    Sauvegarde le dernier index traité dans le checkpoint.
    """
    with open(CHECKPOINT_FILE, "w", encoding="utf-8") as f:
        f.write(str(index))


# ---------------------------------------------------------------------------
# APPEL API
# ---------------------------------------------------------------------------

def create_product(product, index):
    price_ttc = product["price_ttc"]
    tva_tx = product["tva_tx"]
    price_ht = compute_ht(price_ttc, tva_tx)

    payload = {
        "ref": product["ref"],
        "label": product["label"],
        "type": product["type"],
        "status": product["status"],
        "status_buy": product["status_buy"],
        "tva_tx": tva_tx,
        "price": price_ht,            # HT
        "price_ttc": price_ttc,       # TTC
        "price_base_type": "TTC",     # prix de base = TTC
        "note_public": product.get("note_public", ""),
    }

    response = requests.post(PRODUCT_ENDPOINT, headers=HEADERS, json=payload)

    try:
        data = response.json()
    except ValueError:
        data = response.text

    if response.status_code in (200, 201):
        product_id = data.get("id") if isinstance(data, dict) else data
        print(f"[{index}] OK - {product['ref']} id={product_id} HT={price_ht} TTC={price_ttc}")
        save_last_index(index)
    else:
        print(f"[{index}] ERREUR - {product['ref']} code={response.status_code} réponse={data}")
        # on ne met pas à jour le checkpoint en cas d'erreur


# ---------------------------------------------------------------------------
# MAIN
# ---------------------------------------------------------------------------

if __name__ == "__main__":
    products = generate_products()
    total = len(products)
    print(f"Nombre total de produits à créer : {total}")

    start_index = load_start_index()
    print(f"Reprise à partir du produit n°{start_index}")

    for index, prod in enumerate(products, start=1):
        if index < start_index:
            continue  # on saute ceux déjà faits
        create_product(prod, index)
