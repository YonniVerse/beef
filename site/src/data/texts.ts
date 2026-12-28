import { release } from './release';

export const texts = {
    title: 'Beef, note tes restos avec tes potes',
    description:
        "Une application Android pour noter les plats de tes restos avec tes potes, garder les photos et voir ce qu'il vous reste à goûter.",
    skip: 'Aller au contenu',
    download: release.isPublished ? 'Télécharger' : 'Bientôt disponible',
    hero: {
        name: 'Beef',
        pitch: 'Note tes restos avec tes potes.',
        button: 'Télécharger pour Android',
        facts: `Android ${release.minimumAndroid} ou plus récent, ${release.sizeInMegabytes} Mo.`,
        discover: 'Voir comment ça marche',
        soon: `Bientôt sur Android ${release.minimumAndroid} ou plus récent.`,
        screen: 'Le Plan avec le panneau « À reprendre » : Chez Tovo, encore 3 plats, avec la recherche et les contrôles du plan.',
    },
    menu: {
        title: 'Goûter toute la carte',
        body: "Dès que l'un de vous a mangé un plat, Beef le coche pour toute la bande. Les boissons et les suppléments ne comptent pas.",
        unit: 'plats goûtés',
        screen: "La carte d'un restaurant dans Beef : douze plats avec leur prix, tous cochés.",
    },
    reveal: {
        title: 'Noter pour voir',
        body: "Chacun note de son côté. Les notes se retournent quand tout le monde a fini, ou au bout de 48 heures. Qui n'a pas noté ne voit rien.",
        hidden: 'A noté',
        dish: 'Pizza blanche',
        average: "La moyenne de la bande. C'est Toky qui a préféré.",
    },
    takeaway: {
        title: 'À emporter',
        body: "Lance le chrono quand tu commandes, il continue si tu fermes l'app. L'attente sera déjà remplie au moment de noter le repas.",
        waiting: 'Commandé chez Pizza Kintana',
        served: "C'est servi, en route pour manger",
        spot: 'Le muret du port',
        screen: "L'écran d'ajout d'un repas : 23 minutes d'attente, 1 000 ariary d'emballage, mangé au muret du port.",
        map: 'Plan de Diego Suarez, du centre au port.',
        credit: 'Plan : contributeurs OpenStreetMap',
    },
    choose: {
        title: 'Où on mange ce soir',
        steps: [
            {
                capture: 'carte',
                body: 'Le Plan montre les lieux de Diego et ce que vous avez déjà goûté dans chacun.',
                screen: "Le Plan de Diego avec le panneau « À reprendre », Chez Tovo et la barre d'actions en bas.",
            },
            {
                capture: 'favoris',
                body: 'Retrouve tes favoris, les lieux jamais testés ou les cartes à finir.',
                screen: 'Le panneau des lieux ouvert sur « Favoris » : quatre lieux, dont Chez Tovo et Le Four de Kabary.',
            },
            {
                capture: 'tirage',
                body: 'Si personne ne se décide, Beef peut tirer un lieu au sort parmi tes favoris.',
                screen: 'Le tirage au sort a choisi La Table de Soa.',
            },
        ],
    },
    memories: {
        title: "Ce qu'il en reste",
        body: "Ajoute des photos depuis l'album de ton téléphone, puis retrouve-les dans le calendrier et l'album de la bande.",
        month: 'Décembre 2026',
        days: ['lun.', 'mar.', 'mer.', 'jeu.', 'ven.', 'sam.', 'dim.'],
    },
    install: {
        title: release.isPublished ? 'Installer Beef' : 'Bientôt sur Android',
        soon: "L'application est en cours de finition, et ses écrans peuvent encore changer. Le téléchargement s'ouvrira sur cette page.",
        facts: `Version ${release.version}, ${release.sizeInMegabytes} Mo, pour Android ${release.minimumAndroid} ou plus récent.`,
        scan: "Vise ce code avec l'appareil photo du téléphone pour télécharger l'application.",
        code: 'Code QR du téléchargement',
        steps: [
            'Télécharge le fichier beef.apk depuis ton téléphone.',
            "Ouvre-le. Android te demande d'autoriser ton navigateur à installer des applications : accepte.",
            "Touche Installer, ouvre Beef et connecte-toi avec ton compte Google. Pour rejoindre une bande, entre ensuite le code d'invitation de ton pote.",
        ],
        offlineTitle: 'Sans réseau',
        offline: 'Tout se lit et se note hors ligne. Beef envoie vos repas quand le réseau revient.',
        privacyTitle: 'Ce que Beef garde',
        privacy: [
            'Ton nom, ton adresse électronique, vos repas, vos notes et vos photos. Les coordonnées sont retirées des photos avant leur envoi, et seule ta bande voit tes notes et tes photos.',
            "Pour prouver un repas sur place ou à emporter, Beef utilise ta position ou une photo. En livraison, une photo suffit et ta position n'est pas envoyée.",
        ],
        sourceTitle: 'Le code',
        source: 'Beef est fait à Diego Suarez, et son code est public.',
        sourceLink: 'Lire le code sur GitHub',
    },
    footer: {
        examples: 'Les lieux, les prénoms, les prix et les notes de cette page sont des exemples.',
        credits: 'Crédits des photos',
        creditsNote:
            'Photos de Wikimedia Commons, recadrées et allégées. Aucune ne montre les restaurants cités sur cette page.',
    },
} as const;
