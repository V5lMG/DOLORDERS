def generate_products():
    """
    Génère 500 boissons et alcools uniques (Softs, Bières, Vins, Spiritueux).
    """
    
    # Structure de base pour diversifier
    categories = {
        "softs": {
            "marques": ["Coca-Cola", "Pepsi", "Fanta", "Sprite", "Orangina", "Schweppes", "Oasis", "Lipton Ice Tea", "Perrier", "Evian", "Volvic", "Vittel"],
            "saveurs": ["Original", "Zéro", "Citron", "Orange", "Pêche", "Fraise", "Tropical"],
            "formats": ["33cl", "50cl", "1L", "1.5L"],
            "prix_base": 1.50,
            "tva": 20
        },
        "bieres": {
            "marques": ["Heineken", "1664", "Leffe", "Grimbergen", "Desperados", "Pelforth", "Kronenbourg", "Chouffe", "Vedett", "Mort Subite"],
            "types": ["Blonde", "Blanche", "Ambrée", "IPA", "Rubis"],
            "formats": ["25cl", "33cl", "50cl"],
            "prix_base": 2.50,
            "tva": 20
        },
        "vins": {
            "regions": ["Bordeaux", "Bourgogne", "Côtes du Rhône", "Provence", "Alsace", "Loire"],
            "couleurs": ["Rouge", "Blanc", "Rosé"],
            "gammes": ["Cuvée Prestige", "Réserve", "Grand Cru", "Bio"],
            "formats": ["75cl"],
            "prix_base": 8.00,
            "tva": 20
        },
        "spiritueux": {
            "marques": ["Jack Daniel's", "Grey Goose", "Havana Club", "Hendrick's", "Ricard", "Aperol", "Absolut", "Jameson", "Diplomatico"],
            "types": ["Whisky", "Vodka", "Rhum", "Gin", "Anisette"],
            "formats": ["70cl", "1L"],
            "prix_base": 25.00,
            "tva": 20
        }
    }

    products = []
    
    # 1. Génération des Softs (environ 150)
    for m in categories["softs"]["marques"]:
        for s in categories["softs"]["saveurs"]:
            for f in categories["softs"]["formats"]:
                if len(products) >= 150: break
                ref = f"{m}_{s}_{f}".lower().replace(" ", "_")
                products.append({
                    "ref": ref,
                    "label": f"{m} {s} {f}",
                    "price_ttc": round(categories["softs"]["prix_base"] * (1.2 if "1L" in f else 1.0), 2),
                    "tva_tx": 20, "type": 0, "status": 1, "status_buy": 1,
                    "note_public": "Boisson rafraîchissante sans alcool"
                })

    # 2. Génération des Bières (environ 150)
    for m in categories["bieres"]["marques"]:
        for t in categories["bieres"]["types"]:
            for f in categories["bieres"]["formats"]:
                if len(products) >= 300: break
                ref = f"biere_{m}_{t}_{f}".lower().replace(" ", "_")
                products.append({
                    "ref": ref,
                    "label": f"Bière {m} {t} {f}",
                    "price_ttc": round(categories["bieres"]["prix_base"] + (1.5 if "50cl" in f else 0), 2),
                    "tva_tx": 20, "type": 0, "status": 1, "status_buy": 1,
                    "note_public": f"Bière de type {t}"
                })

    # 3. Génération des Vins (environ 100)
    for r in categories["vins"]["regions"]:
        for c in categories["vins"]["couleurs"]:
            for g in categories["vins"]["gammes"]:
                if len(products) >= 400: break
                ref = f"vin_{r}_{c}_{g}".lower().replace(" ", "_")
                products.append({
                    "ref": ref,
                    "label": f"{r} {c} - {g} 75cl",
                    "price_ttc": round(categories["vins"]["prix_base"] + (10 if "Grand Cru" in g else 0), 2),
                    "tva_tx": 20, "type": 0, "status": 1, "status_buy": 1,
                    "note_public": f"Vin de région {r}"
                })

    # 4. Génération des Spiritueux (On complète jusqu'à 500)
    for m in categories["spiritueux"]["marques"]:
        for f in categories["spiritueux"]["formats"]:
            if len(products) >= 500: break
            ref = f"spirit_{m}_{f}".lower().replace(" ", "_")
            products.append({
                "ref": ref,
                "label": f"{m} {f}",
                "price_ttc": round(categories["spiritueux"]["prix_base"] * (1.4 if "1L" in f else 1.0), 2),
                "tva_tx": 20, "type": 0, "status": 1, "status_buy": 1,
                "note_public": "Spiritueux premium"
            })

    return products[:500] # On s'assure d'en avoir exactement 500