/** Chaque phrase décrit ce que fait le serveur : à relire dès qu'une donnée est ajoutée ou retirée. */
export const privacy = {
    title: 'Confidentialité de Beef',
    description: 'Ce que Beef garde sur toi, où, et comment le supprimer.',
    updated: 'Mise à jour le 30 décembre 2026.',
    back: "Retour à l'accueil",
    sections: [
        {
            title: 'Ce que Beef garde',
            body: [
                "Quand tu te connectes, Google donne à Beef ton nom, ton adresse électronique, l'adresse de ta photo de profil et un identifiant de compte. Ils servent à te reconnaître et à te montrer à ton groupe. Beef ne reçoit jamais ton mot de passe.",
                "Le serveur garde aussi ce que tu saisis : tes repas, tes notes, tes commentaires, tes photos, tes favoris, tes goûts si tu les indiques, tes sorties, et les lieux ou les plats que tu ajoutes. Si tu reçois les notifications du téléphone, il garde l'identifiant de cet appareil.",
                "Tes goûts servent à proposer des lieux et des plats. Le calcul se fait sur le téléphone, et Beef ne demande jamais pourquoi tu ne manges pas quelque chose.",
            ],
        },
        {
            title: 'Ta position',
            body: [
                "Le téléphone utilise ta position pour montrer les lieux proches et vérifier que tu es bien au restaurant. Elle n'est pas enregistrée avec le repas. Si tu ajoutes un lieu, l'endroit que tu places sur le plan est gardé.",
                'Les coordonnées contenues dans tes photos sont retirées avant leur envoi.',
            ],
        },
        {
            title: 'Qui voit quoi',
            body: [
                "Ton groupe voit ton nom, ta photo de profil, tes repas, tes photos, tes notes et tes goûts. Une note reste cachée jusqu'à ce que tout le monde ait noté, ou pendant 48 heures.",
                "Les autres groupes voient les lieux, les plats et les prix ajoutés, sans ton nom. Les personnes qui administrent Beef voient ton nom et ton adresse électronique dans l'espace d'administration.",
            ],
        },
        {
            title: 'Les services utilisés',
            body: [
                'Render héberge le serveur, Neon la base de données et Cloudinary les photos. Google sert à la connexion et Firebase, un service de Google, aux notifications.',
                "Beef n'a ni publicité ni outil de suivi, et tes données ne sont pas vendues.",
            ],
        },
        {
            title: 'Supprimer ton compte',
            body: [
                "Tu peux le faire depuis ton profil, dans l'application. Ton nom, ton adresse électronique, le lien avec ton compte Google, tes photos, tes favoris et tes goûts sont effacés. Une photo déjà ouverte peut rester accessible quelque temps par son lien direct.",
                "Beef garde au moins 30 jours une empreinte de ton identifiant Google, qui ne permet pas de le retrouver. Elle évite qu'un compte recréé remette à zéro un blocage ou une limite, et reste tant que le compte est bloqué.",
                'Tes repas, tes notes et tes commentaires restent dans le groupe, sous le nom « Ancien membre », pour ne pas fausser les moyennes.',
            ],
        },
        {
            title: 'Une question',
            body: [
                "Écris à l'adresse d'assistance que Google affiche au moment de la connexion. Le code de Beef est public : chacun peut vérifier ce que dit cette page.",
            ],
        },
    ],
} as const;
