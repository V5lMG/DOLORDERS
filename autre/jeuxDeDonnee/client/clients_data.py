# clients_data.py

import random
import json
import os

# =============================================================
# ENTREPRISES REELLES (utilisées max 3 fois)
# =============================================================

ENTREPRISES_REELLES = [
    # Occitanie – Toulouse
    ("Boulangerie Cyprien", "Toulouse"),
    ("Maison Maillard", "Toulouse"),
    ("Le Pain du Jour", "Toulouse"),
    ("Boulangerie des Carmes", "Toulouse"),
    ("Maison Beauhaire", "Toulouse"),

    # Occitanie – Montauban
    ("Boulangerie des Albarèdes", "Montauban"),
    ("Pâtisserie Bleton", "Montauban"),
    ("Maison Jarre", "Montauban"),

    # Occitanie – Albi
    ("Boulangerie Garrigues", "Albi"),
    ("Maison Segonds", "Albi"),
    ("Au Bon Pain d'Albi", "Albi"),

    # Occitanie – Rodez
    ("Boulangerie Paulhe", "Rodez"),
    ("Maison Savy", "Rodez"),
    ("La Maison Rouergate", "Rodez"),

    # Occitanie – Montpellier
    ("Boulangerie Poilâne Montpellier", "Montpellier"),
    ("Les Co'pains du Marché", "Montpellier"),
    ("Boulangerie Apero Pain", "Montpellier"),

    # Nouvelle-Aquitaine – Bordeaux
    ("Boulangerie Saint-Michel", "Bordeaux"),
    ("Maison Dorée", "Bordeaux"),
    ("Le Pain d’Ornon", "Bordeaux"),

    # Nouvelle-Aquitaine – Biarritz
    ("Maison Adam", "Biarritz"),
    ("Maison Paries", "Biarritz"),
    ("Boulangerie Boulenc", "Biarritz"),

    # Nouvelle-Aquitaine – Pau
    ("Boulangerie Bordenave", "Pau"),
    ("Maison Constanti", "Pau"),

    # Nouvelle-Aquitaine – Agen
    ("Boulangerie Verdier", "Agen"),
    ("La Mie d’Agen", "Agen"),

    # Nouvelle-Aquitaine – Périgueux
    ("Boulangerie des Arènes", "Périgueux"),
    ("Maison Lagrange", "Périgueux"),
]

# max 3 utilisations chacune
ENTREPRISES_REELLES_COUNT = {e[0]: 0 for e in ENTREPRISES_REELLES}


# =============================================================
# ENTREPRISES FICTIVES
# =============================================================

PREFIXES = [
    "Boulangerie", "Pâtisserie", "Maison", "Fromagerie", "Épicerie",
    "Les Délices", "La Gourmandise", "Saveurs", "Le Fournil", "La Table",
    "Le Pain", "Douceurs", "Le Moulin", "Cave", "Traiteur"
]

SUFFIXES = [
    "du Sud", "du Marché", "Occitane", "du Terroir", "du Faubourg", "du Canal",
    "du Port", "du Lauragais", "du Périgord", "du Tarn", "des Saveurs",
    "Garonnais", "du Golfe", "Basque", "Pyrénéen"
]


# =============================================================
# CARTOGRAPHIE VILLES
# =============================================================

VILLES = [
    ("Toulouse","31000",31),
    ("Montauban","82000",82),
    ("Albi","81000",81),
    ("Rodez","12000",12),
    ("Cahors","46000",46),
    ("Tarbes","65000",65),
    ("Auch","32000",32),
    ("Montpellier","34000",34),
    ("Béziers","34500",34),
    ("Nîmes","30000",30),
    ("Bordeaux","33000",33),
    ("Biarritz","64200",64),
    ("Bayonne","64100",64),
    ("Pau","64000",64),
    ("Agen","47000",47),
    ("Bergerac","24100",24),
    ("Périgueux","24000",24),
    ("La Rochelle","17000",17)
]

# mapping ville → pour les entreprises réelles
VILLE_INDEX = {v[0]: v for v in VILLES}


PRENOMS = ["Pierre","Louis","Jean","Hugo","Paul","Arthur","Lucas","Antoine",
           "Marie","Julie","Camille","Lucie","Emma","Sarah","Chloé","Manon"]

NOMS = ["Martin","Bernard","Dubois","Durand","Lefevre","Moreau","Simon",
        "Laurent","Michel","Garcia","Fournier","Roux","Blanc","Guerin",
        "Muller","Brun"]

RUES = [
    "Rue de la République","Avenue du Général de Gaulle","Rue Victor Hugo",
    "Rue du Centre","Rue de la Paix","Boulevard National",
    "Rue des Jardins","Chemin de Bellevue","Place du Marché"
]


def random_phone():
    return f"06 {random.randint(10,99)} {random.randint(10,99)} {random.randint(10,99)} {random.randint(10,99)}"


def random_email(prenom, nom):
    return f"{prenom.lower()}.{nom.lower()}{random.randint(1,9999)}@gmail.com"


# =============================================================
# GENERATE 2000 CLIENTS
# =============================================================

def generate_clients():
    clients = []
    target_count = 2000
    
    print(f"--- DÉMARRAGE DE LA GÉNÉRATION DE {target_count} CLIENTS ---")

    real_pool = []
    for name, city in ENTREPRISES_REELLES:
        real_pool.extend([(name, city)] * 3)
    
    count_real = len(real_pool)
    print(f"-> {count_real} entrées créées à partir des entreprises réelles.")

    remaining = target_count - count_real
    print(f"-> Génération de {remaining} entreprises fictives supplémentaires...")

    for i in range(remaining):
        name = f"{random.choice(PREFIXES)} {random.choice(SUFFIXES)}"
        city, cp, dep = random.choice(VILLES)
        real_pool.append((name, city))
        if (i + 1) % 500 == 0:
            print(f"   [Fictives] {i + 1}/{remaining} générées...")

    print("-> Mélange du pool d'entreprises...")
    random.shuffle(real_pool)

    print("-> Construction des fiches clients détaillées...")
    for index, (name, city) in enumerate(real_pool):
        ville, cp, dep = VILLE_INDEX[city]
        prenom = random.choice(PRENOMS)
        nom = random.choice(NOMS)
        rue = random.choice(RUES)
        numero = random.randint(1,200)

        clients.append({
            "name": f"{name} – {city}",
            "name_alias": f"DATA_TEST-{prenom} {nom}",
            "code_client": "auto",
            "client": 1,
            "fournisseur": 0,
            "prospect": 0,
            "address": f"{numero} {rue}",
            "zip": cp,
            "town": city,
            "country_id": 1,
            "state_id": dep,
            "phone": random_phone(),
            "email": random_email(prenom, nom),
            "id_commercial": random.choice([3, 6]),
        })
        
        if (index + 1) % 500 == 0:
            print(f"   [Final] {index + 1}/{target_count} fiches complétées...")

    print(f"--- GÉNÉRATION TERMINÉE : {len(clients)} CLIENTS PRÊTS ---\n")
    return clients

def save_to_json(clients, filename="clients_data.json"):
    """ Sauvegarde la liste des clients dans un fichier JSON """
    print(f"-> Sauvegarde des données dans {filename}...")
    try:
        with open(filename, 'w', encoding='utf-8') as f:
            json.dump(clients, f, indent=4, ensure_ascii=False)
        print(f"✅ Succès ! Fichier enregistré : {os.path.abspath(filename)}")
    except Exception as e:
        print(f"❌ Erreur lors de la sauvegarde : {e}")

# =============================================================
# EXÉCUTION
# =============================================================
if __name__ == "__main__":
    liste_clients = generate_clients()
    save_to_json(liste_clients)