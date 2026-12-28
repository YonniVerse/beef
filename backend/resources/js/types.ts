export type Place = {
    id: string;
    name: string;
    type: string;
    address: string | null;
    latitude: number;
    longitude: number;
    menu_items_exists: boolean;
    aliases: string[];
    phone: string | null;
    opening_hours: string | null;
    is_closed: boolean;
    photo_url: string | null;
    photo_thumbnail_url: string | null;
    photo_credit: string | null;
};
export type MenuItem = {
    id: string;
    place_id: string;
    name: string;
    category: string;
    sizes: { label: string | null; price: number | null }[];
    section: string | null;
    is_retired: boolean;
};
export type Preview = {
    placeName: string;
    placeId: string;
    card: string;
    items: {
        name: string;
        section: string;
        category: string;
        sizes: { label: string | null; price: number | null }[];
    }[];
    changes?: { added: string[]; changed: { name: string; old: unknown; new: unknown }[]; retired: string[] };
};
export type Account = { id: string; name: string; email: string; created_at: string };
export type Crew = { id: string; name: string; members_count: number };
export type AdminProps = {
    page?: string;
    places?: Place[];
    menuItems?: MenuItem[];
    accounts?: Account[];
    crews?: Crew[];
    preview?: Preview;
    errors?: Record<string, string>;
    flash?: { success?: string; error?: string };
};
