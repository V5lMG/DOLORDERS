# clients_data.py

import random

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
    total = 2000

    # 1) entreprises réelles (max 3 fois)
    real_pool = []

    for name, city in ENTREPRISES_REELLES:
        real_pool.extend([(name, city)] * 3)  # 3 occurrences

    # 2) compléter avec des entreprises fictives jusqu’à 2000
    remaining = total - len(real_pool)

    for _ in range(remaining):
        name = f"{random.choice(PREFIXES)} {random.choice(SUFFIXES)}"
        city, cp, dep = random.choice(VILLES)
        real_pool.append((name, city))

    random.shuffle(real_pool)

    # 3) construction finale
    for name, city in real_pool:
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
            "sales_representatives": [3],
        })

    return clients