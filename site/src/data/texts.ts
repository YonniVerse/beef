import { release } from './release';

export const texts = {
    title: 'Beef, note tes restos entre amis',
    description:
        "Une appli Android pour noter les plats de tes restos entre amis, garder les photos et savoir ce qu'il te reste à goûter.",
    skip: 'Aller au contenu',
    download: release.isPublished ? 'Télécharger' : 'Bientôt disponible',
    theme: { dark: 'Passer au thème sombre', light: 'Passer au thème clair' },
    hero: {
        name: 'Beef',
        pitch: 'Note tes restos entre amis.',
        more: 'Goûtez toute la carte, plat par plat.',
        button: 'Télécharger pour Android',
        facts: `Android ${release.minimumAndroid} ou plus récent, ${release.sizeInMegabytes} Mo.`,
        discover: 'Voir comment ça marche',
        soon: `Bientôt sur Android ${release.minimumAndroid} ou plus récent.`,
        screen: 'Un repas Chez Mirana : Mialy a mis 5 à la pizza blanche, Toky 3.',
    },
    menu: {
        title: 'Les plats déjà goûtés',
        body: "Chaque plat goûté affiche la note du groupe. Tu vois tout de suite ce qu'il te reste à essayer.",
        unit: 'plats goûtés',
        screen: "La carte d'un resto : douze plats, leurs prix et la note du groupe pour chacun.",
    },
    reveal: {
        title: 'Chacun met sa note',
        body: "Tout le monde note dans son coin. Tu ne vois pas les notes des autres avant d'avoir mis la tienne.",
        hidden: 'A noté',
        dish: 'Pizza blanche',
        average: 'La moyenne du groupe. Toky a mis la meilleure note.',
    },
    takeaway: {
        title: 'À emporter',
        body: "Lance le chrono quand tu commandes. Tu sauras combien de temps tu as attendu, même si tu fermes l'app.",
        waiting: 'Commandé chez Pizza Kintana',
        served: "C'est servi, en route pour manger",
        spot: 'Le muret du port',
        map: 'Plan de Diego Suarez, du centre au port.',
        credit: 'Plan : contributeurs OpenStreetMap',
    },
    choose: {
        title: 'Vous avez combien ?',
        beta: 'Bêta',
        currency: 'Ar',
        steps: [
            {
                capture: 'somme',
                dark: 'somme-nuit',
                body: 'Donne la somme et dis qui vient. Chacun son plat, ou on partage.',
                screen: 'La page du budget : 60 000 Ar pour Mialy, Toky et Hery, qui partagent.',
            },
            {
                capture: 'budget',
                dark: 'budget-nuit',
                body: 'Beef cherche un resto et des plats qui rentrent dans le budget, selon les goûts de chacun.',
                screen: 'Une proposition de restaurant, avec les pizzas à partager et ce qui reste du budget.',
            },
            {
                capture: 'tirage',
                dark: 'tirage-nuit',
                body: 'Personne ne se décide ? Beef tire au sort parmi vos favoris.',
                screen: 'Le tirage au sort a choisi un restaurant.',
            },
        ],
    },
    memories: {
        title: 'Les photos de vos repas',
        body: "Ajoute tes photos à chaque repas. Tout le groupe les retrouve dans l'album et le calendrier.",
        month: 'Décembre 2026',
        days: ['lun.', 'mar.', 'mer.', 'jeu.', 'ven.', 'sam.', 'dim.'],
    },
    install: {
        title: release.isPublished ? 'Installer Beef' : 'Bientôt sur Android',
        soon: "Beef n'est pas encore disponible. Le téléchargement s'ouvrira ici dès la première version publiée.",
        facts: `Version ${release.version}, ${release.sizeInMegabytes} Mo, pour Android ${release.minimumAndroid} ou plus récent.`,
        scan: "Scanne ce code avec l'appareil photo de ton téléphone.",
        code: 'Code QR du téléchargement',
        steps: [
            'Télécharge le fichier beef.apk depuis ton téléphone.',
            "Ouvre-le. Android te demande d'autoriser ton navigateur à installer des applications : accepte.",
            "Touche Installer, ouvre Beef et connecte-toi avec ton compte Google. Pour rejoindre un groupe, entre ensuite le code d'invitation d'un ami.",
        ],
        offlineTitle: 'Sans réseau',
        offline: "Tu peux noter un repas sans connexion. Beef l'envoie quand le réseau revient.",
        privacyTitle: 'Ce que Beef garde',
        privacy: [
            "Ton nom, ton adresse électronique, tes repas, tes notes et tes photos. Seul ton groupe voit tes notes et tes photos. Les coordonnées GPS sont retirées des photos avant l'envoi.",
            "Pour prouver un repas sur place ou à emporter, Beef utilise ta position ou une photo. En livraison, une photo suffit et ta position n'est pas envoyée.",
        ],
        sourceTitle: 'Le code',
        source: 'Beef est fait à Diego Suarez. Son code est libre, sous licence AGPL-3.0.',
        sourceLink: 'Lire le code sur GitHub',
    },
    footer: {
        source: 'Code sur GitHub',
        license: 'Licence AGPL-3.0',
        examples: 'Les lieux, les prénoms, les prix et les notes de cette page sont des exemples.',
        credits: 'Crédits des photos',
        creditsNote:
            'Photos de Wikimedia Commons, recadrées et allégées. Aucune ne montre les restaurants cités sur cette page.',
    },
} as const;
