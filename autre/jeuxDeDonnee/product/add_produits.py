import requests
import os
import csv

# ---------------------------------------------------------------------------
# CONFIGURATION
# ---------------------------------------------------------------------------

API_URL = "https://dolorders.fr/htdocs/api/index.php"
API_KEY = "97311fa0d9e2bb80f54379b67bdd8369cd435709" 

PRODUCT_ENDPOINT = f"{API_URL}/products"
CSV_FILENAME = "boissons_data_fr.csv"
HEADERS = {
    "DOLAPIKEY": API_KEY,
    "Content-Type": "application/json",
    "Accept": "application/json",
}

CHECKPOINT_FILE = "checkpoint_products.txt"

# ---------------------------------------------------------------------------
# OUTILS
# ---------------------------------------------------------------------------

def compute_ht(price_ttc, tva_tx):
    """
    Convertit un prix TTC en HT.
    """
    return round(float(price_ttc) / (1 + (float(tva_tx) / 100.0)), 2)

def load_products_from_csv(filename):
    """
    Lit le fichier CSV et retourne une liste de dictionnaires.
    """
    products = []
    if not os.path.exists(filename):
        print(f"❌ Erreur : Le fichier {filename} est introuvable.")
        return []
    
    with open(filename, mode='r', encoding='utf-8') as f:
        reader = csv.DictReader(f)
        for row in reader:
            row['price_ttc'] = float(row['price_ttc'])
            row['tva_tx'] = float(row['tva_tx'])
            row['type'] = int(row['type'])
            row['status'] = int(row['status'])
            row['status_buy'] = int(row['status_buy'])
            products.append(row)
    return products

# ---------------------------------------------------------------------------
# GESTION DU CHECKPOINT
# ---------------------------------------------------------------------------

def load_start_index():
    if not os.path.exists(CHECKPOINT_FILE):
        return 1
    try:
        with open(CHECKPOINT_FILE, "r", encoding="utf-8") as f:
            return int(f.read().strip()) + 1
    except:
        return 1

def save_last_index(index):
    with open(CHECKPOINT_FILE, "w", encoding="utf-8") as f:
        f.write(str(index))

# ---------------------------------------------------------------------------
# APPEL API
# ---------------------------------------------------------------------------

def create_product(product, index, total):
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
        "price": price_ht,            
        "price_ttc": price_ttc,       
        "price_base_type": "TTC",     
        "note_public": product.get("note_public", ""),
    }

    try:
        response = requests.post(PRODUCT_ENDPOINT, headers=HEADERS, json=payload, timeout=10)
        
        if response.status_code in (200, 201):
            data = response.json()
            prod_id = data if not isinstance(data, dict) else data.get("id")
            print(f"[{index}/{total}] ✅ {product['ref']} (ID: {prod_id}) - {price_ttc}€ TTC")
            save_last_index(index)
            return True
        else:
            print(f"[{index}/{total}] ❌ ERREUR {product['ref']} : {response.status_code} - {response.text}")
            return False
            
    except Exception as e:
        print(f"[{index}/{total}] ⚠️ Erreur de connexion : {e}")
        return False

# ---------------------------------------------------------------------------
# MAIN
# ---------------------------------------------------------------------------

if __name__ == "__main__":
    products = load_products_from_csv(CSV_FILENAME)
    total = len(products)
    
    if total == 0:
        print("Fin du script : Aucun produit à traiter.")
    else:
        print(f"Nombre de produits chargés depuis le CSV : {total}")

        start_index = load_start_index()
        print(f"Reprise à partir du produit n°{start_index}")

        for index, prod in enumerate(products, start=1):
            if index < start_index:
                continue
            create_product(prod, index, total)

        print("Importation terminée.")