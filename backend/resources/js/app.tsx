import '../css/app.css';
import { createInertiaApp } from '@inertiajs/react';
import { createRoot } from 'react-dom/client';
import AdminLogin from './pages/AdminLogin';
import AccountsPage from './pages/AccountsPage';
import CardsPage from './pages/CardsPage';
import CrewsPage from './pages/CrewsPage';
import PlacesPage from './pages/PlacesPage';

const pages = {
    AdminLogin,
    Admin: CardsPage,
    Cards: CardsPage,
    Places: PlacesPage,
    Accounts: AccountsPage,
    Crews: CrewsPage,
};

createInertiaApp({
    resolve: (name) => pages[name as keyof typeof pages] ?? CardsPage,
    setup({ el, App, props }) {
        createRoot(el).render(<App {...props} />);
    },
});
