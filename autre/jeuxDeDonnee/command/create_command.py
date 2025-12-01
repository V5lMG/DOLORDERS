import requests
import random
from datetime import datetime, timedelta

# ----------------------------------------------------------------------
# CONFIGURATION
# ----------------------------------------------------------------------

API_URL = "https://dolorders.fr/htdocs/api/index.php"
API_KEY = "97311fa0d9e2bb80f54379b67bdd8369cd435709"

THIRDPARTY_ENDPOINT = f"{API_URL}/thirdparties"
PRODUCT_ENDPOINT = f"{API_URL}/products"
ORDER_ENDPOINT = f"{API_URL}/orders"

HEADERS = {
    "DOLAPIKEY": API_KEY,
    "Content-Type": "application/json",
    "Accept": "application/json",
}

# ----------------------------------------------------------------------
# OUTILS APPEL API
# ----------------------------------------------------------------------

def get_first_100_clients():
    params = {"limit": 100, "page": 0}
    r = requests.get(THIRDPARTY_ENDPOINT, headers=HEADERS, params=params)

    try:
        data = r.json()
    except:
        print("Erreur lecture clients:", r.text)
        return []

    if not isinstance(data, list):
        return []

    clients = [c.get("id") for c in data if c.get("id")]
    return clients


def get_all_products(limit=500, max_pages=20):
    products = []
    for page in range(max_pages):
        params = {"limit": limit, "page": page}
        r = requests.get(PRODUCT_ENDPOINT, headers=HEADERS, params=params)

        try:
            data = r.json()
        except:
            print("Erreur lecture produits:", r.text)
            break

        if not isinstance(data, list):
            break

        for p in data:
            pid = p.get("id")
            if not pid:
                continue

            # 🔥 Correction : cast des prix et TVA
            try:
                price = float(p.get("price", 0))
            except:
                price = 0.0

            try:
                tva = float(p.get("tva_tx", 20))
            except:
                tva = 20.0

            prod = {
                "id": pid,
                "tva_tx": tva,
                "price": price,
                "type": p.get("type", 0),
            }
            products.append(prod)

    return products


# ----------------------------------------------------------------------
# CHANGEMENT STATUT COMMANDE
# ----------------------------------------------------------------------

def set_order_status(order_id, status_code):

    if status_code == 0:
        return

    if status_code == 1:
        url = f"{ORDER_ENDPOINT}/{order_id}/validate"
        requests.put(url, headers=HEADERS)
        return

    url = f"{ORDER_ENDPOINT}/{order_id}/setstatut?statut={status_code}"
    requests.put(url, headers=HEADERS)


# ----------------------------------------------------------------------
# CREATION COMMANDE AVEC LIGNES
# ----------------------------------------------------------------------

def create_order_with_lines(client_id, products, desired_status):
    nb_lignes = random.randint(2, 5)
    selected = random.sample(products, nb_lignes)

    date_cmd = datetime.now() - timedelta(days=random.randint(0, 30))

    lines = []
    total_ht = 0

    for prod in selected:
        qty = random.randint(1, 15)

        # 🔥 Correction : subprice est toujours float ici
        subprice = round(prod["price"] * random.uniform(0.8, 1.4), 2)

        total_ht += subprice * qty

        lines.append({
            "fk_product": prod["id"],
            "qty": qty,
            "tva_tx": prod["tva_tx"],
            "subprice": subprice,
            "product_type": prod["type"],
        })

    payload = {
        "socid": client_id,
        "date": date_cmd.strftime("%Y-%m-%d"),
        "date_livraison": (date_cmd + timedelta(days=random.randint(1, 10))).strftime("%Y-%m-%d"),
        "note_public": f"Commande générée automatiquement. Budget HT ≈ {round(total_ht,2)}€",
        "note_private": "Commande générée par script Python",
        "mode_reglement_id": random.choice([1, 2, 3, 4, 5]),
        "cond_reglement_id": random.choice([1, 2, 3, 4]),
        "origin": "",
        "origin_id": "",
        "lines": lines,
    }

    r = requests.post(ORDER_ENDPOINT, headers=HEADERS, json=payload)

    try:
        data = r.json()
    except:
        print("ERREUR JSON :", r.text)
        return None

    if r.status_code not in (200, 201):
        print(f"[ERREUR] Création commande client {client_id} → {data}")
        return None

    order_id = data.get("id")
    print(f"[OK] Commande {order_id} créée — statut voulu = {desired_status}")

    set_order_status(order_id, desired_status)

    return order_id



# ----------------------------------------------------------------------
# MAIN — CRÉATION DE 30 COMMANDES
# ----------------------------------------------------------------------

if __name__ == "__main__":
    clients = get_first_100_clients()
    products = get_all_products()

    if not clients:
        print("❌ Aucun client trouvé.")
        exit(1)

    if not products:
        print("❌ Aucun produit trouvé.")
        exit(1)

    print(f"Clients chargés : {len(clients)} (limités aux 100 premiers)")
    print(f"Produits chargés : {len(products)}")
    print("Création de 30 commandes...")

    STATUTS = [0, 1, 2, 3, 9]

    for _ in range(30):
        cid = random.choice(clients)
        status = random.choice(STATUTS)
        create_order_with_lines(cid, products, status)
